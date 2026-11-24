# 7.2 Índices

Um índice é uma estrutura separada da tabela que permite encontrar linhas sem ler a tabela inteira, como o índice remissivo no fim de um livro. A maior parte dos problemas de performance em bancos de aplicações é resolvida com o índice certo, e boa parte dos problemas de escrita é causada por índices demais.

## B-tree

O índice **B-tree** (o padrão) mantém os valores ordenados numa árvore e aponta para a localização de cada linha. Ele acelera buscas por igualdade, intervalos (`BETWEEN`, `>`, `<`), ordenação (`ORDER BY`). Para prefixos de texto (`LIKE 'abc%'`) há uma condição: o B-tree comum só atende o `LIKE` se o banco foi criado com a collation `C`. Com `en_US.UTF-8`, `de_DE.UTF-8` ou qualquer collation de idioma (o caso comum), a ordem das strings segue regras do idioma e o índice padrão **não** serve para prefixos; é preciso criá-lo com a classe de operadores `text_pattern_ops` (`varchar_pattern_ops` para `varchar`):

```sql
CREATE INDEX idx_devedor_email_prefixo ON devedor (email text_pattern_ops);
-- agora WHERE email LIKE 'maria%' usa o índice (mas esse índice não atende ORDER BY nem >, < em collation de idioma)

-- Para LIKE '%abc%' (contém) ou '%abc' (termina com), nenhum B-tree ajuda; use trigramas:
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX idx_devedor_email_trgm ON devedor USING gin (email gin_trgm_ops);
```

Cheque com `EXPLAIN`: num teste com 200 mil e-mails e collation `de-DE`, o índice padrão foi ignorado (seq scan) para `LIKE 'user1234%'`, e o `text_pattern_ops` passou a ser usado. Para `LIKE '%1234@exa%'`, só o índice `gin_trgm_ops` entrou no plano (`Bitmap Index Scan`).

A árvore é larga e rasa: cada página do índice tem centenas de entradas, então mesmo uma tabela com centenas de milhões de linhas precisa de apenas 3 ou 4 níveis. Encontrar um valor custa poucas leituras de página, e os níveis de cima quase sempre estão em memória.

## Índices compostos

Em índices **compostos**, a ordem das colunas é decisiva. Pense numa lista telefônica ordenada por sobrenome e depois por nome: ela é ótima para buscar "Silva" ou "Silva, Ana", mas inútil para buscar todo mundo chamado "Ana". Um índice `(cliente_id, vencimento)` serve para filtrar por `cliente_id` sozinho ou pelas duas colunas, mas, até o PostgreSQL 17, não por `vencimento` sozinho. Regra prática: **colunas de igualdade primeiro, depois a de intervalo ou de ordenação.**

Por que a de intervalo vai por último? Dentro de `cliente_id = 42`, as entradas estão ordenadas por `vencimento`, então o banco lê um trecho contínuo do índice. Se a ordem fosse `(vencimento, cliente_id)` com `vencimento > X`, o banco leria todas as entradas a partir de X, de todos os clientes, e filtraria o cliente depois. E, com `ORDER BY vencimento` e o índice certo, o resultado já sai ordenado, sem uma etapa de ordenação.

**E o PostgreSQL 18?** Segundo as release notes, o 18 ganhou *skip scan*: o B-tree multicoluna passa a ser usado mesmo sem filtro na primeira coluna, "pulando" de um valor distinto da coluna líder para o seguinte. Só compensa quando a coluna líder tem **poucos** valores distintos (um `status` com 3 valores, sim; um `cliente_id` com 100 mil valores, não: o banco teria de pular 100 mil vezes, e o planejador tende a preferir outro plano). Num teste com `(status, vencimento)` e `WHERE vencimento = ...`, o plano mostrou `Index Searches: 5` em vez de um seq scan. Não conte com isso para substituir o índice certo: a regra de colocar primeiro as colunas filtradas por igualdade continua valendo, e em versões anteriores à 18 o índice simplesmente não é usado assim.

**Preciso de um índice para cada coluna?** Não. Índices separados em `cliente_id` e `status` podem ser combinados (o *bitmap scan*), mas um índice composto que atende à consulta é quase sempre melhor. Comece pelas consultas mais frequentes e importantes, e crie o menor número de índices que as atenda.

```sql
-- Consulta frequente: faturas abertas de um cliente, ordenadas por vencimento
SELECT id, valor, vencimento FROM fatura
WHERE cliente_id = 42 AND status = 'ABERTA'
ORDER BY vencimento;

-- Índice parcial: só as faturas abertas (menor e mais rápido, se a maioria estiver paga)
CREATE INDEX CONCURRENTLY idx_fatura_abertas ON fatura (cliente_id, vencimento) WHERE status = 'ABERTA';

-- Índice de cobertura: inclui TODAS as colunas do SELECT (id, valor, vencimento), permitindo um index-only scan
CREATE INDEX CONCURRENTLY idx_fatura_cobertura ON fatura (cliente_id, vencimento) INCLUDE (id, valor) WHERE status = 'ABERTA';
-- EXPLAIN ANALYZE da consulta acima, depois de um VACUUM:
--   Index Only Scan using idx_fatura_cobertura on fatura
--     Index Cond: (cliente_id = 42)
--     Heap Fetches: 0

-- Índice por expressão: buscas sem diferenciar maiúsculas
CREATE INDEX idx_devedor_email ON devedor (lower(email));
-- Só é usado se a consulta usar a mesma expressão: WHERE lower(email) = lower(:email)
```

O **índice parcial** é poderoso em sistemas de cobrança, onde a maioria das faturas está paga e as consultas do dia a dia olham só as abertas: o índice fica pequeno, cabe em memória, e só é atualizado para as linhas que importam. A condição da consulta precisa implicar a do índice, e o planejador só consegue provar isso quando enxerga o valor. Com um **literal** (`status = 'ABERTA'`), funciona. Com um parâmetro (`status = $1`, que é o que JDBC e JPA enviam), o plano genérico (aula 7.3) não sabe que `$1` será `'ABERTA'` e **não usa** o índice parcial; foi o que vimos num teste, com `PREPARE` e `plan_cache_mode = force_generic_plan`, em que a mesma consulta caiu num seq scan. No Spring Data, é uma armadilha clássica: escreva o literal na query.

```java
@Query("select f from Fatura f where f.clienteId = :clienteId and f.status = 'ABERTA' order by f.vencimento")
List<Fatura> abertasDoCliente(Long clienteId);   // o literal permite usar idx_fatura_abertas
```

Um método derivado como `findByClienteIdAndStatus(id, status)` envia o status como parâmetro e não aproveita o índice parcial com plano genérico.

O **index-only scan** só evita ir à tabela se as páginas estiverem marcadas como "todas visíveis" (o que o VACUUM faz, aula 7.9). Em tabelas com muitas atualizações recentes, ele ainda precisa consultar o heap.

## Outros tipos

**GIN** para JSONB, arrays, busca textual e trigramas (`pg_trgm`); **BRIN** para tabelas enormes cujos dados seguem a ordem física (eventos por data), com índice minúsculo; **hash** para igualdade simples. **GiST** é usado para dados geométricos, intervalos e restrições de exclusão; **SP-GiST** para dados particionáveis no espaço (como faixas de IP). Um exemplo de exclusão: "dois períodos de acordo do mesmo devedor não podem se sobrepor", que mistura igualdade (`devedor_id`) e sobreposição de intervalo e, por isso, precisa da extensão `btree_gist`:

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE TABLE periodo_acordo (
    devedor_id bigint NOT NULL,
    vigencia   daterange NOT NULL,
    EXCLUDE USING gist (devedor_id WITH =, vigencia WITH &&)
);
-- PostgreSQL 18: restrição temporal nativa, na mesma tabela (PRIMARY KEY (devedor_id, vigencia WITHOUT OVERLAPS))
```

Outros detalhes úteis: desde o PostgreSQL 15, `CREATE UNIQUE INDEX ... NULLS NOT DISTINCT` trata dois `NULL` como iguais (por padrão, são distintos e passam pela unicidade).

## Custos e armadilhas

Cada índice tem custo: deixa inserts e updates mais lentos, ocupa espaço e memória (competindo com os dados pelo cache), e gera mais WAL. Uma tabela com dez índices pode ter inserts várias vezes mais lentos do que com dois.

No PostgreSQL, um detalhe pesa nesse custo: como cada versão de linha tem um endereço físico novo (aula 7.1), um `UPDATE` comum insere uma entrada nova em **todos** os índices da tabela, mesmo que a coluna alterada nem esteja indexada. A exceção é o **HOT update**, que só acontece quando nenhuma coluna indexada muda e há espaço livre na página (o `fillfactor` ajuda). Por isso, indexar uma coluna que muda muito (um `status` ou um `atualizado_em`) é caro: além do índice, ela elimina os HOT updates. Para ver a proporção:

```sql
SELECT relname, n_tup_upd, n_tup_hot_upd,
       round(100.0 * n_tup_hot_upd / nullif(n_tup_upd, 0)) AS pct_hot
FROM pg_stat_user_tables ORDER BY n_tup_upd DESC LIMIT 10;
```

Índices também incham com o tempo (*bloat*), principalmente em tabelas com muitos updates e deletes. `REINDEX INDEX CONCURRENTLY` recria o índice sem bloquear escritas, no mesmo espírito do `CREATE INDEX CONCURRENTLY`.

Funções aplicadas à coluna (`WHERE date(criada_em) = ...`) e conversões de tipo impedem o uso do índice. Reescreva como intervalo (`criada_em >= '2026-10-01' AND criada_em < '2026-10-02'`) ou crie um índice por expressão. Outro caso comum: comparar uma coluna `bigint` com um parâmetro `numeric`, ou uma coluna `text` com um parâmetro de outro tipo, porque o driver enviou o tipo errado.

Também não ajudam: colunas com pouquíssimos valores distintos e distribuição uniforme (um booleano meio a meio), e `OR` entre colunas diferentes (às vezes resolvido com `UNION`).

Encontre índices que nunca são usados:

```sql
SELECT relname AS tabela, indexrelname AS indice, idx_scan AS usos,
       pg_size_pretty(pg_relation_size(indexrelid)) AS tamanho
FROM pg_stat_user_indexes WHERE idx_scan = 0 ORDER BY pg_relation_size(indexrelid) DESC;
```

Antes de remover, confira as estatísticas em todas as instâncias (uma réplica de leitura pode usar o índice que o primário não usa), verifique há quanto tempo as estatísticas foram zeradas, e lembre que índices que garantem unicidade servem mesmo sem nenhuma leitura.

**Exercício:** na tabela de 5 milhões de faturas, crie as consultas "faturas abertas de um cliente por vencimento", "faturas vencidas no último mês" e "busca de devedor por e-mail sem diferenciar maiúsculas". Para cada uma, teste duas ordens de colunas e um índice parcial, e registre o plano e o tempo.

- [ ] Sei definir a ordem das colunas num índice composto
- [ ] Sei usar índices parciais, de cobertura e por expressão, e por que um parâmetro `$1` pode impedir o índice parcial
- [ ] Sei quando um B-tree atende `LIKE 'abc%'` (collation `C` ou `text_pattern_ops`) e quando preciso de `pg_trgm`
- [ ] Sei o que impede o uso de um índice e como encontrar índices não usados
- [ ] Sei o custo de cada índice nas escritas e o que é um HOT update

**Versões verificadas em nov/2026:** PostgreSQL 18 (skip scan, restrições temporais e `Index Searches` no plano são do 18; `NULLS NOT DISTINCT` é do 15; os trechos foram testados no 18.7), extensões `pg_trgm` e `btree_gist`

---

[← 7.1 Como o banco guarda os dados](01-como-o-banco-guarda-os-dados.md) · [← Índice](README.md) · [7.3 Plano de execução →](03-plano-de-execucao.md)

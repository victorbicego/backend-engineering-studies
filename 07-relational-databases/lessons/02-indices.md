# 7.2 Índices

Um índice é uma estrutura separada da tabela que permite encontrar linhas sem ler a tabela inteira, como o índice remissivo no fim de um livro. A maior parte dos problemas de performance em bancos de aplicações é resolvida com o índice certo, e boa parte dos problemas de escrita é causada por índices demais.

## B-tree

O índice **B-tree** (o padrão) mantém os valores ordenados numa árvore e aponta para a localização de cada linha. Ele acelera buscas por igualdade, intervalos (`BETWEEN`, `>`, `<`), ordenação (`ORDER BY`) e prefixos de texto (`LIKE 'abc%'`, mas não `LIKE '%abc'`).

A árvore é larga e rasa: cada página do índice tem centenas de entradas, então mesmo uma tabela com centenas de milhões de linhas precisa de apenas 3 ou 4 níveis. Encontrar um valor custa poucas leituras de página, e os níveis de cima quase sempre estão em memória.

## Índices compostos

Em índices **compostos**, a ordem das colunas é decisiva. Pense numa lista telefônica ordenada por sobrenome e depois por nome: ela é ótima para buscar "Silva" ou "Silva, Ana", mas inútil para buscar todo mundo chamado "Ana". Um índice `(cliente_id, vencimento)` serve para filtrar por `cliente_id` sozinho ou pelas duas colunas, mas não por `vencimento` sozinho. Regra prática: **colunas de igualdade primeiro, depois a de intervalo ou de ordenação.**

Por que a de intervalo vai por último? Dentro de `cliente_id = 42`, as entradas estão ordenadas por `vencimento`, então o banco lê um trecho contínuo do índice. Se a ordem fosse `(vencimento, cliente_id)` com `vencimento > X`, o banco leria todas as entradas a partir de X, de todos os clientes, e filtraria o cliente depois. E, com `ORDER BY vencimento` e o índice certo, o resultado já sai ordenado, sem uma etapa de ordenação.

**Preciso de um índice para cada coluna?** Não. Índices separados em `cliente_id` e `status` podem ser combinados (o *bitmap scan*), mas um índice composto que atende à consulta é quase sempre melhor. Comece pelas consultas mais frequentes e importantes, e crie o menor número de índices que as atenda.

```sql
-- Consulta frequente: faturas abertas de um cliente, ordenadas por vencimento
SELECT id, valor, vencimento FROM fatura
WHERE cliente_id = 42 AND status = 'ABERTA'
ORDER BY vencimento;

-- Índice parcial: só as faturas abertas (menor e mais rápido, se a maioria estiver paga)
CREATE INDEX CONCURRENTLY idx_fatura_abertas ON fatura (cliente_id, vencimento) WHERE status = 'ABERTA';

-- Índice de cobertura: inclui as colunas do SELECT, permitindo um index-only scan (sem ir à tabela)
CREATE INDEX CONCURRENTLY idx_fatura_cobertura ON fatura (cliente_id, vencimento) INCLUDE (valor) WHERE status = 'ABERTA';

-- Índice por expressão: buscas sem diferenciar maiúsculas
CREATE INDEX idx_devedor_email ON devedor (lower(email));
-- Só é usado se a consulta usar a mesma expressão: WHERE lower(email) = lower(:email)
```

O **índice parcial** é poderoso em sistemas de cobrança, onde a maioria das faturas está paga e as consultas do dia a dia olham só as abertas: o índice fica pequeno, cabe em memória, e só é atualizado para as linhas que importam. A condição da consulta precisa implicar a do índice (`status = 'ABERTA'`, com o mesmo valor literal ou um parâmetro que o planejador consiga comparar).

O **index-only scan** só evita ir à tabela se as páginas estiverem marcadas como "todas visíveis" (o que o VACUUM faz, aula 7.9). Em tabelas com muitas atualizações recentes, ele ainda precisa consultar o heap.

## Outros tipos

**GIN** para JSONB, arrays e busca textual; **BRIN** para tabelas enormes cujos dados seguem a ordem física (eventos por data), com índice minúsculo; **hash** para igualdade simples. **GiST** é usado para dados geométricos, intervalos e restrições de exclusão (por exemplo, "dois períodos de acordo do mesmo devedor não podem se sobrepor").

## Custos e armadilhas

Cada índice tem custo: deixa inserts e updates mais lentos (cada linha alterada atualiza todos os índices que contêm colunas alteradas), ocupa espaço e memória (competindo com os dados pelo cache), e gera mais WAL. Uma tabela com dez índices pode ter inserts várias vezes mais lentos do que com dois.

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
- [ ] Sei usar índices parciais, de cobertura e por expressão
- [ ] Sei o que impede o uso de um índice e como encontrar índices não usados
- [ ] Sei o custo de cada índice nas escritas

---

[← 7.1 Como o banco guarda os dados](01-como-o-banco-guarda-os-dados.md) · [← Índice](README.md) · [7.3 Plano de execução →](03-plano-de-execucao.md)

# 7.3 Plano de execução

O SQL diz **o que** você quer; o planejador decide **como** buscar. Para cada consulta, ele estima o custo de vários caminhos possíveis (qual índice usar, em que ordem juntar as tabelas, qual algoritmo de join) com base em estatísticas sobre os dados, e escolhe o mais barato. Quando uma consulta está lenta, o plano mostra qual foi a escolha e onde o tempo foi gasto.

## EXPLAIN e EXPLAIN ANALYZE

`EXPLAIN` mostra o plano que o banco pretende usar; `EXPLAIN ANALYZE` executa a consulta de verdade e mostra tempos e número de linhas reais em cada etapa. Use `BUFFERS` para ver quanto veio da memória e quanto do disco. Cuidado: `ANALYZE` executa mesmo, então, para `UPDATE` ou `DELETE`, rode dentro de uma transação com `ROLLBACK`.

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM fatura WHERE cliente_id = 42 AND status = 'ABERTA' ORDER BY vencimento;

-- Saída simplificada (5 milhões de faturas, sem índice em cliente_id):
Gather Merge  (cost=91234.10..91452.80 rows=1875) (actual time=612.4..615.9 rows=12 loops=1)
  Workers Planned: 2
  Workers Launched: 2
  ->  Sort  (cost=90234.07..90236.42 rows=938) (actual time=608.7..608.8 rows=4 loops=3)
        Sort Key: vencimento
        Sort Method: quicksort  Memory: 25kB
        ->  Parallel Seq Scan on fatura  (cost=0.00..90187.67 rows=938) (actual time=12.1..608.5 rows=4 loops=3)
              Filter: ((cliente_id = 42) AND (status = 'ABERTA'))
              Rows Removed by Filter: 1666663
              Buffers: shared hit=1205 read=40100
```

O `cost` é uma unidade arbitrária do planejador (não são milissegundos), útil só para comparar alternativas. O primeiro número é o custo até a primeira linha; o segundo, até a última. O custo de cada nó **inclui** o dos nós abaixo dele, por isso o `Sort` custa um pouco mais que o `Parallel Seq Scan` que o alimenta. O `actual time` é medido de verdade, em milissegundos.

No exemplo, com 5 milhões de linhas o planejador dividiu a leitura entre dois *workers* paralelos mais o processo principal (`loops=3`): cada um leu um terço da tabela, ordenou o seu pedaço, e o `Gather Merge` juntou os resultados já ordenados. `shared hit=1205 read=40100` mostra que quase todas as páginas vieram de fora do `shared_buffers`, e a tabela inteira foi lida para devolver 12 linhas. Os números são ilustrativos: rode o exercício da aula 7.1 e compare com o plano real da sua máquina.

## Como ler

Como ler, de dentro para fora:

- **Tipo de acesso:** `Seq Scan` (tabela inteira), `Index Scan` (índice e depois a tabela), `Index Only Scan` (só o índice), `Bitmap Heap Scan` (junta resultados de índices e lê as páginas em ordem).
- **Rows Removed by Filter** alto, como acima, indica um índice faltando.
- **Estimado vs real:** `rows=2250` estimadas contra `rows=12` reais. Estimativas muito erradas levam o planejador a escolhas ruins (por exemplo, um nested loop sobre milhares de linhas). Rode `ANALYZE fatura` para atualizar as estatísticas, ou aumente as estatísticas da coluna.
- **Tipo de join:** `Nested Loop` (bom quando um lado tem poucas linhas), `Hash Join` (bom para muitas linhas), `Merge Join` (para entradas já ordenadas).
- **loops:** o tempo e as linhas mostrados são **por execução**; multiplique pelo número de loops (num nó paralelo, `loops` conta os *workers* mais o processo principal).

Outros sinais comuns: um `Sort` com `Sort Method: external merge Disk` significa que a ordenação não coube no `work_mem` e foi para o disco; um `Hash` com `Batches` maior que 1 indica o mesmo para joins.

## Por que as estimativas erram

O planejador usa estatísticas por coluna (valores mais frequentes, histograma, número de valores distintos), coletadas por amostragem pelo `ANALYZE` (que o autovacuum roda automaticamente). Erros comuns:

- **Colunas correlacionadas:** o planejador assume que as condições são independentes. Se `cidade = 'Berlin'` e `pais = 'DE'` andam sempre juntas, ele multiplica as probabilidades e subestima muito o resultado. **Estatísticas estendidas** (`CREATE STATISTICS ... (dependencies) ON cidade, pais FROM ...`) resolvem.
- **Dados que mudaram muito** desde o último `ANALYZE` (uma carga em massa, por exemplo).
- **Distribuição muito desigual:** um credor com 40% das faturas e milhares com poucas. Um plano bom para um é péssimo para o outro.

**E o plano das consultas com parâmetros?** Consultas preparadas podem passar a usar um **plano genérico**, calculado sem olhar o valor do parâmetro. Isso acontece em duas etapas: o driver JDBC do PostgreSQL só passa a preparar a consulta no servidor depois de `prepareThreshold` execuções (5, por padrão), e o PostgreSQL só considera o plano genérico depois de 5 planos customizados, escolhendo-o se a estimativa de custo não for pior. Com distribuição desigual, isso explica a consulta que "é rápida no `psql` e lenta na aplicação": no `psql` você testa com um literal; a aplicação, a partir da sexta execução, usa o plano genérico.

Para reproduzir no `psql`:

```sql
PREPARE busca(bigint) AS
  SELECT * FROM fatura WHERE credor_id = $1 AND status = 'ABERTA';
EXPLAIN EXECUTE busca(7);              -- repita 6 vezes e veja o plano mudar
EXPLAIN (GENERIC_PLAN)                  -- PostgreSQL 16+: mostra o plano genérico direto
  SELECT * FROM fatura WHERE credor_id = $1 AND status = 'ABERTA';
```

Se o plano genérico for o problema, `SET plan_cache_mode = force_custom_plan` (na sessão, no usuário ou no banco) obriga um plano por valor, ao custo de planejar a cada execução. Em produção, o `auto_explain` com `auto_explain.log_min_duration` registra o plano **que a aplicação realmente usou**.

**Por que o banco ignora o meu índice?** As causas mais comuns: a consulta busca uma fração grande da tabela (o seq scan é realmente mais barato), as estatísticas estão desatualizadas, o tipo do parâmetro é diferente do da coluna, ou há uma função aplicada à coluna (aula 7.2). Não tente "forçar" o índice; descubra por que o planejador acha o outro caminho mais barato.

## Em produção

Em produção, a extensão **`pg_stat_statements`** mostra as consultas que mais consomem tempo no total (uma consulta de 5 ms executada um milhão de vezes por dia pesa mais que uma de 2 segundos executada uma vez). Ela precisa ser carregada na inicialização (`shared_preload_libraries = 'pg_stat_statements'`, o que exige reiniciar o banco) e depois criada com `CREATE EXTENSION pg_stat_statements`; no RDS, a primeira parte é feita no *parameter group*. O **`auto_explain`** registra o plano de consultas lentas automaticamente. Ferramentas como explain.dalibo.com visualizam planos grandes, mas o plano carrega os **valores literais** da consulta: antes de colar um plano de produção num site externo, troque dados pessoais (nomes, e-mails, IBANs) por valores fictícios.

```sql
SELECT query, calls, round(total_exec_time) AS total_ms, round(mean_exec_time, 1) AS media_ms
FROM pg_stat_statements ORDER BY total_exec_time DESC LIMIT 10;
```

Teste planos com um volume de dados parecido com o de produção. Com 100 linhas, qualquer consulta é rápida, e o planejador escolhe seq scan para tudo; o problema só aparece com milhões de linhas.

**E a paginação?** Uma busca paginada com `OFFSET 100000 LIMIT 20` lê e descarta 100 mil linhas a cada página, e o plano mostra isso. A paginação por chave (*keyset*: `WHERE (vencimento, id) > (:ultimoVencimento, :ultimoId) ORDER BY vencimento, id LIMIT 20`), apoiada num índice com as mesmas colunas, lê só as 20 linhas da página. O desenho da API está na aula 8.2; aqui, confira no plano que o índice é usado e que o tempo não cresce com o número da página.

**Exercício:** escolha as 5 consultas mais caras de um banco do seu trabalho (ou do projeto integrador) com `pg_stat_statements`, leia o plano de cada uma, e para cada plano identifique o gargalo e a correção. Implemente pelo menos duas correções e meça a diferença.

- [ ] Sei ler um plano e identificar o gargalo
- [ ] Sei comparar linhas estimadas e reais e o que fazer quando divergem
- [ ] Sei usar `pg_stat_statements` para achar as consultas mais caras
- [ ] Sei por que o planejador às vezes ignora um índice
- [ ] Sei por que uma consulta pode ser rápida no `psql` e lenta na aplicação, e como reproduzir o plano genérico
- [ ] Sei por que `OFFSET` fica lento nas últimas páginas e como o keyset resolve

**Versões verificadas em nov/2026:** PostgreSQL 18 (`EXPLAIN ANALYZE` passou a incluir `BUFFERS` por padrão no 18; `EXPLAIN (GENERIC_PLAN)` existe desde o 16), driver pgJDBC 42.7 (`prepareThreshold=5`)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-37 — Case search with filters, pagination and indexes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-37-case-search-with-filters-pagination-and-indexes.md)
- [P1-38 — Profile the case search under load and fix one hotspot](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-38-profile-the-case-search-under-load-and-fix-one-hotspot.md)

---

[← 7.2 Índices](02-indices.md) · [← Índice](README.md) · [7.4 Transações e níveis de isolamento →](04-transacoes-e-niveis-de-isolamento.md)

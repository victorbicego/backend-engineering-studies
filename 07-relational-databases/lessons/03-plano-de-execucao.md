# 7.3 Plano de execução

O SQL diz **o que** você quer; o planejador decide **como** buscar. Para cada consulta, ele estima o custo de vários caminhos possíveis (qual índice usar, em que ordem juntar as tabelas, qual algoritmo de join) com base em estatísticas sobre os dados, e escolhe o mais barato. Quando uma consulta está lenta, o plano mostra qual foi a escolha e onde o tempo foi gasto.

## EXPLAIN e EXPLAIN ANALYZE

`EXPLAIN` mostra o plano que o banco pretende usar; `EXPLAIN ANALYZE` executa a consulta de verdade e mostra tempos e número de linhas reais em cada etapa. Use `BUFFERS` para ver quanto veio da memória e quanto do disco. Cuidado: `ANALYZE` executa mesmo, então, para `UPDATE` ou `DELETE`, rode dentro de uma transação com `ROLLBACK`.

```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM fatura WHERE cliente_id = 42 AND status = 'ABERTA' ORDER BY vencimento;

-- Saída simplificada:
Sort  (cost=1234.5..1240.1 rows=2250) (actual time=45.1..45.9 rows=12 loops=1)
  ->  Seq Scan on fatura  (cost=0.00..120345.00 rows=2250) (actual time=0.03..44.8 rows=12 loops=1)
        Filter: ((cliente_id = 42) AND (status = 'ABERTA'))
        Rows Removed by Filter: 4999988
        Buffers: shared hit=1205 read=40100
```

O `cost` é uma unidade arbitrária do planejador (não são milissegundos), útil só para comparar alternativas. O primeiro número é o custo até a primeira linha; o segundo, até a última. O `actual time` é medido de verdade, em milissegundos.

No exemplo, `shared hit=1205 read=40100` mostra que quase todas as páginas vieram de fora do `shared_buffers`, e o seq scan leu 5 milhões de linhas para devolver 12.

## Como ler

Como ler, de dentro para fora:

- **Tipo de acesso:** `Seq Scan` (tabela inteira), `Index Scan` (índice e depois a tabela), `Index Only Scan` (só o índice), `Bitmap Heap Scan` (junta resultados de índices e lê as páginas em ordem).
- **Rows Removed by Filter** alto, como acima, indica um índice faltando.
- **Estimado vs real:** `rows=2250` estimadas contra `rows=12` reais. Estimativas muito erradas levam o planejador a escolhas ruins (por exemplo, um nested loop sobre milhares de linhas). Rode `ANALYZE fatura` para atualizar as estatísticas, ou aumente as estatísticas da coluna.
- **Tipo de join:** `Nested Loop` (bom quando um lado tem poucas linhas), `Hash Join` (bom para muitas linhas), `Merge Join` (para entradas já ordenadas).
- **loops:** o tempo mostrado é por execução; multiplique pelo número de loops.

Outros sinais comuns: um `Sort` com `Sort Method: external merge Disk` significa que a ordenação não coube no `work_mem` e foi para o disco; um `Hash` com `Batches` maior que 1 indica o mesmo para joins.

## Por que as estimativas erram

O planejador usa estatísticas por coluna (valores mais frequentes, histograma, número de valores distintos), coletadas por amostragem pelo `ANALYZE` (que o autovacuum roda automaticamente). Erros comuns:

- **Colunas correlacionadas:** o planejador assume que as condições são independentes. Se `cidade = 'Berlin'` e `pais = 'DE'` andam sempre juntas, ele multiplica as probabilidades e subestima muito o resultado. **Estatísticas estendidas** (`CREATE STATISTICS ... (dependencies) ON cidade, pais FROM ...`) resolvem.
- **Dados que mudaram muito** desde o último `ANALYZE` (uma carga em massa, por exemplo).
- **Distribuição muito desigual:** um credor com 40% das faturas e milhares com poucas. Um plano bom para um é péssimo para o outro.

**E o plano das consultas com parâmetros?** Consultas preparadas (como as do JDBC) podem passar a usar um **plano genérico**, calculado sem olhar o valor do parâmetro. Com distribuição desigual, isso explica a consulta que "é rápida no `psql` e lenta na aplicação". Para investigar, use `EXPLAIN` com o mesmo valor na aplicação (via `auto_explain`) ou ajuste `plan_cache_mode`.

**Por que o banco ignora o meu índice?** As causas mais comuns: a consulta busca uma fração grande da tabela (o seq scan é realmente mais barato), as estatísticas estão desatualizadas, o tipo do parâmetro é diferente do da coluna, ou há uma função aplicada à coluna (aula 7.2). Não tente "forçar" o índice; descubra por que o planejador acha o outro caminho mais barato.

## Em produção

Em produção, a extensão **`pg_stat_statements`** mostra as consultas que mais consomem tempo no total (uma consulta de 5 ms executada um milhão de vezes por dia pesa mais que uma de 2 segundos executada uma vez). O **`auto_explain`** registra o plano de consultas lentas automaticamente. Ferramentas como explain.dalibo.com visualizam planos grandes.

```sql
SELECT query, calls, round(total_exec_time) AS total_ms, round(mean_exec_time, 1) AS media_ms
FROM pg_stat_statements ORDER BY total_exec_time DESC LIMIT 10;
```

Teste planos com um volume de dados parecido com o de produção. Com 100 linhas, qualquer consulta é rápida, e o planejador escolhe seq scan para tudo; o problema só aparece com milhões de linhas.

**Exercício:** escolha as 5 consultas mais caras de um banco do seu trabalho (ou do projeto integrador) com `pg_stat_statements`, leia o plano de cada uma, e para cada plano identifique o gargalo e a correção. Implemente pelo menos duas correções e meça a diferença.

- [ ] Sei ler um plano e identificar o gargalo
- [ ] Sei comparar linhas estimadas e reais e o que fazer quando divergem
- [ ] Sei usar `pg_stat_statements` para achar as consultas mais caras
- [ ] Sei por que o planejador às vezes ignora um índice
- [ ] Sei por que uma consulta pode ser rápida no `psql` e lenta na aplicação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-37 — Case search with filters, pagination and indexes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-37-case-search-with-filters-pagination-and-indexes.md)
- [P1-38 — Profile the case search under load and fix one hotspot](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-38-profile-the-case-search-under-load-and-fix-one-hotspot.md)

---

[← 7.2 Índices](02-indices.md) · [← Índice](README.md) · [7.4 Transações e níveis de isolamento →](04-transacoes-e-niveis-de-isolamento.md)

# 13 — Data at scale

Phase 2 — Distributed systems. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You justify a database choice from read and write patterns. The aim is to choose and model the right storage for each access pattern and to know what changes when one database is not enough.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 13.1 | Até onde vai o PostgreSQL | — | ⬜ |
| 13.2 | Famílias de NoSQL | — | ⬜ |
| 13.3 | Modelagem por padrão de acesso | — | ⬜ |
| 13.4 | Particionamento e sharding | — | ⬜ |
| 13.5 | Replicação na prática | — | ⬜ |
| 13.6 | CQRS e modelos de leitura | — | ⬜ |
| 13.7 | Change Data Capture | — | ⬜ |
| 13.8 | Busca | — | ⬜ |
| 13.9 | OLTP versus OLAP | — | ⬜ |
| 13.10 | Dados e regulação | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Model the same domain in PostgreSQL and in DynamoDB (single-table design) and compare.
- [ ] Use Debezium to stream PostgreSQL changes to Kafka and build a read model in Elasticsearch.
- [ ] Design a sharding strategy for a 1-billion-row table and identify hot-partition risks.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- When would you replace a relational database with NoSQL? Give a real case.
- How do you choose the partition key?
- How do you keep a search index in sync with the main database?
- The BI team wants to run reports on the production database. What do you propose?

## References
-

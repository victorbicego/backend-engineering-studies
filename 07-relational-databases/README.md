# 07 — Relational databases in depth

Phase 1 — Senior engineering fundamentals. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You look at an execution plan and know which index is missing. The aim is to write fast queries and keep data correct under concurrency, without relying on the ORM to think for you.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 7.1 | Como o banco guarda os dados | — | ⬜ |
| 7.2 | Índices | — | ⬜ |
| 7.3 | Plano de execução | — | ⬜ |
| 7.4 | Transações e níveis de isolamento | — | ⬜ |
| 7.5 | Locks | — | ⬜ |
| 7.6 | Modelagem | — | ⬜ |
| 7.7 | Pool de conexões | — | ⬜ |
| 7.8 | Migrações sem downtime | — | ⬜ |
| 7.9 | Escala no banco relacional | — | ⬜ |
| 7.10 | Backup e recuperação | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Generate a table with 10 million rows and optimise 5 slow queries using `EXPLAIN ANALYZE`.
- [ ] Simulate two users updating the same row and solve it with `@Version` (optimistic locking) and with `SELECT ... FOR UPDATE`.
- [ ] Rename a column in production without downtime using expand-contract.
- [ ] Reproduce the isolation anomalies PostgreSQL allows (non-repeatable read, phantom, lost update, write skew) and show that dirty read never happens, not even with `READ UNCOMMITTED` (it behaves like `READ COMMITTED`).

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- A query suddenly became slow. How do you investigate?
- Why does the column order in a composite index matter?
- Explain optimistic and pessimistic locking and when to use each.
- How do you add a mandatory column to a table with 500 million rows without downtime?

## References
-

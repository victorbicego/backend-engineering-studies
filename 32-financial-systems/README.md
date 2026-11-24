# 32 — Financial systems and payments

Phase 6 — Deep dives and the job market. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You design money flows that never lose or duplicate a cent. The aim is to master the domain knowledge the financial sector values most: money, accounting, payments, reconciliation, interest and controls. Rules and regulation change and have legal details: confirm deadlines, formats and message versions in the official sources.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 32.1 | Dinheiro no código | — | ⬜ |
| 32.2 | Contabilidade de partidas dobradas e ledgers | — | ⬜ |
| 32.3 | O ciclo de vida de um pagamento | — | ⬜ |
| 32.4 | Pagamentos na Europa e na Suíça | — | ⬜ |
| 32.5 | Conciliação | — | ⬜ |
| 32.6 | Consistência e idempotência em sistemas de pagamento | — | ⬜ |
| 32.7 | Juros, prazos e calendários | — | ⬜ |
| 32.8 | Auditoria, controles e regulação | — | ⬜ |
| 32.9 | Projeto: núcleo financeiro no projeto integrador | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Model a double-entry ledger where every transaction balances to zero, with tests for the invariant.
- [ ] Reconcile a fictional bank statement (camt.053) against expected payments and report the differences.
- [ ] Handle money with `BigDecimal`, currencies and rounding rules correctly, including time zones for due dates.
- [ ] Design an idempotent payout flow that survives retries and partial failures.

## Interview questions
Questions I can already answer on this topic, with a short answer.

## References
-

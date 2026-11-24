# 22 — Legacy modernisation

Phase 4 — Architecture. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can plan a migration that never stops the business. The aim is to change large, critical systems in small, reversible steps, without stopping the business and without the "big rewrite" that almost always fails.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 22.1 | Por que grandes reescritas fracassam | — | ⬜ |
| 22.2 | Entender antes de mudar | — | ⬜ |
| 22.3 | Strangler Fig | — | ⬜ |
| 22.4 | Anti-corruption layer | — | ⬜ |
| 22.5 | Branch by abstraction | — | ⬜ |
| 22.6 | Migração de dados | — | ⬜ |
| 22.7 | Execução paralela | — | ⬜ |
| 22.8 | Decomposição de monólitos | — | ⬜ |
| 22.9 | Dívida técnica | — | ⬜ |
| 22.10 | Gerenciar uma migração longa | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Extract a module from a monolith into a separate service using Strangler Fig, with gradual traffic routing.
- [ ] Implement an anti-corruption layer for an integration with a legacy system.
- [ ] Plan on paper a database migration with CDC (or, if there is no alternative, dual writes), backfill, parity verification and final cut-over.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How would you migrate a 10-year-old monolith to another architecture without stopping the business?
- How do you make sure the new system calculates the same as the old one?
- What do you do with the data when extracting a service from a monolith?
- How do you convince management to invest in technical debt?

## References
-

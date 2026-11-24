# 18 — CI/CD and delivery strategies

Phase 3 — Infrastructure and operations. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You propose delivery improvements backed by data (deploy time, failure rate). The aim is to ship small changes, several times a day if needed, with low risk and fast rollback.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 18.1 | Integração contínua | — | ⬜ |
| 18.2 | Estratégias de branch | — | ⬜ |
| 18.3 | Anatomia de um pipeline | — | ⬜ |
| 18.4 | Qualidade no pipeline | — | ⬜ |
| 18.5 | Deploy versus release e feature flags | — | ⬜ |
| 18.6 | Estratégias de deploy | — | ⬜ |
| 18.7 | Rollback e compatibilidade | — | ⬜ |
| 18.8 | Ambientes | — | ⬜ |
| 18.9 | Métricas DORA | — | ⬜ |
| 18.10 | Segurança da cadeia de suprimentos | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Build a complete pipeline for the integrator project: build, tests, analysis, image, deploy.
- [ ] Put a feature behind a feature flag and release it to 10% of users.
- [ ] Simulate a canary deploy with automatic rollback when the error rate rises.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How would you do zero-downtime deployments of an application with a database?
- What is the difference between deploy and release?
- Blue-green or canary: how do you choose?
- The team's pipeline takes 45 minutes. What do you do?

## References
-

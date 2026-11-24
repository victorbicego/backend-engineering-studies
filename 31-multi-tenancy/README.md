# 31 — Multi-tenancy

Phase 6 — Deep dives and the job market. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can compare isolation models and their cost and risk. The aim is to design and operate systems that serve many customers with the same codebase, keeping data isolated, performance fair between them and operations automated.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 31.1 | O que é multi-tenancy e por que importa | — | ⬜ |
| 31.2 | Modelos de isolamento de dados | — | ⬜ |
| 31.3 | O contexto do tenant | — | ⬜ |
| 31.4 | Isolamento em tabelas compartilhadas | — | ⬜ |
| 31.5 | Schema ou banco por tenant | — | ⬜ |
| 31.6 | O vizinho barulhento | — | ⬜ |
| 31.7 | Configuração e personalização por tenant | — | ⬜ |
| 31.8 | O ciclo de vida do tenant | — | ⬜ |
| 31.9 | Segurança e testes de isolamento | — | ⬜ |
| 31.10 | Projeto: o projeto integrador como plataforma multi-tenant | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Implement tenant isolation with a shared schema and a `tenant_id` column, enforced by PostgreSQL row-level security.
- [ ] Propagate the tenant context through HTTP, async jobs and Kafka messages.
- [ ] Write a test proving one tenant can never read another tenant's data.
- [ ] Simulate a noisy neighbour and add per-tenant rate limits.

## Interview questions
Questions I can already answer on this topic, with a short answer.

## References
-

# 08 — API design and integration

Phase 2 — Distributed systems. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You design APIs that can evolve without breaking clients. The aim is to design APIs that other teams use without questions, that tolerate retries and that evolve without breaking clients.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 8.1 | REST bem feito | — | ⬜ |
| 8.2 | Paginação, filtros e ordenação | — | ⬜ |
| 8.3 | Idempotência | — | ⬜ |
| 8.4 | Concorrência na API | — | ⬜ |
| 8.5 | Contract-first com OpenAPI | — | ⬜ |
| 8.6 | Evolução e versionamento | — | ⬜ |
| 8.7 | gRPC, GraphQL e webhooks | — | ⬜ |
| 8.8 | Integração com terceiros | — | ⬜ |
| 8.9 | Operação de APIs | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Design the API of a payments service with OpenAPI before writing code (contract-first).
- [ ] Implement idempotency keys on a payment-creation endpoint and prove with a test that a retry does not charge twice.
- [ ] Implement the same service in REST and gRPC and compare latency and payload size.
- [ ] Make a breaking API change and plan the client migration (new version, deprecation, deadline).

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How do you make sure a payment is not processed twice?
- How would you make a breaking change to an API used by 20 clients?
- REST or gRPC for communication between internal services? Justify.
- How would you design pagination for an API with millions of records?

## References
-

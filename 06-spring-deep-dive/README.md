# 06 — Spring deep dive

Phase 1 — Senior engineering fundamentals. Code for this topic will be added to this folder when the topic is studied.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can explain what Spring does behind an annotation. The aim is to understand what Spring does underneath so that no framework behaviour surprises you in production.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 6.1 | O container IoC | — | ⬜ |
| 6.2 | Proxies e AOP | — | ⬜ |
| 6.3 | Auto-configuration | — | ⬜ |
| 6.4 | Transações | — | ⬜ |
| 6.5 | Spring Data JPA e Hibernate | — | ⬜ |
| 6.6 | Spring Security | — | ⬜ |
| 6.7 | Camada web | — | ⬜ |
| 6.8 | Operação: Actuator, métricas e configuração | — | ⬜ |
| 6.9 | Novidades do Spring Boot 3 | — | ⬜ |
| 6.10 | Spring Boot 4 e Spring Framework 7 | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Create your own Spring Boot starter with conditional auto-configuration.
- [ ] Show in tests the cases where `@Transactional` is ignored and fix each one.
- [ ] Find and fix an N+1 problem using SQL logs and `@EntityGraph` or a fetch join.
- [ ] Protect an API with OAuth2/JWT using Spring Security resource server.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How does `@Transactional` work internally?
- What is the difference between `REQUIRED` and `REQUIRES_NEW`, and when do you use the second?
- How would you solve an N+1 problem?
- What happens from the moment an HTTP request arrives until it reaches your controller?

## References
-

# 12 — Resilience

Phase 2 — Distributed systems. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
Your services degrade gracefully instead of failing in cascade. The aim is that the failure of a dependency affects only what it must, without taking down your service or the services that depend on it.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 12.1 | Falhas em cascata | — | ⬜ |
| 12.2 | Timeouts | — | ⬜ |
| 12.3 | Retries | — | ⬜ |
| 12.4 | Circuit breaker | — | ⬜ |
| 12.5 | Bulkhead | — | ⬜ |
| 12.6 | Rate limiting, load shedding e backpressure | — | ⬜ |
| 12.7 | Fallbacks e degradação graciosa | — | ⬜ |
| 12.8 | Resilience4j na prática | — | ⬜ |
| 12.9 | Chaos engineering | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Build a service that calls a slow dependency and show how, without timeouts, it exhausts all threads.
- [ ] Add Resilience4j (timeout, retry, circuit breaker, bulkhead) and repeat the test.
- [ ] Show how retries without jitter cause a retry storm.
- [ ] Run a chaos experiment: kill a random service and document what happened.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How do you choose a timeout value?
- When does a retry make things worse?
- Explain circuit breaker and bulkhead with an example.
- Your service is receiving three times the normal traffic. What should happen?

## References
-

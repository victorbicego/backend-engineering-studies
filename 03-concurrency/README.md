# 03 — Concurrency

Phase 1 — Senior engineering fundamentals. Code for this topic will be added to this folder when the topic is studied. The code snippets in the lessons are checked by a snippets module that is still to be created.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can explain happens-before and choose the right concurrency tool. The aim is to write correct concurrent code and to explain why it is correct, not just that it "worked in the tests".

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 3.1 | Os três problemas básicos | — | ⬜ |
| 3.2 | Java Memory Model | — | ⬜ |
| 3.3 | Locks e sincronização | — | ⬜ |
| 3.4 | Atomics e coleções concorrentes | — | ⬜ |
| 3.5 | Executors e pools de threads | — | ⬜ |
| 3.6 | CompletableFuture | — | ⬜ |
| 3.7 | Virtual threads | — | ⬜ |
| 3.8 | Structured concurrency e scoped values | — | ⬜ |
| 3.9 | Deadlock, livelock e starvation | — | ⬜ |
| 3.10 | Testando código concorrente | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Implement a thread-safe rate limiter and test it with hundreds of threads.
- [ ] Reproduce a race condition, then fix it in three ways: `synchronized`, `AtomicLong` and `Lock`.
- [ ] Call 3 APIs in parallel with `CompletableFuture`, then with virtual threads + structured concurrency; compare readability and error handling.
- [ ] Cause a deadlock and diagnose it with a thread dump (`jstack`).

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- What does `volatile` guarantee, and what does it not guarantee?
- How do you size a thread pool?
- When do virtual threads not help?
- How would you find a deadlock in production?

## References
-

# 02 — JVM internals and performance

Phase 1 — Senior engineering fundamentals. Code for this topic will be added to this folder when the topic is studied. The code snippets in the lessons are checked by a snippets module that is still to be created.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can read a GC log and a flame graph and explain what is slow. The aim is to diagnose on your own why a service is slow, uses too much memory or keeps restarting, using data instead of guesses.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 2.1 | Áreas de memória | — | ⬜ |
| 2.2 | Garbage collection | — | ⬜ |
| 2.3 | JIT e warm-up | — | ⬜ |
| 2.4 | JVM em containers | — | ⬜ |
| 2.5 | Ferramentas de diagnóstico | — | ⬜ |
| 2.6 | Metodologia de performance | — | ⬜ |
| 2.7 | Benchmarks com JMH | — | ⬜ |
| 2.8 | Inicialização rápida | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Create an intentional memory leak (unbounded cache), take a heap dump and find the cause with Eclipse MAT or VisualVM.
- [ ] Run the same application with G1 and ZGC under load and compare pauses and throughput using GC logs.
- [ ] Use Java Flight Recorder + JDK Mission Control to find a slow method.
- [ ] Write microbenchmarks with JMH and understand why naive benchmarks lie.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- A service started responding slowly after a few hours up. How do you investigate?
- What is the difference between G1 and ZGC, and when do you choose each?
- Why is a Java pod killed with OOMKilled when the heap is not full?
- What is warm-up and how does it affect deployments?

## References
-

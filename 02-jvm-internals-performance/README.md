# 02 — JVM internals and performance

Phase 1 — Senior engineering fundamentals. Code for this topic lives in this folder as a Maven module.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can read a GC log and a flame graph and explain what is slow.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 2.1 | | | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Create an intentional memory leak (unbounded cache), take a heap dump and find the cause with Eclipse MAT or VisualVM.
- [ ] Run the same application with G1 and ZGC under load and compare pauses and throughput using GC logs.
- [ ] Use Java Flight Recorder + JDK Mission Control to find a slow method.
- [ ] Write microbenchmarks with JMH and understand why naive benchmarks lie.

## Interview questions
Questions I can already answer on this topic, with a short answer.

## References
-

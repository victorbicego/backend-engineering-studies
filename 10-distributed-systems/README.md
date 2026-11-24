# 10 — Distributed systems fundamentals

Phase 2 — Distributed systems. Code for this topic will be added to this folder when the topic is studied.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can reason about consistency, partitions and time in a design discussion. The aim is to reason correctly about what happens when the network fails, a node gets slow or two nodes disagree, which is the normal case in a distributed system.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 10.1 | As falácias da computação distribuída | — | ⬜ |
| 10.2 | Modelos de falha | — | ⬜ |
| 10.3 | Replicação | — | ⬜ |
| 10.4 | Modelos de consistência | — | ⬜ |
| 10.5 | CAP e PACELC | — | ⬜ |
| 10.6 | Quorum | — | ⬜ |
| 10.7 | Tempo e ordem | — | ⬜ |
| 10.8 | Consenso e Raft | — | ⬜ |
| 10.9 | Locks distribuídos, leases e fencing | — | ⬜ |
| 10.10 | Transações distribuídas | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Read *Designing Data-Intensive Applications* (Martin Kleppmann), chapters 5 to 9, and summarise each one here.
- [ ] Implement a distributed lock with Redis, then find the scenarios where it fails.
- [ ] Use Toxiproxy to simulate latency and packet loss between two services and observe the behaviour.
- [ ] To go deep: do the Raft labs of MIT 6.5840.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- Explain the CAP theorem with a real example and say where it is commonly misunderstood.
- A call to another service timed out. What do you know and what do you not know?
- How would you implement a safe distributed lock?
- Why not use two-phase commit between microservices?

## References
-

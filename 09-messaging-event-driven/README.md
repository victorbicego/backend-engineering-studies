# 09 — Messaging and event-driven architecture

Phase 2 — Distributed systems. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can explain delivery guarantees and how to live with at-least-once. The aim is to build asynchronous flows where no event is lost, none is processed twice with side effects, and services stay consistent without distributed transactions.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 9.1 | Por que assíncrono | — | ⬜ |
| 9.2 | Filas versus logs | — | ⬜ |
| 9.3 | Kafka a fundo | — | ⬜ |
| 9.4 | Garantias de entrega | — | ⬜ |
| 9.5 | O problema do dual write e o padrão Outbox | — | ⬜ |
| 9.6 | Consumidores idempotentes | — | ⬜ |
| 9.7 | Tratamento de falhas | — | ⬜ |
| 9.8 | Design de eventos | — | ⬜ |
| 9.9 | Sagas | — | ⬜ |
| 9.10 | Event sourcing e CQRS | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Run Kafka with Docker and build a producer and consumer with Spring Kafka; kill the consumer mid-processing and observe.
- [ ] Implement the Outbox pattern: save to the database and publish the event reliably.
- [ ] Build an idempotent consumer using a processed-events table.
- [ ] Implement a three-step Saga (create order, reserve, charge) with compensation when a step fails.
- [ ] Configure retry with backoff and a dead letter topic.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How do you guarantee that an event is published if, and only if, the database transaction committed?
- How do you keep the events of the same customer in order in Kafka?
- Does exactly-once exist? What does Kafka actually deliver?
- Choreography or orchestration in a saga: how do you decide?

## References
-

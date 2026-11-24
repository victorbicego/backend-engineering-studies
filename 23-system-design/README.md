# 23 — System design

Phase 4 — Architecture. This topic is about practice and writing, not code. Keep notes, documents and reflections here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You lead a 45-minute design interview with clear trade-offs. The aim is to design a system from scratch with confidence, in a 45-minute interview or at the start of a real project, pulling together everything from the earlier phases.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 23.1 | O método | — | ⬜ |
| 23.2 | Estimativas de guardanapo | — | ⬜ |
| 23.3 | Blocos de construção | — | ⬜ |
| 23.4 | Padrões recorrentes | — | ⬜ |
| 23.5 | Requisitos não funcionais na prática | — | ⬜ |
| 23.6 | Comunicação na entrevista | — | ⬜ |
| 23.7 | Exemplo completo: sistema de lembretes de cobrança | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

One file per design: `url-shortener.md`, `rate-limiter.md`… Use the same structure every time: requirements, estimates, API, data model, high-level design, deep dives, trade-offs.

## Exercises
- [ ] Design, with a diagram and a short document: URL shortener
- [ ] Design, with a diagram and a short document: Distributed rate limiter
- [ ] Design, with a diagram and a short document: Simple key-value store
- [ ] Design, with a diagram and a short document: Notification system (email, SMS, push)
- [ ] Design, with a diagram and a short document: Payment system with idempotency and reconciliation
- [ ] Design, with a diagram and a short document: News feed
- [ ] Design, with a diagram and a short document: Real-time chat
- [ ] Design, with a diagram and a short document: Distributed job scheduler
- [ ] Design, with a diagram and a short document: Collection system with a contact strategy (reminders, escalation, payment plans)
- [ ] Design, with a diagram and a short document: Reservation system (hotels or tickets) with high concurrency on the same item
- [ ] At least 5 mock interviews with colleagues or on platforms such as Hello Interview or Exponent.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- Design a payment system that never charges twice.
- Design a rate limiter for an API used by thousands of clients.
- How would your design change if traffic grew 100 times?
- Where is the single point of failure in your design?

## References
-

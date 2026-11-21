# 9. Mensageria e arquitetura orientada a eventos — mini-aulas

## Mini-aulas

Dez aulas, do porquê da comunicação assíncrona até event sourcing. É o tópico com mais armadilhas sutis: quase todo bug aqui aparece só sob falha ou concorrência.

- [9.1 Por que assíncrono](01-por-que-assincrono.md)
- [9.2 Filas versus logs](02-filas-versus-logs.md)
- [9.3 Kafka a fundo](03-kafka-a-fundo.md)
- [9.4 Garantias de entrega](04-garantias-de-entrega.md)
- [9.5 O problema do dual write e o padrão Outbox](05-o-problema-do-dual-write-e-o-padrao-outbox.md)
- [9.6 Consumidores idempotentes](06-consumidores-idempotentes.md)
- [9.7 Tratamento de falhas](07-tratamento-de-falhas.md)
- [9.8 Design de eventos](08-design-de-eventos.md)
- [9.9 Sagas](09-sagas.md)
- [9.10 Event sourcing e CQRS](10-event-sourcing-e-cqrs.md)

## Tickets do projeto neste tópico

| Depois da aula | Ticket |
|---|---|
| 9.3 | [P2-11 — Kafka in the local platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-11-kafka-in-the-local-platform.md) |
| 9.5 | [P2-12 — Events with the Outbox pattern](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-12-events-with-the-outbox-pattern.md) |
| 9.6 | [P2-13 — Idempotent and order-safe consumers](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-13-idempotent-and-order-safe-consumers.md) |
| 9.6 | [P2-14 — `notifications` service with the contact schedule](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-14-notifications-service-with-the-contact-schedule.md) |
| 9.6 | [P2-15 — Contact rules: quiet hours, holidays and weekly cap](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-15-contact-rules-quiet-hours-holidays-and-weekly-cap.md) |
| 9.6 | [P2-16 — Core reacts to reminders: stage fees, Reminding, Uncollectible](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-16-core-reacts-to-reminders-stage-fees-reminding-uncollectible.md) |
| 9.7 | [P2-17 — Retries, backoff and dead letter topics](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-17-retries-backoff-and-dead-letter-topics.md) |
| 9.8 | [P2-18 — Event schemas and compatibility](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-18-event-schemas-and-compatibility.md) |
| 9.8 | [P2-19 — Consumer-driven contract tests between services](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-19-consumer-driven-contract-tests-between-services.md) |
| 9.8 | [P2-20 — Disputes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-20-disputes.md) |
| 9.9 | [P2-21 — Payment plan saga with compensation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-21-payment-plan-saga-with-compensation.md) |

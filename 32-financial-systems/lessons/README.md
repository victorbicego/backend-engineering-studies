# 32. Sistemas financeiros e pagamentos

O objetivo é dominar o conhecimento de domínio que separa um bom engenheiro backend de um engenheiro que bancos, seguradoras, fintechs e empresas de cobrança disputam: como representar dinheiro sem erros, contabilidade de partidas dobradas, o ciclo de vida de um pagamento, os sistemas de pagamento europeus e suíços, conciliação, cálculo de juros e as exigências de auditoria. Em Zurique, onde boa parte das vagas Java está no setor financeiro, esse conhecimento pesa muito.

**Pré-requisitos:** tópicos 7 (bancos), 8 (APIs), 9 (mensageria) e 21 (DDD). O projeto final (aula 32.9) também usa os tópicos 1 (Java moderno), 5 (testes), 10 (sistemas distribuídos), 12 (resiliência), 13 (dados), 17 (observabilidade), 19 (segurança), 24 (decisões de arquitetura) e 26 (escrita técnica).

**Aviso:** regras de pagamento e regulação mudam e têm detalhes jurídicos. Os conceitos das aulas são estáveis; prazos, formatos e versões de mensagens, confirme sempre nas fontes oficiais (European Payments Council, SIX para a Suíça, o seu banco parceiro) e com as áreas jurídica e fiscal.

**Recursos:** documentação do European Payments Council (esquemas SEPA); guias de implementação ISO 20022 do seu banco ou da SIX (Swiss Payment Standards); a série de artigos *Accounting for Developers*, da Modern Treasury, e artigos de engenharia de empresas de pagamento sobre ledgers e idempotência (Stripe, Adyen); um material introdutório de contabilidade de partidas dobradas.

**Entregável:** um ledger de partidas dobradas e um processo de conciliação bancária no projeto integrador (aula 32.9).

## Mini-aulas

- [32.1 Dinheiro no código](01-dinheiro-no-codigo.md)
- [32.2 Contabilidade de partidas dobradas e ledgers](02-contabilidade-de-partidas-dobradas-e-ledgers.md)
- [32.3 O ciclo de vida de um pagamento](03-o-ciclo-de-vida-de-um-pagamento.md)
- [32.4 Pagamentos na Europa e na Suíça](04-pagamentos-na-europa-e-na-suica.md)
- [32.5 Conciliação](05-conciliacao.md)
- [32.6 Consistência e idempotência em sistemas de pagamento](06-consistencia-e-idempotencia-em-sistemas-de-pagamento.md)
- [32.7 Juros, prazos e calendários](07-juros-prazos-e-calendarios.md)
- [32.8 Auditoria, controles e regulação](08-auditoria-controles-e-regulacao.md)
- [32.9 Projeto: núcleo financeiro no projeto integrador](09-projeto-nucleo-financeiro-no-projeto-integrador.md)

## Tickets do projeto neste tópico

| Depois da aula | Ticket |
|---|---|
| 32.1 | [P6-19 — `Money`: currency scale, split and proportional allocation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-19-money-currency-scale-split-and-proportional-allocation.md) |
| 32.2 | [P6-20 — Double-entry ledger](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-20-double-entry-ledger.md) |
| 32.3 | [P6-21 — Payment life cycle with late returns](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-21-payment-life-cycle-with-late-returns.md) |
| 32.4 | [P6-22 — camt.053 reader and pain.001 writer](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-22-camt-053-reader-and-pain-001-writer.md) |
| 32.4 | [P6-23 — Structured references: RF creditor reference and Swiss QR-bill](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-23-structured-references-rf-creditor-reference-and-swiss-qr-bil.md) |
| 32.5 | [P6-24 — Bank reconciliation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-24-bank-reconciliation.md) |
| 32.6 | [P6-25 — Weekly payouts to creditors](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-25-weekly-payouts-to-creditors.md) |
| 32.7 | [P6-26 — Interest with day-count conventions, variable base rate and business days](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-26-interest-with-day-count-conventions-variable-base-rate-and-b.md) |
| 32.8 | [P6-27 — Discounts with approval limits, four eyes and immutable audit](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-27-discounts-with-approval-limits-four-eyes-and-immutable-audit.md) |
| 32.9 | [P6-28 — Daily financial invariant checks](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-28-daily-financial-invariant-checks.md) |
| 32.9 | [P6-29 — Version 1.0](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-29-version-1-0.md) |

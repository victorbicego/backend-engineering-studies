# 31. Multi-tenancy

O objetivo é saber desenhar e operar sistemas que atendem vários clientes (tenants) com a mesma base de código e infraestrutura, mantendo os dados de cada um isolados, o desempenho justo entre eles e a operação automatizada. É o modelo de quase toda empresa de software como serviço, e também de plataformas internas: numa empresa de cobrança, cada **credor** é naturalmente um tenant.

**Pré-requisitos:** tópicos 6 (Spring), 7 (bancos), 11 (cache), 12 (resiliência) e 19 (segurança).

**Recursos:** documentação de multi-tenancy do Hibernate; documentação de Row-Level Security do PostgreSQL; AWS SaaS Lens do Well-Architected Framework; livro *Building Multi-Tenant SaaS Architectures* (Tod Golding).

**Entregável:** o projeto integrador transformado em multi-tenant, com credores como tenants (aula 31.10), testes de isolamento e um ADR com o modelo de isolamento escolhido.

## Mini-aulas

- [31.1 O que é multi-tenancy e por que importa](01-o-que-e-multi-tenancy-e-por-que-importa.md)
- [31.2 Modelos de isolamento de dados](02-modelos-de-isolamento-de-dados.md)
- [31.3 O contexto do tenant](03-o-contexto-do-tenant.md)
- [31.4 Isolamento em tabelas compartilhadas](04-isolamento-em-tabelas-compartilhadas.md)
- [31.5 Schema ou banco por tenant](05-schema-ou-banco-por-tenant.md)
- [31.6 O vizinho barulhento](06-o-vizinho-barulhento.md)
- [31.7 Configuração e personalização por tenant](07-configuracao-e-personalizacao-por-tenant.md)
- [31.8 O ciclo de vida do tenant](08-o-ciclo-de-vida-do-tenant.md)
- [31.9 Segurança e testes de isolamento](09-seguranca-e-testes-de-isolamento.md)
- [31.10 Projeto: o projeto integrador como plataforma multi-tenant](10-projeto-o-projeto-integrador-como-plataforma-multi-tenant.md)

## Tickets do projeto neste tópico

| Depois da aula | Ticket |
|---|---|
| 31.2 | [P6-11 — Tenant isolation model](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-11-tenant-isolation-model.md) |
| 31.3 | [P6-12 — Tenant context propagation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-12-tenant-context-propagation.md) |
| 31.4 | [P6-13 — Shared-table isolation with `@TenantId` and row-level security](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-13-shared-table-isolation-with-tenantid-and-row-level-security.md) |
| 31.5 | [P6-14 — Dedicated databases for large tenants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-14-dedicated-databases-for-large-tenants.md) |
| 31.6 | [P6-15 — Fairness between tenants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-15-fairness-between-tenants.md) |
| 31.7 | [P6-16 — Typed, versioned configuration per tenant](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-16-typed-versioned-configuration-per-tenant.md) |
| 31.8 | [P6-17 — Tenant onboarding and offboarding](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-17-tenant-onboarding-and-offboarding.md) |
| 31.9 | [P6-18 — Isolation tests for every data path](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-18-isolation-tests-for-every-data-path.md) |

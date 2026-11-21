# 31.10 Projeto: o projeto integrador como plataforma multi-tenant

Transforme o projeto integrador numa plataforma em que cada credor é um tenant. As etapas, cada uma com os seus testes:

1. **Contexto** (aula 31.3): tenant no token do Keycloak, no filtro HTTP, nas mensagens Kafka e nos jobs.
2. **Isolamento** (aula 31.4): `@TenantId` nas entidades e Row-Level Security no PostgreSQL.
3. **Modelo híbrido** (aula 31.5): um credor "grande" com banco dedicado.
4. **Justiça** (aula 31.6): processamento de importações intercalado e rate limiting por tenant.
5. **Configuração** (aula 31.7): regras de juros e de régua por credor, sem condições no código.
6. **Ciclo de vida** (aula 31.8): onboarding e offboarding automatizados.
7. **Testes de isolamento** (aula 31.9) para todos os caminhos de dados.
8. **Documentação:** ADR do modelo de isolamento e diagrama C4 (tópico 24) mostrando o roteamento por tenant.

Em entrevistas de system design, "como você tornaria este sistema multi-tenant?" é uma pergunta de seguimento frequente. Ter feito isso de ponta a ponta permite responder com exemplos concretos: o modelo de isolamento e por quê, como o contexto se propaga, onde os vazamentos aconteceriam, e como você trata um cliente grande.

**Por onde começar?** Pelo contexto do tenant e pelo isolamento na tabela compartilhada (as primeiras etapas), com os testes de isolamento desde o início. O modelo híbrido, as filas justas e o ciclo de vida vêm depois, quando a base estiver segura. Um vazamento entre tenants descoberto tarde custa muito mais que qualquer funcionalidade adiada.

**Exercício:** implemente as oito etapas e escreva um artigo técnico (tópico 26) sobre as decisões, especialmente o modelo híbrido e as defesas em profundidade contra vazamento.

- [ ] Implementei multi-tenancy de ponta a ponta no projeto integrador
- [ ] Consigo explicar as decisões em entrevistas, com exemplos concretos
- [ ] Priorizo o isolamento e os testes antes das funcionalidades multi-tenant avançadas

---

[← 31.9 Segurança e testes de isolamento](09-seguranca-e-testes-de-isolamento.md) · [← Índice](README.md)

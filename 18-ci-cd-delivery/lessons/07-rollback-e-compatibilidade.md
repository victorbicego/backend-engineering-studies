# 18.7 Rollback e compatibilidade

Rollback rápido só funciona se a versão anterior consegue rodar com o estado atual do sistema. O que costuma impedir:

- **Migrações de banco incompatíveis:** a versão nova removeu ou renomeou uma coluna que a antiga usa. Voltar a versão do código não volta o banco.
- **Formatos de mensagens ou eventos** que a versão antiga não entende: os consumidores antigos quebram com as mensagens já publicadas.
- **Dados gravados num formato novo** (um JSON com estrutura diferente numa coluna, um valor de enum novo).
- **Contratos de API** alterados de forma incompatível, já usados por outros serviços.

A regra que resolve: **toda mudança precisa ser compatível com a versão anterior e com a seguinte**. Na prática:

- Banco: expand-contract (tópico 7). A versão N adiciona; só a versão N+2 remove.
- Mensagens e APIs: leitores tolerantes e campos opcionais (tópicos 8 e 9).
- Enums: os consumidores tratam valores desconhecidos.

**Por que nas duas direções?** Durante um deploy gradual, as duas versões rodam ao mesmo tempo (aula 18.6): a nova precisa entender o que a antiga grava, e a antiga precisa entender o que a nova grava. E, se houver rollback, a antiga volta a ler dados que a nova já gravou. Compatibilidade só "para frente" funciona até o primeiro rollback ou o primeiro canary.

Quando o rollback não é possível, a alternativa é o **roll forward**: corrigir rapidamente e fazer um novo deploy. Isso exige um pipeline rápido e confiável, mais um motivo para investir na aula 18.1.

**Rollback de código não desfaz efeitos.** Mensagens publicadas, e-mails enviados, cobranças feitas e dados gravados pela versão com bug continuam lá depois do rollback. Parte da resposta a um incidente é avaliar esses efeitos e corrigi-los (reprocessar, compensar, avisar os afetados), o que é mais fácil com eventos idempotentes e registros de auditoria.

**Exercício:** faça no projeto integrador uma mudança que renomeia um campo no banco e num evento Kafka, de forma que qualquer uma das versões possa ser revertida a qualquer momento. Teste fazendo deploy e rollback várias vezes durante um teste de carga, sem erros.

- [ ] Sei o que impede um rollback
- [ ] Faço mudanças compatíveis nas duas direções
- [ ] Sei quando usar roll forward
- [ ] Sei que o rollback do código não desfaz os efeitos já produzidos

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-33 — Rollback-safe database and event changes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-33-rollback-safe-database-and-event-changes.md)

---

[← 18.6 Estratégias de deploy](06-estrategias-de-deploy.md) · [← Índice](README.md) · [18.8 Ambientes →](08-ambientes.md)

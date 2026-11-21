# 24.8 Governança leve

Um arquiteto (ou um comitê) que aprova cada decisão técnica vira gargalo, perde contato com a realidade dos times e transforma arquitetura em burocracia. A alternativa é a **governança leve**, que torna o caminho certo o mais fácil, em vez de proibir os outros:

- **Golden paths (caminhos pavimentados):** caminhos prontos e bem suportados pela plataforma, como um template de serviço que já vem com observabilidade, segurança, pipeline, Helm chart e testes de arquitetura configurados. Os times **podem** sair do caminho quando têm um bom motivo, mas usá-lo é muito mais fácil.
- **Princípios e padrões** curtos e públicos ("toda API pública tem contrato OpenAPI"; "todo serviço tem SLOs definidos"), com exemplos e com o porquê, em vez de longos manuais de regras.
- **Tech radar:** uma lista das tecnologias da empresa, classificadas em **adotar** (padrão recomendado), **experimentar** (em uso controlado), **avaliar** (vale estudar) e **evitar** (não usar em projetos novos), revisada periodicamente. O da Thoughtworks é a referência pública; muitas empresas fazem o seu.
- **Fóruns de arquitetura abertos**, para compartilhar decisões, apresentar RFCs e ouvir os times, e não apenas para aprovar.
- **Fitness functions** (aula 24.7) automatizam o que realmente não pode ser violado.

**Por que golden paths funcionam melhor que proibições?** Porque as pessoas escolhem o caminho mais fácil. Se o template padrão já vem com observabilidade, segurança e pipeline prontos, quase ninguém tem motivo para fazer diferente; e quem tem um bom motivo pode, sem pedir permissão, assumindo o custo de manter o seu caminho. A proibição, ao contrário, gera pedidos de exceção, filas de aprovação, e times que contornam as regras sem que ninguém saiba.

```text
Tech radar (trecho)
  Adotar:       Java 21/25, Spring Boot 3 e 4, PostgreSQL, Kafka, OpenTelemetry, Testcontainers
  Experimentar: Spring Modulith, virtual threads em serviços de I/O intensivo
  Avaliar:      GraalVM native image para funções serverless
  Evitar:       RestTemplate em código novo, bancos NoSQL sem ADR que justifique
```

**Exercício:** monte um tech radar para o seu time, com pelo menos 15 itens e uma frase de justificativa para cada um, e apresente numa reunião para discussão. Depois escreva os cinco princípios de engenharia mais importantes do time, com o porquê de cada um.

- [ ] Sei a diferença entre governança por aprovação e por caminhos prontos
- [ ] Sei montar um tech radar e princípios de engenharia
- [ ] Sei por que caminhos prontos funcionam melhor que proibições

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-26 — Tech radar and engineering principles](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-26-tech-radar-and-engineering-principles.md)
- [P4-27 — Phase 4 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-27-phase-4-wrap-up.md)

---

[← 24.7 Fitness functions](07-fitness-functions.md) · [← Índice](README.md) · [24.9 Dívida técnica arquitetural →](09-divida-tecnica-arquitetural.md)

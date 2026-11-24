# 24.4 Documentação viva

Documentação que ninguém mantém vira desinformação: pior do que não ter, porque engana. Estratégias para manter a documentação viva:

- **Docs-as-code:** documentação em Markdown no próprio repositório, revisada nos mesmos pull requests que mudam o código. Se a mudança no código exige mudar o documento, o revisor vê os dois juntos.
- **Gerar a partir do código** tudo o que for possível: OpenAPI das APIs, AsyncAPI dos eventos, diagramas de módulos do Spring Modulith e a referência de configuração. Neste último caso, o `spring-boot-configuration-processor` gera, a partir das classes `@ConfigurationProperties`, um metadata em JSON (`META-INF/spring-configuration-metadata.json`) com nome, tipo, valor padrão e descrição (do Javadoc) de cada propriedade; a IDE usa esse arquivo para autocompletar, e um script simples pode transformá-lo numa tabela em Markdown.
- **O modelo arc42:** um modelo de documento de arquitetura com 12 seções padrão (introdução e objetivos, restrições, contexto e escopo, estratégia da solução, visão de blocos, visão de execução, visão de implantação, conceitos transversais, decisões, requisitos de qualidade, **riscos e dívidas técnicas** e glossário). Muito usado na Alemanha. Serve como checklist do que vale documentar; não é preciso preencher tudo. A seção de riscos e dívidas é onde entra o registro da aula 24.9.
- **Pouco e atualizado** é melhor que muito e desatualizado. Documente o que é estável e difícil de descobrir sozinho (o porquê, os conceitos, as fronteiras), e deixe o que muda o tempo todo para o próprio código.
- **Um tipo de documento para cada necessidade:** o modelo **Diátaxis** separa a documentação em *tutorial* (aprender fazendo), *guia prático* (como resolver uma tarefa), *referência* (fatos consultáveis) e *explicação* (o porquê e o contexto). Misturar os quatro num único texto é a causa mais comum de documentação que ninguém consegue usar.
- **Cada documento tem dono e data de revisão:** um responsável nomeado (um time, não uma pessoa que pode sair) e uma revisão periódica, por exemplo a cada semestre. Um teste de links quebrados no CI (por exemplo, com o `lychee`) pega o envelhecimento mais óbvio.
- **Um ponto de entrada:** um README no repositório que explica o que o serviço faz, como rodar localmente, onde estão os ADRs, os diagramas, os dashboards e os runbooks.

**O que não documentar?** O que o código já diz claramente (a lista de endpoints, que vem do OpenAPI; a lista de tabelas, que vem das migrações) e o que muda toda semana (detalhes de implementação). Documentação que repete o código fica desatualizada na primeira mudança. O que vale escrever é o que não dá para descobrir lendo o código: o porquê das decisões, os conceitos do domínio, as fronteiras, os fluxos entre serviços, e como operar o sistema.

**Como saber se a documentação está boa?** Pelo teste do exercício abaixo: uma pessoa nova consegue rodar o projeto e entender o sistema só com ela? E, no dia a dia, as perguntas repetidas no chat do time são um ótimo indicador do que falta documentar.

```text
docs/
  README.md            visão geral e links
  arquitetura.md       objetivos de qualidade, contexto, estratégia (seções do arc42 que importam)
  adr/                 0001-...md, 0002-...md
  diagramas/           workspace.dsl (C4)
  runbooks/            pagamentos-falhando.md, lag-kafka.md
  glossario.md         linguagem ubíqua (tópico 21)
```

**Exercício:** crie a pasta `docs/` do projeto integrador com a estrutura acima, preenchendo as seções do arc42 que você considera essenciais. Peça a alguém que nunca viu o projeto para rodá-lo localmente usando só o README, e anote onde a pessoa travou.

- [ ] Uso docs-as-code e gero documentação a partir do código
- [ ] Conheço o modelo arc42 (incluindo a seção de riscos e dívidas técnicas) e a classificação Diátaxis
- [ ] Mantenho um ponto de entrada claro para cada serviço
- [ ] Cada documento tem dono e data de revisão
- [ ] Sei o que não vale documentar porque o código já diz

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-22 — Living architecture documentation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-22-living-architecture-documentation.md)

---

[← 24.3 Modelo C4](03-modelo-c4.md) · [← Índice](README.md) · [24.5 RFCs e design docs →](05-rfcs-e-design-docs.md)

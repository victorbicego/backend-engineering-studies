# 24.8 Governança leve

Um arquiteto (ou um comitê) que aprova cada decisão técnica vira gargalo, perde contato com a realidade dos times e transforma arquitetura em burocracia. A alternativa é a **governança leve**, que torna o caminho certo o mais fácil, em vez de proibir os outros:

- **Golden paths (caminhos pavimentados):** caminhos prontos e bem suportados pela plataforma, como um template de serviço que já vem com observabilidade, segurança, pipeline, Helm chart e testes de arquitetura configurados. Os times **podem** sair do caminho quando têm um bom motivo, mas usá-lo é muito mais fácil. O termo vem do Spotify, que criou o **Backstage** (hoje um projeto da CNCF), um portal de desenvolvedores cujos *software templates* criam um serviço novo já no padrão. É a ideia central de *platform engineering*: tratar a plataforma interna como um **produto**, cujos clientes são os times de desenvolvimento (a visão de plataforma do Team Topologies, aula 20.9). Dois riscos: o golden path **virar obrigação** (e perder o que o diferenciava, a escolha) e **ninguém usá-lo**. Por isso meça a adoção (percentual de serviços novos criados pelo template, tempo até o primeiro deploy) e pergunte aos times por que alguns saem do caminho.
- **Princípios e padrões** curtos e públicos ("toda API pública tem contrato OpenAPI"; "todo serviço tem SLOs definidos"), com exemplos e com o porquê, em vez de longos manuais de regras.
- **Tech radar:** uma lista das tecnologias da empresa, classificadas em anéis, revisada periodicamente. O da Thoughtworks, a referência pública, usa **Adopt** (adotar: padrão recomendado), **Trial** (experimentar: em uso controlado), **Assess** (avaliar: vale estudar) e **Hold** (segurar: não comece nada novo com isso; é um aviso de cautela, não uma ordem de remover). Muitas empresas fazem o seu, com os mesmos anéis.
- **Fóruns de arquitetura abertos**, para compartilhar decisões, apresentar RFCs e ouvir os times, e não apenas para aprovar. Uma versão descentralizada é o ***advice process*** (processo de conselho), descrito por Andrew Harmel-Law: **quem vai executar a decisão decide**, depois de pedir conselho a quem será afetado e a quem entende do assunto. O fórum de arquitetura (*Architecture Advisory Forum*) passa a ser o lugar onde esses conselhos são dados, em vez de um comitê que aprova (aula 25.4 compara com RACI e DACI).
- **Fitness functions** (aula 24.7) automatizam o que realmente não pode ser violado.

**Por que golden paths funcionam melhor que proibições?** Porque as pessoas escolhem o caminho mais fácil. Se o template padrão já vem com observabilidade, segurança e pipeline prontos, quase ninguém tem motivo para fazer diferente; e quem tem um bom motivo pode, sem pedir permissão, assumindo o custo de manter o seu caminho. A proibição, ao contrário, gera pedidos de exceção, filas de aprovação, e times que contornam as regras sem que ninguém saiba.

```text
Tech radar (trecho) — revisão: nov/2026
  Adotar (Adopt):        Java 25, Spring Boot 4.x, PostgreSQL, Kafka, OpenTelemetry, Testcontainers
  Experimentar (Trial):  Spring Modulith; virtual threads em serviços de I/O intensivo
                         (sem pinning em synchronized desde o Java 24, JEP 491; vigie o pinning residual com JFR)
  Avaliar (Assess):      GraalVM native image para funções serverless
  Segurar (Hold):        Spring Boot 3.x em projetos novos (sem suporte open source desde jun/2026: migrar),
                         RestTemplate em código novo (depreciado no Spring Framework 7.1; remoção prevista na 8.0)
```

Um radar tem **data de revisão** e dono: sem isso, ele envelhece e passa a recomendar o que já não tem suporte. As datas de suporte vêm da própria documentação dos projetos (por exemplo, a página do Spring Boot em spring.io/projects/spring-boot#support). Note também que o radar classifica **tecnologias**; "bancos NoSQL só com ADR que justifique" é uma **política**, e vai nos princípios, não nos anéis.

**Exercício:** monte um tech radar para o seu time, com pelo menos 15 itens e uma frase de justificativa para cada um, e apresente numa reunião para discussão. Depois escreva os cinco princípios de engenharia mais importantes do time, com o porquê de cada um.

- [ ] Sei a diferença entre governança por aprovação e por caminhos prontos
- [ ] Sei montar um tech radar (com anéis, data e dono) e princípios de engenharia
- [ ] Sei por que caminhos prontos funcionam melhor que proibições, e como medir a adoção
- [ ] Sei o que é o advice process e como ele difere de um comitê de aprovação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-26 — Tech radar and engineering principles](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-26-tech-radar-and-engineering-principles.md)
- [P4-27 — Phase 4 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-27-phase-4-wrap-up.md)

---

[← 24.7 Fitness functions](07-fitness-functions.md) · [← Índice](README.md) · [24.9 Dívida técnica arquitetural →](09-divida-tecnica-arquitetural.md)

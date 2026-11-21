# 24.7 Fitness functions

Arquiteturas se degradam aos poucos, uma exceção de cada vez: uma dependência proibida aqui, um ciclo entre módulos ali, um serviço que passa a ler a tabela do outro "só desta vez". As **fitness functions**, conceito do livro *Building Evolutionary Architectures*, são **verificações automáticas** de características arquiteturais, rodando no pipeline, que impedem essa erosão silenciosa.

| Característica protegida | Fitness function |
| --- | --- |
| O domínio não depende da infraestrutura | Regra ArchUnit (tópico 5) |
| Ausência de ciclos entre módulos | ArchUnit ou Spring Modulith `verify()` |
| Fronteiras entre módulos | Spring Modulith |
| Desempenho | Teste de carga no pipeline com limite de p99 |
| Tamanho e segurança das imagens | Limite de tamanho; zero vulnerabilidades críticas (Trivy) |
| Compatibilidade de APIs e eventos | Diff de OpenAPI e Schema Registry no CI |
| Cobertura de contratos | Todo endpoint público tem teste de contrato |
| Configuração de infraestrutura | Checkov e políticas no Terraform (tópico 16) |

```java
// Fitness function: o módulo de acordos não pode usar a persistência interna de pagamentos
@ArchTest
static final ArchRule acordos_nao_acessam_tabelas_de_pagamentos = noClasses()
    .that().resideInAPackage("..cobranca.acordos..")
    .should().dependOnClassesThat().resideInAPackage("..cobranca.pagamentos.persistencia..")
    .because("cada módulo é dono das suas tabelas; use a API ou os eventos de pagamentos (ADR 003)");

// Generalização para todos os módulos: o Spring Modulith já verifica que nenhum módulo
// acessa os pacotes internos de outro com ApplicationModules.of(App.class).verify()
```

A mensagem `because` ligando a regra ao ADR que a justifica ajuda muito: quem quebra a regra entende o porquê, em vez de apenas desligá-la.

**Por que automatizar, se o code review pega?** O code review depende da atenção de quem revisa, que está olhando a lógica da mudança, não as dependências de pacote. Uma regra automática verifica cada mudança, sempre, sem cansar, e libera a revisão humana para o que só uma pessoa avalia (aula 18.4). E ela é documentação executável: a regra diz exatamente o que é proibido, e falha quando alguém tenta.

**Tudo deve virar fitness function?** Não. Automatize o que é importante, objetivo (dá para verificar com sim ou não) e frequentemente violado. Regras subjetivas ("o código deve ser simples") continuam na revisão humana.

**Exercício:** escreva cinco fitness functions para o projeto integrador, cada uma ligada a um ADR ou a um atributo de qualidade, e coloque-as no pipeline. Faça uma mudança que viola cada uma e confirme que o build quebra com uma mensagem clara.

- [ ] Sei transformar regras de arquitetura em verificações automáticas
- [ ] Sei ligar cada verificação à decisão que ela protege
- [ ] Sei escolher quais regras de arquitetura vale automatizar

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-25 — Fitness functions in the pipeline](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-25-fitness-functions-in-the-pipeline.md)

---

[← 24.6 Avaliação de arquitetura](06-avaliacao-de-arquitetura.md) · [← Índice](README.md) · [24.8 Governança leve →](08-governanca-leve.md)

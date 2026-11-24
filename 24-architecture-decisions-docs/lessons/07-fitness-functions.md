# 24.7 Fitness functions

Arquiteturas se degradam aos poucos, uma exceção de cada vez: uma dependência proibida aqui, um ciclo entre módulos ali, um serviço que passa a ler a tabela do outro "só desta vez". As **fitness functions**, conceito do livro *Building Evolutionary Architectures* (Neal Ford, Rebecca Parsons e Patrick Kua), são **verificações automáticas** de características arquiteturais, rodando no pipeline, que impedem essa erosão silenciosa. O livro as classifica em eixos: **atômicas** (verificam uma característica isolada, como uma regra de dependência) ou **holísticas** (verificam várias juntas, como desempenho sob carga com segurança ativa); **disparadas** (rodam a cada commit ou build) ou **contínuas** (rodam o tempo todo, em produção); **estáticas** (resultado fixo, como "zero ciclos") ou **dinâmicas** (dependem de um contexto, como "p99 abaixo de X a Y requisições por segundo").

| Característica protegida | Fitness function |
| --- | --- |
| O domínio não depende da infraestrutura | Regra ArchUnit (tópico 5) |
| Ausência de ciclos entre módulos | ArchUnit ou Spring Modulith `verify()` |
| Fronteiras entre módulos | Spring Modulith |
| Fronteiras de dados entre serviços | Um usuário/schema de banco por serviço, com `GRANT` só nas próprias tabelas |
| Desempenho | Teste de carga no pipeline com limite de p99 |
| Desempenho e disponibilidade em produção | Alerta de SLO (aulas 17.7 e 17.8) e, quando maduro, experimentos de caos (aula 12.9) |
| Tamanho e segurança das imagens | Limite de tamanho; zero vulnerabilidades críticas (Trivy) |
| Compatibilidade de APIs e eventos | Diff de OpenAPI e Schema Registry no CI |
| Cobertura de contratos | Todo endpoint público tem teste de contrato |
| Configuração de infraestrutura | Checkov e políticas no Terraform (tópico 16) |

O limite de cada ferramenta importa. O ArchUnit analisa as **dependências entre classes e pacotes Java de uma mesma aplicação**: ele protege as fronteiras de código, mas não enxerga um serviço lendo a tabela de outro. Isso (o exemplo da primeira frase da aula) exige proteção no banco: um usuário e um schema por serviço, e permissões que só permitem o acesso às próprias tabelas. Já a fitness function de produção mais comum é um **alerta de SLO** (aulas 17.7 e 17.8): ela vigia a característica enquanto o sistema roda, não só no build. E cuidado com testes de desempenho no CI: em runners compartilhados, o resultado oscila (*flaky*); use um ambiente dedicado e compare com uma linha de base anterior, em vez de um limite absoluto rígido.

```java
// Fitness function: dentro do monólito modular, o módulo de acordos não pode usar a persistência interna de pagamentos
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
- [ ] Sei o que o ArchUnit cobre (código) e o que exige outra proteção (dados, produção)
- [ ] Sei ligar cada verificação à decisão que ela protege
- [ ] Sei escolher quais regras de arquitetura vale automatizar

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-25 — Fitness functions in the pipeline](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-25-fitness-functions-in-the-pipeline.md)

---

[← 24.6 Avaliação de arquitetura](06-avaliacao-de-arquitetura.md) · [← Índice](README.md) · [24.8 Governança leve →](08-governanca-leve.md)

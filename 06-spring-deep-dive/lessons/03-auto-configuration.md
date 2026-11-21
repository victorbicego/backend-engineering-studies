# 6.3 Auto-configuration

O Spring Boot configura automaticamente centenas de beans (`DataSource`, `ObjectMapper`, clientes do Kafka, segurança) com classes `@AutoConfiguration` cheias de **condições**. Não existe mágica: são classes de configuração comuns, listadas num arquivo dentro dos jars do Spring Boot, que só criam os beans quando as condições são atendidas.

| Condição | Significado |
| --- | --- |
| `@ConditionalOnClass` | Só se a classe existir no classpath (a biblioteca está nas dependências) |
| `@ConditionalOnMissingBean` | Só se você não definiu o seu próprio bean daquele tipo |
| `@ConditionalOnProperty` | Só se uma propriedade tiver certo valor |
| `@ConditionalOnBean` | Só se outro bean existir |
| `@ConditionalOnWebApplication` | Só em aplicações web |

É por isso que adicionar uma dependência muda o comportamento da aplicação: colocar o `spring-boot-starter-data-jpa` no `pom.xml` faz a `@ConditionalOnClass` do Hibernate passar, e de repente existe um `EntityManagerFactory` tentando conectar a um banco. Os **starters** são justamente conjuntos de dependências escolhidos para disparar as auto-configurations certas.

É por causa do `@ConditionalOnMissingBean` que, ao declarar o seu próprio `ObjectMapper` ou `DataSource`, o padrão sai de cena: o Spring Boot "recua" diante da sua configuração. Isso funciona porque as auto-configurations são processadas **depois** das suas configurações.

**Substituir ou ajustar?** Substituir o bean inteiro faz você perder todos os ajustes que o Spring Boot aplicava nele (inclusive os que vêm de propriedades). Na maioria dos casos, o melhor é **ajustar**: use as propriedades (`spring.jackson.*`, `spring.datasource.hikari.*`) ou os **customizers** que o Spring Boot oferece (`Jackson2ObjectMapperBuilderCustomizer` e equivalentes no Jackson 3, `RestClientCustomizer`, `HikariConfig` por propriedades). Substitua o bean inteiro só quando precisar de controle total.

## Investigando

Para entender por que algo foi ou não configurado, rode com `--debug` (ou `debug=true` nas propriedades) e leia o **relatório de condições** ("Positive matches" e "Negative matches"), ou consulte o endpoint `/actuator/conditions`. Cada linha diz qual condição passou ou falhou, por exemplo "`@ConditionalOnMissingBean` (types: ObjectMapper) found beans of type 'ObjectMapper' objectMapper".

Para desligar uma auto-configuration inteira, use `spring.autoconfigure.exclude` ou `@SpringBootApplication(exclude = ...)`.

## Starters próprios

Criar um starter próprio é útil para padronizar configurações entre vários serviços da empresa (logs, auditoria, clientes de APIs internas):

```java
@AutoConfiguration
@ConditionalOnClass(AuditoriaClient.class)
@EnableConfigurationProperties(AuditoriaProperties.class)
class AuditoriaAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean                                   // o serviço pode sobrescrever
    @ConditionalOnProperty(prefix = "auditoria", name = "habilitada", havingValue = "true", matchIfMissing = true)
    AuditoriaClient auditoriaClient(AuditoriaProperties props) {
        return new AuditoriaClient(props.url(), props.timeout());
    }
}

@ConfigurationProperties("auditoria")
record AuditoriaProperties(URI url, @DefaultValue("2s") Duration timeout) {}

// Registro: arquivo META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
// com uma linha: com.exemplo.auditoria.AuditoriaAutoConfiguration
```

Por convenção, o código fica num módulo `auditoria-spring-boot-autoconfigure`, e um módulo `auditoria-spring-boot-starter` só agrega as dependências. Starters de terceiros não devem usar o prefixo `spring-boot-starter-*` no nome, que é reservado ao próprio Spring Boot.

Cuidado para não exagerar: um starter interno é código compartilhado entre muitos serviços, e cada mudança nele obriga todos a atualizarem. Coloque nele só o que é realmente padrão da empresa, com bons valores padrão e sempre substituível.

Teste a auto-configuration com o `ApplicationContextRunner`, que sobe contextos pequenos rapidamente e permite verificar cada condição:

```java
private final ApplicationContextRunner runner = new ApplicationContextRunner()
    .withConfiguration(AutoConfigurations.of(AuditoriaAutoConfiguration.class))
    .withPropertyValues("auditoria.url=http://localhost");

@Test
void desliga_com_a_propriedade() {
    runner.withPropertyValues("auditoria.habilitada=false")
          .run(ctx -> assertThat(ctx).doesNotHaveBean(AuditoriaClient.class));
}

@Test
void nao_configura_sem_a_biblioteca() {
    runner.withClassLoader(new FilteredClassLoader(AuditoriaClient.class))
          .run(ctx -> assertThat(ctx).doesNotHaveBean(AuditoriaClient.class));
}
```

**Exercício:** rode um serviço seu com `--debug` e explique por que 5 beans foram criados e 5 não foram. Depois crie o starter de auditoria acima, com testes usando `ApplicationContextRunner` para os casos "biblioteca ausente", "propriedade desligada" e "bean do usuário substitui o padrão".

- [ ] Sei ler o relatório de condições
- [ ] Sei por que a minha configuração substitui a padrão
- [ ] Sei criar e testar um starter com auto-configuration condicional
- [ ] Sei quando ajustar com propriedades e customizers em vez de substituir o bean

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-30 — Own auditing starter](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-30-own-auditing-starter.md)

---

[← 6.2 Proxies e AOP](02-proxies-e-aop.md) · [← Índice](README.md) · [6.4 Transações →](04-transacoes.md)

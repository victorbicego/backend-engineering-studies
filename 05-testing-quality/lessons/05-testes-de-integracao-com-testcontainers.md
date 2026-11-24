# 5.5 Testes de integração com Testcontainers

O Testcontainers é uma biblioteca que sobe dependências reais em containers Docker durante os testes: PostgreSQL, Kafka, Redis, RabbitMQ, Keycloak, LocalStack (que simula serviços da AWS) e muitas outras. O teste roda contra a mesma tecnologia de produção, e o container é descartado no fim.

## Por que não usar um banco em memória (H2)

Durante anos, testes de integração usaram o H2 "em modo de compatibilidade" com o PostgreSQL. Isso dá uma falsa sensação de segurança, porque o H2 não é o PostgreSQL:

- SQL específico (`ON CONFLICT`, `FOR UPDATE SKIP LOCKED`, funções de janela, `generate_series`) não existe ou se comporta diferente;
- tipos (`jsonb`, `timestamptz`, `numeric` com escala, arrays) são simulados ou não existem;
- locks, níveis de isolamento e detecção de deadlock (tópico 7) são diferentes;
- constraints, índices parciais e migrações do Flyway escritas para o PostgreSQL falham ou passam por motivos errados.

O resultado são testes que passam e código que falha em produção, ou código que precisa ser escrito "para funcionar nos dois bancos". Com Docker disponível na máquina e no CI, não há mais motivo para isso.

## Dependências (Testcontainers 2.x e Spring Boot 4)

O Spring Boot 4.1 gerencia o **Testcontainers 2.0.x** (a 2.0.5 em nov/2026). A série 2 mudou o que muita receita antiga assume: os artefatos ganharam o prefixo `testcontainers-` (`testcontainers-postgresql`, `testcontainers-kafka`, `testcontainers-junit-jupiter`), o suporte a JUnit 4 foi removido, e `org.testcontainers.postgresql.PostgreSQLContainer` **deixou de ser genérico**: o clássico `PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(...)` não compila. (A classe antiga, em `org.testcontainers.containers`, continua existindo, depreciada, ainda com os generics.)

```xml
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa-test</artifactId><scope>test</scope></dependency>
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-testcontainers</artifactId><scope>test</scope></dependency>
<dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-postgresql</artifactId><scope>test</scope></dependency>
<!-- só se você usar @Testcontainers/@Container: testcontainers-junit-jupiter -->
```

O Spring Boot 4 também modularizou os testes: cada tecnologia tem um `spring-boot-starter-<tecnologia>-test` e as anotações vivem em pacotes como `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest` e `org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase`. Se você copiar imports de um tutorial do Spring Boot 3, a compilação falha. Numa migração, o `spring-boot-starter-test-classic` devolve o classpath antigo enquanto você ajusta os imports (o guia de migração do Boot 4.0 descreve o caminho).

## O teste

```java
@TestConfiguration(proxyBeanMethods = false)
class ContainersConfig {

    @Bean @ServiceConnection               // liga o container ao DataSource automaticamente
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:17");
    }
}

@SpringBootTest
@Import(ContainersConfig.class)
class FaturaRepositoryIT {

    @Autowired FaturaRepository repo;

    @Test
    void busca_faturas_vencidas_do_cliente_ordenadas_por_vencimento() {
        repo.saveAll(List.of(
            umaFatura().doCliente(42L).vencendoEm(LocalDate.of(2026, 9, 10)).build(),
            umaFatura().doCliente(42L).vencendoEm(LocalDate.of(2026, 8, 10)).build(),
            umaFatura().doCliente(7L).vencendoEm(LocalDate.of(2026, 8, 1)).build()));

        var vencidas = repo.vencidasDoCliente(42L, LocalDate.of(2026, 10, 1));

        assertThat(vencidas).extracting(Fatura::vencimento)
            .containsExactly(LocalDate.of(2026, 8, 10), LocalDate.of(2026, 9, 10));
    }
}
```

O `@ServiceConnection` substitui a configuração manual de URL, usuário e senha: o Spring Boot lê do container e configura o `DataSource`. Use **a mesma versão** da imagem que roda em produção, e não `latest`: uma atualização silenciosa do banco no meio da suíte gera falhas difíceis de explicar.

Por que o container é um `@Bean` e não um campo `@Container static` com `@Testcontainers`? O campo estático pertence à **classe de teste**: o Testcontainers o desliga quando a classe termina, mas o Spring pode manter o contexto em cache e reaproveitá-lo na próxima classe, agora apontando para um container parado. A documentação do Spring Boot recomenda, nesse caso, deixar o container como bean (ou importá-lo com `@ImportTestcontainers`), porque aí o ciclo de vida acompanha o do contexto.

## Deixando a suíte rápida

O custo do Testcontainers é tempo: subir um PostgreSQL leva alguns segundos, e o contexto do Spring mais alguns. Para a suíte não ficar lenta:

- **Compartilhe a configuração do container** entre as classes (`@Import(ContainersConfig.class)` em todas, como acima), em vez de declarar um container por classe. Como o container é um bean, ele sobe **uma vez por contexto do Spring**: todas as classes que compartilham o contexto compartilham o container. Se uma classe gerar um contexto diferente (outro `@MockitoBean`, outra propriedade), o Spring sobe um contexto novo **e outro container**. Se você quer *um* container para a JVM inteira, independentemente dos contextos, use o padrão *singleton*: um campo estático iniciado uma vez numa classe base (o Ryuk, o container auxiliar do Testcontainers, remove os containers quando a JVM termina) e `@DynamicPropertySource` para expor as propriedades:

```java
abstract class IntegrationTestBase {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");
    static { POSTGRES.start(); }                       // sobe uma vez por JVM

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
```

- **Reutilize o contexto do Spring:** o Spring guarda em cache os contextos de teste e reaproveita entre classes com a **mesma configuração**. Cada combinação diferente de `@MockitoBean`, propriedades ou perfis cria um contexto novo, com outra inicialização completa. Padronize as configurações de teste.
- **Use test slices** quando não precisa da aplicação inteira: `@DataJpaTest` (só a camada JPA; por padrão, cada teste roda numa transação que é desfeita no fim), `@WebMvcTest` (só controllers), `@JsonTest`. Atenção: `@DataJpaTest` tenta trocar o banco por um em memória; com Testcontainers, use `@AutoConfigureTestDatabase(replace = Replace.NONE)` junto com o `@Import(ContainersConfig.class)`.
- **Limpe os dados** entre testes (truncar tabelas é mais rápido que recriar o container) ou use dados com IDs únicos por teste, para que os testes não dependam uns dos outros.
- **Em desenvolvimento local**, o mesmo `ContainersConfig` serve para rodar a aplicação com banco real, sem Docker Compose: crie em `src/test` uma classe `TestApplication` com `SpringApplication.from(Aplicacao::main).with(ContainersConfig.class).run(args)` e rode com `./mvnw spring-boot:test-run`. Com o DevTools, anote o `@Bean` do container com `@RestartScope` para ele não ser recriado a cada restart da aplicação.
- O **modo de reutilização** do Testcontainers mantém o container vivo entre execuções da suíte, mas é **opt-in** (`testcontainers.reuse.enable=true` em `~/.testcontainers.properties`, mais `.withReuse(true)` no container) e experimental: use só na máquina de desenvolvimento, nunca no CI, onde você quer um ambiente limpo.

## Transação no teste: cuidado

Testes anotados com `@Transactional` desfazem tudo no fim, o que é prático para limpeza. Mas eles também escondem problemas: o código roda dentro de uma transação que nunca faz commit, então constraints adiadas, `@TransactionalEventListener` e comportamento de lazy loading fora da transação (aula 6.5) não acontecem como em produção. Para testar fluxos completos, prefira não envolver o teste numa transação e limpar os dados explicitamente.

## No CI

Os runners do GitHub Actions já têm Docker, e é assim que o CI deste projeto roda os testes. Em ambientes sem Docker, o Testcontainers Cloud ou um daemon remoto resolvem. Se um teste falha só no CI, a causa mais comum é a diferença de recursos (o container demora mais para subir) ou de fuso horário.

Dois cuidados a mais no CI: (1) os registries públicos limitam o número de *pulls* anônimos, então muitas imagens baixadas a cada execução podem esbarrar no limite; use um mirror/cache de registry (ou imagens já presentes no runner) e fixe as tags das imagens; (2) mantenha o Testcontainers atualizado em relação ao Docker do runner: o Testcontainers 1.x deixou de funcionar com o Docker Engine 29 (que exige uma API mínima mais nova), e a série 2.0.x corrige isso (veja a issue `testcontainers-java#11235` e as notas de release para a versão mínima).

**Exercício:** troque o H2 por Testcontainers num serviço, com um container compartilhado por toda a suíte. Meça o tempo da suíte antes e depois, e liste os bugs ou diferenças de comportamento que apareceram ao usar o banco real.

- [ ] Sei por que H2 não substitui o banco real em testes
- [ ] Sei configurar Testcontainers 2.x com `@ServiceConnection` e as dependências corretas do Spring Boot 4
- [ ] Sei reutilizar containers (bean compartilhado ou singleton) e o contexto do Spring para acelerar a suíte
- [ ] Sei quando usar test slices em vez de `@SpringBootTest`
- [ ] Sei os riscos de testes envolvidos numa transação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-24 — Fast, shared integration test setup](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-24-fast-shared-integration-test-setup.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (starters de teste `spring-boot-starter-<tecnologia>-test`), Testcontainers 2.0.5 (artefatos `testcontainers-*`)

---

[← 5.4 Test doubles](04-test-doubles.md) · [← Índice](README.md) · [5.6 Testes de contrato →](06-testes-de-contrato.md)

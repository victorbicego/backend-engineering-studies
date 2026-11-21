# 6.9 Novidades do Spring Boot 3

O Spring Boot 3 (lançado no fim de 2022) foi a maior mudança da plataforma em muitos anos. Mesmo com o Spring Boot 4 disponível (aula 6.10), muitos sistemas em produção estão no 3, e várias das ideias abaixo são a base do que veio depois.

## As principais mudanças

- **Base em Java 17+ e Jakarta EE:** os pacotes mudaram de `javax.*` para `jakarta.*`, a principal fonte de trabalho na migração do Spring Boot 2. A mudança não foi uma escolha do Spring: o Java EE foi transferido para a Eclipse Foundation, que não pôde manter o nome `javax`. Toda biblioteca que usa essas APIs (Hibernate, validação, servlets) precisou de uma versão nova.
- **`RestClient`:** cliente HTTP síncrono e fluente que substitui o `RestTemplate`, com o mesmo estilo do `WebClient`. O `RestTemplate` continua funcionando, mas está em modo de manutenção.
- **Interfaces HTTP declarativas:** você declara uma interface e o Spring gera o cliente, parecido com o Feign.
- **Virtual threads** com uma única propriedade (`spring.threads.virtual.enabled=true`, a partir do 3.2, com Java 21; tópico 3).
- **Observabilidade integrada:** a API Micrometer Observation gera métricas e traces ao mesmo tempo, com tracing compatível com OpenTelemetry. Ela substitui o Spring Cloud Sleuth, que não foi migrado para o Spring Boot 3.
- **Spring Modulith:** módulos dentro de um monólito, verificados por testes, com eventos entre eles e suporte ao padrão Outbox (tópico 20).
- **Native image com GraalVM** e suporte a **CRaC** (tópico 2).
- **Docker Compose e Testcontainers integrados ao desenvolvimento:** o Spring Boot sobe as dependências automaticamente ao iniciar a aplicação localmente.
- **Logs estruturados** nativos (Spring Boot 3.4+) e `JdbcClient` como API simples para SQL.
- **`@ServiceConnection`** (3.1+) para ligar containers do Testcontainers à aplicação sem configurar URLs (aula 5.5), e **`MockMvcTester`** (3.4+) para testes da camada web com AssertJ (aula 5.11).

## Clientes HTTP declarativos

```java
// Interface HTTP declarativa
@HttpExchange("/clientes")
interface ClienteApi {
    @GetExchange("/{id}") Cliente buscar(@PathVariable String id);
    @PostExchange Cliente criar(@RequestBody NovoCliente novo);
}

@Bean
ClienteApi clienteApi(RestClient.Builder builder) {
    var restClient = builder.baseUrl("https://clientes.interno").build();
    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build()
        .createClient(ClienteApi.class);
}
```

A interface só descreve a API; o comportamento (timeouts, autenticação, tratamento de erro) vem do `RestClient` configurado. Por padrão, respostas 4xx e 5xx viram exceções (`HttpClientErrorException`, `HttpServerErrorException`); para traduzi-las em exceções do seu domínio, configure um `defaultStatusHandler` no `RestClient`.

**Configure timeouts sempre.** O padrão de muitas implementações é esperar indefinidamente, e um parceiro lento prende as suas threads (tópico 12). Defina timeout de conexão e de leitura na fábrica de requisições do `RestClient` (`ClientHttpRequestFactory`).

**Feign ou `@HttpExchange`?** Para projetos novos, as interfaces nativas do Spring são suficientes e não exigem o Spring Cloud. O OpenFeign continua funcionando, mas está em modo de manutenção.

## Migrando do Spring Boot 2

O caminho recomendado é o mesmo de qualquer migração grande: suba primeiro para a última versão 2.7 e elimine os avisos de depreciação, migre o Java para o 17, e então use as receitas do OpenRewrite para trocar `javax` por `jakarta` e atualizar dependências. O Spring Boot Properties Migrator (uma dependência temporária) avisa na inicialização sobre propriedades renomeadas. Os pontos que mais dão trabalho costumam ser bibliotecas de terceiros sem versão compatível com Jakarta e o fim do Sleuth.

## Mantendo-se atualizado

Acompanhe as notas de versão do Spring Boot: novas versões menores saem a cada seis meses, e cada uma tem um período de suporte limitado. Manter-se próximo da versão atual torna os upgrades pequenos e rotineiros. Ferramentas como Dependabot ou Renovate (tópico 18) abrem pull requests automaticamente a cada versão nova; com uma boa suíte de testes, a maioria vira um merge simples.

**Exercício:** substitua um uso de `RestTemplate` do seu projeto por uma interface `@HttpExchange` com `RestClient`, configurando timeouts (tópico 12). Depois suba o projeto localmente com o suporte a Docker Compose do Spring Boot.

- [ ] Sei usar `RestClient` e interfaces `@HttpExchange`
- [ ] Conheço o propósito do Spring Modulith e da Observation API
- [ ] Sei o que muda numa migração do Spring Boot 2 para o 3
- [ ] Configuro timeouts e tratamento de erro nos clientes HTTP

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-36 — Local run with Spring Boot Docker Compose support](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-36-local-run-with-spring-boot-docker-compose-support.md)

---

[← 6.8 Operação: Actuator, métricas e configuração](08-operacao-actuator-metricas-e-configuracao.md) · [← Índice](README.md) · [6.10 Spring Boot 4 e Spring Framework 7 →](10-spring-boot-4-e-spring-framework-7.md)

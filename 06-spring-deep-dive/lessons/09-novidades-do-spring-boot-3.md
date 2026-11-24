# 6.9 Novidades do Spring Boot 3

O Spring Boot 3 (lançado no fim de 2022) foi a maior mudança da plataforma em muitos anos. Mesmo com o Spring Boot 4 disponível (aula 6.10), muitos sistemas em produção ainda estão no 3, e várias das ideias abaixo são a base do que veio depois. Atenção ao calendário: o suporte de código aberto do Spring Boot 3.5 (a última linha 3.x) terminou em **30/06/2026**; depois disso, só com suporte comercial. Quem ainda está no 3 deve planejar a migração para o 4 (aula 6.10).

## As principais mudanças

As versões entre parênteses dizem quando cada recurso apareceu.

- **Base em Java 17+ e Jakarta EE (3.0):** os pacotes mudaram de `javax.*` para `jakarta.*`, a principal fonte de trabalho na migração do Spring Boot 2. A mudança não foi uma escolha do Spring: o Java EE foi transferido para a Eclipse Foundation, que não pôde manter o nome `javax`. Toda biblioteca que usa essas APIs (Hibernate, validação, servlets) precisou de uma versão nova.
- **`RestClient` (Framework 6.1 / Boot 3.2):** cliente HTTP síncrono e fluente que substitui o `RestTemplate`, com o mesmo estilo do `WebClient`. O `RestTemplate` ficou em modo de manutenção por anos e, a partir do **Spring Framework 7.1**, está formalmente **deprecado para remoção** (a remoção está prevista para o Framework 8.0). O **Spring Boot 4.2** (lançado em 20/11/2026) acompanhou: deprecou o `RestTemplateBuilder`, o `RestTemplateCustomizer`, a auto-configuração do `RestTemplate` e o `TestRestTemplate`, com `RestClient` (e `RestTestClient` nos testes) como caminho de migração.
- **Interfaces HTTP declarativas (`@HttpExchange`, Framework 6.0; com `RestClient`, 6.1):** você declara uma interface e o Spring gera o cliente, parecido com o Feign.
- **Virtual threads** com uma única propriedade (`spring.threads.virtual.enabled=true`, a partir do 3.2, com Java 21; tópico 3).
- **Observabilidade integrada (3.0):** a API Micrometer Observation gera métricas e traces ao mesmo tempo, com tracing compatível com OpenTelemetry. Ela substitui o Spring Cloud Sleuth, que não foi migrado para o Spring Boot 3.
- **Spring Modulith:** não é um recurso do Boot, e sim um projeto separado (versão 1.0 em novembro de 2023) que combina bem com ele: módulos dentro de um monólito, verificados por testes, com eventos entre eles e suporte ao padrão Outbox (tópico 20).
- **Native image com GraalVM (3.0)** e suporte a **CRaC** (3.2; tópico 2).
- **Docker Compose e Testcontainers integrados ao desenvolvimento (3.1):** o Spring Boot sobe as dependências automaticamente ao iniciar a aplicação localmente.
- **Logs estruturados** nativos (3.4) e **`JdbcClient`** (Framework 6.1 / Boot 3.2) como API simples para SQL.
- **`@ServiceConnection`** (3.1) para ligar containers do Testcontainers à aplicação sem configurar URLs (aula 5.5), e **`MockMvcTester`** (3.4) para testes da camada web com AssertJ (aula 5.11).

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

**Configure timeouts sempre.** O padrão de muitas implementações é esperar indefinidamente, e um parceiro lento prende as suas threads (tópico 12). No Spring Boot, o jeito mais simples é por propriedades, que valem para os clientes HTTP auto-configurados (o `RestClient.Builder` injetado):

```yaml
spring.http.clients:        # Boot 4; no Boot 3.4/3.5 o prefixo era spring.http.client (confira a documentação da sua versão)
  connect-timeout: 2s
  read-timeout: 5s
```

Programaticamente, defina timeout de conexão e de leitura na fábrica de requisições do `RestClient` (`ClientHttpRequestFactory`), por exemplo com o `ClientHttpRequestFactoryBuilder` e o `HttpClientSettings` do Spring Boot.

**Feign ou `@HttpExchange`?** Para projetos novos, as interfaces nativas do Spring são suficientes e não exigem o Spring Cloud. O OpenFeign continua funcionando, mas está em modo de manutenção (considerado *feature complete* desde o Spring Cloud 2022.0).

## Migrando do Spring Boot 2

O caminho recomendado é o mesmo de qualquer migração grande: suba primeiro para a última versão 2.7 e elimine os avisos de depreciação, migre o Java para o 17, e então use as receitas do OpenRewrite para trocar `javax` por `jakarta` e atualizar dependências. O Spring Boot Properties Migrator (uma dependência temporária) avisa na inicialização sobre propriedades renomeadas. Os pontos que mais dão trabalho costumam ser bibliotecas de terceiros sem versão compatível com Jakarta e o fim do Sleuth.

Além disso, três mudanças quebram o comportamento (ou o build) na prática:

- **Hibernate 6:** o HQL ficou mais estrito, a nomenclatura padrão de sequences mudou (o padrão passou a ser uma sequence por entidade) e o mapeamento com `@Type` foi reformulado.
- **Spring Security 6:** a DSL com lambdas, `authorizeHttpRequests` no lugar de `authorizeRequests` e `requestMatchers` no lugar de `antMatchers`/`mvcMatchers`.
- **Spring MVC 6:** o *trailing slash match* foi desligado: `GET /faturas/` deixou de casar com um mapeamento `/faturas`.

Hoje (nov/2026), porém, a migração que mais importa é a do 3 para o 4, tratada na aula 6.10.

## Mantendo-se atualizado

Acompanhe as notas de versão do Spring Boot: novas versões menores saem a cada seis meses, e cada uma tem um período de suporte de código aberto limitado (cerca de 13 meses). Manter-se próximo da versão atual torna os upgrades pequenos e rotineiros. Ferramentas como Dependabot ou Renovate (tópico 18) abrem pull requests automaticamente a cada versão nova; com uma boa suíte de testes, a maioria vira um merge simples.

**Exercício:** substitua um uso de `RestTemplate` do seu projeto por uma interface `@HttpExchange` com `RestClient`, configurando timeouts (tópico 12). Depois suba o projeto localmente com o suporte a Docker Compose do Spring Boot.

- [ ] Sei usar `RestClient` e interfaces `@HttpExchange`
- [ ] Sei situar o Spring Modulith e a Observation API (para que servem e onde aprofundar)
- [ ] Sei o que muda numa migração do Spring Boot 2 para o 3
- [ ] Configuro timeouts e tratamento de erro nos clientes HTTP
- [ ] Sei que o `RestTemplate` está deprecado para remoção e qual o caminho de migração

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-36 — Local run with Spring Boot Docker Compose support](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-36-local-run-with-spring-boot-docker-compose-support.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 3.5 (suporte OSS encerrado em 30/06/2026) e 4.2, Spring Framework 7.1

---

[← 6.8 Operação: Actuator, métricas e configuração](08-operacao-actuator-metricas-e-configuracao.md) · [← Índice](README.md) · [6.10 Spring Boot 4 e Spring Framework 7 →](10-spring-boot-4-e-spring-framework-7.md)

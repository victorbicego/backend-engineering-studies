# 6.10 Spring Boot 4 e Spring Framework 7

O Spring Framework 7 e o Spring Boot 4 foram lançados no fim de 2025 (Boot 4.0 em novembro). Desde então saíram o **Boot 4.1** (meados de 2026, com o Framework 7.0.x) e o **Boot 4.2**, em 20/11/2026, junto com o **Framework 7.1**; esta aula cobre o 4.0 e fecha com um resumo do 4.1 e do 4.2. Muitas empresas ainda estão no Spring Boot 3, mas projetos novos e entrevistas já cobram as mudanças. Diferente da passagem do 2 para o 3, esta migração não tem uma mudança tão disruptiva quanto o `javax` para `jakarta`; o trabalho maior costuma estar no Jackson 3, nos testes e nas dependências de terceiros.

## As principais mudanças

- **Base mantida em Java 17**, com recomendação de Java 21 ou 25, e atualização para o **Jakarta EE 11** (Servlet 6.1, Tomcat 11, Hibernate ORM 7, Spring Security 7). O Undertow, que ainda não suporta o Servlet 6.1, foi removido.
- **Nulabilidade com JSpecify** em todo o portfólio do Spring (aula 4.9): o IntelliJ e o NullAway passam a avisar quando você usa de forma insegura um retorno do próprio Spring que pode ser nulo.
- **Jackson 3** como padrão, com novos pacotes e group IDs (`tools.jackson` em vez de `com.fasterxml.jackson`, **exceto as anotações**) e algumas mudanças de comportamento. O suporte ao Jackson 2 continua por um período, num módulo deprecado, para facilitar a migração.
- **Versionamento de APIs nativo:** o Spring MVC e o WebFlux passam a entender versões de API (por header, por parâmetro, pelo caminho ou pelo media type) e a escolher o método do controller certo (tópico 8).
- **Resiliência no core:** anotações como `@Retryable` e `@ConcurrencyLimit` no próprio Spring Framework, para casos simples sem uma biblioteca extra (tópico 12).
- **Clientes HTTP declarativos mais simples:** grupos de interfaces `@HttpExchange` registrados com `@ImportHttpServices`, com configuração por propriedades.
- **Auto-configuration modularizada:** o antigo jar único de auto-configuration foi dividido em módulos menores, um por tecnologia (`spring-boot-<tecnologia>`), com um starter correspondente (`spring-boot-starter-<tecnologia>`) e um *test starter* companheiro.
- Novas ferramentas de teste (como o `RestTestClient`) e starters para Micrometer e OpenTelemetry.

**Por que o Jackson 3 dá trabalho?** Os pacotes de `databind`, `core` e dos módulos mudaram de `com.fasterxml.jackson` para `tools.jackson`, mas as **anotações** (`@JsonProperty`, `@JsonIgnore`, `@JsonCreator` e companhia) continuam no pacote `com.fasterxml.jackson.annotation`: nem todos os imports mudam. Além disso, algumas configurações padrão mudaram (por exemplo, na serialização de datas), as exceções do Jackson passam a ser unchecked, e o mapper passa a ser imutável, configurado por um builder. Serializadores próprios, configurações do mapper e qualquer código que dependa do formato exato do JSON precisam ser revisados. É exatamente o tipo de mudança que os testes de contrato (aula 5.6) e de aprovação (aula 5.9) pegam: um campo de data que muda de formato quebra os clientes da API. O que mais costuma morder:

| Antes (Boot 3 / Jackson 2) | Depois (Boot 4 / Jackson 3) |
| --- | --- |
| `ObjectMapper` auto-configurado; um bean `ObjectMapper` seu substitui o padrão | `JsonMapper` (e `XmlMapper`) auto-configurados; um bean `ObjectMapper` **não** substitui mais o padrão, é preciso declarar um `JsonMapper` |
| `Jackson2ObjectMapperBuilderCustomizer` | `JsonMapperBuilderCustomizer` |
| `@JsonComponent`, `@JsonMixin` | `@JacksonComponent`, `@JacksonMixin` |
| Só módulos "conhecidos" eram registrados sozinhos | Todos os módulos do classpath são registrados (desligue com `spring.jackson.find-and-add-modules=false`) |
| Propriedades `spring.jackson.read.*` / `write.*` | Específicas de JSON em `spring.jackson.json.read` / `json.write` (as comuns a vários formatos voltaram ao `spring.jackson.read/write` no Boot 4.1) |

Para migrar aos poucos há duas pontes: `spring.jackson.use-jackson2-defaults=true` faz o `JsonMapper` usar defaults o mais próximo possível dos do Jackson 2, e o módulo `spring-boot-jackson2` (deprecado, propriedades em `spring.jackson2.*`) mantém o Jackson 2 funcionando enquanto você termina. Bibliotecas que ainda exigem Jackson 2 podem usar um `ObjectMapper` próprio ao lado do `JsonMapper` do Boot.

**Por que modularizar a auto-configuration?** A motivação oficial é ter jars menores e focados por tecnologia, e dependências mais explícitas: o que está no classpath é o que você pediu. (Não trate "inicialização mais rápida" como promessa: não é um objetivo documentado.) A consequência na migração é que alguns recursos que vinham "de graça" passam a exigir um starter específico.

## Versionamento e resiliência

```java
// Versionamento de API (Spring Framework 7)
@Configuration
class WebConfig implements WebMvcConfigurer {
    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        var deprecacao = new StandardApiVersionDeprecationHandler();
        deprecacao.configureVersion("1")
            .setDeprecationDate(ZonedDateTime.parse("2027-01-15T00:00:00Z"))      // header Deprecation
            .setSunsetDate(ZonedDateTime.parse("2027-07-01T00:00:00Z"))           // header Sunset
            .setDeprecationLink(URI.create("https://api.empresa.de/docs/migracao-v2"));  // header Link

        configurer.useRequestHeader("API-Version")
            .addSupportedVersions("1", "2")
            .setDefaultVersion("1")                // sem o header, assume a v1 (por padrão a versão é obrigatória e a falta dela dá 400)
            .setDeprecationHandler(deprecacao);
    }
}

@RestController
@RequestMapping("/acordos")
class AcordoController {
    @GetMapping(path = "/{id}", version = "1")   // versão fixa: casa só com a v1
    AcordoV1 buscarV1(@PathVariable UUID id) { ... }

    @GetMapping(path = "/{id}", version = "2+")  // versão "baseline": casa com a v2 e com as versões suportadas acima dela
    AcordoV2 buscarV2(@PathVariable UUID id) { ... }   // valor como objeto {quantia, moeda}
}

// Resiliência sem bibliotecas extras
@Configuration @EnableResilientMethods
class ResilienciaConfig {}

@Service
class NotificadorSms {
    @Retryable(includes = ProvedorIndisponivelException.class,    // só as falhas em que o SMS comprovadamente não saiu
               maxRetries = 3, delay = 200, multiplier = 2, jitter = 50, maxDelay = 2000)
    @ConcurrencyLimit(20)                                         // no máximo 20 chamadas simultâneas
    public void enviar(Sms sms) { provedor.enviar(sms); }
}
```

O versionamento nativo resolve o roteamento, mas não a parte difícil: manter duas versões do contrato e decidir quando a antiga pode sair. Antes de criar uma v2, verifique se uma mudança compatível (adicionar um campo, sem remover nem mudar o significado de nenhum) não resolve (aula 8.6). Alguns detalhes do exemplo:

- `version = "1"` é uma versão **fixa**; `"2+"` é uma versão *baseline*, que atende também às versões suportadas acima dela, até aparecer um método com versão mais específica.
- Com o versionamento ligado, a versão é **obrigatória** por padrão: uma requisição sem versão recebe 400 (`MissingApiVersionException`), a menos que você defina uma versão padrão (`setDefaultVersion`) ou torne a versão opcional (`setVersionRequired(false)`, caso em que vale a mais recente). Uma versão desconhecida também dá 400. No Spring Boot, as mesmas opções existem como propriedades `spring.mvc.apiversion.*` (`use.header`, `default`, `supported`, `required`).
- Para anunciar a depreciação, o `StandardApiVersionDeprecationHandler` envia os headers `Deprecation` e `Sunset` (RFC 9745 e RFC 8594) e um `Link` para a documentação de migração.

As anotações de resiliência do core são proxies como as outras (aula 6.2): não funcionam em chamadas internas. Elas cobrem casos simples. Para circuit breaker, rate limiter e métricas detalhadas de cada mecanismo, o Resilience4j (aula 12.8) continua sendo a escolha. Sobre o `@Retryable` do exemplo: `maxRetries = 3` significa 1 tentativa inicial mais 3 repetições, ou seja, **até 4 execuções**; sem `includes`, ele repete **qualquer** exceção (até um `IllegalArgumentException` que nunca vai passar); o `delay` é em milissegundos, e `multiplier`, `jitter` e `maxDelay` dão o backoff exponencial com um pouco de aleatoriedade e um teto. E lembre que retry só é seguro em operações idempotentes: repetir um envio de SMS que chegou a ser entregue manda duas mensagens ao devedor, por isso o `includes` restringe o retry às falhas em que a mensagem comprovadamente não foi enviada. Se você ainda usa o Spring Retry, note que o Spring Boot 4 removeu o gerenciamento da versão dele: ou declare a versão, ou migre para as anotações do core.

## Como migrar do Spring Boot 3

1. Atualize primeiro para a **última versão 3.x** e elimine todos os avisos de APIs depreciadas: o que foi depreciado no 3 tende a ter sido removido no 4.
2. Leia o **guia de migração** oficial do Spring Boot 4 e as notas de versão do Spring Framework 7.
3. Use as receitas do **OpenRewrite** para automatizar a maior parte das mudanças mecânicas (dependências, pacotes, propriedades renomeadas).
4. Atenção especial ao **Jackson 3** (serializadores e configurações próprias), às **dependências de terceiros** que precisam de versões compatíveis, e aos **starters** que mudaram de nome.
5. Se o build quebrar em massa, use os degraus oficiais: `spring-boot-starter-classic` (e `spring-boot-starter-test-classic`) recolocam no classpath tudo o que havia antes, para você consertar os imports com calma; depois troque pelos starters certos. O `spring-boot-properties-migrator` (temporário, `runtime`) avisa e converte propriedades renomeadas.
6. Rode a suíte de testes completa, compare o comportamento em staging, e faça o deploy de forma gradual (tópico 18).

**O que você vai ver quebrar** (do guia de migração do Boot 4):

| Sintoma | Causa | Correção |
| --- | --- | --- |
| `@MockBean` / `@SpyBean` não compilam | Foram **removidos** | `@MockitoBean` / `@MockitoSpyBean`, em campos do teste (não funcionam dentro de `@Configuration`; para mocks compartilhados, anote a classe de teste ou crie uma anotação própria) |
| `NoSuchBeanDefinitionException` para `MockMvc` ou `TestRestTemplate` num `@SpringBootTest` | O `@SpringBootTest` não traz mais esses beans | `@AutoConfigureMockMvc`; para HTTP real, `@AutoConfigureRestTestClient` (`RestTestClient`) |
| `@WithMockUser` / `@WithUserDetails` sem efeito | Os recursos de teste ficaram em starters próprios | `spring-boot-starter-security-test` (e o `-test` de cada tecnologia usada) |
| `spring-boot-starter-web` aparece como deprecado | Starters renomeados | `spring-boot-starter-webmvc` (e `spring-boot-starter-security-oauth2-resource-server`, entre outros) |
| Flyway ou Liquibase deixam de rodar | Só a biblioteca no classpath não basta mais | `spring-boot-starter-flyway` / `spring-boot-starter-liquibase` |
| `@Aspect`, `@Observed`, `@Timed` sem efeito | `spring-boot-starter-aop` virou `spring-boot-starter-aspectj` | Troque pelo novo starter (e só mantenha-o se realmente usar AspectJ) |
| Spring Retry sem versão no build | O Boot removeu o gerenciamento da versão | Declare a versão ou migre para `@Retryable` do core |
| Um bean `ObjectMapper` é ignorado; imports de `com.fasterxml.jackson.databind` não resolvem | Jackson 3 | Veja a tabela do Jackson, acima |
| Undertow não existe mais | Removido (Servlet 6.1) | Tomcat (padrão) ou Jetty |
| Erros de compilação com nulabilidade | Anotações JSpecify agora fazem parte das APIs | Ajuste ao verificador (NullAway, Kotlin) |

## 4.1 e 4.2 em uma página

- **Spring Boot 4.1** (meados de 2026): suporte a **gRPC** (servidor e cliente, incluindo gRPC sobre HTTP/2 em servlet); melhorias no Jackson (propriedades comuns `spring.jackson.read/write`, customizers das factories); propagação de contexto em métodos `@Async` para a observabilidade; `spring.datasource.connection-fetch=lazy` (a conexão só sai do pool quando o primeiro SQL é de fato executado); um `InetAddressFilter` para os clientes HTTP, que ajuda a mitigar SSRF.
- **Spring Boot 4.2 / Spring Framework 7.1** (20/11/2026): o **`RestTemplate` ficou deprecado para remoção** (remoção prevista para o Framework 8.0), e o Boot deprecou o `RestTemplateBuilder`, o `RestTemplateCustomizer`, a auto-configuração e o `TestRestTemplate`, com `RestClient` e `RestTestClient` como destino; as propriedades de *forwarded headers* foram unificadas em `server.request.header.forwarded.*` (o `X-Forwarded-Prefix` passou a ser ignorado por padrão); no MVC, o `instance` do Problem Details não é mais preenchido sozinho e dá para renderizar exceções não tratadas como Problem Details (aula 6.7); o suporte do Boot ao Apache Pulsar foi deprecado.

**Vale migrar agora?** Para projetos novos, sim: começar no 4 evita uma migração depois. Para sistemas existentes, o calendário de suporte de código aberto (segundo o endoflife.date) torna a decisão acionável:

| Linha | Fim do suporte OSS |
| --- | --- |
| Spring Boot 3.5 | 30/06/2026 (já encerrado; só com suporte comercial) |
| Spring Boot 4.0 | 31/12/2026 |
| Spring Boot 4.1 | 31/07/2027 |
| Spring Boot 4.2 | 31/12/2027 |

Ou seja: quem está no 3.x já está sem correções gratuitas, e o 4.0 acaba em poucas semanas, então o destino da migração deve ser o **4.1 ou o 4.2**, não o 4.0. Sem pressa de ser o primeiro: esperar as bibliotecas de terceiros alcançarem a nova versão reduz o risco, mas não deixe a data de suporte vencer.

Como a versão é recente, confira sempre a documentação oficial: detalhes de APIs e de nomes podem ter mudado em versões menores.

**Exercício:** crie um projeto novo com o Spring Boot 4 (pelo start.spring.io) e implemente nele: um endpoint versionado por header (com versão padrão e depreciação da v1), um método com `@Retryable` e `@ConcurrencyLimit`, e um cliente `@HttpExchange`. Depois escreva um plano de migração do Spring Boot 3 para o 4 para um serviço do seu trabalho, listando as dependências que precisam de versões compatíveis e usando a tabela de "o que vai quebrar" como roteiro.

- [ ] Conheço as principais mudanças do Spring Boot 4 e do Spring Framework 7
- [ ] Sei o que muda no Jackson 3 (o que não muda: as anotações) e como migrar aos poucos
- [ ] Sei usar versionamento de API (versão fixa × baseline, versão padrão, depreciação) e as anotações de resiliência do core
- [ ] Sei planejar a migração do Spring Boot 3 para o 4, incluindo os erros típicos de testes e starters
- [ ] Sei as datas de fim de suporte e para qual versão migrar
- [ ] Sei quando as anotações do core bastam e quando usar o Resilience4j

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (4.0 e 4.1 também citados), Spring Framework 7.1, Jackson 3, Hibernate ORM 7.x, Spring Security 7, Tomcat 11

---

[← 6.9 Novidades do Spring Boot 3](09-novidades-do-spring-boot-3.md) · [← Índice](README.md)

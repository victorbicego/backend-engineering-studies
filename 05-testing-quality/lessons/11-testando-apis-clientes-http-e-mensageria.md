# 5.11 Testando APIs, clientes HTTP e mensageria

As aulas anteriores cobriram o domínio e o banco. Três fronteiras ainda precisam de testes próprios em quase todo serviço Spring: os endpoints que você expõe, as APIs externas que você chama e as mensagens que você consome. São justamente os pontos onde o seu código encontra o mundo de fora, e onde a maioria dos incidentes acontece.

## Endpoints

O `@WebMvcTest` sobe só a camada web (controllers, validação, conversão JSON, tratamento de erros), com os serviços mockados. É rápido e ideal para verificar contratos HTTP: status, formato do JSON, erros de validação e Problem Details (aula 8.1). Desde o Spring Boot 3.4, o **`MockMvcTester`** permite asserções no estilo do AssertJ.

**Spring Boot 4:** `@WebMvcTest` mora no módulo `spring-boot-webmvc-test` (pacote `org.springframework.boot.webmvc.test.autoconfigure`), e a dependência a declarar é o `spring-boot-starter-webmvc-test`. Se a API valida o corpo com `@Valid`, o `spring-boot-starter-validation` também precisa estar no projeto; sem ele, as anotações de validação nem compilam. E `@SpringBootTest` deixou de configurar o MockMvc sozinho: num teste de contexto completo, acrescente `@AutoConfigureMockMvc`.

```java
@WebMvcTest(AcordoController.class)
@WithMockUser(roles = "ATENDENTE")             // a API exige autenticação; veja "E a segurança?" abaixo
class AcordoControllerTest {

    @Autowired MockMvcTester mvc;
    @MockitoBean ProporAcordo proporAcordo;

    @Test
    void retorna_422_com_problem_details_quando_parcelas_excedem_o_limite() {
        when(proporAcordo.executar(any())).thenReturn(new ParcelasDemais(24));

        assertThat(mvc.post().uri("/acordos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"dividaId": "0192f3a4-7c1e-7d2a-9b1f-3c4d5e6f7a8b", "parcelas": 30}
                    """))
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
            .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
            .bodyJson().extractingPath("$.title").isEqualTo("Parcelas demais");
    }

    @Test
    void rejeita_requisicao_sem_divida() {
        assertThat(mvc.post().uri("/acordos").contentType(MediaType.APPLICATION_JSON).content("{\"parcelas\": 3}"))
            .hasStatus(HttpStatus.BAD_REQUEST);
    }
}
```

Aqui o mock do caso de uso é adequado: o objetivo é testar a tradução entre HTTP e a aplicação, não a regra (que tem os seus próprios testes). Verifique o que um cliente da API veria: status, campos do corpo, o `Content-Type` (`application/problem+json` num erro), cabeçalhos (`Location` num 201, `Retry-After` num 429). Escreva o JSON da requisição como texto, e não serializando um objeto Java: assim o teste pega uma mudança acidental no nome de um campo, que seria uma quebra de contrato. (`UNPROCESSABLE_CONTENT` é o nome atual do 422 no Spring Framework 7; `UNPROCESSABLE_ENTITY` é o nome antigo.)

**E a segurança?** O `@WebMvcTest` carrega a configuração do Spring Security, e os exemplos acima assumem a API **stateless** da aula 6.6 (token no cabeçalho, CSRF desligado). Se a configuração do seu projeto usa sessão ou deixa o CSRF ligado, o `POST` recebe **403** antes de chegar ao controller; nesse caso acrescente `.with(csrf())` à requisição. Para autenticar use `@WithMockUser` ou os `RequestPostProcessor`s de JWT (`jwt()`), e teste que um endpoint exige autenticação e o papel certo (aula 6.6): um teste que só verifica o caminho autorizado não pega a regra de autorização que alguém apagou. No Boot 4, `@WithMockUser` e `@WithUserDetails` só funcionam direito com o `spring-boot-starter-security-test` no classpath; o guia de migração avisa que, sem ele, surgem problemas difíceis de rastrear.

Para testar a aplicação inteira pela HTTP (segurança, filtros, banco real), use `@SpringBootTest(webEnvironment = RANDOM_PORT)` com `@AutoConfigureRestTestClient` e injete um **`RestTestClient`** (Spring Framework 7: API parecida com a do `RestClient`, com asserções embutidas). O `TestRestTemplate` agora é outro artefato (`spring-boot-resttestclient`, com `@AutoConfigureTestRestTemplate`) e, a partir do Spring Boot 4.2, está depreciado em favor do `RestTestClient`; o `WebTestClient` continua sendo a opção para aplicações reativas. Esses testes são mais lentos; reserve-os para os fluxos principais.

## Clientes de APIs externas

Teste como o seu cliente reage às respostas do parceiro, inclusive as ruins: erros 500, timeouts, JSON inesperado. Na prática, o comportamento em falha é o que mais importa, porque o caminho feliz quase sempre funciona. O `@RestClientTest` com o `MockRestServiceServer` testa clientes `RestClient` sem rede; o **WireMock** simula o parceiro como um servidor HTTP de verdade e permite atrasos e falhas:

```java
@RegisterExtension
static WireMockExtension wireMock = WireMockExtension.newInstance()
    .options(wireMockConfig().dynamicPort())
    .build();

@DynamicPropertySource
static void parceiro(DynamicPropertyRegistry registry) {
    registry.add("pagamentos.base-url", wireMock::baseUrl);   // o cliente lê a URL do parceiro desta propriedade
}

@Test
void timeout_do_provedor_resulta_em_pagamento_pendente() {
    wireMock.stubFor(post("/cobrancas")
        .willReturn(okJson("{\"status\":\"CONFIRMADA\"}").withFixedDelay(3_000)));   // mais lento que o timeout

    var resultado = gateway.cobrar(umaCobranca());

    assertThat(resultado).isEqualTo(StatusCobrancaExterna.PENDENTE_CONFIRMACAO);
    wireMock.verify(1, postRequestedFor(urlEqualTo("/cobrancas"))
        .withHeader("Idempotency-Key", matching(".+")));
}
```

O `WireMockExtension` vem do WireMock 3.x (`org.wiremock:wiremock`, ou o `wiremock-standalone`, que embute as dependências), e a porta dinâmica evita conflito entre testes em paralelo.

O teste verifica duas decisões importantes: um timeout não é tratado como falha (a cobrança pode ter sido feita, aula 12.2), e a requisição carrega a chave de idempotência, que permite repetir com segurança. Casos que valem um teste cada: 5xx (com retentativa?), 4xx (sem retentativa), timeout, conexão recusada, corpo malformado (`withFault(Fault.MALFORMED_RESPONSE_CHUNK)`), e o circuit breaker abrindo depois de várias falhas (aula 12.4).

**`MockRestServiceServer` ou WireMock?** O primeiro intercepta o cliente dentro do processo, é mais rápido e simples, mas não simula a rede: timeouts reais e conexões interrompidas não acontecem. O WireMock é um servidor de verdade e testa a configuração real do cliente HTTP (timeouts, pool de conexões). Para clientes de integrações críticas, prefira o WireMock. (No Spring Boot 4, o `@RestClientTest` vem do `spring-boot-starter-restclient-test`.) Para falhas de rede de verdade (corte de conexão no meio da resposta, latência com variação, pacotes perdidos), o **Toxiproxy** (módulo `testcontainers-toxiproxy`) fica entre o cliente e o parceiro e injeta essas falhas; use-o para validar timeouts, o pool de conexões e a política de retentativa.

## Consumidores de mensagens

Suba um Kafka real com Testcontainers, publique a mensagem e espere o efeito com Awaitility (aula 3.10). O consumo é assíncrono: o teste não pode verificar o resultado logo depois de publicar, e um `Thread.sleep` fixo deixa o teste lento ou intermitente. O Awaitility repete a asserção até ela passar ou o tempo limite estourar.

Teste também os casos difíceis: mensagem duplicada, mensagem fora de ordem e mensagem malformada indo para o DLT.

```java
@TestConfiguration(proxyBeanMethods = false)
class KafkaContainersConfig {

    @Bean @ServiceConnection
    KafkaContainer kafka() {                           // org.testcontainers.kafka.KafkaContainer (imagem apache/kafka)
        return new KafkaContainer("apache/kafka:4.0.0");
    }
}

@SpringBootTest(properties = "spring.kafka.consumer.auto-offset-reset=earliest")
@Import({ContainersConfig.class, KafkaContainersConfig.class})   // ContainersConfig: o PostgreSQL da aula 5.5
class PagamentoConsumerIT {

    @Autowired KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired FaturaRepository faturas;

    @Test
    void evento_duplicado_quita_a_fatura_uma_unica_vez() {
        var fatura = faturas.save(umaFatura().comValor("100.00").build());
        var marcador = faturas.save(umaFatura().comValor("50.00").build());
        var chave = fatura.id().toString();            // mesma chave = mesma partição = ordem garantida
        var evento = new PagamentoRegistrado(UUID.randomUUID(), fatura.id(), new BigDecimal("100.00"));

        kafkaTemplate.send("eventos-pagamento", chave, evento);
        kafkaTemplate.send("eventos-pagamento", chave, evento);   // a duplicata: mesmo eventoId
        kafkaTemplate.send("eventos-pagamento", chave,            // o marcador: outro pagamento, outra fatura
            new PagamentoRegistrado(UUID.randomUUID(), marcador.id(), new BigDecimal("50.00")));

        // o marcador só é processado depois da duplicata (mesma partição); quando o efeito dele aparece, ela já passou
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
            assertThat(faturas.findById(marcador.id()).orElseThrow().pagamentos()).hasSize(1));

        assertThat(faturas.findById(fatura.id()).orElseThrow().pagamentos()).hasSize(1);
    }
}
```

Dois detalhes que fazem esse teste ser confiável:

- **O marcador.** Uma asserção "a fatura tem 1 pagamento" passaria já depois da primeira mensagem, antes de a duplicata ser consumida, e o teste ficaria verde mesmo sem nenhuma proteção contra duplicatas (um falso positivo). Por isso o teste envia, depois da duplicata, um evento marcador **na mesma partição** (mesma chave): o Kafka entrega as mensagens de uma partição em ordem, então, quando o efeito do marcador aparece, a duplicata já foi processada, e só então se verifica que a fatura continua com um único pagamento. Alternativas: esperar por uma métrica de mensagens consumidas ou por um registro na tabela de mensagens processadas (inbox).
- **`auto.offset.reset=earliest`.** Sem ele, o consumidor que entra no grupo *depois* do `send` começa do fim do tópico e perde a mensagem: a causa clássica de teste intermitente com Kafka. O mesmo efeito se obtém esperando a atribuição das partições antes de publicar.

Sobre as versões: o `KafkaContainer` acima é o `org.testcontainers.kafka.KafkaContainer` (artefato `testcontainers-kafka`, Testcontainers 2.x), que suporta as imagens `apache/kafka` e `apache/kafka-native`; para a imagem `confluentinc/cp-kafka` use `org.testcontainers.kafka.ConfluentKafkaContainer`. A classe antiga `org.testcontainers.containers.KafkaContainer` está depreciada. No Spring Boot 4, a dependência de teste do Spring for Apache Kafka é o `spring-boot-starter-kafka-test`.

Para o DLT, publique bytes que não desserializam e verifique, com um consumidor de teste, que a mensagem chegou ao tópico de erro com os cabeçalhos de exceção (aula 9.7), e que o consumidor continuou processando as mensagens seguintes.

**Por que não usar o `@EmbeddedKafka`?** Ele sobe um broker dentro da JVM e é mais rápido, mas é uma configuração diferente da de produção. Com Testcontainers, o broker é o mesmo, e o container pode ser compartilhado com toda a suíte (aula 5.5).

**Exercício:** no projeto integrador, escreva: testes `@WebMvcTest` para todos os erros da API de acordos; um teste com WireMock para cada comportamento de falha do cliente do provedor de pagamento (500, timeout, JSON inválido); e testes de integração do consumidor de pagamentos para duplicata, fora de ordem e mensagem malformada.

- [ ] Testo o contrato HTTP dos meus endpoints com `@WebMvcTest`
- [ ] Testo como meus clientes reagem a falhas dos parceiros
- [ ] Testo consumidores com broker real, incluindo duplicatas e mensagens inválidas
- [ ] Testo as regras de autorização dos endpoints, não só o caminho autorizado
- [ ] Sei esperar efeitos assíncronos sem `Thread.sleep` e sem falsos positivos

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-29 — Web layer tests for every API error](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-29-web-layer-tests-for-every-api-error.md)

---

[← 5.10 TDD](10-tdd.md) · [← Índice](README.md)

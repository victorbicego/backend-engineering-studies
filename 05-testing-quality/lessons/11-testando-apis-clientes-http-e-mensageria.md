# 5.11 Testando APIs, clientes HTTP e mensageria

As aulas anteriores cobriram o domínio e o banco. Três fronteiras ainda precisam de testes próprios em quase todo serviço Spring: os endpoints que você expõe, as APIs externas que você chama e as mensagens que você consome. São justamente os pontos onde o seu código encontra o mundo de fora, e onde a maioria dos incidentes acontece.

## Endpoints

O `@WebMvcTest` sobe só a camada web (controllers, validação, conversão JSON, tratamento de erros), com os serviços mockados. É rápido e ideal para verificar contratos HTTP: status, formato do JSON, erros de validação e Problem Details (aula 8.1). Desde o Spring Boot 3.4, o **`MockMvcTester`** permite asserções no estilo do AssertJ:

```java
@WebMvcTest(AcordoController.class)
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
            .hasStatus(HttpStatus.UNPROCESSABLE_ENTITY)
            .bodyJson().extractingPath("$.title").isEqualTo("Parcelas demais");
    }

    @Test
    void rejeita_requisicao_sem_divida() {
        assertThat(mvc.post().uri("/acordos").contentType(MediaType.APPLICATION_JSON).content("{\"parcelas\": 3}"))
            .hasStatus(HttpStatus.BAD_REQUEST);
    }
}
```

Aqui o mock do caso de uso é adequado: o objetivo é testar a tradução entre HTTP e a aplicação, não a regra (que tem os seus próprios testes). Verifique o que um cliente da API veria: status, campos do corpo, cabeçalhos (`Location` num 201, `Retry-After` num 429). Escreva o JSON da requisição como texto, e não serializando um objeto Java: assim o teste pega uma mudança acidental no nome de um campo, que seria uma quebra de contrato.

**E a segurança?** O `@WebMvcTest` carrega a configuração do Spring Security. Use `@WithMockUser` ou os `RequestPostProcessor`s de JWT (`jwt()`) para testar que um endpoint exige autenticação e o papel certo (aula 6.6); um teste que só verifica o caminho autorizado não pega a regra de autorização que alguém apagou.

Para testar a aplicação inteira pela HTTP (segurança, filtros, banco real), use `@SpringBootTest(webEnvironment = RANDOM_PORT)` com um cliente de teste real. Esses testes são mais lentos; reserve-os para os fluxos principais.

## Clientes de APIs externas

Teste como o seu cliente reage às respostas do parceiro, inclusive as ruins: erros 500, timeouts, JSON inesperado. Na prática, o comportamento em falha é o que mais importa, porque o caminho feliz quase sempre funciona. O `@RestClientTest` com o `MockRestServiceServer` testa clientes `RestClient` sem rede; o **WireMock** simula o parceiro como um servidor HTTP de verdade e permite atrasos e falhas:

```java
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

O teste verifica duas decisões importantes: um timeout não é tratado como falha (a cobrança pode ter sido feita, aula 12.2), e a requisição carrega a chave de idempotência, que permite repetir com segurança. Casos que valem um teste cada: 5xx (com retentativa?), 4xx (sem retentativa), timeout, conexão recusada, corpo malformado (`withFault(Fault.MALFORMED_RESPONSE_CHUNK)`), e o circuit breaker abrindo depois de várias falhas (aula 12.4).

**`MockRestServiceServer` ou WireMock?** O primeiro intercepta o cliente dentro do processo, é mais rápido e simples, mas não simula a rede: timeouts reais e conexões interrompidas não acontecem. O WireMock é um servidor de verdade e testa a configuração real do cliente HTTP (timeouts, pool de conexões). Para clientes de integrações críticas, prefira o WireMock.

## Consumidores de mensagens

Suba um Kafka real com Testcontainers, publique a mensagem e espere o efeito com Awaitility (aula 3.10). O consumo é assíncrono: o teste não pode verificar o resultado logo depois de publicar, e um `Thread.sleep` fixo deixa o teste lento ou intermitente. O Awaitility repete a asserção até ela passar ou o tempo limite estourar.

Teste também os casos difíceis: mensagem duplicada, mensagem fora de ordem e mensagem malformada indo para o DLT.

```java
@SpringBootTest
@Testcontainers
class PagamentoConsumerIT {

    @Container @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.0.0");
    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

    @Autowired KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired FaturaRepository faturas;

    @Test
    void evento_duplicado_quita_a_fatura_uma_unica_vez() {
        var fatura = faturas.save(umaFatura().comValor("100.00").build());
        var evento = new PagamentoRegistrado(UUID.randomUUID(), fatura.id(), new BigDecimal("100.00"));

        kafkaTemplate.send("eventos-pagamento", fatura.id().toString(), evento);
        kafkaTemplate.send("eventos-pagamento", fatura.id().toString(), evento);   // mesma mensagem de novo

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
            assertThat(faturas.findById(fatura.id()).orElseThrow().pagamentos()).hasSize(1));
    }
}
```

(Os nomes das classes e das imagens do Testcontainers mudaram entre versões; confira a documentação da versão que você usa.)

Um cuidado nesse teste: a asserção "tem 1 pagamento" passa também logo depois da primeira mensagem, antes de a duplicata ser processada. Para ter certeza de que a duplicata foi consumida e ignorada, espere por um sinal de que ela foi processada (uma métrica de mensagens consumidas, um registro na tabela de mensagens processadas, ou uma terceira mensagem diferente cujo efeito você espera) e só então verifique.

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

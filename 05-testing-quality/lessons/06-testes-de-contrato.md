# 5.6 Testes de contrato

Quando o serviço A consome a API do serviço B, cada um pode ter ótimos testes e, mesmo assim, os dois quebrarem juntos em produção: o B renomeou um campo que o A usava, ou passou a devolver `null` onde antes havia um valor. Os testes do A usam um mock do B (que continua com o formato antigo); os testes do B não sabem que o A existe. Testes ponta a ponta pegariam isso, mas são lentos, frágeis e exigem os dois serviços rodando juntos num ambiente compartilhado.

## Consumer-driven contracts

Os **testes de contrato orientados ao consumidor** resolvem de forma mais barata:

1. O consumidor (A) escreve um teste que declara o que espera do provedor: "para `GET /faturas/123`, espero status 200 e os campos `id`, `valor` (número) e `status` (texto)". Esse teste roda contra um mock gerado pela ferramenta e produz um **contrato** (um arquivo JSON, no caso do Pact).
2. O contrato é publicado num local compartilhado (o Pact Broker, por exemplo).
3. O build do provedor (B) baixa os contratos de todos os seus consumidores e verifica, com a **aplicação real**, que continua cumprindo cada um.
4. Se B remover um campo que algum consumidor usa, **o build do próprio B quebra**, antes de chegar a qualquer ambiente.

O ponto central: o contrato descreve só o que o consumidor **realmente usa**, não a API inteira. Se ninguém usa o campo `observacao`, o provedor pode removê-lo sem quebrar contrato nenhum.

## Um exemplo mínimo com Pact

No consumidor (o serviço de notificações), o teste declara a interação esperada e o Pact sobe um servidor falso que responde exatamente isso. O cliente real do consumidor é exercitado contra esse servidor (aqui, um `HttpClient` simples), e, se o teste passa, o Pact grava o contrato em `target/pacts/notificacoes-faturas.json`:

```java
@PactConsumerTest
@PactTestFor(providerName = "faturas", pactVersion = PactSpecVersion.V4)
class FaturasClientPactTest {

    @Pact(consumer = "notificacoes")
    V4Pact fatura_existente(PactDslWithProvider builder) {
        var corpo = new PactDslJsonBody()
            .integerType("id", 123)            // matchers de tipo: o valor exato não importa
            .decimalType("valor", 100.0)
            .stringType("status", "ABERTA");
        return builder
            .given("a fatura 123 existe")      // provider state: o que o provedor precisa preparar
            .uponReceiving("consulta de uma fatura")
                .path("/faturas/123").method("GET")
            .willRespondWith().status(200).body(corpo)
            .toPact(V4Pact.class);
    }

    @Test
    void le_a_fatura(MockServer mockServer) throws Exception {
        var resposta = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create(mockServer.getUrl() + "/faturas/123")).build(),
            HttpResponse.BodyHandlers.ofString());

        assertThat(resposta.statusCode()).isEqualTo(200);   // na prática: use o cliente real e verifique o objeto lido
    }
}
```

No provedor (o serviço de faturas), um teste lê os contratos, sobe a aplicação de verdade e **reproduz cada interação** contra ela. O `@State` prepara os dados que o `given(...)` do consumidor prometeu:

```java
@Provider("faturas")
@PactFolder("pacts")                      // ou @PactBroker, para buscar os contratos no broker
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FaturasProviderPactIT {

    @LocalServerPort int porta;

    @BeforeEach
    void alvo(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", porta));
    }

    @State("a fatura 123 existe")
    void faturaExiste() {
        // grava a fatura 123 no banco de teste
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verificaContrato(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
```

Se alguém renomear `valor` para `montante` no provedor, o `verifyInteraction()` falha e o build do provedor quebra. Dois recursos tornam isso viável no dia a dia: os **provider states** (o `given`/`@State`, que evitam que o teste dependa de dados já existentes) e os **pending pacts** e **WIP pacts** do Pact Broker, que impedem que um contrato novo e ainda não verificado quebre o build do provedor antes da hora.

## Pact ou Stubborn Contract (ex-Spring Cloud Contract)

| | Pact | Spring Cloud Contract / Stubborn Contract |
| --- | --- | --- |
| Quem escreve o contrato | O consumidor, em código de teste | Normalmente o provedor, em Groovy, YAML ou DSL Java/Kotlin |
| Linguagens | Muitas (Java, JavaScript, Go, .NET...) | Foco em JVM e Spring |
| Infraestrutura | Pact Broker (ou PactFlow) | Stubs publicados como artefatos Maven |
| Verificação antes do deploy | `can-i-deploy` consulta o broker | Manual ou pelo pipeline |

O Pact é mais adequado quando consumidores e provedores são de times ou linguagens diferentes, porque o consumidor expressa as suas necessidades. O Spring Cloud Contract encaixa bem quando um único time cuida dos dois lados em Spring.

**Atenção ao estado do Spring Cloud Contract.** Segundo o projeto Stubborn Contract (`stubborn.sh`), o Spring Cloud Contract está saindo das release trains do Spring Cloud, e a continuação oficial é o **Stubborn Contract** (coordenadas `sh.stubborn`, linha 0.2.x em nov/2026, compatível com o Spring Boot 4.1). Os contratos existentes continuam funcionando sem mudanças. Num projeto novo, adote a continuação; num projeto existente, planeje a migração e confira a situação na documentação do Spring Cloud e do Stubborn Contract.

**Versões.** Pact JVM 4.7.x (a 4.7.7 em nov/2026): o teste de consumidor acima foi executado com JUnit 6.1.3. Para o provedor com Spring 7 e Spring Boot 4 existe também o módulo `au.com.dius.pact.provider:spring7`. Dependências do exemplo: `au.com.dius.pact.consumer:junit5` e `au.com.dius.pact.provider:junit5`, na mesma versão, com escopo `test`.

## Contratos para eventos

Contratos também se aplicam a mensagens assíncronas: o formato dos eventos publicados no Kafka. O consumidor declara quais campos do evento usa; o provedor verifica que os eventos que publica atendem. Junto com o Schema Registry (aula 9.8), que garante a compatibilidade do schema, isso evita a quebra mais comum em sistemas orientados a eventos: um evento que muda de formato e derruba consumidores silenciosamente.

## O que o teste de contrato não substitui

- Ele verifica o **formato** das interações, não o comportamento completo do provedor. "O campo `status` é texto" está no contrato; "uma fatura paga tem status `PAGA`" fica nos testes do próprio provedor.
- Ele não verifica rede, configuração ou segurança entre os ambientes. Alguns poucos testes ponta a ponta continuam úteis.
- Contratos com dados muito específicos ("o valor é exatamente 100.00") ficam frágeis. Use matchers de tipo e formato sempre que possível.

## Quando não usar, e alternativas mais simples

Contrato tem custo (broker, pipelines, conversa entre times). Normalmente **não vale** quando:

- há um monólito ou um único módulo: não existe fronteira entre serviços, e um teste de integração comum já cobre;
- o mesmo time é dono do consumidor e do provedor e os faz evoluir juntos, no mesmo repositório: um teste de integração entre os dois resolve;
- a API é pública, com muitos consumidores que você não conhece: não dá para pedir que cada um publique um contrato. Aqui o caminho é uma especificação **OpenAPI** versionada e uma verificação de *breaking changes* no pipeline (ferramentas como o `oasdiff` comparam a especificação nova com a publicada e falham se algo foi removido ou mudou de tipo).

Quando o provedor já tem OpenAPI, os **contratos bidirecionais** (um recurso do PactFlow, o serviço comercial do Pact) fazem a ponte: o provedor publica a especificação e os resultados dos seus próprios testes, o consumidor publica o contrato, e o PactFlow verifica se um cabe no outro, sem o provedor rodar os contratos dos consumidores.

## Benefícios além de evitar quebras

Os contratos mostram, para cada provedor, quem usa o quê, o que ajuda a decidir o que pode ser removido ou mudado numa API (aula 8.6). E a verificação `can-i-deploy` permite deploys independentes com segurança: antes de publicar uma versão, o pipeline pergunta ao broker se ela é compatível com as versões dos consumidores que estão em produção.

**Exercício:** o projeto integrador começa como um único serviço de faturas (a divisão em serviços vem na fase 2), então faça o exercício em duas etapas. Agora: trate o serviço de faturas como provedor e escreva um contrato Pact para um consumidor imaginário que só lê `GET /faturas/{id}` (como o do exemplo), verificando o provedor com `@State`. Mude o nome de um campo no provedor e veja o build dele falhar. Depois que o projeto for dividido, repita entre o serviço de notificações (consumidor) e o de faturas (provedor), incluindo um contrato para o evento publicado no Kafka.

- [ ] Sei explicar consumer-driven contracts e o fluxo completo
- [ ] Sei escolher entre Pact e Spring Cloud Contract (Stubborn Contract) e conheço o estado atual do segundo
- [ ] Sei configurar um contrato entre dois serviços, com consumidor, verificação do provedor e provider states
- [ ] Sei aplicar contratos também a eventos
- [ ] Sei o que o teste de contrato não substitui
- [ ] Sei quando não usar contratos e qual alternativa adotar (OpenAPI com verificação de breaking changes)

**Versões verificadas em nov/2026:** Java 25, JUnit 6.1, Spring Boot 4.1, Pact JVM 4.7.7, Stubborn Contract 0.2.x (continuação do Spring Cloud Contract)

---

[← 5.5 Testes de integração com Testcontainers](05-testes-de-integracao-com-testcontainers.md) · [← Índice](README.md) · [5.7 Mutation testing →](07-mutation-testing.md)

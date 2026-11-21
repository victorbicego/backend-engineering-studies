# 5.6 Testes de contrato

Quando o serviço A consome a API do serviço B, cada um pode ter ótimos testes e, mesmo assim, os dois quebrarem juntos em produção: o B renomeou um campo que o A usava, ou passou a devolver `null` onde antes havia um valor. Os testes do A usam um mock do B (que continua com o formato antigo); os testes do B não sabem que o A existe. Testes ponta a ponta pegariam isso, mas são lentos, frágeis e exigem os dois serviços rodando juntos num ambiente compartilhado.

## Consumer-driven contracts

Os **testes de contrato orientados ao consumidor** resolvem de forma mais barata:

1. O consumidor (A) escreve um teste que declara o que espera do provedor: "para `GET /faturas/123`, espero status 200 e os campos `id`, `valor` (número) e `status` (texto)". Esse teste roda contra um mock gerado pela ferramenta e produz um **contrato** (um arquivo JSON, no caso do Pact).
2. O contrato é publicado num local compartilhado (o Pact Broker, por exemplo).
3. O build do provedor (B) baixa os contratos de todos os seus consumidores e verifica, com a **aplicação real**, que continua cumprindo cada um.
4. Se B remover um campo que algum consumidor usa, **o build do próprio B quebra**, antes de chegar a qualquer ambiente.

O ponto central: o contrato descreve só o que o consumidor **realmente usa**, não a API inteira. Se ninguém usa o campo `observacao`, o provedor pode removê-lo sem quebrar contrato nenhum.

## Pact ou Spring Cloud Contract

| | Pact | Spring Cloud Contract |
| --- | --- | --- |
| Quem escreve o contrato | O consumidor, em código de teste | Normalmente o provedor, em Groovy ou YAML |
| Linguagens | Muitas (Java, JavaScript, Go, .NET...) | Foco em JVM e Spring |
| Infraestrutura | Pact Broker (ou PactFlow) | Stubs publicados como artefatos Maven |
| Verificação antes do deploy | `can-i-deploy` consulta o broker | Manual ou pelo pipeline |

O Pact é mais adequado quando consumidores e provedores são de times ou linguagens diferentes, porque o consumidor expressa as suas necessidades. O Spring Cloud Contract encaixa bem quando um único time cuida dos dois lados em Spring.

## Contratos para eventos

Contratos também se aplicam a mensagens assíncronas: o formato dos eventos publicados no Kafka. O consumidor declara quais campos do evento usa; o provedor verifica que os eventos que publica atendem. Junto com o Schema Registry (aula 9.8), que garante a compatibilidade do schema, isso evita a quebra mais comum em sistemas orientados a eventos: um evento que muda de formato e derruba consumidores silenciosamente.

## O que o teste de contrato não substitui

- Ele verifica o **formato** das interações, não o comportamento completo do provedor. "O campo `status` é texto" está no contrato; "uma fatura paga tem status `PAGA`" fica nos testes do próprio provedor.
- Ele não verifica rede, configuração ou segurança entre os ambientes. Alguns poucos testes ponta a ponta continuam úteis.
- Contratos com dados muito específicos ("o valor é exatamente 100.00") ficam frágeis. Use matchers de tipo e formato sempre que possível.

## Benefícios além de evitar quebras

Os contratos mostram, para cada provedor, quem usa o quê, o que ajuda a decidir o que pode ser removido ou mudado numa API (aula 8.6). E a verificação `can-i-deploy` permite deploys independentes com segurança: antes de publicar uma versão, o pipeline pergunta ao broker se ela é compatível com as versões dos consumidores que estão em produção.

**Exercício:** no projeto integrador, crie um contrato com Pact entre o serviço de notificações (consumidor) e o de faturas (provedor). Mude o nome de um campo no provedor e veja o build dele falhar.

- [ ] Sei explicar consumer-driven contracts e o fluxo completo
- [ ] Sei escolher entre Pact e Spring Cloud Contract
- [ ] Sei configurar um contrato entre dois serviços
- [ ] Sei aplicar contratos também a eventos
- [ ] Sei o que o teste de contrato não substitui

---

[← 5.5 Testes de integração com Testcontainers](05-testes-de-integracao-com-testcontainers.md) · [← Índice](README.md) · [5.7 Mutation testing →](07-mutation-testing.md)

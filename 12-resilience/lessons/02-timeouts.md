# 12.2 Timeouts

Toda chamada de rede precisa de dois timeouts: o **de conexão** (quanto esperar para estabelecer a conexão; normalmente curto, de 1 a 2 segundos, porque conectar costuma ser rápido ou impossível) e o **de leitura** (quanto esperar pela resposta, depois de conectado).

Como escolher o valor de leitura: comece pelos dados. Um pouco acima do p99 da dependência em condições normais, e sempre dentro do tempo que **quem te chama** está disposto a esperar. Um timeout de 30 segundos numa chamada que normalmente leva 100 ms é praticamente o mesmo que não ter timeout.

**Por que um pouco acima do p99, e não do p50?** Abaixo do p99, você cancela uma fração relevante de chamadas que dariam certo. Muito acima, o timeout perde o propósito de liberar recursos. O p99 (ou p99,9) em condições normais marca a fronteira entre "lento, mas normal" e "algo está errado". E reavalie periodicamente: se a dependência ficou mais rápida, o timeout pode cair.

**Timeout e chamadas não idempotentes:** um timeout não cancela o trabalho do outro lado. O servidor pode ter processado a requisição. Um timeout numa cobrança deixa o estado desconhecido (aula 10.2), e o código que trata o timeout precisa saber disso (aula 8.8).

Pense em **orçamento de tempo** (deadline) de ponta a ponta: se a requisição do usuário tem 2 segundos no total e você já gastou 1,5 s, a próxima chamada tem no máximo 0,5 s. Não faz sentido esperar mais por um resultado que ninguém vai receber. Em sistemas maiores, o deadline restante é propagado entre serviços (o gRPC faz isso nativamente).

Os timeouts também precisam ser coerentes ao longo da cadeia: se o gateway desiste depois de 5 segundos, não adianta o serviço A esperar 10 segundos pelo serviço B. Cada camada interna deve ter um timeout **menor** que a camada que a chama, senão continua trabalhando para alguém que já desistiu.

Clientes HTTP, drivers e SDKs frequentemente têm padrões infinitos ou muito altos. Configure tudo explicitamente:

```java
var httpClient = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(1))      // timeout de conexão
    .build();
var factory = new JdkClientHttpRequestFactory(httpClient);
factory.setReadTimeout(Duration.ofMillis(800)); // no cliente JDK: limite de requisição até a resposta chegar

RestClient cliente = RestClient.builder()
    .requestFactory(factory)
    .baseUrl("https://provedor.exemplo")
    .build();
```

**Atenção: "timeout de leitura" não significa a mesma coisa em todo cliente.** No cliente HTTP do JDK, o `setReadTimeout` acima vira o `HttpRequest.timeout`: um limite para a resposta chegar (segundo o Javadoc, "se a resposta não for recebida dentro do tempo"), ou seja, um timeout de **requisição**, não de leitura de socket. Já no Apache HttpClient 5, no Reactor Netty e no OkHttp, o timeout de leitura vale para a espera por **cada** pedaço de dados no socket, e uma resposta que chega aos poucos nunca o estoura. Leia a documentação do cliente que você usa, e, para o corpo da resposta (principalmente com streaming), confirme se o timeout o cobre ou se é preciso um limite total à parte.

No Spring Boot 4, o jeito idiomático é por propriedades, sem montar a fábrica à mão: `spring.http.clients.connect-timeout` e `spring.http.clients.read-timeout` valem para os clientes autoconfigurados, e, segundo a documentação do Boot 4, os clientes declarativos (`@HttpExchange`) podem ter valores por grupo em `spring.http.serviceclient.<grupo>.*`. O Boot aplica as propriedades ao cliente HTTP que estiver no classpath, e a semântica de cada uma segue a do cliente escolhido.

Não esqueça os outros lugares onde se espera: obter uma conexão do pool do banco (`connection-timeout` do Hikari, que por padrão é de **30 segundos**: na prática, um "infinito disfarçado"), consultas lentas (`statement_timeout` do PostgreSQL ou `jakarta.persistence.query.timeout`), resolução de DNS e handshake TLS (que contam no tempo total e nem sempre têm timeout próprio), chamadas ao Redis, produção de mensagens no Kafka (`delivery.timeout.ms`) e locks (`tryLock` com tempo).

**E o timeout total da operação?** Um timeout de leitura de socket (como o do Apache ou do Netty) vale para cada pacote recebido, não para a resposta inteira: uma resposta que chega aos poucos (um byte a cada 700 ms) nunca estoura um timeout de leitura de 800 ms. Para um limite total, use um timeout de requisição (no `HttpClient` do JDK, `HttpRequest.timeout`, que é o que o exemplo acima configura) ou, em código assíncrono, um `TimeLimiter` (aula 12.8); para código bloqueante, o timeout do próprio cliente costuma ser a opção mais simples.

**Exercício:** liste todas as chamadas externas de um serviço do seu trabalho (HTTP, banco, cache, mensageria) com o timeout atual de cada uma, incluindo os padrões das bibliotecas. É bem provável que algumas não tenham nenhum. Defina valores com base no p99 e configure.

- [ ] Toda chamada externa dos meus serviços tem timeout explícito
- [ ] Sei escolher valores com base no p99 e no orçamento total
- [ ] Lembro dos timeouts de pool, consulta, cache e mensageria
- [ ] Mantenho timeouts internos menores que os das camadas que me chamam
- [ ] Sei a diferença entre timeout de leitura, timeout de requisição e timeout total, e o que cada cliente realmente implementa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-27 — Timeouts on every remote call](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-27-timeouts-on-every-remote-call.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1, Spring Framework 7.1

---

[← 12.1 Falhas em cascata](01-falhas-em-cascata.md) · [← Índice](README.md) · [12.3 Retries →](03-retries.md)

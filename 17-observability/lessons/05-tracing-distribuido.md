# 17.5 Tracing distribuído

Um **trace** acompanha uma requisição por todos os serviços e componentes que ela atravessa. Ele é formado por **spans**: cada span representa uma operação (uma requisição HTTP recebida, uma chamada a outro serviço, uma consulta ao banco, a publicação de uma mensagem), com início, duração, atributos (endpoint, status, credor) e uma referência ao span pai. Visualizado, o trace mostra exatamente onde o tempo foi gasto:

```text
POST /acordos                                           [================== 820 ms ==================]
  ├─ SELECT divida (PostgreSQL)                          [== 15 ms ==]
  ├─ GET /devedores/42 (serviço de clientes)                [==== 60 ms ====]
  ├─ POST /mandatos (provedor de pagamento)                        [=============== 690 ms ===============]
  └─ publish acordo-criado (Kafka)                                                                    [5 ms]
```

O contexto (o ID do trace e do span atual) viaja entre serviços no header **`traceparent`** (padrão W3C Trace Context) em chamadas HTTP, e em headers das mensagens no Kafka, para que o consumidor continue o mesmo trace.

Se um único serviço da cadeia não propagar o header (um cliente HTTP sem instrumentação, um proxy que remove headers, uma fila que não carrega metadados), o trace se parte em dois e perde a utilidade. Por isso, padronize a instrumentação na empresa e verifique a propagação em todas as fronteiras: HTTP, mensageria, jobs agendados (que iniciam traces novos) e chamadas assíncronas dentro do mesmo serviço.

**Traces através do Kafka são diferentes.** Uma mensagem pode ser consumida minutos depois e por vários consumidores. Normalmente, o consumo vira um trace ligado ao do produtor por um *link* (em vez de um span filho), para que um trace não fique "aberto" por horas.

O **OpenTelemetry** é o padrão aberto para gerar e enviar traces, métricas e logs, apoiado por todos os grandes fornecedores. Em Java, o **agente** (`-javaagent:opentelemetry-javaagent.jar`) instrumenta automaticamente Spring MVC, JDBC, clientes HTTP, Kafka, Redis e muito mais, sem mudar o código. Alternativamente, o Spring Boot oferece o Micrometer Tracing com exportação via OpenTelemetry. O **Collector** recebe a telemetria das aplicações, processa (filtra, amostra, enriquece) e envia para o backend: Jaeger, Grafana Tempo, ou um fornecedor como Datadog ou Honeycomb.

Agente ou biblioteca? O **agente** instrumenta mais coisas automaticamente, mas adiciona tempo de inicialização e não funciona em native images. A instrumentação pela **aplicação** (Micrometer Tracing, ou o starter de OpenTelemetry do Spring Boot 4) é mais leve e explícita, e cobre bem o que o Spring já instrumenta. Para a maioria dos serviços Spring, qualquer uma das duas atende; escolha uma e padronize na empresa.

Guardar todos os traces é caro, por isso se usa **amostragem**. A amostragem no início (head sampling: "guardar 10% das requisições") é simples, mas descarta justamente traces raros e importantes. A **amostragem na cauda** (tail sampling, feita no Collector depois que o trace termina) permite guardar **todos** os traces com erro ou lentos e só uma fração dos normais.

**O custo do tail sampling:** o Collector precisa guardar em memória todos os spans de cada trace até decidir, e todos os spans de um trace precisam chegar à mesma instância do Collector (o que exige balancear por `trace_id`). É mais trabalho de operação, compensado por guardar exatamente os traces que você vai querer ver.

Spans manuais ajudam em trechos importantes da lógica de negócio:

```java
@WithSpan("calcular-encargos")             // anotação do OpenTelemetry
Dinheiro calcularEncargos(@SpanAttribute("divida.id") String dividaId) { ... }
```

**Exercício:** instrumente os serviços do projeto integrador com o agente do OpenTelemetry, enviando para o Tempo. Siga um trace de criação de acordo que passa por HTTP e Kafka, e encontre a operação mais lenta. Depois configure tail sampling no Collector para guardar todos os traces com erro.

- [ ] Sei o que são traces, spans e propagação de contexto
- [ ] Sei instrumentar uma aplicação com o agente do OpenTelemetry
- [ ] Sei por que e como usar tail sampling
- [ ] Verifico a propagação do contexto em todas as fronteiras, inclusive mensageria

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-24 — Distributed tracing across HTTP and Kafka](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-24-distributed-tracing-across-http-and-kafka.md)

---

[← 17.4 RED, USE e os quatro sinais de ouro](04-red-use-e-os-quatro-sinais-de-ouro.md) · [← Índice](README.md) · [17.6 Correlação →](06-correlacao.md)

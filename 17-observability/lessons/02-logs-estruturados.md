# 17.2 Logs estruturados

Logs em texto livre são fáceis de escrever e difíceis de usar: para encontrar "todos os erros do credor 42 na última hora", é preciso adivinhar como cada mensagem foi escrita. **Logs estruturados**, em JSON, têm campos que podem ser filtrados e agregados:

```json
{"@timestamp":"2026-10-07T14:03:11.204Z","log":{"level":"WARN","logger":"dev.cobranca.PagamentoService"},
 "process":{"pid":1,"thread":{"name":"http-nio-8080-exec-3"}},
 "service":{"name":"cobranca","version":"3f9a2c1"},
 "message":"Pagamento recusado pelo provedor",
 "traceId":"4bf92f3577b34da6a3ce929d0e0e4736","spanId":"00f067aa0ba902b7",
 "credor_id":"42","acordo_id":"981","motivo":"saldo_insuficiente","provedor":"sepa-x",
 "ecs":{"version":"8.11"}}
```

Este exemplo ilustra o formato **ECS** (Elastic Common Schema) do Spring Boot, com as chaves aninhadas (`log.level`, `service.name`) que o formato define. No Spring Boot 3.4 ou superior (vale para o 4.x do projeto), `logging.structured.format.console=ecs` (ou `logstash`) ativa o formato estruturado sem bibliotecas extras, e o `service.name` e o `service.version` vêm de `spring.application.name` e `spring.application.version` (ou de `logging.structured.ecs.service.name/version`). **Todo par do MDC e todo `addKeyValue` entram no JSON** como campos próprios. O Micrometer Tracing coloca o contexto do trace no MDC com as chaves `traceId` e `spanId` (por isso elas aparecem assim; o agente do OpenTelemetry, por outro lado, usa `trace_id` e `span_id`). Cada formato tem as suas chaves (o `logstash`, por exemplo, usa `level` e `logger_name`), então confira a saída real do seu serviço antes de escrever consultas.

```java
// Num filtro ou interceptor: contexto que aparece em todos os logs da requisição
try (var ignored = MDC.putCloseable("credor_id", credorId)) {
    chain.doFilter(request, response);
}

// Prefira campos estruturados a texto interpolado
log.atWarn()
   .addKeyValue("motivo", resposta.motivo())
   .addKeyValue("provedor", provedor.nome())
   .log("Pagamento recusado pelo provedor");
```

Num log de texto comum (sem formato estruturado), os pares do `addKeyValue` não aparecem na linha, a não ser que o pattern use `%kvp`; é mais um motivo para usar o formato JSON.

**Níveis**, usados de forma consistente:

| Nível | Quando | Exemplo |
| --- | --- | --- |
| ERROR | Algo falhou e alguém provavelmente precisa agir | Não foi possível gravar o pagamento depois das tentativas |
| WARN | Algo inesperado, mas tratado | Provedor lento, usando o fallback |
| INFO | Eventos de negócio e de ciclo de vida relevantes | Acordo criado; aplicação iniciada na versão X |
| DEBUG | Detalhes para investigação; desligado em produção e ligado sob demanda (endpoint `/actuator/loggers`) | Payload da resposta do provedor |

Regras importantes: **nunca** registre dados pessoais completos, documentos, IBAN, dados de cartão, tokens ou senhas (mascare ou omita); registre o erro **uma vez**, onde ele é tratado, com a exceção completa; e lembre que logs custam caro em volume: não registre cada item de um laço com milhões de iterações.

**Por que registrar o erro uma vez só?** Quando cada camada captura, registra e relança a exceção, um único erro aparece cinco vezes no log, com a stack trace inteira em cada uma. Isso multiplica o volume e confunde a investigação ("foram cinco erros?"). Registre onde o erro é **tratado** (no `@RestControllerAdvice`, no tratador de erros do consumidor); nas outras camadas, deixe a exceção subir, ou embrulhe-a com contexto (`throw new FalhaAoRegistrarPagamento(id, e)`) sem registrar.

**E o MDC com virtual threads ou código assíncrono?** O MDC é guardado por thread (`ThreadLocal`). Ao passar trabalho para outro executor (`@Async`, `CompletableFuture`), o contexto não vai junto, a menos que seja propagado. Há duas peças. O contexto do trace (`traceId`/`spanId`) é propagado pela biblioteca Micrometer Context Propagation: no executor do Spring, com o `ContextPropagatingTaskDecorator` (Spring Framework 6.2+; o Spring Boot o configura no executor padrão quando a biblioteca está no classpath, confira na sua versão); no Reactor, com `Hooks.enableAutomaticContextPropagation()`; à mão, com `ContextSnapshot.captureAll()`. Para os seus próprios pares do MDC (como `credor_id`), um `TaskDecorator` simples que copia o mapa resolve:

```java
TaskDecorator copiaMdc = tarefa -> {
    var contexto = MDC.getCopyOfContextMap();          // capturado na thread que submete
    return () -> {
        var anterior = MDC.getCopyOfContextMap();
        if (contexto != null) MDC.setContextMap(contexto); else MDC.clear();
        try {
            tarefa.run();
        } finally {
            if (anterior != null) MDC.setContextMap(anterior); else MDC.clear();
        }
    };
};
// executor.setTaskDecorator(copiaMdc);   // num ThreadPoolTaskExecutor
```

Com virtual threads criadas por requisição, cada uma tem o seu MDC, como com threads comuns.

**Quanto custa um log?** Cada linha é serializada, enviada pela rede, indexada e guardada. Um serviço com 1.000 requisições por segundo e 10 linhas por requisição gera quase um bilhão de linhas por dia. Logs de INFO em todo método de todo request são um dos maiores itens na conta de observabilidade. Registre eventos significativos, e use métricas para contar e traces para medir tempo.

Duas consultas **LogQL** de partida (o seletor `{app="cobranca"}` depende de como a coleta rotula os logs; o `| json` transforma os campos em rótulos, com `log.level` virando `log_level`):

```logql
# Erros do credor 42 (o intervalo, "última hora", vem do seletor de tempo do Grafana)
{app="cobranca"} | json | credor_id="42" | log_level="ERROR"

# Pagamentos recusados na última hora, por motivo
sum by (motivo) (count_over_time({app="cobranca"} | json | message="Pagamento recusado pelo provedor" [1h]))
```

**Exercício:** configure logs JSON com `traceId`, `credor_id` e a versão da aplicação num serviço do projeto integrador. Envie-os ao Loki e escreva consultas em **LogQL** para "erros do credor 42 na última hora" e "contagem de pagamentos recusados por motivo". Depois procure no código do seu trabalho logs que possam conter dados pessoais.

- [ ] Configuro logs em JSON com `traceId` e contexto de negócio
- [ ] Uso os níveis de log de forma consistente
- [ ] Não registro dados pessoais nem segredos
- [ ] Registro cada erro uma única vez, onde ele é tratado
- [ ] Sei propagar o MDC para código assíncrono
- [ ] Sei escrever consultas básicas em LogQL

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-21 — Structured JSON logs without personal data](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-21-structured-json-logs-without-personal-data.md)

**Versões verificadas em nov/2026:** Spring Boot 4.1 (logs estruturados desde o 3.4), Micrometer Tracing, Grafana Loki (LogQL)

---

[← 17.1 Monitoramento versus observabilidade](01-monitoramento-versus-observabilidade.md) · [← Índice](README.md) · [17.3 Métricas →](03-metricas.md)

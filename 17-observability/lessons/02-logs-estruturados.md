# 17.2 Logs estruturados

Logs em texto livre são fáceis de escrever e difíceis de usar: para encontrar "todos os erros do credor 42 na última hora", é preciso adivinhar como cada mensagem foi escrita. **Logs estruturados**, em JSON, têm campos que podem ser filtrados e agregados:

```json
{"timestamp":"2026-10-07T14:03:11.204Z","level":"WARN","service":"cobranca","version":"3f9a2c1",
 "trace_id":"4bf92f3577b34da6a3ce929d0e0e4736","span_id":"00f067aa0ba902b7",
 "credor_id":"42","acordo_id":"981","canal":"app",
 "message":"Pagamento recusado pelo provedor","motivo":"saldo_insuficiente","provedor":"sepa-x"}
```

No Spring Boot 3.4+, `logging.structured.format.console=ecs` (ou `logstash`) ativa o formato estruturado sem bibliotecas extras. O **MDC** adiciona contexto a todos os logs de uma requisição, e o agente do OpenTelemetry ou o Micrometer Tracing adicionam o `trace_id` automaticamente:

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

**Níveis**, usados de forma consistente:

| Nível | Quando | Exemplo |
| --- | --- | --- |
| ERROR | Algo falhou e alguém provavelmente precisa agir | Não foi possível gravar o pagamento depois das tentativas |
| WARN | Algo inesperado, mas tratado | Provedor lento, usando o fallback |
| INFO | Eventos de negócio e de ciclo de vida relevantes | Acordo criado; aplicação iniciada na versão X |
| DEBUG | Detalhes para investigação; desligado em produção e ligado sob demanda (endpoint `/actuator/loggers`) | Payload da resposta do provedor |

Regras importantes: **nunca** registre dados pessoais completos, documentos, IBAN, dados de cartão, tokens ou senhas (mascare ou omita); registre o erro **uma vez**, onde ele é tratado, com a exceção completa; e lembre que logs custam caro em volume: não registre cada item de um laço com milhões de iterações.

**Por que registrar o erro uma vez só?** Quando cada camada captura, registra e relança a exceção, um único erro aparece cinco vezes no log, com a stack trace inteira em cada uma. Isso multiplica o volume e confunde a investigação ("foram cinco erros?"). Registre onde o erro é **tratado** (no `@RestControllerAdvice`, no tratador de erros do consumidor); nas outras camadas, deixe a exceção subir, ou embrulhe-a com contexto (`throw new FalhaAoRegistrarPagamento(id, e)`) sem registrar.

**E o MDC com virtual threads ou código assíncrono?** O MDC é guardado por thread (`ThreadLocal`). Ao passar trabalho para outro executor (`@Async`, `CompletableFuture`), o contexto não vai junto, a menos que seja propagado (o Micrometer Context Propagation faz isso com o Spring). Com virtual threads criadas por requisição, cada uma tem o seu MDC, como com threads comuns.

**Quanto custa um log?** Cada linha é serializada, enviada pela rede, indexada e guardada. Um serviço com 1.000 requisições por segundo e 10 linhas por requisição gera quase um bilhão de linhas por dia. Logs de INFO em todo método de todo request são um dos maiores itens na conta de observabilidade. Registre eventos significativos, e use métricas para contar e traces para medir tempo.

**Exercício:** configure logs JSON com `trace_id`, `credor_id` e a versão da aplicação num serviço do projeto integrador. Envie-os ao Loki e escreva consultas para "erros do credor 42 na última hora" e "contagem de pagamentos recusados por motivo". Depois procure no código do seu trabalho logs que possam conter dados pessoais.

- [ ] Configuro logs em JSON com trace\_id e contexto de negócio
- [ ] Uso os níveis de log de forma consistente
- [ ] Não registro dados pessoais nem segredos
- [ ] Registro cada erro uma única vez, onde ele é tratado
- [ ] Sei propagar o MDC para código assíncrono

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-21 — Structured JSON logs without personal data](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-21-structured-json-logs-without-personal-data.md)

---

[← 17.1 Monitoramento versus observabilidade](01-monitoramento-versus-observabilidade.md) · [← Índice](README.md) · [17.3 Métricas →](03-metricas.md)

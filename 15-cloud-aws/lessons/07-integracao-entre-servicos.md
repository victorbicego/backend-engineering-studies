# 15.7 Integração entre serviços

**SQS** é a fila gerenciada da AWS.

|  | Standard | FIFO |
| --- | --- | --- |
| Entrega | Pelo menos uma vez (pode duplicar) | Exatamente uma vez, dentro de uma janela de deduplicação |
| Ordem | Melhor esforço | Garantida por grupo de mensagens (`MessageGroupId`) |
| Vazão | Praticamente ilimitada | Limitada (maior com o modo de alta vazão) |

O **visibility timeout** esconde a mensagem dos outros consumidores enquanto ela é processada; se o consumidor não a apagar dentro desse tempo (porque falhou ou demorou), ela volta para a fila. Configure-o maior que o tempo máximo de processamento. Depois de N tentativas sem sucesso, a mensagem vai para uma **DLQ**. Use **long polling** (`WaitTimeSeconds` de até 20 s) para reduzir custo e latência.

Repare na diferença para o Kafka (aula 9.2): no SQS, cada mensagem é confirmada individualmente (apagada), e uma mensagem com problema não trava as outras. A semântica continua sendo pelo menos uma vez: se o processamento passar do visibility timeout, outra instância recebe a mesma mensagem enquanto a primeira ainda trabalha nela. Consumidores precisam ser idempotentes (aula 9.6), mesmo com FIFO, cuja deduplicação vale só por uma janela de 5 minutos e só para envios repetidos com o mesmo ID.

**SNS** publica uma mensagem para vários assinantes (fan-out). O padrão **SNS → várias filas SQS** é clássico: o serviço de pagamentos publica "pagamento registrado" num tópico SNS, e cada serviço interessado tem a sua própria fila assinando o tópico, com o seu próprio ritmo e a sua própria DLQ. Filtros de assinatura permitem que cada fila receba só os eventos que interessam.

**SNS + SQS ou Kafka?** SNS e SQS são totalmente gerenciados, baratos para volumes moderados e sem nada para operar; mas não guardam histórico para reprocessar e não garantem ordem por entidade (exceto com FIFO, com vazão limitada). O Kafka (ou o MSK, o Kafka gerenciado da AWS) é a escolha quando o histórico, a ordem por chave ou o volume importam (aula 9.2).

**EventBridge** é um barramento de eventos com regras de roteamento por conteúdo, integração com eventos de serviços da AWS e de parceiros SaaS, agendamentos (EventBridge Scheduler) e arquivamento com replay.

**Step Functions** orquestra fluxos com estados, retries, timeouts, paralelismo e tratamento de erro, de forma visual: uma forma pronta de implementar sagas (tópico 9).

```java
// Spring Cloud AWS
@SqsListener(value = "cobranca-notificacoes", maxConcurrentMessages = "10")
void processar(NotificacaoCobranca msg) {
    notificador.enviar(msg);      // se lançar exceção, a mensagem volta após o visibility timeout
}
```

**Exercício:** implemente o fan-out de "pagamento registrado" com um tópico SNS e duas filas SQS (faturas e notificações), cada uma com DLQ e um filtro de assinatura. Faça o consumidor de notificações falhar sempre para uma mensagem específica e acompanhe-a até a DLQ.

- [ ] Sei quando usar SQS standard ou FIFO
- [ ] Sei configurar visibility timeout, long polling e DLQ
- [ ] Sei montar o padrão SNS para várias filas SQS e quando usar EventBridge ou Step Functions
- [ ] Sei por que consumidores SQS precisam ser idempotentes mesmo com FIFO

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-13 — Monthly creditor report with SQS and Lambda](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-13-monthly-creditor-report-with-sqs-and-lambda.md)

---

[← 15.6 Bancos gerenciados](06-bancos-gerenciados.md) · [← Índice](README.md) · [15.8 Borda e entrada de tráfego →](08-borda-e-entrada-de-trafego.md)

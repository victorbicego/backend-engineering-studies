# 15.7 Integração entre serviços

**SQS** é a fila gerenciada da AWS.

|  | Standard | FIFO |
| --- | --- | --- |
| Entrega | Pelo menos uma vez (pode duplicar) | Exatamente uma vez, dentro de uma janela de deduplicação de 5 minutos |
| Ordem | Melhor esforço | Garantida por grupo de mensagens (`MessageGroupId`) |
| Vazão | Quase ilimitada | 300 chamadas por segundo por ação e por partição (3.000 mensagens por segundo com lotes de 10); o **modo de alta vazão** sobe muito o limite (em Frankfurt, até 19.000 chamadas por segundo por ação, ou 190.000 mensagens por segundo com lotes) |

Limites e padrões do SQS (verificado em nov/2026 na documentação de cotas; confira antes de projetar):

| Item | Valor |
| --- | --- |
| Tamanho da mensagem | até **1 MiB** (era 256 KiB até pouco tempo atrás; acima disso, use a Extended Client Library, que guarda o corpo no S3) |
| Retenção | padrão de 4 dias; de 1 minuto a 14 dias |
| Visibility timeout | padrão de 30 s; de 0 a 12 horas |
| Long polling | `WaitTimeSeconds` de até 20 s |
| Mensagens por lote (envio, recebimento, exclusão) | até 10 |

O **visibility timeout** esconde a mensagem dos outros consumidores enquanto ela é processada; se o consumidor não a apagar dentro desse tempo (porque falhou ou demorou), ela volta para a fila. Configure-o maior que o tempo máximo de processamento. Depois de N tentativas sem sucesso (`maxReceiveCount`), a mensagem vai para uma **DLQ**. Use **long polling** para reduzir custo e latência.

Repare na diferença para o Kafka (aula 9.2): no SQS, cada mensagem é confirmada individualmente (apagada), e uma mensagem com problema não trava as outras. A semântica continua sendo pelo menos uma vez: se o processamento passar do visibility timeout, outra instância recebe a mesma mensagem enquanto a primeira ainda trabalha nela. Consumidores precisam ser idempotentes (aula 9.6), mesmo com FIFO, cuja deduplicação vale só por uma janela de 5 minutos e só para envios repetidos com o mesmo ID.

**SNS** publica uma mensagem para vários assinantes (fan-out). O padrão **SNS → várias filas SQS** é clássico: o serviço de pagamentos publica "pagamento registrado" num tópico SNS, e cada serviço interessado tem a sua própria fila assinando o tópico, com o seu próprio ritmo e a sua própria DLQ. Filtros de assinatura permitem que cada fila receba só os eventos que interessam.

**SNS + SQS ou Kafka?** SNS e SQS são totalmente gerenciados, baratos para volumes moderados e sem nada para operar; mas o SNS standard não guarda histórico para reprocessar e não garante ordem por entidade (exceto com FIFO, com vazão limitada; os tópicos SNS FIFO e o EventBridge têm recursos de arquivamento e replay, que ajudam em reprocessamentos limitados). O Kafka (ou o MSK, o Kafka gerenciado da AWS, inclusive nas versões Serverless e Express) é a escolha quando o histórico, a ordem por chave ou o volume importam (aula 9.2). Entre os dois fica o **Kinesis Data Streams**: um log gerenciado, com ordem por shard, retenção configurável e replay, sem a operação do Kafka, mas com ecossistema menor e API própria. O **EventBridge Pipes** liga uma origem (SQS, Kinesis, DynamoDB Streams) a um destino, com filtro e enriquecimento, sem código de cola.

**EventBridge** é um barramento de eventos com regras de roteamento por conteúdo, integração com eventos de serviços da AWS e de parceiros SaaS, agendamentos (EventBridge Scheduler) e arquivamento com replay.

**Step Functions** orquestra fluxos com estados, retries, timeouts, paralelismo e tratamento de erro, de forma visual: uma forma pronta de implementar sagas (tópico 9).

```java
// Spring Cloud AWS 4.x (starter spring-cloud-aws-starter-sqs)
@SqsListener(value = "cobranca-notificacoes", maxConcurrentMessages = "10")
void processar(NotificacaoCobranca msg) {
    notificador.enviar(msg);      // se lançar exceção, a mensagem volta após o visibility timeout
}
```

Sobre a versão: o Spring Boot 4 exige a linha **4.x** do Spring Cloud AWS (em nov/2026, 4.2.x); a linha 3.x é para Spring Boot 3. A tabela de compatibilidade do projeto lista a linha 4.x com Spring Boot 4.0.x e Spring Framework 7: ao combinar com o Boot 4.1 do curso, confira a tabela e o BOM `spring-cloud-aws-dependencies` da versão que você usar. A anotação `@SqsListener` e o atributo `maxConcurrentMessages` são os mesmos nas duas linhas.

**SQS → Lambda.** Com o Lambda como consumidor, você não escreve o laço de polling: o **event source mapping** do Lambda consulta a fila, monta lotes e invoca a função. Pontos que importam:

- **Tamanho do lote:** o lote chega como uma lista de mensagens; uma falha lançada pela função devolve **o lote inteiro** à fila, e as mensagens já processadas serão reprocessadas.
- **Falha parcial de lote (`ReportBatchItemFailures`):** habilite essa opção no mapeamento e devolva só os IDs das mensagens que falharam; as demais são apagadas.
- **Visibility timeout da fila** deve ser maior que o timeout da função; a documentação do Lambda recomenda pelo menos **6 vezes** o timeout da função (mais o tempo de espera do lote), para as tentativas não colidirem.
- **Concorrência máxima** no mapeamento limita quantas instâncias do Lambda consomem a fila ao mesmo tempo, protegendo o banco e o limite de concorrência da conta.
- **DLQ na fila** (política de redrive com `maxReceiveCount`), **não** na função: a DLQ da função vale para invocações assíncronas, e o SQS invoca o Lambda de forma síncrona.
- Em fila **FIFO**, ao primeiro erro de um grupo, pare de processar as mensagens seguintes desse grupo (devolva-as como falha) para não quebrar a ordem.

```java
public class RelatorioCredorHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
    @Override
    public SQSBatchResponse handleRequest(SQSEvent evento, Context contexto) {
        var falhas = new ArrayList<SQSBatchResponse.BatchItemFailure>();
        for (var registro : evento.getRecords()) {
            try {
                gerarRelatorio(registro.getBody());      // idempotente (aula 9.6)
            } catch (Exception e) {
                falhas.add(new SQSBatchResponse.BatchItemFailure(registro.getMessageId()));
            }
        }
        return new SQSBatchResponse(falhas);
    }
}
```

**Exercício:** implemente o fan-out de "pagamento registrado" com um tópico SNS e duas filas SQS (faturas e notificações), cada uma com DLQ e um filtro de assinatura. Faça o consumidor de notificações falhar sempre para uma mensagem específica e acompanhe-a até a DLQ. Depois, consuma a fila de faturas com uma função Lambda (com falha parcial de lote e concorrência máxima) e confirme que só a mensagem com problema vai para a DLQ.

- [ ] Sei quando usar SQS standard ou FIFO e os limites principais (1 MiB por mensagem, retenção de 4 a 14 dias, visibility timeout)
- [ ] Sei configurar visibility timeout, long polling e DLQ
- [ ] Sei montar o padrão SNS para várias filas SQS e quando usar EventBridge, Step Functions, Kinesis ou Kafka
- [ ] Sei integrar SQS e Lambda (event source mapping, falha parcial de lote, visibility timeout, DLQ na fila)
- [ ] Sei por que consumidores SQS precisam ser idempotentes mesmo com FIFO

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-13 — Monthly creditor report with SQS and Lambda](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-13-monthly-creditor-report-with-sqs-and-lambda.md)

**Versões verificadas em nov/2026:** SQS com mensagens de até 1 MiB; Spring Cloud AWS 4.2 (linha 4.x, para Spring Boot 4 / Spring Framework 7; a tabela de compatibilidade do projeto lista Spring Boot 4.0.x, confira para o 4.1); AWS SDK for Java v2; `aws-lambda-java-events` 3.x (compilado com Java 25).

---

[← 15.6 Bancos gerenciados](06-bancos-gerenciados.md) · [← Índice](README.md) · [15.8 Borda e entrada de tráfego →](08-borda-e-entrada-de-trafego.md)

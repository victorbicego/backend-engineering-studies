# 9.7 Tratamento de falhas

Nem toda falha é igual, e tratá-las da mesma forma causa problemas:

- **Erros transitórios** (banco indisponível por alguns segundos, timeout de uma API): merecem **retry com backoff**.
- **Erros permanentes** (mensagem malformada, schema incompatível, regra de negócio violada, bug no consumidor): nunca vão dar certo. Repetir só desperdiça recursos e, no Kafka, **trava a partição inteira**, porque as mensagens seguintes da partição esperam a atual ser concluída. Essas são as **poison messages**.

Por que trava? Lembre que o consumidor só avança um offset por partição (aula 9.3): enquanto a mensagem 100 não é concluída, o offset não pode passar dela, e as mensagens 101 em diante (de todas as dívidas daquela partição, não só da dívida com problema) ficam esperando. Uma única mensagem ruim, com retry infinito, para o processamento de uma fração do sistema.

**Como saber se o erro é transitório?** Pela natureza da exceção: falhas de conexão, timeouts, `503`, deadlocks e erros de serialização do banco (aula 7.4) são transitórios; falhas de desserialização, validação e regra de negócio são permanentes. Na dúvida, trate como transitório com poucas tentativas: depois delas, a mensagem vai para o DLT de qualquer forma.

**E um bug no consumidor?** Um `NullPointerException` causado por um bug falha sempre, até a correção. Ele vai para o DLT, e depois do deploy da correção as mensagens são reprocessadas. Por isso o reprocessamento do DLT precisa existir antes do primeiro incidente.

## Retry e dead letter topic

O padrão é: algumas tentativas com backoff para erros transitórios e, depois disso (ou imediatamente, para erros permanentes), enviar a mensagem para um **dead letter topic** (DLT), com o motivo do erro nos headers, e seguir para a próxima.

```java
@Bean
DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
    var recoverer = new DeadLetterPublishingRecoverer(template);    // publica em <topico>.DLT
    var backOff = new ExponentialBackOff(500, 2.0);                  // 0,5 s, 1 s, 2 s, 4 s...
    backOff.setMaxElapsedTime(10_000);                               // desiste depois de cerca de 10 s
    var handler = new DefaultErrorHandler(recoverer, backOff);
    handler.addNotRetryableExceptions(SchemaInvalidoException.class, RegraNegocioException.class);  // direto para o DLT
    return handler;
}
```

Mensagens que nem conseguem ser desserializadas não chegam ao listener: configure o `ErrorHandlingDeserializer` como wrapper do desserializador real, para que a falha vire uma exceção tratável e a mensagem siga para o DLT, em vez de travar o consumidor em loop.

**E se o banco ficar fora por uma hora?** Com o retry acima, cada mensagem tenta por 10 segundos e vai para o DLT: depois de uma hora, o DLT tem milhares de mensagens que só falharam porque o banco estava fora. Para falhas que afetam **todas** as mensagens (uma dependência fora), é melhor **pausar** o consumo do que mandar tudo para o DLT: um circuit breaker (aula 12.4) que pausa o container do listener e retoma quando a dependência volta.

## Retry sem bloquear a partição

O retry bloqueante acima segura a partição durante as tentativas. Para atrasos longos sem bloquear, `@RetryableTopic` cria tópicos de retry intermediários (por exemplo, `pagamentos-retry-1m`, `pagamentos-retry-10m`) e move a mensagem para eles, liberando a partição principal, ao custo de perder a ordem para aquela mensagem.

Perder a ordem significa que, enquanto a mensagem 100 (dívida 17) espera no tópico de retry, a 105 (também da dívida 17) pode ser processada antes. Se a ordem por entidade importa, isso precisa ser tratado pela versão (aula 9.6), ou as mensagens seguintes da mesma entidade também precisam esperar (o que algumas implementações fazem guardando a entidade como "bloqueada" até a mensagem pendente ser resolvida).

## O DLT não é uma lixeira

**Monitore** o tamanho e gere alertas; investigue cada tipo de erro; e tenha um processo (uma ferramenta ou um job) para **reprocessar** as mensagens depois da correção.

Para o reprocessamento ser possível, a mensagem no DLT precisa ser a original (mesma chave, mesmo valor) com headers que explicam a falha: tópico, partição e offset de origem, exceção e mensagem de erro (o `DeadLetterPublishingRecoverer` adiciona esses headers). O reprocessamento republica no tópico original, e a idempotência do consumidor (aula 9.6) garante que nada seja aplicado duas vezes.

Cuidado com dados pessoais: mensagens no DLT ficam retidas como qualquer outra, e muitas vezes são inspecionadas por pessoas durante a investigação. Aplique a mesma retenção e os mesmos controles de acesso do tópico original.

**Exercício:** configure retry com backoff exponencial e DLT no consumidor de pagamentos. Envie uma mensagem malformada e outra que falha por indisponibilidade simulada do banco, e mostre que a primeira vai direto para o DLT, a segunda é processada após o banco voltar, e as mensagens seguintes não ficam travadas. Depois implemente um reprocessamento do DLT.

- [ ] Sei separar erros transitórios de permanentes
- [ ] Sei configurar retry e dead letter topic no Spring Kafka
- [ ] Tenho um processo para monitorar e reprocessar o DLT
- [ ] Sei tratar falhas de desserialização sem travar o consumidor
- [ ] Sei pausar o consumo quando uma dependência inteira está fora

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-17 — Retries, backoff and dead letter topics](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-17-retries-backoff-and-dead-letter-topics.md)

---

[← 9.6 Consumidores idempotentes](06-consumidores-idempotentes.md) · [← Índice](README.md) · [9.8 Design de eventos →](08-design-de-eventos.md)

# 9.4 Garantias de entrega

Todo sistema de mensagens oferece uma de três semânticas. A diferença entre elas está em **quando** o consumidor confirma que processou a mensagem, em relação ao processamento em si:

- **At-most-once (no máximo uma vez):** o consumidor faz commit antes de processar. Se falhar no meio, a mensagem se perde. Aceitável só para dados que podem ser perdidos (métricas aproximadas).
- **At-least-once (pelo menos uma vez):** o consumidor faz commit depois de processar. Se falhar no meio, a mensagem é processada de novo. É o padrão na prática.
- **Exactly-once (exatamente uma vez):** o Kafka oferece transações que garantem exatamente uma vez **dentro do Kafka**: ler de um tópico, processar e escrever em outro tópico, atomicamente (é o que o Kafka Streams usa). Mas assim que existe um efeito externo (gravar no banco, enviar um e-mail, chamar uma API), não há exactly-once de verdade: o sistema externo não participa da transação do Kafka.

## Por que exactly-once não existe para efeitos externos

O problema é sempre o mesmo: existem dois passos (aplicar o efeito e registrar que ele foi aplicado), em dois sistemas diferentes, e o processo pode cair entre eles. Se o registro vem primeiro, uma queda perde o efeito; se o efeito vem primeiro, uma queda faz o efeito ser repetido. Nenhuma ordem resolve, e não há transação que cubra os dois sistemas (o dual write, aula 9.5).

A única saída é trazer os dois passos para o **mesmo** sistema: gravar o efeito e a marcação "já processei esta mensagem" na mesma transação do banco (aula 9.6). Aí a mensagem pode chegar duas vezes, mas o efeito acontece uma vez.

**E as transações do Kafka?** Elas funcionam porque, no fluxo "ler, processar, escrever", tanto o offset consumido quanto as mensagens produzidas estão no Kafka, e podem ser confirmados juntos. O consumidor precisa ler com `isolation.level=read_committed` para não ver mensagens de transações abortadas. Assim que o processamento grava no PostgreSQL, essa garantia não se estende ao banco.

**Como o Kafka faz isso?** O produtor recebe um `transactional.id` estável. O `initTransactions()` registra esse ID no broker e dá ao produtor uma *época*: se uma instância antiga (um "zumbi", por exemplo um pod que ficou preso numa pausa) tentar escrever, o broker a recusa por ter uma época menor (*zombie fencing*). Cada ciclo é "ler, processar, escrever":

```java
producer.beginTransaction();
producer.send(new ProducerRecord<>("pagamento.processado", chave, resultado));
producer.sendOffsetsToTransaction(offsetsLidos, consumer.groupMetadata());   // o offset consumido entra na mesma transação
producer.commitTransaction();                                                // ou abortTransaction() em caso de erro
```

No Kafka Streams, isso é ligado com `processing.guarantee=exactly_once_v2`. O **KIP-939** (permitir que o Kafka seja participante de um 2PC externo, para juntar banco e Kafka) ainda está em implementação nas versões 4.x, segundo o Jira KAFKA-15370: não conte com ele em produção. Para banco + Kafka, continue com Outbox e inbox (aulas 9.5 e 9.6).

## Duplicatas do produtor

O produtor também pode duplicar: se ele envia, a confirmação se perde e ele reenvia. O produtor idempotente do Kafka resolve isso entre o produtor e o broker, mas não quando a própria aplicação repete o envio (por exemplo, um job reprocessado).

O produtor idempotente funciona com um ID de produtor (PID) e um número de sequência por partição: o broker descarta uma mensagem com sequência já vista. Esse ID só vale durante a **sessão** do produtor: se o processo reinicia, ele ganha um PID novo, e o broker não reconhece como duplicata uma mensagem reenviada pela aplicação depois do reinício (só o `transactional.id` mantém a identidade entre sessões). Isso cobre os retries internos do cliente Kafka, mas, se a aplicação chama `send()` duas vezes para o mesmo fato (porque o publicador do Outbox caiu antes de marcar o evento como enviado, por exemplo), são duas mensagens diferentes para o Kafka. Por isso o ID do evento (aula 9.8) precisa ser gerado **uma vez**, junto com o fato, e não a cada envio.

## Perda de mensagens

Mensagens também podem se perder fora do consumidor:

- O produtor envia de forma assíncrona e ninguém verifica o resultado (`kafka.send(...)` sem esperar nem tratar o futuro). Se o envio falha, ninguém fica sabendo.
- Configurações fracas de durabilidade (`acks=1` ou `min.insync.replicas=1`): o líder confirma e cai antes de replicar. O mesmo vale para `unclean.leader.election.enable=true`, que permite eleger uma réplica atrasada como líder (aula 9.3).
- A retenção do tópico expira antes de o consumidor ler (um consumidor parado por mais tempo que a retenção perde mensagens).
- Um tratamento de erro que "engole" a exceção e commita o offset.
- `enable.auto.commit=true` com processamento assíncrono: o cliente commita o offset em segundo plano, possivelmente antes de o processamento terminar, e uma queda perde a mensagem (o Spring Kafka desliga o auto commit por padrão).

## A conclusão prática

A conclusão de engenharia é simples e importante: **assuma at-least-once em todo lugar e torne os consumidores idempotentes** (aula 9.6). "Exactly-once" na prática é "at-least-once com processamento idempotente", às vezes chamado de "effectively once".

Quando um fornecedor de broker ou de plataforma anuncia "exactly-once", pergunte sempre: exatamente uma vez **entre quais pontos**? Quase sempre a resposta é "dentro do sistema dele", e os efeitos fora dele continuam sendo responsabilidade da aplicação.

**Exercício:** num consumidor Spring Kafka, configure o commit manual. Simule uma queda (encerrando o processo) entre o processamento e o commit, e mostre a mensagem sendo processada duas vezes. Depois mostre o caso inverso, com commit antes, perdendo a mensagem.

- [ ] Sei as três semânticas e onde cada uma falha
- [ ] Sei o limite do exactly-once do Kafka e como as transações funcionam (`transactional.id`, época, offsets na transação)
- [ ] Assumo at-least-once e projeto consumidores idempotentes
- [ ] Sei por que o ID do evento deve ser gerado uma vez, junto com o fato
- [ ] Sei os pontos em que mensagens podem se perder fora do consumidor

**Versões verificadas em nov/2026:** Apache Kafka 4.4 (KIP-939 ainda não utilizável)

---

[← 9.3 Kafka a fundo](03-kafka-a-fundo.md) · [← Índice](README.md) · [9.5 O problema do dual write e o padrão Outbox →](05-o-problema-do-dual-write-e-o-padrao-outbox.md)

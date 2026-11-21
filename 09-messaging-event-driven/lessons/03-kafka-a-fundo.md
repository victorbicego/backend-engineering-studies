# 9.3 Kafka a fundo

## Tópicos, partições e offsets

Um **tópico** é dividido em **partições**. Cada partição é um log ordenado, onde as mensagens só são acrescentadas ao final e cada uma recebe um número sequencial, o **offset**. Cada partição é replicada em vários brokers (normalmente 3): uma réplica é a líder, que recebe as escritas, e as outras a acompanham.

A partição é a unidade de tudo no Kafka: de ordem, de paralelismo, de replicação e de armazenamento. Fisicamente, cada partição é um conjunto de arquivos no disco do broker, escritos sempre no fim. Por isso o Kafka consegue gravar e ler volumes enormes: é I/O sequencial, como o WAL do banco (aula 7.1).

## Chaves e ordem

O produtor escolhe a partição pela **chave** da mensagem (um hash da chave). Todas as mensagens com a mesma chave vão para a mesma partição e, portanto, mantêm a ordem entre si. Escolha a chave pela entidade cuja ordem importa: o ID da dívida, por exemplo, garante que "acordo criado" sempre seja processado antes de "acordo quebrado" da mesma dívida. Não existe ordem entre partições diferentes.

```text
Tópico: eventos-divida (3 partições)
  Partição 0: [divida-17: Criada] [divida-42: Criada] [divida-17: AcordoCriado] ...
  Partição 1: [divida-08: Criada] [divida-08: Paga] ...
  Partição 2: [divida-99: Criada] ...

Consumer group "notificacoes" (2 consumidores):
  Consumidor A lê as partições 0 e 1
  Consumidor B lê a partição 2
```

Cuidados com a chave:

- **Chaves "quentes":** se um único credor gera 40% das mensagens e a chave é o credor, uma partição recebe 40% da carga e o consumidor dela vira o gargalo. Escolha a chave mais específica que ainda preserve a ordem de que você precisa (a dívida, não o credor).
- **Mudar o número de partições** muda o resultado do hash: mensagens de uma mesma chave passam a ir para outra partição, e a ordem entre as antigas e as novas deixa de ser garantida durante a transição. Por isso, defina o número de partições com folga no início (é fácil aumentar, impossível diminuir).
- **Sem chave**, as mensagens são distribuídas entre as partições (em lotes), sem nenhuma ordem.

## Consumer groups

Consumidores formam um **consumer group**; cada partição é lida por **um único** consumidor do grupo. Por isso, o paralelismo máximo de um grupo é o número de partições (um quarto consumidor ficaria parado). Quando um consumidor entra, sai ou para de responder, acontece um **rebalanceamento**: as partições são redistribuídas, e o consumo pausa brevemente.

**E se eu precisar de mais paralelismo do que partições?** Aumente as partições (com o cuidado acima), ou processe em paralelo dentro do consumidor, mantendo a ordem por chave (bibliotecas como o Confluent Parallel Consumer fazem isso), ou use share groups, quando a ordem não importar (abaixo).

Grupos diferentes são totalmente independentes: o grupo `notificacoes` e o grupo `contabilidade` leem o mesmo tópico, cada um no seu ritmo, com os seus próprios offsets.

## Offsets e commit

O consumidor registra o progresso fazendo **commit do offset**. Se ele cair depois de processar e antes do commit, outro consumidor recomeça do último offset confirmado e processa as mesmas mensagens de novo. Isso é normal e esperado (aula 9.4).

O offset commitado é "a próxima mensagem a ler", e é um só por partição: não dá para confirmar a mensagem 10 e deixar a 9 pendente. Os offsets ficam num tópico interno do próprio Kafka. No Spring Kafka, o padrão é commitar depois que o listener processa o lote com sucesso (`AckMode.BATCH`); para controle por mensagem, use `AckMode.RECORD` ou o commit manual.

Um grupo novo começa a ler do início ou do fim do tópico conforme `auto.offset.reset` (`earliest` ou `latest`). Para um consumidor que precisa de tudo, `earliest`; o padrão `latest` faz um serviço novo ignorar silenciosamente o que já estava no tópico.

## Configurações importantes

| Configuração | Recomendação | Por quê |
| --- | --- | --- |
| `acks=all` (produtor) | Padrão nas versões recentes | A escrita só é confirmada quando as réplicas sincronizadas a gravaram |
| `enable.idempotence=true` (produtor) | Padrão nas versões recentes | Retries do produtor não duplicam mensagens nem alteram a ordem |
| `min.insync.replicas=2` (tópico) | Com fator de replicação 3 | Garante que cada escrita está em pelo menos duas réplicas |
| `retention.ms` (tópico) | Conforme a necessidade de reprocessar | Define por quanto tempo as mensagens ficam |
| `cleanup.policy=compact` (tópico) | Para tópicos de estado | Mantém só a última mensagem de cada chave |
| `max.poll.interval.ms` (consumidor) | Maior que o pior tempo de processamento de um lote | Senão o consumidor é considerado morto e há rebalanceamento |

`acks=all` com `min.insync.replicas=2` significa: com 3 réplicas, o Kafka tolera a perda de um broker sem perder dados e sem parar de aceitar escritas. Se dois brokers caírem, as escritas passam a ser recusadas, em vez de aceitas com risco de perda; é a escolha de consistência em vez de disponibilidade (tópico 10).

O problema do `max.poll.interval.ms` é comum: um lote de 500 mensagens com 1 segundo cada leva mais que os 5 minutos padrão, o Kafka considera o consumidor morto, as partições vão para outro, que reprocessa o mesmo lote, e o ciclo se repete. Reduza `max.poll.records` ou aumente o intervalo.

Tópicos compactados funcionam como uma tabela: a última mensagem por chave é o estado atual. Uma mensagem com valor nulo (*tombstone*) apaga a chave. Servem para distribuir dados de referência (o cadastro de credores, por exemplo) para quem precisa de uma cópia local.

## Mudanças do Kafka 4

A versão 4.0 (2025) removeu o ZooKeeper: o cluster passa a guardar os seus metadados apenas com o **KRaft**, um protocolo de consenso baseado no Raft (tópico 10). A mesma versão tornou definitivo o **novo protocolo de rebalanceamento de consumidores** (KIP-848): o broker coordena a distribuição das partições de forma incremental, sem parar o grupo inteiro a cada entrada ou saída de consumidor, o que reduz muito as pausas no consumo. Ele é ativado no consumidor com `group.protocol=consumer`. E está em evolução nas versões 4.x o suporte a **filas no Kafka** (share groups, KIP-932), em que vários consumidores dividem as mensagens de uma mesma partição, como numa fila tradicional (aula 9.2), sem o limite "um consumidor por partição". Clusters antigos com ZooKeeper precisam migrar para o KRaft antes de atualizar para o Kafka 4.

Com share groups, cada mensagem é confirmada individualmente, como numa fila, e a ordem dentro da partição deixa de ser garantida. Eles servem para tarefas independentes; para eventos em que a ordem por entidade importa, os consumer groups continuam sendo a escolha.

**Exercício:** suba um Kafka com Docker Compose e crie um tópico com 3 partições. Produza mensagens com chaves e observe em qual partição cada uma cai. Rode 1, 2, 3 e 4 consumidores no mesmo grupo e observe a distribuição das partições e o rebalanceamento quando um deles é encerrado.

- [ ] Sei como a chave define a partição e a ordem
- [ ] Sei por que o número de partições limita o paralelismo
- [ ] Sei quando o offset é commitado e o que isso implica
- [ ] Sei os riscos de chaves quentes e de aumentar o número de partições
- [ ] Sei o que `acks=all` com `min.insync.replicas=2` garante

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-11 — Kafka in the local platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-11-kafka-in-the-local-platform.md)

---

[← 9.2 Filas versus logs](02-filas-versus-logs.md) · [← Índice](README.md) · [9.4 Garantias de entrega →](04-garantias-de-entrega.md)

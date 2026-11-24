# 9.2 Filas versus logs

Existem dois modelos de broker, com comportamentos bem diferentes. Confundir os dois leva a escolhas ruins, como usar Kafka para distribuir tarefas com prioridade e atraso, ou RabbitMQ para eventos que precisam ser reprocessados meses depois.

|  | Fila (RabbitMQ, SQS) | Log (Kafka, Kinesis) |
| --- | --- | --- |
| Após consumir | A mensagem é removida | A mensagem fica retida pelo período configurado (dias, semanas, para sempre) |
| Vários consumidores | Competem pelas mensagens: cada uma vai para um só | Cada grupo de consumidores lê tudo, de forma independente |
| Reprocessar o passado | Não | Sim, voltando a posição de leitura (offset) |
| Ordem | Preservada com um único consumidor; fraca com vários em paralelo (SQS FIFO ordena por grupo de mensagens) | Garantida dentro de uma partição |
| Roteamento | Rico (exchanges, filtros por atributos, prioridades) | Simples (tópico e chave) |
| Mensagens com atraso | Depende: SQS tem `DelaySeconds` (máximo de 15 minutos); RabbitMQ só tem atraso por mensagem nativo a partir do 4.4, em quorum queues (antes: TTL + dead letter ou plugin) | Não nativo |
| Throughput | Alto | Muito alto |

## A diferença fundamental

Numa **fila**, o broker controla o estado de cada mensagem: entregue, confirmada (*ack*), devolvida. Mensagens são confirmadas individualmente, e uma mensagem que falha pode ser devolvida e entregue a outro consumidor sem atrasar as outras. Por isso a ordem é fraca: com vários consumidores processando em paralelo, a mensagem 2 pode terminar antes da 1.

Num **log**, o broker não sabe nada sobre cada mensagem individualmente: ele só guarda o log, e cada grupo de consumidores guarda **uma posição** (o offset) por partição. É isso que torna o Kafka tão eficiente (leitura sequencial, sem estado por mensagem) e permite reprocessar (basta voltar a posição). O preço é que não existe "pular só esta mensagem": uma mensagem que não consegue ser processada segura a partição (aula 9.7).

**E vários serviços recebendo o mesmo evento numa fila?** É possível: no RabbitMQ, um exchange do tipo *fanout* ou *topic* copia a mensagem para uma fila por serviço; na AWS, o SNS faz o mesmo para várias filas SQS. A diferença para o log é que só quem já tinha a fila criada no momento da publicação recebe; um serviço novo não consegue ler o passado.

## RabbitMQ 4 e SQS em uma página

**RabbitMQ 4:**

- **Quorum queues** (replicadas com Raft) são a escolha padrão para filas replicadas e duráveis; as *mirrored classic queues* foram removidas no 4.0. Para dados importantes, use *publisher confirms* no produtor (a confirmação só vem depois de a mensagem estar replicada na maioria dos nós) e *ack* manual no consumidor.
- Uma mensagem que falha e volta à fila várias vezes é uma *poison message*: a quorum queue tem `delivery-limit` (padrão 20 desde o 4.0) e, ao estourar, descarta a mensagem ou a envia para um *dead letter exchange* (DLX), se houver um configurado (aula 9.7). Prioridades estritas em quorum queues existem a partir do 4.3.
- O **AMQP 1.0** é suportado nativamente desde o 4.0 (o AMQP 0-9-1 continua). Os metadados do cluster ficam no **Khepri** (também Raft), único metadata store suportado a partir do 4.3. *Streams* dão ao RabbitMQ retenção e releitura, como num log.
- **Atraso:** a partir do 4.4, o produtor pode definir `x-opt-delivery-time` (um timestamp futuro) numa quorum queue. Nas versões anteriores, o atraso era feito com TTL + dead letter ou com o plugin *delayed-message-exchange*.

**SQS:** a fila *Standard* entrega pelo menos uma vez, sem garantia de ordem; a *FIFO* ordena por `MessageGroupId` (o equivalente da chave do Kafka) e descarta duplicatas pelo ID de deduplicação dentro de uma janela de 5 minutos. A mensagem não é removida ao ser lida: ela fica invisível pelo *visibility timeout* e, se não for apagada (ack) nesse prazo, volta a ser entregue.

**Atrasos longos não são trabalho de broker.** `DelaySeconds` do SQS vai até 15 minutos, e mesmo onde o broker aceita atrasos maiores, a mensagem fica parada no broker: você não a consulta nem a cancela quando o devedor paga antes do prazo. Para "lembrar em 7 dias", grave a tarefa com a data de execução no banco e use um agendador persistido (db-scheduler, Quartz, ou o EventBridge Scheduler na AWS), que dispara a ação na hora e permite cancelar a tarefa.

## Quando usar cada um

**Filas** são ótimas para distribuir **tarefas** entre workers: "gerar a carta da dívida 123", "enviar o SMS X". **Logs** são ótimos para **eventos** que interessam a vários sistemas, quando é preciso reprocessar (um novo serviço que precisa de todo o histórico; a correção de um bug que exige reprocessar a última semana), ou quando a ordem por entidade importa.

A distinção entre **comando** e **evento** ajuda: um comando ("gere esta carta") tem um destinatário e espera ser executado uma vez; um evento ("a dívida venceu") é um fato que aconteceu, sem destinatário definido. Comandos combinam com filas; eventos, com logs.

Muitas empresas usam os dois: Kafka como espinha dorsal de eventos entre serviços, e filas (SQS, RabbitMQ) para tarefas dentro de um serviço.

**E se eu já tenho um banco PostgreSQL?** Para tarefas internas de um serviço, com volume moderado, uma fila no próprio banco (`SKIP LOCKED`, aula 7.5) evita um componente a mais e é transacional com os dados. Adicione um broker quando o volume, a quantidade de consumidores ou a comunicação entre serviços justificarem.

**E a fronteira está mudando?** Sim: o Kafka está ganhando semântica de fila (*share groups*, aula 9.3), e o RabbitMQ tem *streams*, com retenção e releitura como num log. Mas o modelo principal de cada ferramenta continua definindo onde ela é mais forte.

**Exercício:** para cada um destes casos, escolha fila ou log e justifique: (1) eventos de pagamento consumidos por quatro serviços; (2) geração de PDFs de cartas; (3) envio de lembretes com atraso de 7 dias, que devem ser cancelados se o devedor pagar antes (pense se "fila com delay" resolve ou se outra peça é melhor); (4) alimentar um data warehouse com todas as mudanças de dívidas.

- [ ] Sei as diferenças entre fila e log
- [ ] Sei escolher entre RabbitMQ/SQS e Kafka para um caso
- [ ] Sei a diferença entre comando e evento
- [ ] Sei por que uma mensagem com problema afeta o log de forma diferente da fila
- [ ] Sei o que o RabbitMQ 4 e o SQS (Standard e FIFO) garantem, e por que atrasos longos pedem um agendador persistido

**Versões verificadas em nov/2026:** RabbitMQ 4.4 (quorum queues, Khepri, AMQP 1.0 nativo), Kafka 4.4, Amazon SQS (Standard e FIFO)

---

[← 9.1 Por que assíncrono](01-por-que-assincrono.md) · [← Índice](README.md) · [9.3 Kafka a fundo →](03-kafka-a-fundo.md)

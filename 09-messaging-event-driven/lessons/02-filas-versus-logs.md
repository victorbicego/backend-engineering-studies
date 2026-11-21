# 9.2 Filas versus logs

Existem dois modelos de broker, com comportamentos bem diferentes. Confundir os dois leva a escolhas ruins, como usar Kafka para distribuir tarefas com prioridade e atraso, ou RabbitMQ para eventos que precisam ser reprocessados meses depois.

|  | Fila (RabbitMQ, SQS) | Log (Kafka, Kinesis) |
| --- | --- | --- |
| Após consumir | A mensagem é removida | A mensagem fica retida pelo período configurado (dias, semanas, para sempre) |
| Vários consumidores | Competem pelas mensagens: cada uma vai para um só | Cada grupo de consumidores lê tudo, de forma independente |
| Reprocessar o passado | Não | Sim, voltando a posição de leitura (offset) |
| Ordem | Limitada, especialmente com vários consumidores | Garantida dentro de uma partição |
| Roteamento | Rico (exchanges, filtros por atributos, prioridades) | Simples (tópico e chave) |
| Mensagens com atraso | Suporte nativo (delay, TTL) | Não nativo |
| Throughput | Alto | Muito alto |

## A diferença fundamental

Numa **fila**, o broker controla o estado de cada mensagem: entregue, confirmada (*ack*), devolvida. Mensagens são confirmadas individualmente, e uma mensagem que falha pode ser devolvida e entregue a outro consumidor sem atrasar as outras. Por isso a ordem é fraca: com vários consumidores processando em paralelo, a mensagem 2 pode terminar antes da 1.

Num **log**, o broker não sabe nada sobre cada mensagem individualmente: ele só guarda o log, e cada grupo de consumidores guarda **uma posição** (o offset) por partição. É isso que torna o Kafka tão eficiente (leitura sequencial, sem estado por mensagem) e permite reprocessar (basta voltar a posição). O preço é que não existe "pular só esta mensagem": uma mensagem que não consegue ser processada segura a partição (aula 9.7).

**E vários serviços recebendo o mesmo evento numa fila?** É possível: no RabbitMQ, um exchange do tipo *fanout* ou *topic* copia a mensagem para uma fila por serviço; na AWS, o SNS faz o mesmo para várias filas SQS. A diferença para o log é que só quem já tinha a fila criada no momento da publicação recebe; um serviço novo não consegue ler o passado.

## Quando usar cada um

**Filas** são ótimas para distribuir **tarefas** entre workers: "gerar a carta da dívida 123", "enviar o SMS X". **Logs** são ótimos para **eventos** que interessam a vários sistemas, quando é preciso reprocessar (um novo serviço que precisa de todo o histórico; a correção de um bug que exige reprocessar a última semana), ou quando a ordem por entidade importa.

A distinção entre **comando** e **evento** ajuda: um comando ("gere esta carta") tem um destinatário e espera ser executado uma vez; um evento ("a dívida venceu") é um fato que aconteceu, sem destinatário definido. Comandos combinam com filas; eventos, com logs.

Muitas empresas usam os dois: Kafka como espinha dorsal de eventos entre serviços, e filas (SQS, RabbitMQ) para tarefas dentro de um serviço.

**E se eu já tenho um banco PostgreSQL?** Para tarefas internas de um serviço, com volume moderado, uma fila no próprio banco (`SKIP LOCKED`, aula 7.5) evita um componente a mais e é transacional com os dados. Adicione um broker quando o volume, a quantidade de consumidores ou a comunicação entre serviços justificarem.

**E a fronteira está mudando?** Sim: o Kafka está ganhando semântica de fila (*share groups*, aula 9.3), e o RabbitMQ tem *streams*, com retenção e releitura como num log. Mas o modelo principal de cada ferramenta continua definindo onde ela é mais forte.

**Exercício:** para cada um destes casos, escolha fila ou log e justifique: (1) eventos de pagamento consumidos por quatro serviços; (2) geração de PDFs de cartas; (3) envio de lembretes com atraso de 7 dias; (4) alimentar um data warehouse com todas as mudanças de dívidas.

- [ ] Sei as diferenças entre fila e log
- [ ] Sei escolher entre RabbitMQ/SQS e Kafka para um caso
- [ ] Sei a diferença entre comando e evento
- [ ] Sei por que uma mensagem com problema afeta o log de forma diferente da fila

---

[← 9.1 Por que assíncrono](01-por-que-assincrono.md) · [← Índice](README.md) · [9.3 Kafka a fundo →](03-kafka-a-fundo.md)

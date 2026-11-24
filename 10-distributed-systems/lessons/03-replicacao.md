# 10.3 Replicação

Replicar dados (manter cópias em várias máquinas) serve para três coisas: **disponibilidade** (sobreviver à perda de um nó), **escala de leitura** (mais máquinas atendendo consultas) e **latência** (dados perto do usuário). Existem três modelos:

- **Líder-seguidor:** todas as escritas vão para o líder, que repassa as mudanças aos seguidores. É simples e o mais comum (PostgreSQL, MySQL, cada partição do Kafka). Se o líder cai, um seguidor é promovido (failover).
- **Multi-líder:** vários nós aceitam escritas, por exemplo um por região. Exige resolver **conflitos** quando o mesmo dado é alterado em dois lugares ao mesmo tempo, o que é muito difícil de fazer bem. As saídas conhecidas são *last-write-wins* (simples, mas perde escritas, aula 10.7), mesclar os valores por regra de negócio, ou usar tipos de dados que convergem sozinhos por construção (**CRDTs**, como contadores e conjuntos replicados).
- **Sem líder:** o cliente escreve e lê em vários nós ao mesmo tempo, usando quoruns (aula 10.6). Usado no Cassandra, no Riak e no Dynamo do paper de 2007. Atenção: o DynamoDB atual (o serviço da AWS), apesar do nome, **não** é sem líder: cada partição tem um grupo de réplicas com um líder eleito por Multi-Paxos (aula 10.8), e leituras fortemente consistentes passam pelo líder (artigo do USENIX ATC 2022 sobre o DynamoDB). A diferença entre o paper e o produto é um bom lembrete de olhar o que o sistema faz de fato, não só o que a fama diz.

Repare que a replicação **não escala escritas** no modelo líder-seguidor: todas passam pelo líder. Para escalar escritas, é preciso dividir os dados (particionamento e sharding, tópico 13).

## Síncrona ou assíncrona

A replicação pode ser **síncrona** (o líder espera o seguidor confirmar antes de responder ao cliente: nenhuma escrita confirmada se perde num failover, mas cada escrita fica mais lenta e depende da saúde do seguidor) ou **assíncrona** (o líder responde imediatamente e replica depois: rápida, mas as últimas escritas podem se perder se o líder cair antes de replicar). Na prática, é comum uma réplica síncrona e as demais assíncronas.

Com uma única réplica síncrona, se ela cair, o líder para de conseguir confirmar escritas: a disponibilidade passa a depender de duas máquinas em vez de uma. Por isso a configuração comum é "pelo menos uma de N réplicas confirma" (no PostgreSQL, `synchronous_standby_names = 'ANY 1 (r1, r2)'`), e o failover promove justamente a réplica que estava em dia.

No PostgreSQL, "síncrono" tem graus, controlados por `synchronous_commit`: `remote_write` (a réplica recebeu e entregou ao sistema operacional), `on` (a réplica gravou o WAL em disco) e `remote_apply` (a réplica já **aplicou** a mudança, então uma leitura nela enxerga a escrita; é uma forma de read-your-writes, aula 10.4, ao custo de latência). O MySQL tem a replicação semi-síncrona, com ideia parecida. Os serviços gerenciados fazem o failover por você, mas por mecanismos diferentes: o RDS Multi-AZ mantém um standby com replicação síncrona, enquanto o Aurora não usa standby de PostgreSQL: grava num armazenamento distribuído com quórum (4 de 6 cópias, em 3 zonas).

Um cuidado operacional: com **replication slots**, o primário retém o WAL até a réplica consumi-lo. Uma réplica parada (ou um consumidor de replicação lógica esquecido) faz o WAL acumular e pode **encher o disco do primário**; monitore o tamanho retido por slot e considere limitar com `max_slot_wal_keep_size`.

## Failover

Promover um seguidor parece simples, mas tem armadilhas:

- **Detectar** que o líder caiu exige um timeout (aula 10.2): curto demais gera failovers desnecessários; longo demais deixa o sistema sem escrita por mais tempo.
- **Escritas perdidas:** com replicação assíncrona, o que o líder antigo confirmou e não replicou some. Se outros sistemas já reagiram a essas escritas (um evento publicado, um e-mail enviado), o estado fica inconsistente.
- **Split brain:** se o líder antigo não morreu (só ficou isolado na rede) e volta achando que ainda é o líder, dois nós aceitam escritas ao mesmo tempo. Sistemas sérios usam consenso (aula 10.8) e fencing (aula 10.9) para impedir isso.
- **Clientes** precisam descobrir o novo líder: um endpoint DNS que muda, um proxy, ou o driver que tenta vários hosts.

A aplicação sente o failover como alguns segundos (ou dezenas de segundos) de erros de conexão. Retries com backoff (tópico 12) e um pool que descarta conexões quebradas tornam isso transparente para o usuário.

## Lag

O **lag** da replicação assíncrona (normalmente milissegundos, mas às vezes segundos ou minutos sob carga) causa leituras desatualizadas nas réplicas. Um exemplo clássico: o devedor paga, a tela recarrega lendo de uma réplica, e o pagamento ainda não aparece.

O lag cresce com escritas pesadas (uma migração de dados em massa, aula 7.8), com consultas longas na réplica que conflitam com a aplicação do WAL, e com rede lenta entre as máquinas. Monitore-o como uma métrica de primeira classe, com alerta. A aula 10.4 mostra como lidar com o lag na aplicação.

**Exercício:** monte um PostgreSQL com uma réplica assíncrona em Docker. Grave numa transação e leia imediatamente da réplica em laço, medindo o lag. Depois gere uma carga pesada de escrita e observe o lag crescer.

- [ ] Sei os três modelos de replicação e onde cada um aparece
- [ ] Sei o trade-off entre replicação síncrona e assíncrona, e os níveis de `synchronous_commit`
- [ ] Sei o risco dos replication slots
- [ ] Sei os efeitos práticos do lag de replicação
- [ ] Sei os riscos de um failover: escritas perdidas e split brain

**Versões verificadas em nov/2026:** PostgreSQL 18 e 19 (`synchronous_commit`, replication slots)

---

[← 10.2 Modelos de falha](02-modelos-de-falha.md) · [← Índice](README.md) · [10.4 Modelos de consistência →](04-modelos-de-consistencia.md)

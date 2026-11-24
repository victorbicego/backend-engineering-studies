# 10.8 Consenso e Raft

Consenso é fazer vários nós concordarem com um valor (quem é o líder, qual é a próxima entrada de um log), mesmo com nós falhando e mensagens se perdendo. É a base de qualquer sistema que precisa de uma única "verdade" replicada. É o que resolve o split brain da aula 10.3: só pode haver um líder por vez, porque só um nó consegue os votos da maioria.

## Raft

O algoritmo **Raft** foi criado para ser mais compreensível que o Paxos, e funciona em três partes:

1. **Eleição de líder:** todos os nós começam como seguidores. Se um seguidor não recebe sinal do líder dentro de um tempo aleatório, ele vira candidato, inicia um novo **termo** (um número que só cresce) e pede votos. Quem recebe votos da **maioria** vira o líder do termo. O tempo aleatório evita que todos se candidatem ao mesmo tempo.
2. **Replicação de log:** o líder recebe os comandos dos clientes, acrescenta ao seu log e replica para os seguidores. Uma entrada é considerada confirmada quando está gravada na maioria dos nós.
3. **Segurança:** só pode ser eleito quem tem o log tão atualizado quanto a maioria; por isso, uma entrada confirmada nunca é perdida, mesmo com trocas de líder.

**Por que a maioria?** Duas maiorias do mesmo conjunto sempre têm pelo menos um nó em comum. Esse nó em comum impede que dois líderes sejam eleitos no mesmo termo (ele só vota uma vez por termo) e garante que qualquer novo líder "conheça" as entradas confirmadas (porque elas estão na maioria, e a maioria que o elegeu inclui pelo menos um nó que as tem). É a mesma ideia de sobreposição do quorum (aula 10.6), com regras extras que garantem uma ordem única.

**E o líder antigo, que ficou isolado?** Ele continua achando que é líder, mas não consegue confirmar nada: as escritas dele não alcançam a maioria. Quando a rede volta, ele vê um termo maior e vira seguidor, e as entradas não confirmadas dele são descartadas. O termo funciona como o fencing token da aula 10.9.

## Quantas falhas

A consequência prática mais importante: com **2f + 1 nós, o sistema tolera f falhas**. Três nós toleram uma falha; cinco toleram duas. Quatro nós toleram só uma, como três, por isso clusters de consenso têm número ímpar de nós. Se a maioria se perde, o cluster para de aceitar escritas (escolhe consistência sobre disponibilidade, no sentido do CAP).

Mais nós não é sempre melhor: cada escrita espera a confirmação da maioria, então clusters maiores têm escritas mais lentas. Por isso clusters de consenso costumam ter 3 ou 5 nós, e não 9. E os nós precisam estar em zonas de disponibilidade diferentes, senão a queda de uma zona leva a maioria junto. Latência entre os nós importa diretamente: cada escrita custa pelo menos uma ida e volta até a maioria mais próxima, então espalhar um cluster de consenso por regiões distantes deixa cada escrita dezenas a poucas centenas de milissegundos mais lenta, dependendo das regiões.

## Raft além do básico

Alguns pontos que separam "entendi o algoritmo" de "sei operar um sistema com Raft":

- **Leituras linearizáveis:** ler "do líder" **não basta**: um líder antigo, isolado, ainda acha que é líder e pode devolver dado velho. Implementações corretas confirmam a liderança antes de responder (*ReadIndex*, que consulta a maioria) ou usam um *lease* de líder, que depende de limites de tempo dos relógios. O etcd faz leituras linearizáveis por padrão, e oferece um modo mais rápido que aceita dado antigo.
- **Mudança de membros:** trocar os nós do cluster é perigoso (duas maiorias diferentes podem coexistir durante a troca); o Raft faz isso por um nó de cada vez ou por *joint consensus*.
- **Snapshots e compactação do log:** o log não pode crescer para sempre; o estado é periodicamente "fotografado" e o log antigo descartado. Um seguidor muito atrasado recebe o snapshot em vez do log.
- **Pre-vote:** um nó que ficou isolado fica incrementando o termo; ao voltar, derrubaria um líder saudável. Com pre-vote, o candidato só inicia eleição de verdade se a maioria concordaria em votar nele.

## Paxos e família

O consenso existia antes do Raft, e vários sistemas importantes usam variantes:

| Algoritmo | Ideia | Onde aparece |
| --- | --- | --- |
| Paxos / Multi-Paxos | O original (Lamport): propostas numeradas e aceitação por maioria; o Multi-Paxos fixa um líder para decidir uma sequência de valores. Famoso por ser difícil de implementar | Chubby, Spanner, partições do DynamoDB |
| Zab | Replicação de log com líder, feita sob medida para o ZooKeeper | ZooKeeper |
| Viewstamped Replication | Publicado em 1988, quase contemporâneo do Paxos; muito parecido com o Raft | Base de ideias de vários sistemas |
| Raft | Mesmo poder do Multi-Paxos, desenhado para ser compreensível | etcd, Consul, KRaft, CockroachDB |

**Por que consenso depende de tempo?** O resultado **FLP** (aula 10.2) prova que, num sistema totalmente assíncrono, nenhum algoritmo determinístico garante consenso se um nó pode falhar. Raft e Paxos contornam isso assim: a **segurança** (nunca decidir dois valores diferentes) vale sempre, mas o **progresso** só acontece quando a rede está estável o suficiente para um líder se manter (por isso os timeouts aleatórios). E todos tratam falhas de crash e omissão, **não** falhas bizantinas.

## Onde aparece

No **etcd** (que guarda todo o estado do Kubernetes), no Consul, no **KRaft** (o modo de consenso do Kafka, único modo desde o Kafka 4.0, que removeu o ZooKeeper) e em bancos distribuídos. Você raramente vai implementar consenso, mas precisa entender por que esses sistemas têm 3 ou 5 nós, por que espalhá-los em zonas diferentes, e o que acontece quando perdem a maioria.

No Kubernetes, por exemplo, se o etcd perde a maioria, os pods que já estão rodando continuam rodando, mas nada novo pode ser agendado ou alterado (deploys, escalonamento, recuperação de pods). Num cluster gerenciado (EKS, GKE), o provedor cuida disso, mas o comportamento é o mesmo.

**Exercício:** use o visualizador interativo do Raft disponível em raft.github.io para observar uma eleição, a replicação de uma entrada e a recuperação depois que o líder cai. Depois responda: num cluster de 5 nós distribuído em 3 zonas (2, 2, 1), o que acontece se a zona com 2 nós cair? E se forem duas zonas?

- [ ] Sei explicar eleição, replicação e segurança no Raft
- [ ] Sei quantas falhas um cluster de N nós tolera
- [ ] Sei por que clusters de consenso têm número ímpar de nós
- [ ] Sei por que a maioria impede dois líderes ao mesmo tempo
- [ ] Sei por que ler "do líder" não basta no Raft, e o que são ReadIndex e pre-vote
- [ ] Sei situar Paxos, Zab e Raft, e que eles toleram crash, mas não falhas bizantinas

**Versões verificadas em nov/2026:** Apache Kafka 4.4 (KRaft é o único modo desde o 4.0), Kubernetes 1.35 a 1.37 (etcd)

---

[← 10.7 Tempo e ordem](07-tempo-e-ordem.md) · [← Índice](README.md) · [10.9 Locks distribuídos, leases e fencing →](09-locks-distribuidos-leases-e-fencing.md)

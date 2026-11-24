# 10.6 Quorum

Em sistemas sem líder (aula 10.3), não há um nó que decide a ordem das escritas. Em vez disso, o cliente (ou um coordenador) escreve e lê em várias réplicas, e a sobreposição entre os conjuntos garante que as leituras encontrem as escritas.

Num sistema com N réplicas, uma escrita é confirmada quando W réplicas a gravaram, e uma leitura consulta R réplicas e fica com o valor mais recente. Se **R + W > N**, todo conjunto de réplicas lido tem pelo menos uma réplica em comum com todo conjunto de réplicas escrito: a leitura sempre encontra o valor mais recente.

```text
N = 3 réplicas: A, B, C      W = 2, R = 2  ->  R + W = 4 > 3

Escrita do valor v2 confirmada em A e B (C ainda tem v1)
Leitura consulta B e C  ->  B tem v2, C tem v1  ->  fica com v2 (o mais recente)
Qualquer par lido inclui A ou B: nunca devolve v1.
```

**Como a leitura sabe qual é "o mais recente"?** Cada valor carrega uma versão ou um timestamp. Com timestamps de relógio, valem todos os problemas da aula 10.7. E a réplica atrasada (C, no exemplo) é corrigida depois: na própria leitura (*read repair*, a leitura percebe a divergência e grava v2 em C) ou por um processo de fundo que compara as réplicas (*anti-entropy*).

Os valores mudam o perfil do sistema:

| Configuração (N=3) | Efeito |
| --- | --- |
| W=2, R=2 | Equilíbrio: tolera 1 réplica fora para leitura e escrita |
| W=3, R=1 | Leituras rápidas; uma réplica fora impede escritas |
| W=1, R=3 | Escritas rápidas; uma réplica fora impede leituras consistentes |
| W=1, R=1 | Rápido e disponível, mas leituras podem vir desatualizadas |

A regra geral: uma escrita tolera N − W réplicas fora; uma leitura tolera N − R. E a latência de cada operação é a da réplica **mais lenta** entre as que precisam responder: com W=3, uma réplica lenta deixa todas as escritas lentas.

No Cassandra, isso aparece como o *consistency level* de cada operação (`ONE`, `QUORUM`, `ALL`, e variantes por data center), que você escolhe por consulta, de acordo com a necessidade daquela funcionalidade (aula 10.4).

## Os limites do quorum

**Sloppy quorum** e **hinted handoff** aceitam escritas em nós substitutos quando as réplicas certas estão fora, devolvendo os dados depois: ganham disponibilidade, mas perdem a garantia de leitura atualizada. O Dynamo do paper e o Riak usam sloppy quorum; no Cassandra, o hinted handoff existe, mas as *hints* não contam para o quórum (exceto no nível `ANY`). Mesmo com R + W > N, há casos de borda (escritas concorrentes, uma escrita que falha no meio) que não resultam em linearizabilidade. É por isso que bancos baseados em quorum documentam suas garantias com tanto cuidado. Quando você precisa mesmo de linearizabilidade nesses bancos, o escape é uma operação condicional: as transações leves (LWT, `IF NOT EXISTS`/`IF coluna = valor`) do Cassandra usam Paxos para um compare-and-set linearizável, a um custo bem maior de latência.

Dois casos para entender o problema:

- **Escrita que falha no meio:** a escrita de v2 chega a A, mas não a B nem C, e o cliente recebe erro. A não desfaz a gravação. Uma leitura em A e B devolve v2; outra em B e C devolve v1. O cliente que recebeu erro não sabe que o valor "meio que" foi gravado.
- **Escritas concorrentes:** dois clientes gravam valores diferentes ao mesmo tempo, e as réplicas recebem em ordens diferentes. Sem um líder para ordenar, o sistema precisa decidir qual vence (last-write-wins por timestamp, com perda silenciosa, aula 10.7) ou guardar os dois e deixar a aplicação resolver.

**Quorum é o mesmo que consenso?** Não. O consenso (aula 10.8) também usa maiorias, mas acrescenta um líder, termos e regras que garantem uma ordem única das operações. O quorum simples garante só a sobreposição entre leituras e escritas.

**Exercício:** para N=5, calcule quantas réplicas podem falhar mantendo leituras e escritas com W=3, R=3, e com W=4, R=2. Descreva um cenário de escritas concorrentes em que R + W > N ainda devolve um resultado surpreendente.

- [ ] Sei calcular configurações de quorum e o efeito de cada uma
- [ ] Sei o que são sloppy quorum e hinted handoff
- [ ] Sei o que são read repair e anti-entropy
- [ ] Sei a diferença entre quorum e consenso

---

[← 10.5 CAP e PACELC](05-cap-e-pacelc.md) · [← Índice](README.md) · [10.7 Tempo e ordem →](07-tempo-e-ordem.md)

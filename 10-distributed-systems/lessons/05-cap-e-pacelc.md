# 10.5 CAP e PACELC

O **teorema CAP** diz que, durante uma **partição de rede** (quando parte dos nós não consegue falar com a outra parte), um sistema precisa escolher entre **consistência** (no sentido de linearizabilidade: recusar responder para não devolver dado errado) e **disponibilidade** (responder sempre, mesmo que com dado possivelmente desatualizado).

A intuição: imagine duas réplicas, uma em cada data center, e o link entre eles cai. Chega uma escrita no data center 1. Se ele aceitar, o data center 2 não fica sabendo, e uma leitura lá devolve o valor antigo (perdeu consistência). Se ele recusar até o link voltar, o sistema fica indisponível para escritas (perdeu disponibilidade). Não há uma terceira opção.

Ele é muito mal interpretado. Não significa "escolha 2 de 3": partições de rede não são opcionais, elas acontecem. A escolha só existe **enquanto a partição acontece**; fora dela, um sistema pode ser consistente e disponível ao mesmo tempo. E as definições do teorema são bem estreitas: um sistema "não CP" pode ainda oferecer garantias úteis.

"Escolher CA" seria escolher não ter partições, o que não está sob o seu controle num sistema distribuído. O "A" do CAP também é bem específico (todo nó que não falhou responde a toda requisição), diferente da disponibilidade medida em SLOs.

## PACELC

O **PACELC** é mais útil no dia a dia porque cobre também o funcionamento normal: se há **P**artição, escolha entre **A** e **C**; **E**lse (senão), escolha entre **L**atência e **C**onsistência. Mesmo sem nenhuma falha, consistência forte custa latência, porque é preciso esperar réplicas confirmarem.

Partições são raras; o funcionamento normal acontece o tempo todo. Por isso, na prática, a escolha entre latência e consistência (a parte "ELC") afeta muito mais o dia a dia: cada escrita com replicação síncrona espera uma ida e volta à réplica, em toda requisição.

| Sistema | Durante partição | Funcionamento normal | Classificação |
| --- | --- | --- | --- |
| Cassandra (configuração padrão) e o Dynamo do paper de 2007 | Disponibilidade | Latência | PA/EL |
| DynamoDB (serviço da AWS) | Varia por operação: leitura eventual (padrão) ou fortemente consistente, que passa pelo líder da partição | Latência (padrão) | PA/EL no padrão; leitura forte é mais próxima de PC/EC |
| PostgreSQL com réplica síncrona | Consistência | Consistência | PC/EC |
| PostgreSQL com réplicas assíncronas, lendo das réplicas | Disponibilidade para leitura | Latência | PA/EL para leituras |
| etcd, Spanner, CockroachDB | Consistência | Consistência | PC/EC |

Essa tabela é uma simplificação: a classificação depende da **configuração e da operação**, não do produto. O ZooKeeper, por exemplo, ordena as escritas por consenso, mas por padrão serve leituras de qualquer seguidor, que podem estar atrasadas (é preciso chamar `sync()` para ler escritas recentes); já o etcd lê de forma linearizável por padrão, e oferece um modo *serializable* mais rápido e possivelmente desatualizado. Martin Kleppmann resume a crítica no texto "Please stop calling databases CP or AP": os rótulos escondem mais do que mostram, então use-os como ponto de partida para perguntar "o que acontece na partição, e o que acontece fora dela?", não como resposta.

Vários desses sistemas permitem ajustar o comportamento por operação (por exemplo, leituras fortemente consistentes no DynamoDB, ao custo de mais latência).

## Para que serve na prática

O CAP e o PACELC não escolhem tecnologia por você; eles ajudam a fazer as perguntas certas:

- Quando a rede entre as zonas (ou entre o serviço e o banco) falhar, este fluxo deve **parar** ou **continuar com dados possivelmente velhos**? Para registrar um pagamento, parar (e tentar depois) costuma ser melhor que aceitar escritas que podem divergir entre as cópias; a duplicidade, essa, não se evita escolhendo CP, e sim com idempotência (aula 8.3). Para mostrar o extrato ao devedor, mostrar um dado de minutos atrás pode ser aceitável.
- Este fluxo pode pagar a latência de esperar uma confirmação extra em toda escrita?
- A configuração do banco que usamos realmente faz o que achamos que faz?

Muitos sistemas são PA em uma parte e PC em outra. Um cache com dados de devedores é PA (devolve o que tem); o registro de pagamentos no banco principal é PC (sem banco, sem pagamento). Isso é desejável: a escolha é por funcionalidade, como na aula 10.4.

**Exercício:** explique com suas palavras, para alguém do time, por que "escolha 2 de 3" é uma interpretação errada do CAP. Classifique pelo PACELC três bancos ou serviços que você usa, com a configuração real de cada um.

- [ ] Sei explicar CAP corretamente e o erro comum de interpretação
- [ ] Sei usar PACELC para classificar um sistema, lembrando que a classificação depende da configuração e da operação
- [ ] Sei por que a escolha entre latência e consistência pesa mais no dia a dia que a de partição

---

[← 10.4 Modelos de consistência](04-modelos-de-consistencia.md) · [← Índice](README.md) · [10.6 Quorum →](06-quorum.md)

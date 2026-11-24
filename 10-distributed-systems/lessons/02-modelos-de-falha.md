# 10.2 Modelos de falha

Saber **como** as coisas falham orienta como se proteger. Vale separar duas listas: os **modelos de falha** (o que um nó, ou a rede, pode fazer de errado) e os **fenômenos** que você enfrenta no dia a dia, que são consequências desses modelos.

## Modelos de falha

- **Crash-stop:** o nó para e nunca mais volta. É o caso mais simples de raciocinar.
- **Crash-recovery:** o nó para e volta depois, possivelmente com o estado em memória perdido e o do disco intacto. É o caso real de um pod reiniciado: ele volta sem lembrar o que fazia, e o protocolo precisa tolerar isso.
- **Omissão:** mensagens se perdem pelo caminho, na ida ou na volta (ou o nó deixa de enviar/receber algumas).
- **Falha bizantina:** um nó mente ou se comporta de forma arbitrária ou maliciosa. Relevante em blockchain; raramente considerada em sistemas internos de uma empresa. Raft e Paxos (aula 10.8) **não** toleram isso, só crash e omissão.

## Modelos de tempo

O que um algoritmo pode garantir depende também do que se supõe sobre o tempo. No modelo **síncrono**, existem limites conhecidos para o atraso das mensagens e para a velocidade dos nós (a rede real não dá isso). No **assíncrono**, não há limite nenhum, e não existe como distinguir um nó lento de um nó morto. No **parcialmente síncrono**, que é o mais realista, a rede se comporta bem na maior parte do tempo, mas pode ter períodos de caos. É por isso que "timeout" é uma suposição, não um fato.

## Fenômenos do dia a dia

- **Timeout ambíguo:** você não recebeu resposta e **não sabe** se o pedido chegou, se foi processado, ou se apenas a resposta se perdeu. É o caso mais importante do dia a dia (omissão na resposta).
- **Falha parcial:** parte do sistema funciona e parte não, ao mesmo tempo. Num sistema distribuído, o estado normal é "algo está quebrado em algum lugar". Mesmo um "monólito" que fala com um banco e com um provedor externo já é, na prática, um sistema distribuído.
- **Gray failure:** o nó responde, mas lento ou errado às vezes. Os health checks passam, e os usuários sofrem. É a mais difícil de detectar.

**Mesmo o crash não é tão claro assim.** Do ponto de vista de quem chama, um nó que caiu, um nó muito lento e uma rede partida são indistinguíveis: em todos os casos, a resposta não chega. Isso não é só uma dificuldade prática: é a base de resultados teóricos clássicos, como o problema dos **Dois Generais** (dois lados não conseguem ter certeza de que combinaram algo por um canal que pode perder mensagens) e o resultado **FLP** (em um sistema assíncrono, nenhum algoritmo de consenso determinístico garante terminar se um nó pode falhar; aula 10.8). Por isso sistemas distribuídos usam timeouts e *suposições* ("se não respondeu em 10 segundos, considero morto"), e precisam lidar com o caso em que a suposição estava errada e o nó "morto" continua trabalhando (aula 10.9). Detectores de falha mais sofisticados, como o *phi-accrual* (usado no Cassandra e no Akka), não dão um "vivo/morto" binário: calculam um grau de suspeita a partir do histórico de atrasos dos sinais de vida.

## O timeout ambíguo

O timeout ambíguo explica por que idempotência é obrigatória:

```text
Serviço de acordos ──── "debitar 100 €" ────► Provedor de pagamento
                   ◄─── (resposta perdida) ───   (o débito aconteceu)

O que o serviço de acordos sabe? Nada. As opções:
  - Desistir: o devedor pagou, mas o sistema registra como não pago.
  - Repetir sem idempotência: o devedor paga duas vezes.
  - Repetir com chave de idempotência, ou consultar o status: a única saída segura.
```

A resposta segura para "não sei se aconteceu" é sempre poder **perguntar** ou **repetir sem efeito duplicado**. As aulas 8.3 e 8.8 mostram as duas técnicas na prática.

**Um timeout maior não resolve?** Reduz a frequência, mas não elimina: sempre existe uma chance de a resposta se perder depois do processamento. E timeouts longos têm o seu próprio custo: threads e conexões presas, e falhas em cascata (tópico 12).

## Gray failures

São falhas em que o sistema parece saudável por um ângulo e quebrado por outro: um nó com o disco quase cheio que responde aos health checks mas demora 5 segundos nas consultas; uma réplica que perdeu a conexão com uma dependência e falha só em 10% das requisições; um pod com uma conexão de banco envenenada. Os health checks (que testam algo simples) passam; os usuários (que fazem operações reais) sofrem.

Como detectar: medir o que o **usuário** vê (taxa de erros e latência por instância, não só a média geral), comparar instâncias entre si (uma com 3 vezes mais erros que as outras é suspeita), e health checks que exercitam o caminho real em vez de só responder "estou vivo" (com o cuidado da aula 6.8 para não derrubar tudo por uma dependência).

## Falha parcial como estado normal

Com 30 serviços, 3 bancos, 2 brokers e dezenas de pods, a chance de **tudo** estar funcionando perfeitamente num dado momento é pequena. O sistema precisa ser desenhado para operar bem com partes degradadas: timeouts, fallbacks, filas que absorvem a indisponibilidade de consumidores, e funcionalidades que se desligam sem derrubar o resto (tópico 12).

**Exercício:** escolha um fluxo do seu sistema que chama outro serviço e escreva o que acontece em cada tipo de falha (crash com reinício, omissão da requisição, omissão da resposta, falha parcial e gray failure). Identifique qual deles hoje causaria dados inconsistentes.

- [ ] Sei diferenciar modelos de falha (crash-stop, crash-recovery, omissão, bizantina) e modelos de tempo
- [ ] Sei explicar o timeout ambíguo e suas consequências
- [ ] Sei o que é uma gray failure e por que é difícil de detectar
- [ ] Sei por que falha parcial é o estado normal num sistema distribuído
- [ ] Sei por que um nó morto e um nó lento são indistinguíveis para quem chama

---

[← 10.1 As falácias da computação distribuída](01-as-falacias-da-computacao-distribuida.md) · [← Índice](README.md) · [10.3 Replicação →](03-replicacao.md)

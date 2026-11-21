# 10.2 Modelos de falha

Saber **como** as coisas falham orienta como se proteger:

- **Crash:** o nó para e não responde mais. É o caso mais fácil, porque é claro.
- **Omissão:** mensagens se perdem pelo caminho, na ida ou na volta.
- **Timeout ambíguo:** você não recebeu resposta e **não sabe** se o pedido chegou, se foi processado, ou se apenas a resposta se perdeu. É o caso mais importante do dia a dia.
- **Falha parcial:** parte do sistema funciona e parte não, ao mesmo tempo. Num monólito, ou tudo funciona ou tudo cai; num sistema distribuído, o estado normal é "algo está quebrado em algum lugar".
- **Gray failure:** o nó responde, mas lento ou errado às vezes. Os health checks passam, e os usuários sofrem. É a mais difícil de detectar.
- **Falha bizantina:** um nó mente ou se comporta de forma maliciosa. Relevante em blockchain; raramente considerada em sistemas internos de uma empresa.

**Mesmo o crash não é tão claro assim.** Do ponto de vista de quem chama, um nó que caiu, um nó muito lento e uma rede partida são indistinguíveis: em todos os casos, a resposta não chega. Não existe forma de saber, com certeza, se o outro lado morreu. Por isso sistemas distribuídos usam timeouts e *suposições* ("se não respondeu em 10 segundos, considero morto"), e precisam lidar com o caso em que a suposição estava errada e o nó "morto" continua trabalhando (aula 10.9).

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

**Exercício:** escolha um fluxo do seu sistema que chama outro serviço e escreva o que acontece em cada um dos seis modelos de falha. Identifique qual deles hoje causaria dados inconsistentes.

- [ ] Sei explicar o timeout ambíguo e suas consequências
- [ ] Sei o que é uma gray failure e por que é difícil de detectar
- [ ] Sei por que falha parcial é o estado normal num sistema distribuído
- [ ] Sei por que um nó morto e um nó lento são indistinguíveis para quem chama

---

[← 10.1 As falácias da computação distribuída](01-as-falacias-da-computacao-distribuida.md) · [← Índice](README.md) · [10.3 Replicação →](03-replicacao.md)

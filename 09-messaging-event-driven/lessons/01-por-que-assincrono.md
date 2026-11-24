# 9.1 Por que assíncrono

Na comunicação **síncrona** (HTTP, gRPC), quem chama espera a resposta. Se o outro serviço está lento ou fora, quem chama também fica lento ou falha, e a falha se propaga pela cadeia. Na comunicação **assíncrona**, o produtor publica uma mensagem num broker e segue em frente; o consumidor processa quando puder.

Pense na disponibilidade de uma cadeia síncrona: se o serviço A chama B, que chama C, e cada um tem 99,9% de disponibilidade, a operação inteira tem cerca de 99,7%. Cada dependência síncrona soma a sua indisponibilidade à sua. Com mensagens, a indisponibilidade de C não impede A de aceitar o pedido; o trabalho apenas atrasa.

## O que se ganha

- **Desacoplamento temporal:** o consumidor pode estar fora do ar por uma hora; as mensagens esperam no broker.
- **Absorção de picos:** no início do mês chegam 50 mil eventos de vencimento em minutos; a fila acumula e os consumidores processam no seu ritmo, sem derrubar ninguém.
- **Vários consumidores para o mesmo fato:** "pagamento registrado" interessa a faturas, notificações, contabilidade e analytics, e o produtor nem precisa saber quem são.
- **Escala independente:** mais consumidores quando a fila cresce.

O terceiro ponto muda a direção da dependência. Com chamadas síncronas, o serviço de pagamentos precisaria conhecer e chamar cada interessado, e mudar a cada interessado novo. Com eventos, ele publica o fato, e quem precisar se inscreve. Um serviço de analytics novo pode ser criado sem nenhuma mudança em pagamentos.

## O que se paga

- **Consistência eventual:** o resultado não aparece imediatamente; a tela pode mostrar um dado alguns segundos desatualizado.
- **Mais difícil de depurar:** o fluxo atravessa vários serviços sem uma pilha de chamadas; tracing distribuído vira obrigatório.
- **Novos problemas:** mensagens duplicadas, fora de ordem, perdidas ou que nunca conseguem ser processadas.
- **Mais infraestrutura** para operar e monitorar.

Também muda a forma de perceber falhas: numa chamada síncrona, um erro volta imediatamente para quem chamou. Num fluxo assíncrono, uma mensagem que falha vai para um dead letter topic (aula 9.7) e o usuário não fica sabendo, a menos que alguém monitore. **Atraso do consumidor** (*consumer lag*: quantas mensagens estão esperando) vira uma métrica essencial: um lag que cresce é o equivalente assíncrono de um serviço lento.

**"Fila" esconde problemas de capacidade?** Até certo ponto, é exatamente para isso que serve: absorver picos. Mas se o consumidor é, em média, mais lento que o produtor, o lag cresce para sempre e o atraso vira horas ou dias. A fila compra tempo, não capacidade.

## Quando usar cada um

Regra prática: use comunicação síncrona quando quem chama **precisa da resposta para continuar** (validar um token, consultar um saldo para mostrar na tela). Use assíncrona para **notificar fatos** que outros sistemas devem conhecer e para **trabalho que pode acontecer depois** (enviar uma carta, gerar um relatório, atualizar um índice de busca).

Um padrão comum combina os dois: a requisição HTTP faz síncronamente a parte essencial (validar e registrar o pagamento, numa transação local) e responde rapidamente; o resto (quitar a fatura, notificar, contabilizar) acontece por eventos. Se o trabalho é longo, responda `202 Accepted` com um endpoint para consultar o andamento (aula 8.1).

**E "request-reply" sobre mensagens?** É possível (enviar um comando e esperar a resposta numa fila de retorno), mas você paga a complexidade do assíncrono sem o ganho de desacoplamento temporal: quem envia continua esperando. Normalmente, se precisa da resposta agora, uma chamada síncrona é mais simples.

## Riscos: quando assíncrono atrapalha

- **Event-driven spaghetti:** quando cada serviço reage a eventos de outros e publica os seus, o acoplamento não some, só fica escondido. Sem um mapa de quem publica e quem consome cada evento, ninguém sabe o que quebra ao mudar um deles.
- **O broker vira ponto único de falha:** se o Kafka cai, nada de novo é publicado nem consumido; ele precisa de replicação, monitoramento e operação à altura.
- **Sem *read-your-writes*:** o usuário paga e, ao recarregar a tela, ainda vê a parcela em aberto, porque a projeção ainda não chegou. A tela precisa lidar com isso (aula 9.10).
- **Testar é mais caro:** o resultado aparece "depois", e o teste precisa esperar e tolerar duplicatas e reordenação.

Para rastrear um fluxo que atravessa serviços, o contexto de trace (o header `traceparent` do padrão W3C) precisa viajar nos headers da mensagem. No Spring Kafka isso é feito pela observabilidade do Micrometer: em Spring Boot, ligue `spring.kafka.template.observation-enabled` e `spring.kafka.listener.observation-enabled` (aulas 17.5 e 17.6).

**Exercício:** desenhe o fluxo "devedor paga uma parcela pelo portal" no seu domínio, listando cada passo e marcando se deve ser síncrono ou assíncrono, com a justificativa. Identifique onde a consistência eventual seria visível para o usuário e como a tela deveria lidar com isso.

- [ ] Sei escolher entre síncrono e assíncrono com critérios
- [ ] Sei explicar os ganhos e os custos da comunicação assíncrona
- [ ] Sei por que o lag do consumidor é a métrica central de um fluxo assíncrono
- [ ] Sei combinar uma parte síncrona essencial com o restante por eventos
- [ ] Sei os riscos do assíncrono (acoplamento escondido, broker como ponto único de falha, falta de *read-your-writes*) e como propagar o contexto de trace

**Versões verificadas em nov/2026:** Spring Boot 4.1 e Spring Kafka 4.1 (observabilidade via Micrometer)

---

[← Índice](README.md) · [9.2 Filas versus logs →](02-filas-versus-logs.md)

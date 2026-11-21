# 12.5 Bulkhead

O nome vem das divisórias estanques de um navio: se um compartimento inunda, os outros continuam secos e o navio não afunda. Em software, significa **separar os recursos por dependência**, para que uma dependência com problema consuma apenas a sua parte.

```text
Sem bulkhead:  200 threads compartilhadas
               provedor lento ocupa as 200 -> o serviço inteiro para

Com bulkhead:  provedor de pagamento: até 30 chamadas simultâneas
               serviço de clientes:   até 40 chamadas simultâneas
               provedor de SMS:       até 20 chamadas simultâneas
               provedor lento ocupa só as suas 30 -> o resto continua funcionando
```

Duas implementações: um **pool de threads separado** por dependência (isolamento forte, inclusive de timeouts, mas com custo de threads), ou um **semáforo** que limita as chamadas simultâneas (leve). Quando o limite é atingido, a chamada falha imediatamente ou espera um tempo curto.

**Qual limite usar?** A lei de Little (aula 12.1) dá o ponto de partida: chamadas simultâneas = taxa de chamadas × latência normal. Com 50 chamadas por segundo e 200 ms cada, há cerca de 10 em andamento; um limite de 30 dá folga para picos e lentidão moderada, e ainda impede que a dependência ocupe tudo. Respeite também o limite do parceiro (aula 8.8).

Com virtual threads, threads deixam de ser o recurso escasso, e o bulkhead passa a ser essencialmente um `Semaphore` (ou o `@Bulkhead` do Resilience4j em modo semáforo) limitando as chamadas simultâneas por dependência. Isso também protege a **dependência**: sem esse limite, milhares de virtual threads poderiam disparar milhares de chamadas ao mesmo tempo contra um parceiro.

**O pool de conexões do banco também é um bulkhead?** É, de certa forma: ele limita quantas operações simultâneas chegam ao banco (aula 7.7). E, se vários tipos de trabalho (requisições de usuários e um job pesado) compartilham o mesmo pool, o job pode esgotar o pool e afetar os usuários. Pools separados, ou limites de concorrência no job, aplicam o mesmo princípio.

```yaml
resilience4j.bulkhead.instances.provedorPagamento:
  max-concurrent-calls: 30
  max-wait-duration: 50ms     # espera no máximo 50 ms por uma vaga; depois falha rápido
```

O bulkhead aparece também em níveis maiores: instâncias separadas do serviço para clientes diferentes (um credor muito grande com os seus próprios pods), filas e consumidores separados por prioridade, e células (cópias independentes do sistema inteiro, cada uma atendendo uma fração dos clientes). A ideia é sempre a mesma: limitar o raio de impacto de uma falha.

**Exercício:** num serviço com duas dependências, torne uma delas extremamente lenta durante um teste de carga. Mostre que, sem bulkhead, os endpoints que usam apenas a outra dependência também param; depois aplique bulkhead e mostre que eles continuam respondendo.

- [ ] Sei aplicar bulkhead por dependência
- [ ] Sei a diferença entre bulkhead por pool e por semáforo
- [ ] Sei usar bulkhead com virtual threads
- [ ] Sei dimensionar o limite do bulkhead com a lei de Little

---

[← 12.4 Circuit breaker](04-circuit-breaker.md) · [← Índice](README.md) · [12.6 Rate limiting, load shedding e backpressure →](06-rate-limiting-load-shedding-e-backpressure.md)

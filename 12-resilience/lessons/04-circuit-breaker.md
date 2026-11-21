# 12.4 Circuit breaker

O circuit breaker funciona como o disjuntor de uma casa. Ele observa as chamadas a uma dependência e tem três estados:

```text
         taxa de falha ou de lentidão acima do limite
 FECHADO ─────────────────────────────────────────────► ABERTO
 (chamadas passam)                                      (chamadas falham na hora, sem tentar)
     ▲                                                       │
     │ chamadas de teste deram certo           depois de um  │
     │                                         tempo de espera
     └─────────────────── MEIO-ABERTO ◄──────────────────────┘
                         (deixa passar poucas chamadas de teste;
                          se falharem, volta para ABERTO)
```

Com o circuito aberto, as chamadas falham imediatamente, o que tem dois benefícios: o seu serviço não gasta threads e conexões esperando por algo que vai falhar, e a dependência ganha tempo para se recuperar sem ser bombardeada.

**Isso não é igual a um timeout curto?** Não. Com só o timeout, cada chamada ainda espera o tempo todo antes de falhar, e a dependência continua recebendo toda a carga. Com o circuito aberto, a falha é instantânea e a dependência não recebe nada. O timeout protege cada chamada; o circuit breaker protege o sistema quando a dependência está doente.

**O estado é por pod.** Cada instância do serviço tem o seu próprio circuit breaker, e cada uma decide sozinha com base no que observou. Isso é suficiente na prática: se a dependência está fora, todos os pods percebem em segundos.

```yaml
resilience4j.circuitbreaker.instances.provedorPagamento:
  sliding-window-type: COUNT_BASED
  sliding-window-size: 50                    # avalia as últimas 50 chamadas
  minimum-number-of-calls: 20                # não abre com pouquíssimas chamadas
  failure-rate-threshold: 50                 # abre com 50% de falhas
  slow-call-duration-threshold: 1s
  slow-call-rate-threshold: 60               # ou com 60% de chamadas lentas
  wait-duration-in-open-state: 30s
  permitted-number-of-calls-in-half-open-state: 5
  ignore-exceptions: com.exemplo.PagamentoRecusadoException   # recusa de negócio não é falha da dependência
```

Detalhes importantes: considerar **chamadas lentas** como falhas (não só erros), porque lentidão é o caso mais perigoso; não contar **erros de negócio** (um pagamento recusado por saldo) como falha da dependência; e decidir o que devolver com o circuito aberto: um fallback (aula 12.7) ou um erro claro e rápido (503). Gere alertas quando um circuito abrir: é um sinal forte de que algo está errado.

**Um circuit breaker por quê?** Normalmente, por dependência (um por provedor). Se a mesma dependência tem operações com perfis muito diferentes (uma consulta rápida e um relatório lento), circuitos separados evitam que a operação lenta abra o circuito da rápida. E, para uma dependência com várias instâncias de comportamento diferente (um parceiro com endpoints por região), um circuito por instância.

**Valores iniciais:** `minimum-number-of-calls` evita abrir o circuito com 2 falhas em 3 chamadas num momento de pouco tráfego; `wait-duration-in-open-state` deve ser longo o bastante para a dependência se recuperar, mas não tanto que o serviço fique degradado mais do que o necessário. Ajuste com dados reais e testes (aula 12.9).

**Exercício:** configure um circuit breaker para uma dependência simulada. Torne-a lenta por 1 minuto durante um teste de carga e observe as transições de estado nas métricas, o tempo de resposta do seu serviço e a carga que a dependência recebe enquanto o circuito está aberto.

- [ ] Sei explicar os três estados e as transições
- [ ] Sei configurar limites de falha e de lentidão
- [ ] Sei separar erros de negócio de falhas da dependência
- [ ] Sei por que circuit breaker e timeout são complementares
- [ ] Sei definir a granularidade dos circuitos

---

[← 12.3 Retries](03-retries.md) · [← Índice](README.md) · [12.5 Bulkhead →](05-bulkhead.md)

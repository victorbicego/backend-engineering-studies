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
  record-failure-predicate: com.exemplo.FalhaDaDependencia    # só conta como falha o que é culpa da dependência
  ignore-exceptions: com.exemplo.PagamentoRecusadoException   # recusa de negócio não é falha da dependência
```

```java
// Conta como falha: timeouts, erros de rede e 5xx. Um 4xx é erro de quem chamou, não da dependência.
public class FalhaDaDependencia implements Predicate<Throwable> {
    @Override
    public boolean test(Throwable e) {
        return e instanceof ResourceAccessException        // timeout, conexão recusada (RestClient)
            || e instanceof HttpServerErrorException;      // 5xx
    }
}
```

**Por que o predicado?** Por padrão, o Resilience4j conta **qualquer** exceção como falha. Com o `RestClient`, um 404 ou um 422 vira `HttpClientErrorException`, e uma rajada de requisições inválidas de um cliente abriria o circuito de uma dependência perfeitamente saudável. O `record-failure-predicate` (ou `record-exceptions`, com a lista de tipos) define o que é falha. Já as exceções em `ignore-exceptions` não contam **nem como sucesso nem como falha**: elas simplesmente não entram na janela, o que muda a taxa calculada (um circuito com muitas recusas de negócio terá uma janela mais "lenta" para encher).

Detalhes importantes: considerar **chamadas lentas** como falhas (não só erros), porque lentidão é o caso mais perigoso; não contar **erros de negócio** (um pagamento recusado por saldo) como falha da dependência; e decidir o que devolver com o circuito aberto: um fallback (aula 12.7) ou um erro claro e rápido (503). Gere alertas quando um circuito abrir: é um sinal forte de que algo está errado.

**Um circuit breaker por quê?** Normalmente, por dependência (um por provedor). Se a mesma dependência tem operações com perfis muito diferentes (uma consulta rápida e um relatório lento), circuitos separados evitam que a operação lenta abra o circuito da rápida. E, para uma dependência com várias instâncias de comportamento diferente (um parceiro com endpoints por região), um circuito por instância.

**Valores iniciais:** `minimum-number-of-calls` evita abrir o circuito com 2 falhas em 3 chamadas num momento de pouco tráfego; `wait-duration-in-open-state` deve ser longo o bastante para a dependência se recuperar, mas não tanto que o serviço fique degradado mais do que o necessário. Ajuste com as métricas de produção (taxa de falha e de lentidão por dependência, aula 17.3) e confirme o comportamento com testes de carga. Os experimentos de chaos (aula 12.9) servem para verificar que o circuito **abre e fecha** como planejado, não para escolher os números.

**Quando não usar, e onde mais isso existe.** Com pouquíssimo tráfego (algumas chamadas por minuto), o circuito quase nunca atinge o `minimum-number-of-calls` e vira ruído: prefira só timeout e retry. Se o sistema roda numa malha de serviço ou atrás de um balanceador como o Envoy, a *outlier detection* faz algo parecido **por instância**: tira da rotação o pod da dependência que está falhando, enquanto o circuit breaker na aplicação protege contra a dependência inteira. Os dois se complementam. Um risco sutil: se todos os pods abrirem o circuito ao mesmo tempo, todos passam a meio-aberto ao mesmo tempo e mandam juntos as chamadas de teste; com muitos pods, isso é uma pequena rajada contra uma dependência que acabou de voltar.

**Exercício:** configure um circuit breaker para uma dependência simulada. Torne-a lenta por 1 minuto durante um teste de carga e observe as transições de estado nas métricas, o tempo de resposta do seu serviço e a carga que a dependência recebe enquanto o circuito está aberto.

- [ ] Sei explicar os três estados e as transições
- [ ] Sei configurar limites de falha e de lentidão
- [ ] Sei separar erros de negócio e erros 4xx de falhas da dependência com `record-failure-predicate`
- [ ] Sei por que circuit breaker e timeout são complementares
- [ ] Sei definir a granularidade dos circuitos
- [ ] Sei quando o circuit breaker é ruído e como ele se relaciona com a outlier detection da malha

**Versões verificadas em nov/2026:** Resilience4j 2.4 (`resilience4j-spring-boot4`), Spring Framework 7 (`RestClient`)

---

[← 12.3 Retries](03-retries.md) · [← Índice](README.md) · [12.5 Bulkhead →](05-bulkhead.md)

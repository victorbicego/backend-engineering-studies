# 12.8 Resilience4j na prática

O Resilience4j implementa todos esses padrões como decoradores combináveis, com anotações para Spring e métricas automáticas no Micrometer.

```java
@Service
class PagamentoGateway {

    @CircuitBreaker(name = "provedorPagamento", fallbackMethod = "pagamentoPendente")
    @Retry(name = "provedorPagamento")
    @Bulkhead(name = "provedorPagamento")
    public ResultadoPagamento cobrar(Cobranca c) {
        return provedor.cobrar(c.referencia(), c.valor());     // a referência garante idempotência no provedor
    }

    // Mesmos parâmetros + a exceção
    private ResultadoPagamento pagamentoPendente(Cobranca c, Exception e) {
        filaReprocessamento.enfileirar(c);
        return ResultadoPagamento.pendente(c.id());
    }
}
```

```yaml
resilience4j.retry.instances.provedorPagamento:
  max-attempts: 3
  wait-duration: 200ms
  enable-exponential-backoff: true
  exponential-backoff-multiplier: 2
  enable-randomized-wait: true          # jitter
  retry-exceptions: [java.io.IOException, org.springframework.web.client.ResourceAccessException]
  ignore-exceptions: [com.exemplo.PagamentoRecusadoException]
```

A ordem padrão de aplicação, de fora para dentro, é: **Retry → CircuitBreaker → RateLimiter → TimeLimiter → Bulkhead → a chamada**. Entenda o efeito: como o retry fica por fora do circuit breaker, cada tentativa passa pelo circuito; com o circuito aberto, todas as tentativas falham imediatamente, sem bater na dependência. A ordem pode ser alterada por configuração, mas o padrão costuma ser o mais sensato.

**E o fallback do exemplo?** Ele roda quando o circuit breaker rejeita a chamada (circuito aberto) ou quando a chamada falha depois das tentativas. No exemplo, ele enfileira a cobrança para reprocessar, o que só é seguro porque a referência da cobrança é a chave de idempotência no provedor (aula 8.3): se a cobrança original chegou a ser processada, a repetição não cobra de novo. Fallbacks que "tentam de novo depois" sempre dependem de idempotência.

**Cuidado com o fallback genérico.** Um `fallbackMethod` que recebe `Exception` também é chamado para erros que não são falhas da dependência (um bug, uma recusa de negócio). Declare fallbacks com o tipo de exceção específico, ou verifique a exceção dentro dele, para não mascarar bugs como "pendente".

Acompanhe as métricas no Grafana: estado de cada circuito, taxa de falhas e de chamadas lentas, chamadas rejeitadas pelo bulkhead e pelo rate limiter, e número de retries. Nos testes, o Resilience4j permite forçar estados (`transitionToOpenState`) para validar o comportamento.

As anotações funcionam por proxy, com as mesmas limitações do `@Transactional` (aula 6.2): chamadas internas não são protegidas. E combine com cuidado com `@Transactional`: o retry deve ficar fora da transação, para que cada tentativa use uma transação nova.

**Alternativa no Spring Framework 7.** Para casos simples, o próprio Spring passou a oferecer `@Retryable` (com backoff, jitter e exceções incluídas ou excluídas) e `@ConcurrencyLimit` (um bulkhead por semáforo), ativados com `@EnableResilientMethods` (aula 6.10). Eles evitam uma dependência extra quando você só precisa de retry e de limite de concorrência. Para circuit breaker, rate limiter, time limiter e métricas detalhadas de cada padrão, o Resilience4j continua sendo a escolha mais completa.

**Exercício:** proteja a chamada ao provedor de pagamento do projeto integrador com retry, circuit breaker, bulkhead e fallback. Crie um painel com as métricas do Resilience4j e escreva testes que forçam o circuito aberto e verificam o fallback.

- [ ] Sei combinar os padrões com Resilience4j
- [ ] Sei a ordem de aplicação e o seu efeito
- [ ] Monitoro as métricas de resiliência
- [ ] Sei por que fallbacks que reprocessam dependem de idempotência
- [ ] Declaro fallbacks para exceções específicas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-29 — Retry with jitter, circuit breaker, bulkhead and fallback](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-29-retry-with-jitter-circuit-breaker-bulkhead-and-fallback.md)

---

[← 12.7 Fallbacks e degradação graciosa](07-fallbacks-e-degradacao-graciosa.md) · [← Índice](README.md) · [12.9 Chaos engineering →](09-chaos-engineering.md)

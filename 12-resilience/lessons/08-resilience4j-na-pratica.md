# 12.8 Resilience4j na prática

O Resilience4j implementa os padrões de proteção contra dependências (retry, circuit breaker, bulkhead, rate limiter e time limiter) como decoradores combináveis, com anotações para Spring e métricas automáticas no Micrometer. Load shedding, backpressure e limites adaptativos (aula 12.6) ficam de fora: eles exigem outras peças.

No Spring Boot 4, use o starter específico, e lembre que as anotações dependem de AOP:

```xml
<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-spring-boot4</artifactId>   <!-- o -spring-boot3 é para o Boot 3 -->
    <version>2.4.0</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aspectj</artifactId> <!-- no Boot 3, spring-boot-starter-aop -->
</dependency>
```

```java
@Service
class PagamentoGateway {

    @Retry(name = "provedorPagamento", fallbackMethod = "pagamentoPendente")   // fallback na camada mais externa
    @CircuitBreaker(name = "provedorPagamento")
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
  retry-exceptions:
    - java.io.IOException
    - org.springframework.web.client.ResourceAccessException      # timeouts e conexão recusada
    - org.springframework.web.client.HttpServerErrorException     # 5xx (502, 503, 504), como na aula 12.3
  ignore-exceptions: [com.exemplo.PagamentoRecusadoException]
```

Sobre o jitter: o `enable-randomized-wait` sorteia a espera em torno do valor calculado, com o `randomized-wait-factor` padrão de 0,5 (±50%). Não é o *full jitter* da aula 12.3 (aleatório entre zero e o teto), mas já espalha bem as tentativas; para o full jitter exato, é preciso uma `IntervalBiFunction` própria.

A ordem padrão de aplicação, de fora para dentro, é: **Retry → CircuitBreaker → RateLimiter → TimeLimiter → Bulkhead → a chamada**. Entenda o efeito: como o retry fica por fora do circuit breaker, cada tentativa passa pelo circuito; com o circuito aberto, todas as tentativas falham imediatamente, sem bater na dependência. A ordem pode ser alterada por configuração, mas o padrão costuma ser o mais sensato.

**Onde declarar o fallback?** Cada `fallbackMethod` vale para a camada da anotação em que foi declarado. Se ele estivesse no `@CircuitBreaker`, que fica **dentro** do retry, o fallback engoliria a exceção já na primeira falha, devolveria "pendente", e o `@Retry` nunca veria um erro: **nenhuma retentativa aconteceria**. Declarado no `@Retry`, a camada mais externa, ele roda só quando as tentativas se esgotam, ou quando o circuito aberto rejeita a chamada (a `CallNotPermittedException` não está em `retry-exceptions`, então não é repetida e vai direto para o fallback). Confirme isso com um teste: a dependência falhando sempre, verifique que ela foi chamada 3 vezes antes de o fallback rodar.

**E o fallback do exemplo?** Ele enfileira a cobrança para reprocessar, o que só é seguro porque a referência da cobrança é a chave de idempotência no provedor (aula 8.3): se a cobrança original chegou a ser processada, a repetição não cobra de novo. Fallbacks que "tentam de novo depois" sempre dependem de idempotência.

**Cuidado com o fallback genérico.** Um `fallbackMethod` que recebe `Exception` também é chamado para erros que não são falhas da dependência (um bug, uma recusa de negócio). Declare fallbacks com o tipo de exceção específico, ou verifique a exceção dentro dele, para não mascarar bugs como "pendente".

Acompanhe as métricas no Grafana: estado de cada circuito, taxa de falhas e de chamadas lentas, chamadas rejeitadas pelo bulkhead e pelo rate limiter, e número de retries. Nos testes, o Resilience4j permite forçar estados (`transitionToOpenState`) para validar o comportamento.

As anotações funcionam por proxy, com as mesmas limitações do `@Transactional` (aula 6.2): chamadas internas não são protegidas. E combine com cuidado com `@Transactional`: o retry deve ficar fora da transação, para que cada tentativa use uma transação nova.

**E o timeout total?** A aula 12.2 sugere um limite de tempo para a operação inteira. O `@TimeLimiter` do Resilience4j só funciona com métodos que devolvem `CompletionStage` ou `Future`; num método bloqueante como o do exemplo, ele não se aplica. Para código bloqueante, o timeout certo é o do próprio cliente HTTP (aula 12.2).

**Alternativa no Spring Framework 7.** O próprio Spring passou a oferecer `@Retryable` e `@ConcurrencyLimit`, ativados com `@EnableResilientMethods` (aula 6.10), além do `RetryTemplate` e da `RetryPolicy` programáticos (pacote `org.springframework.core.retry`), para quando a lógica de retry não cabe numa anotação. As diferenças importam:

| | Spring Framework 7 | Resilience4j |
|---|---|---|
| Retry | `@Retryable`: por padrão repete **qualquer** exceção, `maxRetries = 3` (4 chamadas), atraso de 1 s, sem jitter a menos que configurado | `@Retry`, com lista de exceções, backoff e jitter configuráveis |
| Limite de concorrência | `@ConcurrencyLimit`: **bloqueia** quem passa do limite, sem tempo máximo de espera e sem rejeição | `@Bulkhead`: rejeita depois de `max-wait-duration` (fail-fast, aula 12.5) |
| Circuit breaker, rate limiter, time limiter | não tem | tem |
| Métricas por padrão | não | sim, no Micrometer |
| Ordem com `@Transactional` | retry sempre por fora, por construção | depende da ordem dos aspectos (configurável) |
| Retry budget | não | não (aula 12.3) |

Regra prática: só precisa de um retry simples em volta de uma operação interna (um conflito de serialização no banco, aula 7.4)? O `@Retryable` do Spring basta e evita uma dependência. Chamadas a dependências externas, que precisam de circuit breaker, bulkhead com rejeição e métricas? Resilience4j.

**Exercício:** proteja a chamada ao provedor de pagamento do projeto integrador com retry, circuit breaker, bulkhead e fallback. Crie um painel com as métricas do Resilience4j e escreva testes que forçam o circuito aberto e verificam o fallback.

- [ ] Sei combinar os padrões com Resilience4j
- [ ] Sei a ordem de aplicação e o seu efeito
- [ ] Monitoro as métricas de resiliência
- [ ] Sei por que fallbacks que reprocessam dependem de idempotência
- [ ] Declaro fallbacks para exceções específicas, na camada certa (o `@Retry`, quando há retry)
- [ ] Sei quando o `@Retryable` do Spring basta e quando preciso do Resilience4j

**Versões verificadas em nov/2026:** Resilience4j 2.4 (`resilience4j-spring-boot4`), Spring Boot 4.1 (`spring-boot-starter-aspectj`), Spring Framework 7

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-29 — Retry with jitter, circuit breaker, bulkhead and fallback](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-29-retry-with-jitter-circuit-breaker-bulkhead-and-fallback.md)

---

[← 12.7 Fallbacks e degradação graciosa](07-fallbacks-e-degradacao-graciosa.md) · [← Índice](README.md) · [12.9 Chaos engineering →](09-chaos-engineering.md)

# 12.3 Retries

Retry resolve bem falhas **transitórias** (uma conexão que caiu, um pod reiniciando, um pico momentâneo). Mal usado, transforma um problema pequeno numa queda total. Regras:

- **Só para erros transitórios:** timeout, 502, 503, 504, conexão recusada. Nunca para 400, 401, 403, 404 ou 422: vai falhar de novo.
- **Só para operações idempotentes**, ou com idempotency key (tópico 8). Repetir uma cobrança sem idempotência é o jeito mais rápido de cobrar duas vezes.
- **Backoff exponencial com jitter:** espere cada vez mais entre as tentativas (100 ms, 200 ms, 400 ms) **e** com um fator aleatório. Sem jitter, todos os clientes que falharam juntos tentam de novo juntos, criando picos sincronizados.
- **Poucas tentativas:** 2 ou 3 tentativas **no total**, contando a primeira chamada. Cuidado com a nomenclatura de cada biblioteca: no Resilience4j, `max-attempts: 3` são 3 chamadas; no `@Retryable` do Spring Framework 7, `maxRetries = 3` são 3 **retentativas**, ou seja, 4 chamadas. E limite os retries também no agregado, com um **retry budget** (abaixo).
- **Retry em uma camada só:**

```text
Gateway (3 tentativas) -> Serviço A (3 tentativas) -> Serviço B (3 tentativas) -> Provedor
Uma falha no provedor gera 3 × 3 × 3 = 27 chamadas ao provedor que já está com problema.
```

O 27 ainda é otimista: muitos clientes já fazem retry **por padrão**, sem que você escreva uma linha. O AWS SDK repete chamadas com erro (3 tentativas no modo padrão), drivers de banco reconectam, o producer do Kafka repete envios, e uma malha de serviço (Istio, Linkerd) pode ter a sua própria política. Antes de adicionar um retry, descubra quantos já existem no caminho.

Por que retry funciona? Muitas falhas duram milissegundos: uma conexão reaproveitada do pool que o servidor já tinha fechado, um pod que acabou de sair de rotação, um failover de banco (aula 10.3). Uma segunda tentativa, um pouco depois, quase sempre funciona. O problema é quando a falha não é momentânea: aí cada retry é carga extra sobre quem já está sobrecarregado.

**Em qual camada fazer o retry?** Normalmente, o mais perto possível da dependência que falhou (o serviço que a chama diretamente), porque é ele que sabe se o erro é transitório e se a operação é idempotente. As camadas acima não repetem; propagam o erro rapidamente.

**429 e `Retry-After`:** um 429 (limite de taxa) ou um 503 com `Retry-After` dizem exatamente quanto esperar. Respeite o valor, em vez do backoff calculado.

```java
// Backoff exponencial com "full jitter": espera aleatória entre 0 e o teto da tentativa
long esperaMs(int tentativa) {
    long teto = Math.min(5_000, 100L * (1L << tentativa));     // 100, 200, 400, 800... até 5 s
    return ThreadLocalRandom.current().nextLong(teto + 1);
}
```

**Por que "full jitter" (aleatório entre 0 e o teto) e não um pequeno ruído?** Um ruído de ±10% ainda deixa os clientes agrupados em torno dos mesmos instantes. Espalhar as esperas por todo o intervalo distribui as retentativas de forma quase uniforme, e a dependência recebe uma carga contínua e menor, em vez de ondas. A análise da AWS no artigo "Exponential Backoff And Jitter" é uma ótima referência.

**Retry e circuit breaker juntos:** quando o circuit breaker abre (aula 12.4), as retentativas falham imediatamente, sem chegar à dependência. É isso que impede o retry de manter uma dependência doente sob ataque.

## Retry budget

Limitar as tentativas **por requisição** (no máximo 3) não protege contra uma tempestade de retries: se todas as requisições estão falhando, cada uma faz as suas 3 tentativas, e a carga sobre a dependência triplica exatamente quando ela está pior. O **retry budget** limita os retries em relação ao tráfego total do cliente. O algoritmo mais comum é um balde de fichas:

- cada chamada bem-sucedida **adiciona** uma fração de ficha ao balde (por exemplo, 0,1);
- cada retry **consome** uma ficha inteira;
- o balde tem um teto (por exemplo, 10 fichas); sem ficha, não há retry, e o erro é devolvido na hora.

Com uma ficha a cada 10 sucessos, os retries ficam limitados a cerca de 10% do tráfego. No exemplo das três camadas: sem budget, uma falha geral gera até 27 vezes a carga; com um budget de 10% em cada camada, a carga fica no máximo em torno de 1,1³ ≈ 1,33 vez, e, com retry numa camada só, em 1,1 vez. É o mecanismo do *retry throttling* do gRPC (`maxTokens` e `tokenRatio`), do `retry_budget` do Envoy e do Finagle. Atenção: **nem o Resilience4j nem o `@Retryable` do Spring Framework 7 implementam retry budget**; se você precisar dele na aplicação, implemente o balde (algumas dezenas de linhas, com um `AtomicLong` por dependência) ou deixe o retry para a malha de serviço, que já o oferece.

## Hedging: atacar a latência de cauda

O retry reage a **erros**. O *hedging* ataca a **lentidão**: se a resposta não chegou até o p95 da latência normal, envie uma segunda requisição idêntica (para outra instância) e use a que chegar primeiro, cancelando a outra. A ideia vem do artigo "The Tail at Scale" (Dean e Barroso, Google): com um custo pequeno de carga extra (só cerca de 5% das requisições ganham uma cópia), o p99 cai muito, porque a lentidão costuma ser de uma instância específica (uma pausa de GC, um vizinho barulhento).

| | Retry | Hedging |
|---|---|---|
| Dispara quando | a chamada **falha** | a chamada **demora** mais que um limite (p95) |
| Chamadas em paralelo | não (uma depois da outra) | sim (duas ao mesmo tempo) |
| Melhora | a taxa de sucesso | a latência de cauda (p99) |

Só use hedging em operações **idempotentes**, de preferência leituras, e com um limite de carga extra (o mesmo raciocínio do budget). Não use quando a lentidão é da dependência inteira (sobrecarga): aí a segunda cópia só piora. O gRPC suporta hedging nativamente (`hedgingPolicy`), assim como o Envoy.

**Exercício:** simule 100 clientes chamando um serviço que fica fora por 5 segundos e volta. Grave o número de requisições por segundo que o serviço recebe ao voltar com retry sem backoff, com backoff exponencial sem jitter e com full jitter. Faça um gráfico e compare os picos. Depois, adicione um retry budget de 10% e compare a carga durante a queda. Por fim, liste todos os lugares do seu serviço onde há retry implícito (SDKs, drivers, proxies).

- [ ] Sei quando fazer e quando não fazer retry
- [ ] Sei por que o jitter é necessário
- [ ] Sei identificar retries multiplicados em camadas
- [ ] Faço retry só na camada mais próxima da dependência
- [ ] Respeito o `Retry-After` quando ele vem na resposta
- [ ] Sei por que um limite por requisição não basta e como funciona um retry budget
- [ ] Sei a diferença entre retry e hedging, e quando não usar hedging

**Versões verificadas em nov/2026:** Resilience4j 2.4, Spring Framework 7 (`@Retryable`), gRPC (retry throttling e `hedgingPolicy`), AWS SDK for Java 2.x (modo de retry padrão)

---

[← 12.2 Timeouts](02-timeouts.md) · [← Índice](README.md) · [12.4 Circuit breaker →](04-circuit-breaker.md)

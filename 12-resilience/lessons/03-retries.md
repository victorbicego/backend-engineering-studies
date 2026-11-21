# 12.3 Retries

Retry resolve bem falhas **transitórias** (uma conexão que caiu, um pod reiniciando, um pico momentâneo). Mal usado, transforma um problema pequeno numa queda total. Regras:

- **Só para erros transitórios:** timeout, 502, 503, 504, conexão recusada. Nunca para 400, 401, 403, 404 ou 422: vai falhar de novo.
- **Só para operações idempotentes**, ou com idempotency key (tópico 8). Repetir uma cobrança sem idempotência é o jeito mais rápido de cobrar duas vezes.
- **Backoff exponencial com jitter:** espere cada vez mais entre as tentativas (100 ms, 200 ms, 400 ms) **e** com um fator aleatório. Sem jitter, todos os clientes que falharam juntos tentam de novo juntos, criando picos sincronizados.
- **Poucas tentativas:** 2 ou 3. Um **retry budget** (por exemplo, retries no máximo 10% do total de chamadas) impede que os retries dobrem a carga quando tudo está falhando.
- **Retry em uma camada só:**

```text
Gateway (3 tentativas) -> Serviço A (3 tentativas) -> Serviço B (3 tentativas) -> Provedor
Uma falha no provedor gera 3 × 3 × 3 = 27 chamadas ao provedor que já está com problema.
```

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

**Exercício:** simule 100 clientes chamando um serviço que fica fora por 5 segundos e volta. Grave o número de requisições por segundo que o serviço recebe ao voltar com retry sem backoff, com backoff exponencial sem jitter e com full jitter. Faça um gráfico e compare os picos.

- [ ] Sei quando fazer e quando não fazer retry
- [ ] Sei por que o jitter é necessário
- [ ] Sei identificar retries multiplicados em camadas
- [ ] Faço retry só na camada mais próxima da dependência
- [ ] Respeito o `Retry-After` quando ele vem na resposta

---

[← 12.2 Timeouts](02-timeouts.md) · [← Índice](README.md) · [12.4 Circuit breaker →](04-circuit-breaker.md)

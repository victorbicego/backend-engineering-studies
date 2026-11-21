# 11.7 Redis a fundo

O Redis é muito mais que um cache chave-valor. As estruturas de dados resolvem problemas que, de outra forma, exigiriam código complexo:

| Estrutura | Operações | Uso típico |
| --- | --- | --- |
| String | `GET`, `SET` com `EX`/`NX`, `INCR` | Cache simples, contadores, locks |
| Hash | `HSET`, `HGET`, `HINCRBY` | Objetos com campos (sessão, perfil) |
| List | `LPUSH`, `RPOP`, `LRANGE` | Filas simples, últimos N itens |
| Set | `SADD`, `SISMEMBER`, `SINTER` | Conjuntos únicos, deduplicação |
| Sorted set | `ZADD`, `ZRANGE`, `ZRANGEBYSCORE` | Rankings, filas por prioridade ou por horário, janelas de tempo |
| Stream | `XADD`, `XREADGROUP` | Log de eventos com consumer groups |
| HyperLogLog | `PFADD`, `PFCOUNT` | Contar elementos únicos com pouquíssima memória |

Cada comando é **atômico**. Para várias operações atômicas juntas, use scripts **Lua** (executados inteiros, sem intercalação) ou transações `MULTI`/`EXEC`.

Por que cada comando é atômico? O Redis executa os comandos numa única thread (as versões recentes usam threads para I/O de rede, mas a execução dos comandos continua sequencial). Isso simplifica muito: não há locks, e um `INCR` nunca perde incrementos. O lado ruim: um comando lento bloqueia **todos** os outros. Evite `KEYS *` (use `SCAN`), operações sobre coleções enormes e scripts Lua longos em produção.

**Lua ou `MULTI`/`EXEC`?** Uma transação `MULTI`/`EXEC` executa os comandos juntos, mas não permite decidir com base num resultado intermediário (não dá para fazer "se o valor for maior que X, faça Y"). Para lógica condicional, use Lua. Nenhum dos dois tem rollback: se um comando falha no meio, os anteriores continuam aplicados.

```lua
-- Rate limiter de janela fixa: no máximo ARGV[1] requisições por janela de ARGV[2] segundos
local atual = redis.call('INCR', KEYS[1])
if atual == 1 then redis.call('EXPIRE', KEYS[1], ARGV[2]) end
if atual > tonumber(ARGV[1]) then return 0 end
return 1
```

O rate limiter acima é de **janela fixa**: permite até o dobro do limite na virada da janela (o limite inteiro no fim de uma janela e de novo no começo da próxima). Para limites mais precisos, use janela deslizante com sorted set ou token bucket (aula 12.6).

```java
// Fila de lembretes por horário com sorted set: score = instante de envio
redis.opsForZSet().add("lembretes", dividaId, instanteEnvio.getEpochSecond());
var vencidos = redis.opsForZSet().rangeByScore("lembretes", 0, Instant.now().getEpochSecond(), 0, 100);
```

**Persistência:** RDB (snapshots periódicos; rápido para reiniciar, mas perde as escritas desde o último snapshot) e AOF (log de todos os comandos; perde no máximo cerca de um segundo com a configuração padrão). Sem persistência, um restart perde tudo, o que é aceitável para um cache puro e inaceitável se o Redis guarda dados que não existem em outro lugar.

**O Redis pode ser o banco principal?** Para alguns dados, pode, mas lembre que tudo precisa caber em memória, e que mesmo com AOF a durabilidade é mais fraca que a de um PostgreSQL (com o padrão de `fsync` a cada segundo, um crash perde até um segundo de escritas). Para dados de negócio que não podem ser perdidos, o lugar é o banco relacional; o Redis entra como cache, contador, fila leve ou coordenação.

**Alta disponibilidade:** réplicas com **Sentinel** (failover automático do primário) ou **Redis Cluster**, que distribui as chaves em 16.384 hash slots entre vários nós. No Cluster, operações com várias chaves só funcionam se todas estiverem no mesmo slot; use hash tags (`{credor:42}:taxa` e `{credor:42}:limite`) para forçar isso. Serviços gerenciados (ElastiCache, Memorystore) cuidam de boa parte dessa operação. O Valkey é um fork open source do Redis, compatível na maioria dos casos.

**Exercício:** implemente com o Redis: (1) o rate limiter em Lua acima; (2) uma fila de lembretes com sorted set e um worker que retira os vencidos sem processamento duplicado entre dois workers; (3) uma contagem de devedores únicos que acessaram o portal por dia com HyperLogLog.

- [ ] Sei escolher a estrutura do Redis para cada caso
- [ ] Sei usar scripts Lua para operações atômicas
- [ ] Sei as opções de persistência e alta disponibilidade
- [ ] Sei por que comandos lentos bloqueiam todo o Redis
- [ ] Sei a diferença entre Lua e `MULTI`/`EXEC`

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-25 — Per-client rate limiting with Redis](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-25-per-client-rate-limiting-with-redis.md)

---

[← 11.6 Cache local versus distribuído](06-cache-local-versus-distribuido.md) · [← Índice](README.md) · [11.8 Spring Cache →](08-spring-cache.md)

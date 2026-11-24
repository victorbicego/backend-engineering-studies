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

**Lua ou `MULTI`/`EXEC`?** Uma transação `MULTI`/`EXEC` executa os comandos juntos, mas, sozinha, não permite decidir com base num resultado intermediário (não dá para fazer "se o valor for maior que X, faça Y"). Com `WATCH` dá para fazer isso de forma otimista: você vigia a chave, lê, decide no cliente e executa o `EXEC`; se alguém alterou a chave no meio, o `EXEC` falha e você tenta de novo. Para lógica condicional sem idas e voltas, use Lua. Nenhum dos dois tem rollback: se um comando falha no meio, os anteriores continuam aplicados. No Redis Cluster, um script precisa receber **todas** as chaves que toca em `KEYS` (e elas têm de estar no mesmo slot). A partir do Redis 7, as *Functions* são a evolução dos scripts: o código fica registrado no servidor (e é replicado e persistido com ele), em vez de ser enviado a cada chamada.

```lua
-- Rate limiter de janela fixa: no máximo ARGV[1] requisições por janela de ARGV[2] segundos
local atual = redis.call('INCR', KEYS[1])
if atual == 1 then redis.call('EXPIRE', KEYS[1], ARGV[2]) end
if atual > tonumber(ARGV[1]) then return 0 end
return 1
```

O rate limiter acima é de **janela fixa**: permite até o dobro do limite na virada da janela (o limite inteiro no fim de uma janela e de novo no começo da próxima). Para limites mais precisos, use janela deslizante com sorted set ou token bucket. O token bucket permite rajadas até a capacidade do balde e depois limita à taxa de reposição das fichas; em Lua fica assim (uma chave por cliente, por exemplo `rl:cliente:42`):

```lua
-- Token bucket: ARGV[1] = capacidade, ARGV[2] = fichas por segundo, ARGV[3] = custo da chamada
local capacidade, taxa, custo = tonumber(ARGV[1]), tonumber(ARGV[2]), tonumber(ARGV[3])
local t = redis.call('TIME')
local agora = t[1] + t[2] / 1000000
local estado = redis.call('HMGET', KEYS[1], 'fichas', 'ts')
local fichas = tonumber(estado[1]) or capacidade
local ts = tonumber(estado[2]) or agora
fichas = math.min(capacidade, fichas + (agora - ts) * taxa)
local permitido = 0
if fichas >= custo then fichas = fichas - custo; permitido = 1 end
redis.call('HSET', KEYS[1], 'fichas', fichas, 'ts', agora)
redis.call('EXPIRE', KEYS[1], math.ceil(capacidade / taxa) * 2)
return permitido
```

O relógio vem do próprio Redis (`TIME`), não do pod, para que pods com horas diferentes não distorçam o cálculo. A aula 12.6 mostra onde esse limite deve ficar (gateway, aplicação ou Redis).

```java
// Fila de lembretes por horário com sorted set: score = instante de envio
redis.opsForZSet().add("lembretes", dividaId, instanteEnvio.getEpochSecond());
var vencidos = redis.opsForZSet().rangeByScore("lembretes", 0, Instant.now().getEpochSecond(), 0, 100);
```

Só ler (`rangeByScore`) **produz** processamento duplicado: dois workers leem os mesmos itens. O padrão para evitar isso é "reivindicar" cada item com `ZREM`, que devolve quantos elementos removeu, e processar só se foi você quem removeu:

```java
for (var dividaId : vencidos) {
    Long removidos = redis.opsForZSet().remove("lembretes", dividaId);
    if (removidos != null && removidos == 1) {
        enviarLembrete(dividaId);   // só o worker que removeu processa
    }
}
```

O mesmo vale para `ZPOPMIN` (remove e devolve o item de menor score numa só operação) ou para um script Lua que faz a leitura e a remoção juntas. O custo desse padrão é a semântica *no máximo uma vez*: se o worker cair depois do `ZREM` e antes de enviar, o lembrete se perde. Para *pelo menos uma vez*, use Streams com consumer group (`XREADGROUP` + `XACK`, e `XAUTOCLAIM` para retomar o que um worker morto deixou pendente).

**Redis como fila? Compare:**

| | Redis (sorted set/Streams) | PostgreSQL (`SKIP LOCKED`, aulas 7.5 e 10.9) | Kafka |
| --- | --- | --- | --- |
| Durabilidade | Depende de RDB/AOF; pode perder escritas num crash | A do banco (WAL, réplicas) | Replicada em disco |
| Atomicidade com os dados de negócio | Nenhuma (sistema separado) | Total: o item entra na fila na mesma transação | Nenhuma (use Outbox) |
| Vazão | Muito alta | Boa para volumes moderados | Muito alta |
| Quando escolher | Lembretes e tarefas que podem ser refeitos | Tarefas que não podem se perder, volume moderado | Eventos que vários consumidores leem e reprocessam |

**Persistência:** RDB (snapshots periódicos; rápido para reiniciar, mas perde as escritas desde o último snapshot) e AOF (log de todos os comandos). O AOF vem **desligado** por padrão (`appendonly no`); ligado, o `appendfsync everysec` (o padrão nesse modo) perde até cerca de um segundo de escritas. Desde o Redis 7, o AOF é dividido em vários arquivos (*multipart*) e, no formato híbrido, o arquivo base é um snapshot RDB seguido dos comandos novos. Sem persistência, um restart perde tudo, o que é aceitável para um cache puro e inaceitável se o Redis guarda dados que não existem em outro lugar.

**O Redis pode ser o banco principal?** Para alguns dados, pode, mas lembre que tudo precisa caber em memória, e que mesmo com AOF a durabilidade é mais fraca que a de um PostgreSQL (com AOF ligado e `fsync` a cada segundo, um crash perde até um segundo de escritas). Para dados de negócio que não podem ser perdidos, o lugar é o banco relacional; o Redis entra como cache, contador, fila leve ou coordenação.

**Alta disponibilidade:** réplicas com **Sentinel** (failover automático do primário) ou **Redis Cluster**, que distribui as chaves em 16.384 hash slots entre vários nós. No Cluster, operações com várias chaves só funcionam se todas estiverem no mesmo slot; use hash tags (`{credor:42}:taxa` e `{credor:42}:limite`) para forçar isso. Serviços gerenciados (ElastiCache, Memorystore) cuidam de boa parte dessa operação. 

**Redis, licença e Valkey:** isso virou uma decisão de arquitetura, e também jurídica. O Redis até a versão 7.2 é BSD. A partir do **7.4 (março de 2024)**, passou a ser licenciado sob RSALv2/SSPLv1, que não são licenças open source aprovadas pela OSI. O **Redis 8 (maio de 2025)** acrescentou o **AGPLv3** como opção, e o Redis voltou a ter uma opção open source, mas com as obrigações da AGPL (muitas empresas proíbem AGPL ou SSPL em seus produtos). Em resposta à mudança de 2024, a Linux Foundation criou o **Valkey**, um fork do Redis 7.2.4 mantido sob licença BSD, e os grandes provedores de nuvem passaram a oferecê-lo no lugar do Redis nos serviços gerenciados (ElastiCache e Memorystore; confira na documentação do provedor quais versões e motores estão disponíveis). Os dois continuam compatíveis no básico (comandos, protocolo RESP, clientes como Lettuce e Jedis), mas divergem em recursos novos, e o Valkey tem o seu próprio cliente, o Valkey GLIDE. Critério de decisão: se você usa o serviço gerenciado de uma nuvem, o Valkey tende a ser o padrão; se vai operar o Redis por conta própria, ou usar um serviço do fabricante, consulte a política de licenças da empresa antes de escolher a versão.

**Exercício:** implemente com o Redis: (1) o rate limiter em Lua acima (janela fixa e token bucket); (2) uma fila de lembretes com sorted set e um worker que retira os vencidos sem processamento duplicado entre dois workers (use o padrão do `ZREM`); (3) uma contagem de devedores únicos que acessaram o portal por dia com HyperLogLog.

- [ ] Sei escolher a estrutura do Redis para cada caso
- [ ] Sei usar scripts Lua para operações atômicas
- [ ] Sei as opções de persistência e alta disponibilidade
- [ ] Sei por que comandos lentos bloqueiam todo o Redis
- [ ] Sei a diferença entre Lua e `MULTI`/`EXEC` (e o papel do `WATCH`)
- [ ] Sei evitar processamento duplicado numa fila com sorted set e quando não usar o Redis como fila
- [ ] Sei o que mudou na licença do Redis e por que o Valkey existe

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-25 — Per-client rate limiting with Redis](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-25-per-client-rate-limiting-with-redis.md)

**Versões verificadas em nov/2026:** Java 25, Redis 8.10, Valkey 9.1

---

[← 11.6 Cache local versus distribuído](06-cache-local-versus-distribuido.md) · [← Índice](README.md) · [11.8 Spring Cache →](08-spring-cache.md)

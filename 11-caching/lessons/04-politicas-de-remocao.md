# 11.4 Políticas de remoção

Quando o cache enche, algo precisa sair. A política define o quê:

- **LRU (least recently used):** remove o que foi usado há mais tempo. Simples, mas uma varredura única de muitas chaves (um relatório que lê todos os credores uma vez) expulsa as chaves populares.
- **LFU (least frequently used):** remove o que é usado com menos frequência. Protege as chaves populares, mas demora a esquecer chaves que **já foram** populares e não são mais.
- **W-TinyLFU** (usado pelo Caffeine): combina uma pequena janela LRU para itens novos com uma área principal protegida por um filtro de frequência compacto. Um item novo só entra na área principal se for mais frequente que o candidato a sair. Nos traces de carga reais usados nos artigos do Caffeine e do TinyLFU, o hit ratio ficou próximo do ótimo teórico em vários casos, mas isso não é garantia para a sua carga: meça com a sua (é o exercício desta aula).

A política de remoção decide o hit ratio quando o cache não cabe tudo. Num cache que cabe todo o conjunto de trabalho, a política quase não importa; ela faz diferença quando o espaço é menor que os dados acessados, que é o caso comum.

No Redis, a política é configurada por `maxmemory-policy` (por exemplo, `allkeys-lru` ou `allkeys-lfu` para uso como cache; `volatile-lru` remove só chaves com TTL). Com `noeviction`, o padrão do Redis, ele recusa escritas quando a memória acaba. Serviços gerenciados podem trazer outro padrão: segundo a documentação do Amazon ElastiCache, o grupo de parâmetros padrão usa `volatile-lru` (só remove chaves com TTL). Confira o valor do seu serviço e da sua versão, e defina `maxmemory-policy` explicitamente.

O LRU e o LFU do Redis são **aproximados**: em vez de manter uma lista ordenada de todas as chaves (caro em memória), ele sorteia algumas chaves e remove a "pior" entre elas (`maxmemory-samples` controla quantas). Na prática, o resultado é bem próximo do exato.

**Atenção ao misturar usos no mesmo Redis.** Se o mesmo Redis guarda cache e dados que não podem ser perdidos (filas, locks, sessões), uma política `allkeys-*` pode remover justamente esses dados quando a memória enche. Use instâncias separadas para cache e para dados, ou `volatile-*` com TTL só nas chaves de cache.

Sempre defina um limite de tamanho (`maximumSize`, `maxmemory`). Um cache sem limite é um memory leak com outro nome.

No cache local, o limite é também uma proteção da JVM: um cache sem limite cresce até causar `OutOfMemoryError` ou GCs longos (aula 2.2). Para objetos de tamanhos muito diferentes, o Caffeine permite limitar por peso (`maximumWeight` com um `weigher`), em vez de pelo número de entradas. Ele também tem `expireAfterAccess`, que expira a entrada depois de um tempo **sem acesso** (diferente do `expireAfterWrite`, que conta desde a última escrita; aula 11.2): útil para esquecer chaves frias, mas inadequado como único limite de idade para dados que precisam ser renovados.

**Exercício:** gere uma carga sintética com 80% dos acessos concentrados em 20% das chaves e, no meio, uma varredura de todas as chaves. Compare o hit ratio de um `LinkedHashMap` com LRU manual e do Caffeine com o mesmo tamanho máximo.

- [ ] Sei as diferenças entre LRU, LFU e W-TinyLFU
- [ ] Sei configurar a política de remoção no Redis
- [ ] Todos os meus caches têm limite de tamanho
- [ ] Sei por que separar cache e dados duráveis em instâncias diferentes do Redis

**Versões verificadas em nov/2026:** Caffeine 3.2, Redis 8.10, Valkey 9.1

---

[← 11.3 Invalidação](03-invalidacao.md) · [← Índice](README.md) · [11.5 Problemas clássicos →](05-problemas-classicos.md)

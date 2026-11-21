# 11.1 Quando cachear

Cache vale a pena quando quatro condições aparecem juntas:

1. O dado é **lido muito mais do que escrito** (por exemplo, configurações de credores, tabelas de juros, dados cadastrais).
2. **Buscar ou calcular é caro:** uma consulta pesada, uma API externa lenta ou paga por chamada, um cálculo complexo.
3. O negócio **tolera algum atraso** na atualização (segundos, minutos), ou existe uma forma confiável de invalidar.
4. O **hit ratio** esperado é alto: as mesmas chaves são lidas muitas vezes.

Por que as quatro juntas? Sem a primeira, o cache vive sendo invalidado e quase nunca acerta. Sem a segunda, o ganho é pequeno: trocar uma consulta de 2 ms por um acesso ao Redis de 1 ms não compensa um componente a mais. Sem a terceira, o cache devolve dados errados. Sem a quarta, o cache guarda muita coisa que ninguém lê de novo.

Antes de cachear, verifique se o problema não se resolve na origem: um índice que falta, uma consulta N+1, um endpoint que busca dados demais. Cache esconde problemas de performance e adiciona um novo modo de falha que não existia: **dados errados**. Também adiciona estado, memória e mais um componente para operar.

**O que significa "dados errados" no nosso domínio?** Um saldo devedor desatualizado num cache pode levar a cobrar um valor já pago, ou a oferecer um acordo com base num valor errado. Dados que alimentam decisões financeiras ou que o devedor vê sobre si mesmo merecem muito cuidado; dados de referência que mudam raramente (a lista de credores, feriados, tabelas de juros vigentes) são os candidatos ideais.

Depois de adicionar, meça: hit ratio, latência com e sem acerto, e uso de memória. Um cache com 20% de acerto quase só adiciona complexidade.

O hit ratio sozinho engana: 95% de acerto num cache que economiza 1 ms por acerto vale menos que 60% num cache que evita uma API externa de 800 ms. O que importa é o **tempo (ou custo) economizado** no total, e o impacto na carga da origem. E observe o comportamento com o cache **frio** (logo depois de um deploy ou de um restart): se a origem não aguenta a carga sem o cache, o cache deixou de ser otimização e virou parte da capacidade do sistema, e precisa ser operado como tal.

```java
// Caffeine com estatísticas, expostas no Micrometer
Cache<String, Credor> credores = Caffeine.newBuilder()
    .maximumSize(5_000)
    .expireAfterWrite(Duration.ofMinutes(10))
    .recordStats()
    .build();
CaffeineCacheMetrics.monitor(registry, credores, "credores");
// Métricas: cache_gets_total{result="hit"}, cache_gets_total{result="miss"}, cache_evictions_total
```

**Onde colocar o cache?** Há vários níveis possíveis, e o mais próximo do usuário costuma ser o mais eficiente: cache HTTP e CDN (aula 11.9), cache local na aplicação (aula 11.6), cache distribuído e, por fim, o próprio cache do banco (aula 7.1), que já existe e é gratuito. Comece pelo nível que resolve o problema com menos complexidade.

**Exercício:** escolha três dados do seu sistema candidatos a cache e avalie cada um nas quatro condições. Para o melhor candidato, estime o hit ratio a partir dos logs ou métricas de acesso.

- [ ] Sei avaliar se um dado é bom candidato a cache
- [ ] Verifico a origem do problema antes de cachear
- [ ] Meço hit ratio e latência depois de adicionar cache
- [ ] Sei por que um cache que a origem não aguenta perder vira parte da capacidade do sistema
- [ ] Avalio o risco de dados desatualizados para cada dado cacheado

---

[← Índice](README.md) · [11.2 Estratégias de cache →](02-estrategias-de-cache.md)

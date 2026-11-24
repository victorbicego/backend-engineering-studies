# 11.2 Estratégias de cache

| Estratégia | Como funciona | Vantagem | Cuidado |
| --- | --- | --- | --- |
| Cache-aside | A aplicação procura no cache; se não acha, busca na origem e grava no cache | Simples; o cache pode cair sem quebrar nada | Risco de inconsistência em escritas concorrentes (aula 11.5) |
| Read-through | O próprio cache busca na origem quando o dado falta | A lógica de carga fica num só lugar | Depende da biblioteca de cache |
| Write-through | Toda escrita vai para o cache e para a origem, juntas | Cache sempre atualizado | Escritas mais lentas; cacheia dados que talvez ninguém leia |
| Write-behind | Escreve no cache e grava na origem depois, em lote | Escritas muito rápidas | Risco de perder dados se o cache cair antes de gravar |
| Refresh-ahead | Renova chaves populares antes de expirarem | Evita picos de latência na expiração | Pode renovar dados que ninguém vai ler |

Por que cache-aside é o mais comum? Porque o cache é opcional: se o Redis cair e o código tratar a falha como um "miss" (como no exemplo abaixo e na aula 11.6), a leitura segue para a origem. E só entram no cache os dados realmente lidos. O custo é que a lógica de cache fica espalhada pelo código de leitura, o que o Spring Cache (aula 11.8) ou o read-through do Caffeine resolvem.

Cache-aside é o padrão mais comum em serviços Spring:

```java
// redis: RedisTemplate<String, Credor>
public Credor buscarCredor(String id) {
    try {
        var emCache = redis.opsForValue().get("credor:" + id);
        if (emCache != null) return emCache;                                  // hit
    } catch (DataAccessException e) {
        log.warn("Redis indisponível, buscando na origem", e);                // falha no cache = miss
    }
    var credor = credorRepo.findById(id).orElseThrow();                       // miss: busca na origem
    try {
        redis.opsForValue().set("credor:" + id, credor, Duration.ofMinutes(10));   // grava com TTL
    } catch (DataAccessException e) {
        log.warn("Não foi possível gravar no Redis", e);
    }
    return credor;
}
```

Com Caffeine, read-through e refresh-ahead saem quase de graça:

```java
LoadingCache<String, Credor> credores = Caffeine.newBuilder()
    .maximumSize(10_000)
    .expireAfterWrite(Duration.ofMinutes(10))
    .refreshAfterWrite(Duration.ofMinutes(5))   // depois de 5 min, o próximo acesso recarrega em segundo plano
    .build(credorRepo::buscarObrigatorio);       // função de carga: read-through
```

**`expireAfterWrite` e `refreshAfterWrite` juntos:** depois de 5 minutos, o primeiro acesso dispara uma recarga em segundo plano e **continua recebendo o valor antigo** imediatamente; quando a recarga termina, o valor é substituído e o relógio de expiração recomeça. O `expireAfterWrite` conta desde a **última escrita** (ou recarga bem-sucedida), não desde o último acesso: se ninguém acessar a chave depois dos 5 minutos, nenhuma recarga acontece e ela expira 10 minutos depois de gravada. Assim, chaves populares nunca causam espera, e chaves esquecidas não ficam para sempre. Se a recarga falhar, o valor antigo continua sendo servido (o que também protege contra uma origem instável), mas o relógio não é reiniciado: ele deixa de ser servido 10 minutos depois da última escrita bem-sucedida. Expirar por **falta de acesso** é outra política, o `expireAfterAccess` (aula 11.4).

**E write-behind para dados financeiros?** Evite. Uma escrita confirmada ao usuário e perdida porque o cache caiu antes de gravar no banco é inaceitável para pagamentos ou acordos. Write-behind faz sentido para dados que podem ser perdidos ou reconstruídos (contadores de acesso, métricas de uso).

**Write-through vale a pena?** Ele mantém o cache sempre atualizado, mas cacheia tudo o que é escrito, inclusive o que ninguém vai ler, e ainda tem a corrida entre escritas concorrentes (aula 11.5). Na prática, "gravar no banco e apagar a chave" (cache-aside com invalidação, aula 11.3) costuma ser mais seguro e mais simples.

**Exercício:** implemente o cache de credores com cache-aside no Redis e com read-through no Caffeine. Meça a latência do p99 com uma carga constante e observe o efeito do `refreshAfterWrite` nos picos de latência quando as chaves expiram.

- [ ] Sei as cinco estratégias e quando usar cada uma
- [ ] Sei implementar cache-aside e read-through
- [ ] Sei como `refreshAfterWrite` e `expireAfterWrite` funcionam juntos
- [ ] Sei por que evitar write-behind para dados financeiros
- [ ] Trato falha do Redis como miss no cache-aside

**Versões verificadas em nov/2026:** Java 25, Caffeine 3.2, Spring Data Redis 4.1

---

[← 11.1 Quando cachear](01-quando-cachear.md) · [← Índice](README.md) · [11.3 Invalidação →](03-invalidacao.md)

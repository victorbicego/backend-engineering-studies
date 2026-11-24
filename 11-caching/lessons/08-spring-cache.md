# 11.8 Spring Cache

As anotações do Spring aplicam cache-aside de forma declarativa, com Caffeine, Redis ou outro provedor por trás:

```java
@Configuration
@EnableCaching
class CacheConfig {
    @Bean
    CacheManager cacheManager() {
        var manager = new CaffeineCacheManager("credores", "tabelasJuros");
        manager.setCaffeine(Caffeine.newBuilder().maximumSize(10_000).expireAfterWrite(Duration.ofMinutes(10)).recordStats());
        return manager;
    }
}

@Service
class CredorService {
    @Cacheable(cacheNames = "credores", key = "#id", sync = true)   // sync tem restrições (veja abaixo)
    public Credor buscar(String id) { ... }

    @CachePut(cacheNames = "credores", key = "#credor.id")     // atualiza o cache com o retorno
    public Credor salvar(Credor credor) { ... }

    @CacheEvict(cacheNames = "credores", key = "#id")
    public void remover(String id) { ... }
}
```

O `CacheConfig` acima é opcional: o Spring Boot já configura o `CacheManager` sozinho quando há `@EnableCaching` e um provedor no classpath. Em muitos casos, bastam propriedades: `spring.cache.type=caffeine`, `spring.cache.cache-names=credores,tabelasJuros` e `spring.cache.caffeine.spec=maximumSize=10000,expireAfterWrite=10m`; para Redis, `spring.cache.type=redis` e `spring.cache.redis.time-to-live=10m`. Declarar um `CacheManager` manual, como acima, desliga essa autoconfiguração, e as propriedades `spring.cache.*` deixam de valer.

Limitações: funciona por proxy (chamadas internas ignoram a anotação, como no `@Transactional`); sem configuração, não protege contra stampede (use `sync = true` para que só uma thread por instância carregue a chave); e as operações de cache acontecem quando o método termina, mesmo que ele faça parte de uma transação maior que depois sofre rollback. Nesse caso, o cache pode guardar um valor que nunca foi confirmado no banco. O `TransactionAwareCacheManagerProxy` resolve isso, adiando as operações de cache para depois do commit. Com o Redis, a forma idiomática é pedir isso ao construir o gerenciador: `RedisCacheManager.builder(connectionFactory).transactionAware().build()`.

**Restrições do `sync = true`:** ele só aceita **um** cache em `cacheNames`, não pode ser combinado com `unless`, e o método não pode ter outras operações de cache (como `@CachePut` ou `@CacheEvict`) ao mesmo tempo. Além disso, a leitura e a carga viram uma operação combinada do provedor (um `get` com função de carga, e não "`get` falhou, depois `put`"), então o tratamento de erro do acesso ao cache pode se comportar de forma diferente do caminho sem `sync`; confira o Javadoc de `@Cacheable.sync` na sua versão. E lembre: o `sync` só serializa a carga dentro de **uma instância**; com vários pods, cada um carrega uma vez.

**Falha do Redis = miss (aula 11.6):** por padrão, uma exceção do Redis durante `@Cacheable` propaga e derruba a requisição. Para tratá-la como miss, registre um `CacheErrorHandler`: implemente `handleCacheGetError`, `handleCachePutError`, `handleCacheEvictError` e `handleCacheClearError` (por exemplo, logando e contando a falha, e não relançando) e devolva-o por um `CachingConfigurer` (`errorHandler()`). Cuidado com o `handleCacheEvictError`: engolir a falha de uma invalidação deixa o valor velho no cache até o TTL, então registre e alerte.

Na prática, o caso típico é este: um método `@Transactional` atualiza um credor e chama outro bean com `@CachePut`. O cache é atualizado no fim do método do outro bean, mas a transação externa ainda pode falhar depois. Pior: entre a atualização do cache e o commit, outras requisições leem do cache um valor que ainda não existe no banco. Com o proxy transacional, a operação de cache só acontece depois do commit (e não acontece se houver rollback).

Outros cuidados: a chave padrão é formada pelos parâmetros, então objetos sem `equals`/`hashCode` corretos geram chaves diferentes para o mesmo valor; com Redis, os objetos são serializados (prefira JSON a serialização Java, e cuidado com mudanças de classe entre versões); e use TTLs diferentes por cache conforme a natureza do dado.

**Serializador JSON no Spring Boot 4:** o Spring Data Redis 4 passou a usar o **Jackson 3** como biblioteca JSON padrão. O `GenericJackson2JsonRedisSerializer` está deprecado para remoção, e o substituto, `GenericJacksonJsonRedisSerializer`, **não liga o *default typing* por padrão** (o antigo ligava). Dois efeitos práticos: a saída JSON pode diferir da gerada pelo Jackson 2, então valores gravados por uma aplicação em Boot 3 podem não ser lidos depois do upgrade (a documentação de migração manda continuar lendo com o serializador antigo até os valores serem migrados); e, sem *default typing*, um serializador genérico devolve mapas em vez do tipo original. Para um cache de um único tipo, prefira o serializador tipado (`JacksonJsonRedisSerializer<Credor>`). Em deploys *rolling*, em que pods com a versão antiga e a nova convivem, ponha um prefixo de versão do esquema na chave (`v2:credor:42`, ou `spring.cache.redis.key-prefix`): a versão nova ignora o que a antiga gravou, e o TTL limpa o resto. A alternativa mais simples para uma troca incompatível é limpar os caches no deploy.

**`@CachePut` ou `@CacheEvict` nas escritas?** Pelo mesmo motivo da aula 11.3 (apagar é mais seguro que atualizar), prefira `@CacheEvict` e deixe a próxima leitura recarregar. O `@CachePut` grava o retorno do método, que pode não ser exatamente o que está no banco (campos calculados por triggers, valores padrão) e ainda tem a corrida de escritas concorrentes.

**Chaves e `null`:** por padrão, `@Cacheable` guarda também resultados nulos (o que protege contra penetration, aula 11.5). Se não quiser, use `unless = "#result == null"` (lembre que `unless` não pode ser combinado com `sync = true`). Para TTLs diferentes por cache, configure um `RedisCacheManager` com `RedisCacheConfiguration` por nome de cache, ou, no Caffeine, um `CaffeineCacheManager` por perfil de expiração.

**Exercício:** migre o cache manual de credores para Spring Cache com Caffeine, com `sync = true`, e escreva testes que verificam: a origem é chamada uma vez para várias leituras; o `@CacheEvict` funciona; e o cache não fica com valor errado quando a transação externa faz rollback (com e sem o proxy transacional).

- [ ] Sei usar `@Cacheable`, `@CachePut` e `@CacheEvict`
- [ ] Sei as limitações por proxy e com transações
- [ ] Sei usar `sync = true` contra stampede
- [ ] Prefiro `@CacheEvict` a `@CachePut` nas escritas
- [ ] Configuro TTLs diferentes por cache
- [ ] Sei as restrições do `sync = true` e como tratar falha do Redis com `CacheErrorHandler`
- [ ] Sei o que muda no serializador JSON do Redis no Spring Boot 4

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1, Spring Data Redis 4.1, Caffeine 3.2, Jackson 3

---

[← 11.7 Redis a fundo](07-redis-a-fundo.md) · [← Índice](README.md) · [11.9 Cache HTTP e CDN →](09-cache-http-e-cdn.md)

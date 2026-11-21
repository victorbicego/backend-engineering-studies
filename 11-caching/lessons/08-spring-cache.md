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
    @Cacheable(cacheNames = "credores", key = "#id", sync = true)   // sync não pode ser combinado com unless
    public Credor buscar(String id) { ... }

    @CachePut(cacheNames = "credores", key = "#credor.id")     // atualiza o cache com o retorno
    public Credor salvar(Credor credor) { ... }

    @CacheEvict(cacheNames = "credores", key = "#id")
    public void remover(String id) { ... }
}
```

Limitações: funciona por proxy (chamadas internas ignoram a anotação, como no `@Transactional`); sem configuração, não protege contra stampede (use `sync = true` para que só uma thread por instância carregue a chave); e as operações de cache acontecem quando o método termina, mesmo que ele faça parte de uma transação maior que depois sofre rollback. Nesse caso, o cache pode guardar um valor que nunca foi confirmado no banco. O `TransactionAwareCacheManagerProxy` resolve isso, adiando as operações de cache para depois do commit.

Na prática, o caso típico é este: um método `@Transactional` atualiza um credor e chama outro bean com `@CachePut`. O cache é atualizado no fim do método do outro bean, mas a transação externa ainda pode falhar depois. Pior: entre a atualização do cache e o commit, outras requisições leem do cache um valor que ainda não existe no banco. Com o proxy transacional, a operação de cache só acontece depois do commit (e não acontece se houver rollback).

Outros cuidados: a chave padrão é formada pelos parâmetros, então objetos sem `equals`/`hashCode` corretos geram chaves diferentes para o mesmo valor; com Redis, os objetos são serializados (prefira JSON a serialização Java, e cuidado com mudanças de classe entre versões); e use TTLs diferentes por cache conforme a natureza do dado.

**`@CachePut` ou `@CacheEvict` nas escritas?** Pelo mesmo motivo da aula 11.3 (apagar é mais seguro que atualizar), prefira `@CacheEvict` e deixe a próxima leitura recarregar. O `@CachePut` grava o retorno do método, que pode não ser exatamente o que está no banco (campos calculados por triggers, valores padrão) e ainda tem a corrida de escritas concorrentes.

**Chaves e `null`:** por padrão, `@Cacheable` guarda também resultados nulos (o que protege contra penetration, aula 11.5). Se não quiser, use `unless = "#result == null"` (que não pode ser combinado com `sync = true`). Para TTLs diferentes por cache, configure um `RedisCacheManager` com `RedisCacheConfiguration` por nome de cache, ou, no Caffeine, um `CaffeineCacheManager` por perfil de expiração.

**Exercício:** migre o cache manual de credores para Spring Cache com Caffeine, com `sync = true`, e escreva testes que verificam: a origem é chamada uma vez para várias leituras; o `@CacheEvict` funciona; e o cache não fica com valor errado quando a transação externa faz rollback (com e sem o proxy transacional).

- [ ] Sei usar `@Cacheable`, `@CachePut` e `@CacheEvict`
- [ ] Sei as limitações por proxy e com transações
- [ ] Sei usar `sync = true` contra stampede
- [ ] Prefiro `@CacheEvict` a `@CachePut` nas escritas
- [ ] Configuro TTLs diferentes por cache

---

[← 11.7 Redis a fundo](07-redis-a-fundo.md) · [← Índice](README.md) · [11.9 Cache HTTP e CDN →](09-cache-http-e-cdn.md)

# 11.6 Cache local versus distribuído

|  | Local (Caffeine) | Distribuído (Redis) |
| --- | --- | --- |
| Latência | Nanossegundos | Cerca de 1 ms (uma ida e volta na rede) |
| Consistência entre pods | Cada pod tem a sua cópia, que pode divergir | Uma cópia compartilhada por todos |
| Capacidade | Limitada à memória de cada pod (e entra no heap) | Escala separadamente da aplicação |
| Falha | Some quando o pod reinicia (cache frio) | Ponto de falha compartilhado |
| Custo extra | Nenhum | Serialização, rede, um serviço a mais para operar |

Um arranjo comum é o **cache em duas camadas**: Caffeine com TTL curto (segundos) na frente do Redis com TTL maior (minutos). A maioria das leituras é atendida localmente, e o Redis protege a origem quando um pod reinicia. A invalidação precisa chegar às cópias locais de todos os pods, por Redis pub/sub ou por um evento no Kafka. No Kafka, cada pod precisa de um **group id próprio** (por exemplo, com o nome do pod): num mesmo consumer group, cada mensagem vai para um único consumidor, e só um pod invalidaria a sua cópia. Esse é o bug clássico desse desenho. Uma alternativa é o *client-side caching* do próprio Redis (rastreamento de chaves via RESP3, que o Redis usa para avisar o cliente quando uma chave que ele leu muda); o Lettuce tem suporte, mas com restrições de topologia (verifique a documentação da sua versão antes de depender dele).

**Por que o TTL local é tão curto?** Porque cada pod tem a sua cópia, e mesmo com invalidação por pub/sub uma mensagem pode se perder (o pub/sub do Redis não guarda mensagens: quem estava desconectado no momento não recebe). O TTL curto limita quanto tempo os pods podem divergir. Para dados em que dois pods mostrarem valores diferentes ao mesmo tempo é um problema (um devedor que recarrega a página e vê o saldo "mudar"), evite o cache local.

Garanta que o serviço continua funcionando, ainda que mais devagar, se o Redis cair: timeout curto nas chamadas ao Redis (dezenas de milissegundos), tratamento de erro que trata a falha como um "miss", e um circuit breaker (tópico 12). Um cache que derruba o serviço quando falha deixou de ser uma otimização.

Mas cuidado com o efeito em cascata: se o Redis cair, toda a carga que ele absorvia vai para a origem de uma vez, exatamente como num stampede (aula 11.5). O cache local na frente ajuda a amortecer, e um limite de concorrência nas chamadas à origem (um bulkhead, aula 12.5) impede que o banco seja derrubado. Teste esse cenário antes de ele acontecer.

```java
public Credor buscar(String id) {
    return local.get(id, chave -> {
        try {
            var remoto = redis.opsForValue().get("credor:" + chave);
            if (remoto != null) return remoto;
        } catch (RedisConnectionFailureException | QueryTimeoutException e) {
            log.warn("Redis indisponível, buscando na origem");      // degradar, não falhar
        }
        var credor = credorRepo.buscarObrigatorio(chave);
        tentarGravarNoRedis(chave, credor);
        return credor;
    });
}
```

**E a memória do cache local?** Ele vive no heap da JVM, então conta no limite de memória do container (aula 2.4) e aumenta o trabalho do GC. Dimensione o `maximumSize` sabendo o tamanho aproximado de cada objeto, e acompanhe o heap depois de ativar o cache.

**Exercício:** implemente o cache em duas camadas para credores, com invalidação por pub/sub. Derrube o Redis durante um teste de carga e verifique que o serviço continua respondendo, apenas com latência maior.

- [ ] Sei escolher entre cache local e distribuído
- [ ] Sei montar um cache em duas camadas com invalidação
- [ ] Meu serviço degrada com elegância se o Redis cair
- [ ] Sei que a queda do Redis pode causar um stampede na origem
- [ ] Sei por que o TTL do cache local deve ser curto
- [ ] Sei por que cada pod precisa de um group id próprio ao invalidar o cache local pelo Kafka

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-24 — Two-level cache for creditor configuration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-24-two-level-cache-for-creditor-configuration.md)

**Versões verificadas em nov/2026:** Java 25, Caffeine 3.2, Spring Data Redis 4.1, Lettuce 7.5

---

[← 11.5 Problemas clássicos](05-problemas-classicos.md) · [← Índice](README.md) · [11.7 Redis a fundo →](07-redis-a-fundo.md)

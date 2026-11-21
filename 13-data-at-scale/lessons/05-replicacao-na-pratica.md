# 13.5 Replicação na prática

Réplicas de leitura aumentam a capacidade de leitura e servem de reserva para failover. Na aplicação, é preciso rotear as leituras para as réplicas. No Spring, um `AbstractRoutingDataSource` pode escolher a réplica quando a transação é `@Transactional(readOnly = true)`; envolva-o num `LazyConnectionDataSourceProxy`, senão a conexão é obtida antes de o Spring marcar a transação como somente leitura e tudo acaba indo para o primário. Também é preciso lidar com o **lag**: depois de uma escrita, leia do primário por alguns segundos, ou apenas para aquele usuário.

```java
class RoteadorDataSource extends AbstractRoutingDataSource {
    @Override
    protected Object determineCurrentLookupKey() {
        return TransactionSynchronizationManager.isCurrentTransactionReadOnly() ? "replica" : "primario";
    }
}

@Bean @Primary
DataSource dataSource(DataSource primario, DataSource replica) {
    var roteador = new RoteadorDataSource();
    roteador.setTargetDataSources(Map.of("primario", primario, "replica", replica));
    roteador.setDefaultTargetDataSource(primario);
    roteador.afterPropertiesSet();
    return new LazyConnectionDataSourceProxy(roteador);   // só pega a conexão quando a primeira consulta acontece
}
```

No **failover**, quando o primário cai e uma réplica é promovida, as últimas escritas podem se perder com replicação assíncrona (tópico 10), e a aplicação precisa se reconectar ao novo primário (serviços gerenciados como RDS e Aurora mudam o DNS; as conexões antigas precisam ser descartadas, por isso o `max-lifetime` do pool importa).

O que a aplicação vê durante um failover: alguns segundos (às vezes dezenas) de erros de conexão e de transações abortadas. Com retries curtos em operações idempotentes (aula 12.3), timeouts de conexão baixos e um pool que valida conexões, isso se resume a alguns erros e latência maior por pouco tempo. Teste: os serviços gerenciados permitem forçar um failover, e é a melhor forma de descobrir se a aplicação se recupera sozinha.

**Escritas que chegam a uma réplica** (porque o DNS ainda apontava para o primário antigo, que virou réplica) falham com erro de "somente leitura". O driver JDBC do PostgreSQL aceita vários hosts e `targetServerType=primary`, o que ajuda a sempre encontrar o primário atual.

**Multi-região** adiciona latência alta entre continentes e, se mais de uma região aceitar escritas, conflitos difíceis de resolver. A maioria dos sistemas fica com uma região ativa para escrita, réplicas de leitura em outras regiões, e um plano de recuperação de desastres (tópico 15).

**Por que não ativo-ativo em várias regiões?** Porque o mesmo dado pode ser alterado em duas regiões ao mesmo tempo, e não há uma forma geral de decidir qual alteração vence (aula 10.7). Funciona bem para dados que podem ser particionados por região (os clientes da Alemanha escrevem só na região da Europa), ou com bancos projetados para isso (que cobram em latência ou em restrições de consistência). Para a maioria dos sistemas, o custo e a complexidade não compensam.

**Exercício:** implemente o roteamento para réplicas no projeto integrador e um mecanismo de read-your-writes: depois de uma escrita, as leituras do mesmo usuário vão ao primário por 5 segundos. Teste com lag artificial na réplica.

- [ ] Sei rotear leituras para réplicas no Spring
- [ ] Sei lidar com o lag de replicação na aplicação
- [ ] Sei o que acontece com a aplicação num failover
- [ ] Sei testar a recuperação da aplicação forçando um failover

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-31 — Read replica with read-your-writes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-31-read-replica-with-read-your-writes.md)

---

[← 13.4 Particionamento e sharding](04-particionamento-e-sharding.md) · [← Índice](README.md) · [13.6 CQRS e modelos de leitura →](06-cqrs-e-modelos-de-leitura.md)

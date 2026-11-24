# 13.5 Replicação na prática

Réplicas de leitura aumentam a capacidade de leitura e servem de reserva para failover. Na aplicação, é preciso rotear as leituras para as réplicas. No Spring, um `AbstractRoutingDataSource` pode escolher a réplica quando a transação é `@Transactional(readOnly = true)`; envolva-o num `LazyConnectionDataSourceProxy`, senão a conexão é obtida antes de o Spring marcar a transação como somente leitura e tudo acaba indo para o primário. Também é preciso lidar com o **lag**: depois de uma escrita, leia do primário por alguns segundos, ou apenas para aquele usuário (detalhes depois do código).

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

**Read-your-writes: "alguns segundos" é heurística.** O lag real da réplica não tem limite garantido: uma carga pesada ou uma consulta longa na réplica pode atrasá-la bem mais que 5 segundos. A janela fixa funciona na maioria dos casos, mas há formas mais corretas:

- **Por posição no log:** depois do commit, guarde o LSN da escrita (`pg_current_wal_lsn()` no primário) junto com a sessão do usuário; ao ler, só use a réplica se `pg_last_wal_replay_lsn()` dela já alcançou esse LSN, senão leia do primário.
- **Escritas críticas síncronas:** com `synchronous_commit = remote_apply`, o commit só retorna depois que a réplica síncrona aplicou a escrita, de modo que uma leitura nela já a enxerga (ao custo de latência de escrita).
- **Ler do primário** na sessão do usuário que acabou de escrever, que é a opção mais simples.

Em qualquer caso, monitore o lag (`pg_stat_replication` no primário, ou a métrica do serviço gerenciado) e faça a aplicação voltar a ler do primário quando o lag passar de um limite.

**RPO e replicação síncrona.** Com replicação assíncrona, o failover pode perder as últimas escritas confirmadas (RPO > 0). Para RPO próximo de zero, o PostgreSQL permite replicação **síncrona** (`synchronous_standby_names`, inclusive em formato de quórum, como `ANY 1 (r1, r2)`): o commit espera a confirmação de uma ou mais réplicas. O preço é latência em toda escrita e menos disponibilidade, porque, se nenhuma réplica síncrona responde, as escritas ficam bloqueadas. Outra distinção: a replicação **física** copia o WAL do cluster inteiro (usada nas réplicas e no failover); a **lógica** publica alterações por tabela, e é a base do CDC (aula 13.7).

No **failover**, quando o primário cai e uma réplica é promovida, as últimas escritas podem se perder com replicação assíncrona (tópico 10; veja RPO acima), e a aplicação precisa se reconectar ao novo primário (serviços gerenciados como RDS e Aurora mudam o DNS; as conexões antigas precisam ser descartadas, por isso o `max-lifetime` do pool importa). Em serviços gerenciados, o RDS Proxy e o AWS Advanced JDBC Wrapper encurtam o tempo de reconexão e reduzem a dependência do DNS; o Multi-AZ DB cluster do RDS e o Aurora são o caminho gerenciado (aula 15.6).

O que a aplicação vê durante um failover: alguns segundos (às vezes dezenas) de erros de conexão e de transações abortadas. Com retries curtos em operações idempotentes (aula 12.3), timeouts de conexão baixos e um pool que valida conexões, isso se resume a alguns erros e latência maior por pouco tempo. Teste: os serviços gerenciados permitem forçar um failover, e é a melhor forma de descobrir se a aplicação se recupera sozinha.

**Escritas que chegam a uma réplica** (porque o DNS ainda apontava para o primário antigo, que virou réplica) falham com erro de "somente leitura". O driver JDBC do PostgreSQL aceita vários hosts e `targetServerType=primary`, o que ajuda a sempre encontrar o primário atual.

**Multi-região** adiciona latência alta entre continentes e, se mais de uma região aceitar escritas, conflitos difíceis de resolver. A maioria dos sistemas fica com uma região ativa para escrita, réplicas de leitura em outras regiões, e um plano de recuperação de desastres (tópico 15).

**Por que não ativo-ativo em várias regiões?** Porque o mesmo dado pode ser alterado em duas regiões ao mesmo tempo, e não há uma forma geral de decidir qual alteração vence (aula 10.7). Funciona bem para dados que podem ser particionados por região (os clientes da Alemanha escrevem só na região da Europa), ou com bancos projetados para isso, cada um com um trade-off: o Aurora DSQL e o Spanner mantêm consistência forte entre regiões ao custo de latência de commit; o DynamoDB Global Tables aceita escrita em todas as regiões e, no modo padrão, resolve conflitos de forma simples (a última escrita vence), o que o dado precisa tolerar; o CockroachDB permite fixar a região de cada linha para manter a escrita perto do dono. Para a maioria dos sistemas, o custo e a complexidade não compensam (aula 15.6).

**Exercício:** implemente o roteamento para réplicas no projeto integrador e um mecanismo de read-your-writes: depois de uma escrita, as leituras do mesmo usuário vão ao primário por 5 segundos (uma heurística; se preferir, use a comparação de LSN descrita acima). Teste com lag artificial na réplica, inclusive um lag maior que a janela, e faça a aplicação voltar ao primário quando o lag medido passar de um limite.

- [ ] Sei rotear leituras para réplicas no Spring
- [ ] Sei lidar com o lag de replicação na aplicação (janela, LSN, `remote_apply`) e sei que "5 segundos" é só uma heurística
- [ ] Sei o que é RPO e o custo da replicação síncrona
- [ ] Sei o que acontece com a aplicação num failover
- [ ] Sei testar a recuperação da aplicação forçando um failover

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-31 — Read replica with read-your-writes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-31-read-replica-with-read-your-writes.md)

**Versões verificadas em nov/2026:** PostgreSQL 18, Spring Boot 4.1 (`AbstractRoutingDataSource`, `LazyConnectionDataSourceProxy`), driver JDBC do PostgreSQL 42.7, Aurora DSQL, DynamoDB Global Tables

---

[← 13.4 Particionamento e sharding](04-particionamento-e-sharding.md) · [← Índice](README.md) · [13.6 CQRS e modelos de leitura →](06-cqrs-e-modelos-de-leitura.md)

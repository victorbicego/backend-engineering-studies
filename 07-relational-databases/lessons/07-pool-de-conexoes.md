# 7.7 Pool de conexões

Cada conexão do PostgreSQL é um processo no servidor e custa memória (vários MB). O banco suporta algumas centenas de conexões, não milhares. Abrir uma conexão nova também é lento (dezenas de milissegundos, com TLS e autenticação). Por isso a aplicação usa um **pool**: o HikariCP (padrão no Spring Boot) mantém um conjunto pequeno de conexões abertas e as empresta a cada transação.

Quando o código pede uma conexão (ao iniciar uma transação), o pool entrega uma livre; ao fim da transação, ela volta para o pool, sem ser fechada. Se todas estão em uso, o pedido espera até `connection-timeout` e então falha.

## Tamanho do pool

Contraintuitivamente, **um pool menor costuma performar melhor**: um servidor de banco com 8 núcleos não executa 200 consultas ao mesmo tempo de verdade; com conexões demais, elas só competem por CPU, disco e locks. Uma fórmula de partida conhecida é (núcleos do banco × 2) + número de discos, dividida entre todas as instâncias da aplicação.

Pense numa fila de banco com 4 caixas: colocar 40 pessoas na frente dos caixas ao mesmo tempo não atende ninguém mais rápido; é melhor que elas esperem na fila. Com conexões, a "fila" é o pool: requisições esperam um pouco por uma conexão, mas cada consulta, quando roda, roda rápido. Com conexões demais, todas rodam ao mesmo tempo, devagar, disputando os mesmos recursos, e o tempo total piora.

A fórmula é um ponto de partida. O tamanho certo vem de testes de carga, observando a latência das consultas e o tempo de espera por conexão. Se as consultas ficam muito mais lentas quando o pool cresce, o banco está saturado.

**E com virtual threads?** Com virtual threads (tópico 3), a aplicação passa a aceitar milhares de requisições simultâneas, mas o banco continua aguentando o mesmo número de consultas. O pool vira o limitador natural, o que é bom. Só não aumente o pool para "acompanhar" as virtual threads.

## A conta total

Atenção à conta total: 20 pods × 30 conexões = 600 conexões, o que pode derrubar o banco, principalmente durante um deploy (pods novos sobem antes de os antigos saírem). Some também o autoscaling (aula 14.7): o número máximo de pods, não o normal, define o pior caso.

Com muitos pods, use o **PgBouncer** em modo de transação na frente do banco: as aplicações abrem quantas conexões quiserem com o PgBouncer, e ele as multiplexa num número pequeno de conexões reais com o banco. O custo do modo de transação: recursos que dependem do estado da sessão (advisory locks por sessão, `SET` sem `LOCAL`, `LISTEN/NOTIFY`) não funcionam como esperado, porque cada transação pode ir para uma conexão diferente. As consultas preparadas no servidor, que o driver JDBC usa a partir da quinta execução (aula 7.3), só funcionam em modo de transação a partir do **PgBouncer 1.21**, com `max_prepared_statements` maior que zero; em versões anteriores, a saída era desligar a preparação no driver com `prepareThreshold=0`.

Na AWS, o equivalente gerenciado é o **RDS Proxy**. O cuidado é parecido: quando a sessão muda de estado (um `SET` sem `LOCAL`, uma tabela temporária, certos usos de consultas preparadas), o proxy "prende" (*pinning*) a conexão do cliente a uma conexão do banco, e a multiplexação deixa de acontecer. A métrica `DatabaseConnectionsCurrentlySessionPinned` mostra quando isso acontece.

## Esgotamento do pool

Transações longas seguram conexões e esgotam o pool. O sintoma é `Connection is not available, request timed out after 3000ms`. As causas típicas: chamadas HTTP dentro de transações, o Open Session in View segurando a conexão durante toda a requisição, e consultas lentas.

Uma causa menos óbvia é o **deadlock no pool**: um método transacional que, no meio, chama outro com `REQUIRES_NEW` (aula 6.4) precisa de duas conexões ao mesmo tempo. Com o pool cheio, todas as requisições ficam segurando uma conexão e esperando a segunda, e nenhuma avança até o timeout.

```yaml
spring:
  datasource.hikari:
    maximum-pool-size: 10
    minimum-idle: 10                 # pool de tamanho fixo é mais previsível
    connection-timeout: 3000         # ms: falha rápido em vez de esperar 30 s
    max-lifetime: 1800000            # recicla conexões antes de o banco ou a rede as derrubarem
    keepalive-time: 300000           # "toca" conexões ociosas a cada 5 min
    leak-detection-threshold: 20000  # loga a stack de quem segurou uma conexão por mais de 20 s
  jpa.open-in-view: false            # não segurar a conexão durante a renderização da resposta
```

Por que falhar rápido (3 segundos) em vez de esperar os 30 segundos padrão? Porque, com o pool esgotado, esperar mais não resolve: as requisições se acumulam, as threads ficam presas e o serviço inteiro para de responder, inclusive os health checks. Falhar rápido libera os recursos e deixa o problema visível. É o mesmo raciocínio dos timeouts em chamadas externas (tópico 12).

O `max-lifetime` deve ser alguns segundos menor que qualquer timeout de conexão ociosa da infraestrutura (firewalls, load balancers, o próprio banco), para que o pool feche a conexão antes de ela ser derrubada silenciosamente do outro lado. O `keepalive-time` (por exemplo, 5 minutos) faz o Hikari "tocar" as conexões ociosas periodicamente, o que evita que um firewall as derrube sem aviso.

## Timeouts em camadas

O `connection-timeout` limita só a espera **por** uma conexão. Uma consulta travada (por um lock, por exemplo) segura a conexão indefinidamente se nenhuma outra camada a limitar. Pense em camadas, cada uma mais curta que a de cima:

| Camada | Configuração | O que limita |
|---|---|---|
| Aplicação | timeout da requisição HTTP (tópico 12) e `@Transactional(timeout = ...)` | a requisição ou a transação inteira |
| Pool (Hikari) | `connection-timeout` | a espera por uma conexão livre |
| Driver (pgJDBC) | `socketTimeout` (segundos, na URL JDBC) | uma leitura da rede sem resposta, último recurso |
| Banco | `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout` | uma consulta, a espera por um lock, uma transação esquecida aberta |

Os timeouts do banco podem ser definidos por usuário (`ALTER ROLE app SET statement_timeout = '5s'`), o que vale para todas as conexões da aplicação sem mudar o código, e sobrescritos pontualmente com `SET LOCAL` em transações que precisam de mais tempo (um relatório, uma migração). O `idle_in_transaction_session_timeout` é o mais esquecido e o que mais salva: ele derruba a sessão que abriu uma transação e parou de fazer qualquer coisa (aula 7.9).

Monitore pelo Micrometer: `hikaricp_connections_active`, `hikaricp_connections_pending` (requisições esperando conexão; deveria ser quase sempre zero) e `hikaricp_connections_acquire_seconds`. Do lado do banco, `pg_stat_activity` mostra cada conexão, o que ela está fazendo e há quanto tempo; conexões em `idle in transaction` por muito tempo são transações abertas sem nada acontecendo, quase sempre um bug.

**Exercício:** com um pool de 5 conexões, crie um endpoint que faz uma chamada HTTP lenta (2 segundos) dentro de uma transação e rode 20 requisições simultâneas. Observe as métricas do pool e os erros. Corrija movendo a chamada para fora da transação e compare.

- [ ] Sei dimensionar o pool considerando o número de pods
- [ ] Sei diagnosticar esgotamento de pool pelas métricas
- [ ] Sei por que desligar o Open Session in View
- [ ] Sei por que um pool menor costuma ser mais rápido
- [ ] Sei os limites do PgBouncer em modo de transação e do RDS Proxy (pinning)
- [ ] Sei configurar timeouts em camadas: aplicação, pool, driver e banco

**Versões verificadas em nov/2026:** HikariCP 7, PgBouncer 1.24 (consultas preparadas em modo de transação desde o 1.21), PostgreSQL 18

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-42 — Connection pool sizing and no remote calls inside transactions](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-42-connection-pool-sizing-and-no-remote-calls-inside-transactio.md)

---

[← 7.6 Modelagem](06-modelagem.md) · [← Índice](README.md) · [7.8 Migrações sem downtime →](08-migracoes-sem-downtime.md)

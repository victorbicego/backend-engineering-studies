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

Com muitos pods, use o **PgBouncer** em modo de transação na frente do banco: as aplicações abrem quantas conexões quiserem com o PgBouncer, e ele as multiplexa num número pequeno de conexões reais com o banco. O custo do modo de transação: recursos que dependem do estado da sessão (advisory locks por sessão, `SET` sem `LOCAL`, `LISTEN/NOTIFY`, e consultas preparadas em versões antigas do PgBouncer) não funcionam como esperado, porque cada transação pode ir para uma conexão diferente.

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
    leak-detection-threshold: 20000  # loga a stack de quem segurou uma conexão por mais de 20 s
  jpa.open-in-view: false            # não segurar a conexão durante a renderização da resposta
```

Por que falhar rápido (3 segundos) em vez de esperar os 30 segundos padrão? Porque, com o pool esgotado, esperar mais não resolve: as requisições se acumulam, as threads ficam presas e o serviço inteiro para de responder, inclusive os health checks. Falhar rápido libera os recursos e deixa o problema visível. É o mesmo raciocínio dos timeouts em chamadas externas (tópico 12).

O `max-lifetime` deve ser alguns segundos menor que qualquer timeout de conexão ociosa da infraestrutura (firewalls, load balancers, o próprio banco), para que o pool feche a conexão antes de ela ser derrubada silenciosamente do outro lado.

Monitore pelo Micrometer: `hikaricp_connections_active`, `hikaricp_connections_pending` (requisições esperando conexão; deveria ser quase sempre zero) e `hikaricp_connections_acquire_seconds`. Do lado do banco, `pg_stat_activity` mostra cada conexão, o que ela está fazendo e há quanto tempo; conexões em `idle in transaction` por muito tempo são transações abertas sem nada acontecendo, quase sempre um bug.

**Exercício:** com um pool de 5 conexões, crie um endpoint que faz uma chamada HTTP lenta (2 segundos) dentro de uma transação e rode 20 requisições simultâneas. Observe as métricas do pool e os erros. Corrija movendo a chamada para fora da transação e compare.

- [ ] Sei dimensionar o pool considerando o número de pods
- [ ] Sei diagnosticar esgotamento de pool pelas métricas
- [ ] Sei por que desligar o Open Session in View
- [ ] Sei por que um pool menor costuma ser mais rápido
- [ ] Sei os limites do PgBouncer em modo de transação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-42 — Connection pool sizing and no remote calls inside transactions](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-42-connection-pool-sizing-and-no-remote-calls-inside-transactio.md)

---

[← 7.6 Modelagem](06-modelagem.md) · [← Índice](README.md) · [7.8 Migrações sem downtime →](08-migracoes-sem-downtime.md)

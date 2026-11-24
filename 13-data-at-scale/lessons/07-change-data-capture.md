# 13.7 Change Data Capture

O **CDC** captura cada alteração do banco lendo o log de transações (o WAL, no PostgreSQL) e a publica como evento, sem tocar no código da aplicação e sem consultas de polling. O **Debezium** é a ferramenta mais usada: roda no Kafka Connect e gera um evento por linha inserida, alterada ou removida, com os valores depois da mudança e, se a identidade de réplica da tabela permitir, também os valores de antes.

Por que ler o log, e não fazer consultas periódicas por "o que mudou desde a última vez"? O polling perde exclusões (a linha apagada não aparece mais na consulta), perde mudanças intermediárias (se uma linha mudou duas vezes entre duas consultas, só a última aparece), exige uma coluna de "atualizado em" confiável em todas as tabelas, e consulta o banco o tempo todo. O log tem todas as mudanças, na ordem em que foram confirmadas, sem carga extra de consultas.

```json
{
  "op": "u",
  "before": { "id": 981, "status": "ABERTA", "valor": 150.00 },
  "after":  { "id": 981, "status": "PAGA",   "valor": 150.00 },
  "source": { "table": "divida", "lsn": 24023128, "ts_ms": 1759845791000 }
}
```

Atenção: esse `before` completo **só aparece se a tabela tiver `REPLICA IDENTITY FULL`**. Com o padrão do PostgreSQL (`REPLICA IDENTITY DEFAULT`), o WAL registra, para `UPDATE` e `DELETE`, só as colunas da chave primária da linha antiga, e o `before` vem com apenas essas colunas (ou nulo). Para ter a linha antiga inteira, use `ALTER TABLE divida REPLICA IDENTITY FULL` (ou `USING INDEX` para uma chave alternativa), sabendo que o WAL cresce, porque cada update grava a linha antiga completa. Ligue só nas tabelas em que o consumidor precisa do "antes".

Usos comuns:

- Implementar o **Outbox** sem polling (o Debezium tem um componente específico que lê a tabela outbox e publica os eventos no tópico certo).
- Alimentar **índices de busca** e **caches**.
- Replicar dados para um **data warehouse** ou data lake.
- **Extrair dados de um sistema legado** sem alterá-lo (tópico 22).

Cuidados:

- Os eventos refletem o **schema da tabela**, não eventos de negócio. Expô-los diretamente para outros times acopla todos à estrutura interna do seu banco; prefira o Outbox para eventos públicos e use o CDC bruto para usos internos.
- O CDC usa um **slot de replicação**. Se o conector parar, o PostgreSQL guarda o WAL que ainda não foi lido, e o disco pode encher. Monitore o atraso dos slots (`pg_replication_slots`) e tenha alertas. Mais sobre operar slots logo abaixo.
- **Mudanças de schema** precisam ser coordenadas com os consumidores (por exemplo, com um schema registry e regras de compatibilidade).
- A carga inicial (snapshot) de tabelas grandes precisa ser planejada. O Debezium também faz **snapshots incrementais** (acionados por sinais), que recarregam uma tabela em blocos sem parar o streaming; úteis para refazer uma carga.

**Operando slots em produção:**

- `max_slot_wal_keep_size` (PostgreSQL 13+) limita quanto WAL um slot pode reter. Protege o disco do primário, mas, se o limite for ultrapassado, o slot é invalidado e o conector precisa de um novo snapshot. Defina um valor que dê tempo de reagir a um conector parado.
- **Heartbeat** (`heartbeat.interval.ms`): num banco de pouco tráfego, ou quando só tabelas ociosas estão na publicação, o slot não avança e o WAL retido cresce com o tráfego das outras tabelas. O heartbeat faz o conector confirmar posições periodicamente (com `heartbeat.action.query`, ele grava numa tabela da publicação).
- **Failover:** slots lógicos vivem no primário e, antes do PostgreSQL 17, não sobrevivem a um failover: o slot some e é preciso refazer o snapshot. A partir do 17 há slots com failover, sincronizados para a réplica (o Debezium tem um exemplo oficial, a partir da 3.0.4). Em RDS e Aurora, confira o comportamento na documentação do serviço.

**Checklist de produção do Debezium para PostgreSQL:**

- `wal_level = logical` no servidor (exige reinício) e permissões de replicação para o usuário do conector.
- Plugin `pgoutput` (o nativo, sem extensão a instalar) e uma **publicação** só com as tabelas necessárias.
- `REPLICA IDENTITY` escolhida por tabela (veja acima).
- **Colunas TOAST** (valores grandes, como textos e JSON longos): num `UPDATE` que não as altera, o PostgreSQL não as inclui no WAL, e o evento chega sem elas (ou com um valor-marcador, conforme a configuração do conector). O consumidor não pode tratá-lo como dado real. `REPLICA IDENTITY FULL` evita isso, com o custo já citado.
- Evolução de schema, snapshots e heartbeat definidos antes de ir para produção.
- Alternativa gerenciada: o AWS DMS também faz CDC a partir do PostgreSQL, trocando flexibilidade por menos operação.

O Debezium 3.7 (versão estável em nov/2026) é testado contra PostgreSQL 14 a 18.

**Garantias de entrega:** o Debezium entrega pelo menos uma vez (aula 9.4): depois de uma falha, ele pode republicar eventos que já tinha publicado. Os consumidores precisam ser idempotentes, usando a posição no log (o `lsn`) ou a chave da linha com uma versão.

**Dados sensíveis:** eventos de CDC carregam todas as colunas da tabela, inclusive dados pessoais que o consumidor não precisa. Configure o conector para incluir só as colunas necessárias, ou mascarar as sensíveis (aula 13.10).

**Exercício:** suba PostgreSQL, Kafka e Debezium com Docker Compose. Capture as mudanças da tabela de dívidas, observe os eventos de insert, update e delete (compare o campo `before` com e sem `REPLICA IDENTITY FULL`), depois pare o conector, gere muitas escritas e acompanhe o crescimento do WAL retido pelo slot.

- [ ] Sei como o Debezium captura alterações
- [ ] Sei os usos do CDC e quando preferir o Outbox
- [ ] Sei os riscos operacionais dos slots de replicação e como mitigá-los (limite de WAL, heartbeat, failover)
- [ ] Sei por que ler o log é melhor que polling por data de alteração
- [ ] Sei que o CDC entrega pelo menos uma vez
- [ ] Sei o pré-requisito para o evento trazer o valor anterior (`REPLICA IDENTITY`) e o seu custo
- [ ] Conheço os pré-requisitos e as pegadinhas de produção (`wal_level`, `pgoutput`, publicação, TOAST, snapshots)

**Versões verificadas em nov/2026:** Debezium 3.7, PostgreSQL 14 a 18 suportados pelo Debezium (slots com failover a partir do PostgreSQL 17), Kafka Connect 3.1 ou superior

---

[← 13.6 CQRS e modelos de leitura](06-cqrs-e-modelos-de-leitura.md) · [← Índice](README.md) · [13.8 Busca →](08-busca.md)

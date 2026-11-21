# 7.9 Escala no banco relacional

Antes de pensar em trocar de banco ou fazer sharding, existe um caminho longo de técnicas dentro do próprio PostgreSQL. Esta aula cobre particionamento, réplicas de leitura e a manutenção (VACUUM) que mantém um banco grande saudável.

## Particionamento

**Particionamento** divide uma tabela grande em partes menores, por intervalo (por mês, por exemplo), por lista ou por hash, mantendo uma única tabela lógica para a aplicação. Consultas que filtram pela chave de partição leem só as partições relevantes (partition pruning), os índices ficam menores, e apagar dados antigos vira um `DROP` de partição, instantâneo, em vez de um `DELETE` de milhões de linhas.

```sql
CREATE TABLE contato_devedor (
    id uuid NOT NULL, devedor_id uuid NOT NULL, canal text NOT NULL, enviado_em timestamptz NOT NULL
) PARTITION BY RANGE (enviado_em);

CREATE TABLE contato_devedor_2026_10 PARTITION OF contato_devedor
    FOR VALUES FROM ('2026-10-01') TO ('2026-11-01');
-- Ferramentas como pg_partman criam partições futuras e removem as antigas automaticamente.
```

O particionamento compensa em tabelas muito grandes (dezenas de milhões de linhas ou mais) com uma chave natural presente na maioria das consultas, normalmente a data.

Ele também tem custos e restrições:

- Consultas que **não** filtram pela chave de partição leem todas as partições, e podem ficar mais lentas que numa tabela comum.
- Chaves primárias e índices únicos precisam **incluir a chave de partição** (no exemplo, `(id, enviado_em)`), porque cada partição tem os seus próprios índices. Garantir que um `id` seja único na tabela inteira deixa de ser possível só com um índice.
- Se a partição de destino não existe, o `INSERT` falha. Crie as futuras com antecedência (o pg_partman faz isso) e considere uma partição `DEFAULT`.
- Muitas partições (milhares) aumentam o tempo de planejamento das consultas.

O ganho mais concreto costuma ser a **retenção**: apagar dados com mais de 5 anos (exigência comum de regulação, tópico 13) vira um `DROP TABLE` de uma partição, sem gerar milhões de versões mortas.

**Particionamento não é sharding.** Todas as partições continuam no mesmo servidor. Ele resolve problemas de tabelas grandes, não de um servidor que não aguenta a carga.

## Réplicas de leitura

**Réplicas de leitura** recebem o WAL do primário e aliviam a carga de leitura. Mas, com replicação assíncrona, têm **lag**: uma leitura logo após uma escrita pode não ver o dado novo (tópico 13).

O exemplo clássico: o devedor registra um pagamento, a tela recarrega lendo da réplica, e o pagamento não aparece. Soluções comuns: ler do primário logo depois de uma escrita do mesmo usuário (*read-your-writes*), mandar para a réplica só consultas que toleram atraso (relatórios, listagens), e monitorar o lag (`pg_stat_replication` no primário). Réplicas também servem para failover (assumir se o primário cair) e para rodar consultas analíticas pesadas sem afetar o primário.

No Spring, é possível rotear transações `readOnly = true` para a réplica com um `AbstractRoutingDataSource` (aula 6.4); faça isso conscientemente, sabendo quais leituras toleram atraso.

## VACUUM e bloat

Como o MVCC cria uma nova versão a cada alteração, as versões antigas ("tuplas mortas") ficam ocupando espaço até o VACUUM liberá-las. O autovacuum faz isso automaticamente, mas tabelas com muitas atualizações podem precisar de ajustes mais agressivos. Uma **transação aberta por muito tempo** (até uma sessão esquecida num cliente SQL) impede a limpeza de todas as versões criadas depois dela, e as tabelas incham. Monitore `n_dead_tup` em `pg_stat_user_tables` e transações antigas em `pg_stat_activity`.

Por que a transação longa impede a limpeza? Uma versão morta só pode ser removida quando nenhuma transação em andamento ainda pode precisar dela. Uma transação aberta há 3 horas tem um snapshot de 3 horas atrás; todas as versões que foram substituídas desde então podem ser visíveis para ela, e precisam ficar. Isso vale para o banco inteiro, não só para as tabelas que ela tocou. Réplicas com `hot_standby_feedback` ligado fazem o mesmo com consultas longas rodando nelas.

O VACUUM comum não devolve espaço ao sistema operacional: ele marca o espaço como reutilizável para novas linhas. Uma tabela que inchou continua grande até ser reescrita (`VACUUM FULL`, que bloqueia a tabela inteira, ou a extensão pg_repack, que reescreve sem bloqueio longo).

Configure `idle_in_transaction_session_timeout` para encerrar sessões esquecidas com transação aberta, e `statement_timeout` (por usuário ou por aplicação) para limitar consultas descontroladas.

O VACUUM também tem outro papel, menos conhecido: evitar o *wraparound* dos IDs de transação, que são números de 32 bits. Se o autovacuum ficar muito atrasado por muito tempo, o PostgreSQL, como proteção, para de aceitar escritas. Monitorar o autovacuum não é opcional em bancos grandes.

## Escala vertical

Um PostgreSQL bem configurado, em hardware bom, aguenta muito mais do que se imagina: milhares de transações por segundo e terabytes de dados. Esgote índices, consultas, cache, pool, réplicas e particionamento antes de pensar em sharding ou em trocar de banco.

O motivo é o custo da alternativa: sharding traz transações distribuídas, consultas que cruzam shards, rebalanceamento e muita complexidade operacional (tópico 13). Aumentar a máquina é uma mudança de configuração. Uma aplicação de cobrança com dezenas de milhões de dívidas cabe com folga num único PostgreSQL bem cuidado.

**Exercício:** crie a tabela de contatos particionada por mês, insira 20 milhões de linhas distribuídas em 12 meses, e compare com uma tabela comum: tempo de uma consulta do último mês, tamanho dos índices e tempo para apagar o mês mais antigo. Depois deixe uma transação aberta, atualize muitas linhas e observe o crescimento de `n_dead_tup`.

- [ ] Sei quando e como particionar uma tabela
- [ ] Sei os efeitos do lag de réplica
- [ ] Sei por que transações longas causam bloat e como monitorar
- [ ] Sei as restrições do particionamento (chave primária, consultas sem a chave)
- [ ] Sei por que esgotar a escala vertical antes de partir para sharding

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-44 — Partition case history by month](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-44-partition-case-history-by-month.md)

---

[← 7.8 Migrações sem downtime](08-migracoes-sem-downtime.md) · [← Índice](README.md) · [7.10 Backup e recuperação →](10-backup-e-recuperacao.md)

# 7.10 Backup e recuperação

Um backup só vale alguma coisa se a restauração funcionar, no tempo necessário. E réplicas **não são backup**: um `DELETE` sem `WHERE` ou um `DROP TABLE` acidental é replicado em milissegundos para todas elas. Réplicas protegem contra a falha de um servidor; backups protegem contra a perda ou a corrupção dos dados, seja por erro humano, bug, ataque ou desastre.

## Lógico e físico

Os dois tipos de backup no PostgreSQL:

|  | Lógico (`pg_dump`) | Físico (base backup + WAL) |
| --- | --- | --- |
| O que guarda | Comandos SQL ou um arquivo para recriar os objetos e os dados | Os arquivos do banco, mais o WAL gerado depois |
| Restauração | Lenta em bancos grandes (recria índices e dados) | Rápida, e para **qualquer instante** (point-in-time recovery, PITR) |
| Bom para | Bancos pequenos, cópias de uma tabela, migração entre versões | Produção |

O `pg_dump` gera um retrato consistente do banco (ele usa um snapshot, aula 7.4), sem bloquear leituras nem escritas da aplicação, mas só daquele instante: tudo o que foi gravado depois se perde. Ele segura um lock fraco (`ACCESS SHARE`) em cada tabela durante todo o dump, o que basta para fazer uma migração com `ALTER TABLE` esperar (e enfileirar o resto, aula 7.8): não agende um dump longo junto com um deploy. E restaurar um banco de centenas de GB a partir de um dump pode levar muitas horas, porque todos os índices são recriados.

## Point-in-time recovery

O **PITR** é o que salva o dia num erro humano: "alguém apagou os acordos de um credor às 14h32; restaure o banco como estava às 14h31". Ele funciona combinando um backup completo periódico com o arquivamento contínuo do WAL (aula 7.1). Ferramentas: **pgBackRest** e **Barman** para servidores próprios; no RDS e no Aurora, backups automáticos com PITR vêm prontos (tópico 15), dentro do período de retenção configurado.

Como funciona: a restauração começa pelo último backup completo anterior ao instante desejado e reaplica o WAL arquivado, registro por registro, até o instante alvo. Por isso o tempo de restauração depende do tamanho do backup completo e da quantidade de WAL a reaplicar: backups completos mais frequentes (ou incrementais) reduzem o tempo. Desde o PostgreSQL 17, o próprio `pg_basebackup` faz backups incrementais (`--incremental`), e o `pg_combinebackup` junta o completo com os incrementais na hora de restaurar; o pgBackRest já oferecia isso havia anos.

O **RPO real** depende de quando o WAL é arquivado: o PostgreSQL só envia um segmento (16 MB) para o arquivo quando ele enche. Num banco com pouca escrita, um segmento pode levar uma hora para encher, e é isso que você perde se o servidor sumir. O `archive_timeout` (por exemplo, 60 segundos) força o envio do segmento atual periodicamente, mesmo incompleto.

## PITR num servidor próprio, com pgBackRest

O mínimo para ter PITR fora de um serviço gerenciado:

```ini
# postgresql.conf: arquivar cada segmento de WAL com o pgBackRest
archive_mode = on
archive_command = 'pgbackrest --stanza=cobranca archive-push %p'
archive_timeout = 60

# /etc/pgbackrest/pgbackrest.conf
[cobranca]
pg1-path=/var/lib/postgresql/18/main
[global]
repo1-path=/backup/pgbackrest
repo1-retention-full=4
```

```bash
pgbackrest --stanza=cobranca stanza-create
pgbackrest --stanza=cobranca --type=full backup      # depois, diários com --type=incr

# Restaurar como estava às 12:31 UTC, num servidor separado (diretório de dados vazio)
pgbackrest --stanza=cobranca restore   --type=time --target="2026-10-13 12:31:00+00" --target-action=promote
```

Por baixo, o pgBackRest grava no servidor restaurado as configurações de recuperação do PostgreSQL: um `restore_command` (de onde buscar o WAL arquivado), o `recovery_target_time` (até quando reaplicar) e o `recovery_target_action` (o que fazer ao chegar lá: `promote` abre o banco para escrita; `pause` deixa você conferir os dados antes). Ao ser promovido, o banco inicia uma nova **linha do tempo** (*timeline*): o WAL gerado a partir daí recebe um número novo, para nunca se misturar com o WAL "do futuro" da linha antiga, que continua arquivado. Isso permite, inclusive, restaurar de novo para outro instante se o primeiro alvo estiver errado.

Para saber **a que instante** voltar, você precisa saber quando o problema aconteceu: logs de auditoria da aplicação, o log do PostgreSQL (com `log_statement = 'ddl'` para registrar ao menos as alterações de estrutura) e o horário dos deploys ajudam a encontrar o momento.

```bash
# Backup lógico de uma tabela (por exemplo, antes de uma migração de dados arriscada)
pg_dump -h db -U app -d cobranca -t acordo -Fc -f acordo_antes_migracao.dump
pg_restore -h db -U app -d cobranca_restauracao acordo_antes_migracao.dump

# RDS: restaurar para um instante específico, numa instância NOVA (nunca por cima da atual).
# No Aurora, o equivalente é restore-db-cluster-to-point-in-time, seguido da criação de uma instância no cluster novo.
aws rds restore-db-instance-to-point-in-time \
  --source-db-instance-identifier cobranca-prod \
  --target-db-instance-identifier cobranca-restauracao-1432 \
  --restore-time 2026-10-13T12:31:00Z
```

Restaure sempre numa instância **separada** e depois copie só os dados necessários para produção. Restaurar por cima do banco atual apagaria tudo o que foi gravado corretamente depois do incidente.

Repare no horário do exemplo: `12:31:00Z` é UTC. As 14h31 em Berlim, no horário de verão, são 12h31 em UTC. Errar o fuso numa restauração sob pressão é mais comum do que parece; escreva o horário em UTC no runbook.

**Copiar só os dados necessários** é a parte que exige mais cuidado: as linhas apagadas podem ter dependências (parcelas, pagamentos) e outras linhas podem ter sido criadas depois referenciando-as. Exporte da instância restaurada só as linhas afetadas (com as dependências), revise e importe numa transação, de preferência com o procedimento já ensaiado.

## Política de backup

Uma política de backup completa define:

- **RPO e RTO** (tópico 15): quantos minutos de dados podem ser perdidos e quanto tempo a restauração pode levar. Para pagamentos, normalmente minutos e poucas horas.
- **Retenção:** por quanto tempo os backups ficam guardados, alinhado às regras de retenção de dados (tópico 13).
- **Cópia em outra região e em outra conta**, protegida contra exclusão, para sobreviver a um desastre regional e a um invasor com acesso à conta principal (ataques de ransomware apagam backups primeiro). "Protegida contra exclusão" tem nome: o **AWS Backup Vault Lock** e o **S3 Object Lock** em modo *compliance* impedem que qualquer pessoa, inclusive o administrador da conta, apague os backups antes do fim da retenção.
- **Testes de restauração** regulares e automatizados: restaurar, verificar contagens e somas, medir o tempo. Um backup que nunca foi restaurado é uma hipótese, não uma garantia.
- **Criptografia** dos backups.

**E o direito ao esquecimento?** A LGPD e o GDPR permitem que um titular peça a exclusão dos seus dados, mas eles continuam nos backups. A prática aceita é não apagar de backups individuais, mas garantir que eles expirem pela retenção e que, numa restauração, as exclusões feitas depois sejam reaplicadas (por exemplo, a partir de um registro das solicitações de exclusão). Documente isso na política (tópico 13).

**Exercício:** no projeto integrador, configure o arquivamento de WAL com pgBackRest (ou use um RDS). Apague propositalmente os acordos de um credor, restaure o banco para um minuto antes numa instância separada, e recupere só as linhas apagadas. Meça o tempo total e escreva o runbook do procedimento.

- [ ] Sei a diferença entre backup lógico e físico, e por que réplica não é backup
- [ ] Sei fazer um point-in-time recovery numa instância separada, com o pgBackRest ou no RDS
- [ ] Sei por que o RPO depende do arquivamento do WAL (`archive_timeout`) e o que é uma timeline
- [ ] Sei definir uma política de backup com testes de restauração
- [ ] Sei recuperar só os dados afetados, com as suas dependências

**Versões verificadas em nov/2026:** PostgreSQL 18 (backup incremental nativo desde o 17), pgBackRest 2.5x, AWS CLI v2

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-45 — Backup and point-in-time recovery](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-45-backup-and-point-in-time-recovery.md)
- [P1-46 — Phase 1 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-46-phase-1-wrap-up.md)

---

[← 7.9 Escala no banco relacional](09-escala-no-banco-relacional.md) · [← Índice](README.md)

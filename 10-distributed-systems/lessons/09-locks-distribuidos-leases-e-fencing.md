# 10.9 Locks distribuídos, leases e fencing

Um lock distribuído (no Redis, no ZooKeeper, no banco) precisa ter um prazo de expiração, senão um processo que morre segurando o lock o prende para sempre. Um lock com prazo é, na verdade, uma **lease** (um empréstimo por tempo limitado), e isso cria um perigo:

```text
1. Processo A obtém o lock (validade de 10 s) e começa a processar o lote de cobranças.
2. A sofre uma pausa longa: um GC de 15 s, ou a rede trava.
3. O lock expira. O processo B obtém o lock e começa a processar o mesmo lote.
4. A acorda, sem saber que perdeu o lock, e continua gravando.
   Dois donos ao mesmo tempo: cobranças duplicadas.
```

Pausas assim não são teóricas: GCs longos (aula 2.2), uma VM pausada pelo hipervisor, um container com CPU estrangulada pelo limite (aula 14.4), um processo suspenso ou uma rede que perde pacotes por segundos. Do ponto de vista do processo, o tempo simplesmente "pulou".

**Renovar o lock periodicamente não resolve?** Ajuda (é o que bibliotecas como o Redisson fazem, com um "watchdog"), mas não elimina o problema: a pausa pode acontecer justamente quando era hora de renovar. Nenhuma verificação feita por A antes de gravar resolve isso, porque a pausa pode acontecer entre a verificação e a gravação.

## Fencing token

A solução é o **fencing token**: cada vez que o lock é concedido, ele vem com um número crescente (33, depois 34...). O recurso protegido rejeita qualquer operação com token menor que o maior que ele já viu:

```sql
-- A tenta gravar com o token 33; B já gravou com o token 34
UPDATE lote_cobranca
SET status = 'PROCESSADO', processado_por = :no, token = :token
WHERE id = :id AND token < :token;      -- com token 33, nenhuma linha é alterada
-- 0 linhas afetadas = o lock foi perdido; abortar
```

A ideia central: quem garante a exclusão é o **recurso protegido** (o banco), não o processo que segura o lock. O processo pode estar enganado sobre ainda ter o lock; o banco não pode, porque compara números de forma atômica.

O limite: o recurso precisa conseguir verificar o token. Um banco consegue (com a condição no `UPDATE`); uma API de terceiros que envia SMS, não. Para efeitos externos, a proteção volta a ser a idempotência (aula 9.6).

De onde vem o token? De algo com ordem única: a versão de um registro de lock no banco, a revisão no etcd ou o `zxid` no ZooKeeper. Um contador `INCR` no Redis também gera números crescentes, mas o Redis com replicação assíncrona pode perder incrementos num failover.

## Redlock e alternativas

O algoritmo **Redlock** do Redis é controverso justamente porque não fornece um token crescente, entre outras críticas. Antes de usar um lock distribuído, pergunte se o problema não se resolve de forma mais simples: uma restrição única no banco, um `SELECT ... FOR UPDATE`, um advisory lock na mesma transação do trabalho, ou uma fila com `SKIP LOCKED` (tópico 7). Quando o lock protege dados num banco, usar o próprio banco para o lock elimina a maior parte do problema.

Por que o banco elimina o problema? Com um lock dentro da **mesma transação** que grava os dados (`FOR UPDATE`, advisory lock `_xact_`), se o processo pausar e a conexão cair, a transação é desfeita junto com o lock: não existe "acordar e continuar gravando com um lock perdido", porque as gravações da transação antiga não podem mais ser confirmadas.

Também é útil separar dois usos de lock: **eficiência** (evitar que dois processos façam o mesmo trabalho, como um job agendado; se raramente os dois rodarem, só se gasta recurso) e **corretude** (se os dois rodarem, os dados ficam errados). Para eficiência, um lock simples no Redis ou o ShedLock bastam. Para corretude, é preciso fencing, ou o lock no próprio banco dos dados, ou operações idempotentes.

**Exercício:** implemente um lock com Redis (`SET chave valor NX PX 10000`) protegendo o processamento de um lote. Simule uma pausa longa no primeiro processo (um `sleep` maior que a validade) e mostre os dois processando ao mesmo tempo. Corrija com fencing token verificado no banco e, depois, reescreva sem lock distribuído, usando `SKIP LOCKED`.

- [ ] Sei explicar o problema do processo pausado
- [ ] Sei implementar fencing tokens
- [ ] Sei quando evitar um lock distribuído
- [ ] Sei a diferença entre lock para eficiência e lock para corretude

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-22 — Reminder dispatcher safe with several instances](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-22-reminder-dispatcher-safe-with-several-instances.md)

---

[← 10.8 Consenso e Raft](08-consenso-e-raft.md) · [← Índice](README.md) · [10.10 Transações distribuídas →](10-transacoes-distribuidas.md)

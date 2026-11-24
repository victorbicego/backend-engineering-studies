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

O limite: o recurso precisa conseguir verificar o token. Um banco consegue (com a condição no `UPDATE`); uma API de terceiros que envia SMS, não. Para efeitos externos, a proteção volta a ser a idempotência (aula 9.6). Outro limite: o fencing só protege a gravação em que o token é verificado. Se o lote faz várias escritas, o token precisa ser conferido em **cada uma** (ou todas devem ocorrer numa única transação condicionada ao token); senão A pode perder o lock entre a primeira e a segunda escrita e deixar o lote pela metade.

De onde vem o token? De algo com ordem única: a versão de um registro de lock no banco, a revisão no etcd ou o `zxid` no ZooKeeper. Um contador `INCR` no Redis também gera números crescentes, mas o Redis com replicação assíncrona pode perder incrementos num failover.

## Redis, Redlock e a liberação segura

O lock mais comum é o do Redis: `SET lock:lote-42 <valor-unico> NX PX 10000` (cria a chave só se não existir, com expiração de 10 s). O primeiro bug de quem implementa isso é liberar com um simples `DEL`: se o seu lock já expirou e outro processo pegou, o `DEL` apaga o lock **dele**. Por isso o valor é único por tentativa (um UUID) e a liberação só apaga se o valor ainda for o seu, de forma atômica, num script Lua:

```lua
if redis.call('get', KEYS[1]) == ARGV[1] then
  return redis.call('del', KEYS[1])
else
  return 0
end
```

Mesmo assim, um Redis único com réplica assíncrona **perde o lock num failover**: o lock foi gravado no primário, que caiu antes de replicar, e a réplica promovida não o conhece; dois processos passam a achar que o detêm. O algoritmo **Redlock** tenta resolver isso pedindo o lock a vários Redis independentes (maioria de 5, por exemplo). É controverso: Martin Kleppmann ("How to do distributed locking") argumenta que ele depende de suposições de tempo (pausas de processo, saltos de relógio, atrasos de rede) que, quando falham, quebram a exclusão, e que ele não gera um token crescente para fencing; o autor do Redis, Salvatore Sanfilippo (antirez), respondeu que essas suposições são razoáveis na prática e defendeu o algoritmo para uso de eficiência. A conclusão útil: Redis/Redlock serve bem a locks de **eficiência**; para **corretude**, só com fencing. Mais sobre o Redis na aula 11.7 (e, se a licença do Redis importa para a sua empresa, a aula traz também o Valkey, um fork mantido pela Linux Foundation).

## Quando evitar o lock distribuído (e quando não usar o do banco)

Antes de usar um lock distribuído, pergunte se o problema não se resolve de forma mais simples: uma restrição única no banco, um `SELECT ... FOR UPDATE`, um advisory lock na mesma transação do trabalho, ou uma fila com `SKIP LOCKED` (tópico 7). Quando o lock protege dados num banco, usar o próprio banco para o lock elimina a maior parte do problema.

Por que o banco elimina o problema? Com um lock dentro da **mesma transação** que grava os dados (`FOR UPDATE`, advisory lock `_xact_`), se o processo pausar e a conexão cair, a transação é desfeita junto com o lock: não existe "acordar e continuar gravando com um lock perdido", porque as gravações da transação antiga não podem mais ser confirmadas.

Mas o lock do banco tem custos. Uma transação longa segura uma conexão do pool durante todo o trabalho (e aparece como *idle in transaction* se o processo espera por algo externo), atrasa o VACUUM (aula 7.9) e, se o trabalho inclui chamar uma API externa, o lock fica preso pela lentidão dela. Já o advisory lock de **sessão** (`pg_advisory_lock`, sem `_xact_`) não funciona bem atrás de um PgBouncer em modo *transaction*, porque a sessão que pegou o lock pode não ser a mesma que o libera. Regra prática: lock no banco para trabalho curto e todo dentro do banco; para trabalho longo ou com efeitos externos, prefira fencing, idempotência ou uma das opções da tabela abaixo.

## Opções por cenário

| Cenário | Opções |
| --- | --- |
| Job agendado que não pode rodar em duas instâncias (eficiência) | ShedLock; ou `SKIP LOCKED` / lock na tabela do job |
| Exclusão por recurso no Spring (por exemplo, um devedor por vez) | `LockRegistry` do Spring Integration (`JdbcLockRegistry`, `RedisLockRegistry`); ou `SELECT ... FOR UPDATE` |
| Líder único de um componente (por exemplo, um dispatcher) | Lease API do Kubernetes (`Lease`, usada para eleição de líder); ou etcd/ZooKeeper (Curator) |
| Corretude com escrita num banco | Fencing token verificado no banco, ou lock na mesma transação |

Também é útil separar dois usos de lock: **eficiência** (evitar que dois processos façam o mesmo trabalho, como um job agendado; se raramente os dois rodarem, só se gasta recurso) e **corretude** (se os dois rodarem, os dados ficam errados). Para eficiência, um lock simples no Redis ou o ShedLock bastam. Para corretude, é preciso fencing, ou o lock no próprio banco dos dados, ou operações idempotentes.

**Exercício:** implemente um lock com Redis (`SET chave valor NX PX 10000`) protegendo o processamento de um lote. Simule uma pausa longa no primeiro processo (um `sleep` maior que a validade) e mostre os dois processando ao mesmo tempo. Primeiro libere o lock com o padrão de valor único + Lua. Depois corrija com fencing token verificado no banco e, por fim, reescreva sem lock distribuído, usando `SKIP LOCKED`.

- [ ] Sei explicar o problema do processo pausado
- [ ] Sei implementar fencing tokens
- [ ] Sei quando evitar um lock distribuído, e os custos do lock no banco
- [ ] Sei liberar um lock do Redis com segurança (valor único + Lua) e conheço o debate sobre o Redlock
- [ ] Sei a diferença entre lock para eficiência e lock para corretude

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-22 — Reminder dispatcher safe with several instances](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-22-reminder-dispatcher-safe-with-several-instances.md)

**Versões verificadas em nov/2026:** Redis 8.10, Valkey 9.1, PostgreSQL 19 (advisory locks, `SKIP LOCKED`), Kubernetes 1.35 a 1.37 (Lease API)

---

[← 10.8 Consenso e Raft](08-consenso-e-raft.md) · [← Índice](README.md) · [10.10 Transações distribuídas →](10-transacoes-distribuidas.md)

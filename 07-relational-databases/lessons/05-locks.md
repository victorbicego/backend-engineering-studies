# 7.5 Locks

A aula anterior mostrou anomalias que os níveis de isolamento padrão permitem. Na prática, em vez de subir o isolamento de todas as transações, protegemos as operações que precisam com locks: otimistas, pessimistas ou de aplicação.

## Lock otimista

Não bloqueia nada. Cada linha tem uma coluna de versão; a atualização só funciona se a versão não mudou desde a leitura. Se mudou, alguém alterou antes, e a aplicação decide: tentar de novo ou avisar o usuário. Ideal quando conflitos são raros, como edições feitas por pessoas.

```java
@Entity
class Acordo {
    @Id Long id;
    BigDecimal valorTotal;
    @Version Long versao;     // o Hibernate gera: UPDATE acordo SET ..., versao = 8 WHERE id = ? AND versao = 7
}
// Se nenhuma linha foi atualizada: ObjectOptimisticLockingFailureException
// Em APIs, isso se combina com ETag e If-Match (tópico 8) e vira uma resposta 409 ou 412.
```

O lock otimista é o único que funciona **entre requisições**. Um operador abre o acordo na tela, demora cinco minutos, e salva. Nenhum lock de banco pode ficar aberto esse tempo todo, mas a versão viaja com o formulário (ou no `ETag`) e é conferida na gravação.

**Tentar de novo ou avisar?** Num processo automático (somar um pagamento ao saldo), repetir a operação com os dados atualizados é seguro: releia, reaplique, grave. Numa edição feita por uma pessoa, repetir automaticamente apagaria a alteração do outro operador; mostre o conflito e deixe a pessoa decidir.

## Lock pessimista

Bloqueia as linhas na leitura, até o fim da transação; outras transações que tentam alterá-las esperam. Ideal quando conflitos são frequentes ou repetir a operação é caro, como débitos concorrentes num mesmo saldo.

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)           // SELECT ... FOR UPDATE
@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
@Query("select c from Conta c where c.id = :id")
Optional<Conta> buscarParaAtualizar(Long id);
```

Sempre defina um timeout: sem ele, uma transação esquecida segurando o lock faz todas as outras esperarem indefinidamente, e as threads e conexões se esgotam.

**Otimista ou pessimista?** Com poucos conflitos, o otimista é mais barato (sem espera, sem lock). Com muitos conflitos na mesma linha (um saldo muito disputado), o otimista vira uma tempestade de retries, cada um refazendo o trabalho, e o pessimista é mais eficiente: as transações simplesmente formam uma fila. Nos dois casos, a melhor solução, quando possível, é evitar a disputa: atualizações atômicas no banco (`saldo = saldo - :valor WHERE saldo >= :valor`) não precisam de lock explícito nenhum.

## SKIP LOCKED

Com **`FOR UPDATE SKIP LOCKED`**, cada transação pega apenas as linhas que ninguém está bloqueando, pulando as outras. É a base de uma fila de trabalho no próprio banco, com vários workers em paralelo e sem processamento duplicado:

```sql
-- Cada worker, em loop, dentro de uma transação:
SELECT id, payload FROM tarefa
WHERE status = 'PENDENTE' AND agendada_para <= now()
ORDER BY agendada_para
LIMIT 10
FOR UPDATE SKIP LOCKED;
-- processa as 10 tarefas e marca como CONCLUIDA na mesma transação
```

Se o worker morrer no meio, a transação é desfeita e o lock é liberado; outro worker pega as tarefas depois. É exatamente o que o relay de um Outbox (aula 9.5) e muitas bibliotecas de jobs (como o JobRunr e o db-scheduler) fazem.

O cuidado: a transação fica aberta durante o processamento. Se processar uma tarefa envolve chamadas lentas (enviar um e-mail, chamar uma API), a conexão fica presa todo esse tempo. Uma alternativa é marcar as tarefas como `EM_PROCESSAMENTO` (com o horário e o worker) numa transação curta, processar fora dela, e ter um mecanismo que devolve tarefas "presas" há muito tempo para a fila.

**Uma fila no banco em vez de Kafka ou RabbitMQ?** Para volumes moderados (centenas de tarefas por segundo), funciona muito bem, com a vantagem de ser transacional junto com os dados de negócio. Para volumes altos, muitos consumidores ou distribuição de eventos para vários serviços, um broker é a ferramenta certa (tópico 9).

## Advisory locks

**Advisory locks** são locks com um número escolhido pela aplicação, sem relação com linhas. Servem para exclusão mútua entre instâncias da aplicação, por exemplo, garantir que um job agendado rode em um só pod: `SELECT pg_try_advisory_xact_lock(4242)` devolve verdadeiro para apenas uma transação por vez. Bibliotecas como ShedLock fazem isso para `@Scheduled`.

Existem em duas versões: por transação (`_xact_`, liberado automaticamente no fim da transação, o mais seguro) e por sessão (fica preso à conexão até ser liberado explicitamente; com um pool de conexões, é fácil esquecer um lock preso numa conexão que volta para o pool).

## Deadlocks

Cuidado com **deadlocks** no banco: duas transações que bloqueiam as mesmas linhas em ordens diferentes. O PostgreSQL detecta e aborta uma delas (com o erro `40P01`). Bloqueie sempre na mesma ordem (por exemplo, por ID crescente) e mantenha transações curtas.

Um caso comum: uma transferência entre duas contas. A transação 1 bloqueia a conta A e depois a B; a transação 2, ao mesmo tempo, bloqueia a B e depois a A. Ordenar os IDs antes de bloquear (`SELECT ... WHERE id IN (:a, :b) ORDER BY id FOR UPDATE`) elimina o problema. Chaves estrangeiras também pegam locks (na linha referenciada), o que às vezes cria deadlocks inesperados. Os detalhes de cada deadlock aparecem no log do PostgreSQL.

**Exercício:** implemente o débito concorrente de um saldo com lock otimista (com retry) e com lock pessimista. Rode 50 threads debitando ao mesmo tempo e compare corretude, tempo total e número de retries. Depois monte uma fila com `SKIP LOCKED` e 5 workers processando 10.000 tarefas, provando que nenhuma é processada duas vezes.

- [ ] Sei escolher entre lock otimista e pessimista
- [ ] Sei montar uma fila com `SKIP LOCKED`
- [ ] Sei usar advisory locks e evitar deadlocks no banco
- [ ] Sei usar o lock otimista em edições que atravessam várias requisições
- [ ] Sempre configuro timeout nos locks pessimistas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-39 — Optimistic locking on cases](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-39-optimistic-locking-on-cases.md)
- [P1-40 — Case-opening job safe with several instances](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-40-case-opening-job-safe-with-several-instances.md)

---

[← 7.4 Transações e níveis de isolamento](04-transacoes-e-niveis-de-isolamento.md) · [← Índice](README.md) · [7.6 Modelagem →](06-modelagem.md)

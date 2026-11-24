# 3.9 Deadlock, livelock e starvation

São problemas de **vivacidade** (*liveness*): o sistema não calcula nada errado, mas para de progredir, total ou parcialmente. Diferente de uma exceção, não deixam erro no log; aparecem como requisições presas, filas que não andam e pods marcados como saudáveis que não respondem.

## Deadlock

Duas ou mais threads esperam umas pelas outras para sempre. A thread A segura o lock 1 e espera o 2; a thread B segura o 2 e espera o 1. Ninguém cede. Um deadlock exige quatro condições ao mesmo tempo:

1. **Exclusão mútua:** o recurso só pode ser usado por uma thread por vez.
2. **Segurar e esperar:** uma thread segura um recurso enquanto espera outro.
3. **Sem preempção:** ninguém pode tirar o recurso à força.
4. **Espera circular:** existe um ciclo de threads esperando umas pelas outras.

Basta quebrar uma condição para evitar o deadlock. Para cada uma das quatro:

- **Espera circular → ordem fixa de aquisição.** É a solução mais usada: por exemplo, sempre travar a conta com o menor ID primeiro, independentemente de ser origem ou destino da transferência.
- **Sem preempção → `tryLock` com timeout.** Ninguém tira o lock à força, mas a própria thread pode desistir: se não conseguir o segundo lock, solta o primeiro e tenta de novo (com espera aleatória, para não virar livelock).
- **Segurar e esperar → um único lock** que cobre os dois recursos, ou pegar tudo de uma vez (ou nada).
- **Exclusão mútua → reduzir o estado compartilhado:** imutabilidade, confinamento a uma thread ou estruturas sem lock (aula 3.4) eliminam o problema na origem.

```java
void transferir(Conta origem, Conta destino, BigDecimal valor) {
    var primeira = origem.id().compareTo(destino.id()) < 0 ? origem : destino;
    var segunda  = primeira == origem ? destino : origem;
    synchronized (primeira) {
        synchronized (segunda) {           // sempre na mesma ordem, em qualquer direção
            origem.debitar(valor);
            destino.creditar(valor);
        }
    }
}
```

## Livelock

As threads não estão bloqueadas, mas ficam reagindo umas às outras sem progresso, como duas pessoas desviando para o mesmo lado no corredor várias vezes. Aparece em retries com o mesmo intervalo: dois processos falham juntos, esperam o mesmo tempo, tentam juntos de novo e falham de novo. A correção é aleatoriedade (*jitter*) nos intervalos (aula 12.3).

## Starvation

Uma thread nunca consegue o recurso porque outras sempre passam na frente. Exemplos: escritores esperando para sempre num lock de leitura e escrita muito disputado por leitores; tarefas de baixa prioridade que nunca rodam num pool sempre cheio; e, em sistemas multi-tenant, um cliente pequeno que nunca é processado porque um grande ocupa a fila inteira (aula 31.6). Locks justos e filas com processamento intercalado resolvem, com algum custo de throughput.

## Deadlock de pool: o mais comum em serviços

Não precisa de dois locks. Basta uma tarefa que, **dentro de um pool limitado**, espera (`get()`/`join()`) por subtarefas submetidas ao **mesmo pool**. Com um pool de 2 threads e 2 tarefas "pai" rodando, as subtarefas ficam na fila esperando uma thread livre, que só liberaria quando os pais terminassem:

```java
static final ExecutorService pool = Executors.newFixedThreadPool(2);

static String resumo(String devedor) throws Exception {
    Future<String> faturas = pool.submit(() -> buscarFaturas(devedor));
    return faturas.get();                  // espera dentro do pool, por trabalho que está na fila do mesmo pool
}
// pool.submit(() -> resumo("A")); pool.submit(() -> resumo("B"));  → as duas threads ficam presas para sempre
```

Em produção a conta é a mesma com 200 threads: basta chegarem 200 requisições ao mesmo tempo. O sintoma é CPU baixa, fila crescendo e threads em `WAITING` dentro de `Future.get`. O `findDeadlockedThreads` (abaixo) **não** acusa esse caso, porque não há lock em ciclo. As saídas: **não esperar dentro do pool** (submeter tudo de uma vez e esperar de fora), **pools separados** para pais e filhos, ou virtual threads (aula 3.7), onde bloquear é barato e não há um pool pequeno de threads de plataforma para esgotar.

## O mesmo no banco de dados

Duas transações que atualizam as mesmas linhas em ordens diferentes entram em deadlock exatamente como threads. A diferença: o PostgreSQL **detecta** o ciclo (depois de `deadlock_timeout`, 1 segundo por padrão), aborta uma das transações com o erro `deadlock detected` e libera a outra. A solução é a mesma: atualizar linhas sempre na mesma ordem (por exemplo, ordenar os IDs antes de um `UPDATE` em lote ou de um `SELECT ... FOR UPDATE`) e tratar o erro com um retry da transação inteira.

A JVM, por outro lado, **não** resolve deadlocks de threads: elas ficam presas até o processo ser reiniciado.

## Diagnóstico com thread dump

Um trecho de dump, **esquemático** (o formato real do `jcmd Thread.print` traz mais campos, como `java.lang.Thread.State: BLOCKED (on object monitor)`, IDs e endereços):

```text
"pagamento-1" #31 BLOCKED
   - waiting to lock <0x000000071b2f8a10> (a com.exemplo.Conta)
   - locked <0x000000071b2f8a28> (a com.exemplo.Conta)
     at com.exemplo.Transferencia.executar(Transferencia.java:18)

Found one Java-level deadlock:
"pagamento-1": waiting to lock monitor 0x...a10, which is held by "pagamento-2"
"pagamento-2": waiting to lock monitor 0x...a28, which is held by "pagamento-1"
```

O thread dump mostra o estado de cada thread (`RUNNABLE`, `BLOCKED`, `WAITING`, `TIMED_WAITING`), qual lock ela segura e qual espera. O `jcmd <pid> Thread.print -l` detecta deadlocks de `synchronized` e de `ReentrantLock` e imprime "Found one Java-level deadlock". Em produção, num Spring Boot, o endpoint `/actuator/threaddump` entrega o mesmo dump por HTTP, e dentro da aplicação o `ThreadMXBean.findDeadlockedThreads()` devolve as threads em ciclo de locks (útil para um health check ou um alerta), ou `null` se não houver. Tire 3 dumps com alguns segundos de intervalo: threads presas no mesmo ponto em todos indicam o problema. **Nomes de thread descritivos** (aula 3.5) facilitam muito essa leitura.

Um caso que o thread dump não chama de deadlock, mas tem o mesmo efeito: todas as threads do pool esperando uma conexão do banco, enquanto as conexões estão presas em transações que esperam algo que só essas threads fariam. Aparece como muitas threads em `WAITING` dentro do pool de conexões (aula 7.7).

**Exercício:** provoque um deadlock com duas transferências em sentidos opostos, capture o thread dump e identifique as threads e os locks. Corrija com ordem fixa por ID de conta. Depois reproduza o mesmo deadlock no PostgreSQL com duas transações e leia a mensagem de erro do banco.

- [ ] Sei as quatro condições do deadlock e como quebrar cada uma
- [ ] Sei diagnosticar deadlock com thread dump
- [ ] Sei reconhecer o deadlock de pool (tarefa esperando subtarefa do mesmo pool) e como evitá-lo
- [ ] Sei reconhecer livelock e starvation, e como corrigi-los
- [ ] Sei como o PostgreSQL trata deadlocks e como evitá-los com ordem de atualização

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (`/actuator/threaddump`)

---

[← 3.8 Structured concurrency e scoped values](08-structured-concurrency-e-scoped-values.md) · [← Índice](README.md) · [3.10 Testando código concorrente →](10-testando-codigo-concorrente.md)

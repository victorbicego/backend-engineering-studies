# 3.9 Deadlock, livelock e starvation

São problemas de **vivacidade** (*liveness*): o sistema não calcula nada errado, mas para de progredir, total ou parcialmente. Diferente de uma exceção, não deixam erro no log; aparecem como requisições presas, filas que não andam e pods marcados como saudáveis que não respondem.

## Deadlock

Duas ou mais threads esperam umas pelas outras para sempre. A thread A segura o lock 1 e espera o 2; a thread B segura o 2 e espera o 1. Ninguém cede. Um deadlock exige quatro condições ao mesmo tempo:

1. **Exclusão mútua:** o recurso só pode ser usado por uma thread por vez.
2. **Segurar e esperar:** uma thread segura um recurso enquanto espera outro.
3. **Sem preempção:** ninguém pode tirar o recurso à força.
4. **Espera circular:** existe um ciclo de threads esperando umas pelas outras.

Basta quebrar uma condição para evitar o deadlock:

- **Ordem fixa de aquisição** quebra a espera circular. É a solução mais usada: por exemplo, sempre travar a conta com o menor ID primeiro, independentemente de ser origem ou destino da transferência.
- **`tryLock` com timeout** quebra o "segurar e esperar para sempre": se não conseguir o segundo lock, solta o primeiro e tenta de novo (com espera aleatória, para não virar livelock).
- **Um único lock**, ou nenhum: reduzir o estado compartilhado elimina o problema na origem.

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

## O mesmo no banco de dados

Duas transações que atualizam as mesmas linhas em ordens diferentes entram em deadlock exatamente como threads. A diferença: o PostgreSQL **detecta** o ciclo (depois de `deadlock_timeout`, 1 segundo por padrão), aborta uma das transações com o erro `deadlock detected` e libera a outra. A solução é a mesma: atualizar linhas sempre na mesma ordem (por exemplo, ordenar os IDs antes de um `UPDATE` em lote ou de um `SELECT ... FOR UPDATE`) e tratar o erro com um retry da transação inteira.

A JVM, por outro lado, **não** resolve deadlocks de threads: elas ficam presas até o processo ser reiniciado.

## Diagnóstico com thread dump

```text
"pagamento-1" #31 BLOCKED
   - waiting to lock <0x000000071b2f8a10> (a com.exemplo.Conta)
   - locked <0x000000071b2f8a28> (a com.exemplo.Conta)
     at com.exemplo.Transferencia.executar(Transferencia.java:18)

Found one Java-level deadlock:
"pagamento-1": waiting to lock monitor 0x...a10, which is held by "pagamento-2"
"pagamento-2": waiting to lock monitor 0x...a28, which is held by "pagamento-1"
```

O thread dump mostra o estado de cada thread (`RUNNABLE`, `BLOCKED`, `WAITING`, `TIMED_WAITING`), qual lock ela segura e qual espera. O `jcmd <pid> Thread.print` detecta deadlocks de `synchronized` e de `ReentrantLock` e imprime "Found one Java-level deadlock". Tire 3 dumps com alguns segundos de intervalo: threads presas no mesmo ponto em todos indicam o problema. **Nomes de thread descritivos** (aula 3.5) facilitam muito essa leitura.

Um caso que o thread dump não chama de deadlock, mas tem o mesmo efeito: todas as threads do pool esperando uma conexão do banco, enquanto as conexões estão presas em transações que esperam algo que só essas threads fariam. Aparece como muitas threads em `WAITING` dentro do pool de conexões (aula 7.7).

**Exercício:** provoque um deadlock com duas transferências em sentidos opostos, capture o thread dump e identifique as threads e os locks. Corrija com ordem fixa por ID de conta. Depois reproduza o mesmo deadlock no PostgreSQL com duas transações e leia a mensagem de erro do banco.

- [ ] Sei as quatro condições do deadlock e como quebrar cada uma
- [ ] Sei diagnosticar deadlock com thread dump
- [ ] Sei reconhecer livelock e starvation, e como corrigi-los
- [ ] Sei como o PostgreSQL trata deadlocks e como evitá-los com ordem de atualização

---

[← 3.8 Structured concurrency e scoped values](08-structured-concurrency-e-scoped-values.md) · [← Índice](README.md) · [3.10 Testando código concorrente →](10-testando-codigo-concorrente.md)

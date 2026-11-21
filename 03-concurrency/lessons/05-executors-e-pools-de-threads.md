# 3.5 Executors e pools de threads

Criar threads de plataforma é caro: cada uma é uma thread do sistema operacional, com stack própria (até 1 MB reservado) e custo de criação e de troca de contexto. Um **pool** reutiliza um número controlado de threads e coloca as tarefas numa **fila** enquanto todas estão ocupadas. A interface `ExecutorService` separa *o que* executar (as tarefas) de *como* executar (quantas threads, qual fila, o que fazer quando lota).

## Dimensionamento

Depende do tipo de trabalho:

- **Trabalho de CPU** (cálculos, compressão, criptografia): cerca de uma thread por núcleo disponível. Mais que isso só gera troca de contexto, sem ganho.
- **Trabalho de I/O** (chamadas HTTP, banco): bem mais threads, porque elas passam a maior parte do tempo esperando. Uma estimativa: núcleos × (1 + tempo de espera ÷ tempo de CPU). Com 4 núcleos, 90 ms esperando e 10 ms de CPU, são cerca de 40 threads. Para I/O, considere virtual threads (aula 3.7), que eliminam a necessidade desse cálculo.

O número de threads também não pode passar do que os recursos por trás aguentam: 200 threads chamando um banco com 20 conexões só criam uma fila no pool de conexões (aula 7.7). A Lei de Little (aula 2.6) ajuda a fazer essa conta.

## A fila é o ponto mais esquecido

`Executors.newFixedThreadPool(n)` usa uma `LinkedBlockingQueue` **sem limite**. Sob sobrecarga, tarefas se acumulam sem fim: a latência de cada tarefa cresce (ela espera na fila), ninguém percebe porque nenhum erro aparece, e no limite a memória acaba. Uma fila sem limite não resolve sobrecarga, só a esconde e adia. Prefira configurar o `ThreadPoolExecutor` explicitamente:

```java
var executor = new ThreadPoolExecutor(
    8, 8,                                    // threads: mínimo e máximo
    0, TimeUnit.SECONDS,
    new ArrayBlockingQueue<>(500),           // fila limitada
    Thread.ofPlatform().name("notificacao-", 0).factory(),   // nomes ajudam nos thread dumps
    new ThreadPoolExecutor.CallerRunsPolicy());  // fila cheia: quem enviou executa (backpressure)

// Desligamento correto (por exemplo, num @PreDestroy)
executor.shutdown();                         // não aceita novas tarefas, termina as atuais
if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
    executor.shutdownNow();                  // interrompe as que restarem
}
```

**Uma armadilha do `ThreadPoolExecutor`:** com fila, ele só cria threads além do mínimo (*core*) **quando a fila enche**. Com core 2, máximo 50 e uma fila de 10.000, ele vai rodar com 2 threads até acumular 10.000 tarefas. Para a maioria dos casos, use mínimo igual ao máximo e uma fila de tamanho moderado.

## Políticas de rejeição

Quando as threads estão ocupadas e a fila cheia, a política decide o que acontece com a nova tarefa:

| Política | Comportamento | Quando usar |
| --- | --- | --- |
| `AbortPolicy` (padrão) | Lança `RejectedExecutionException` | Quando quem envia sabe tratar a recusa (por exemplo, responder 503) |
| `CallerRunsPolicy` | A thread que enviou executa a tarefa | Para desacelerar o produtor naturalmente (*backpressure*) |
| `DiscardPolicy` | Descarta em silêncio | Quase nunca; no mínimo, registre e conte |
| `DiscardOldestPolicy` | Descarta a mais antiga da fila | Dados em que só o mais recente importa |

`CallerRunsPolicy` tem um efeito colateral: se quem envia é uma thread do Tomcat, ela fica ocupada executando a tarefa, e a requisição HTTP fica mais lenta. É exatamente o freio que se quer, mas precisa ser consciente.

## Exceções que somem

Tarefas enviadas com `submit` guardam qualquer exceção dentro do `Future` devolvido; se ninguém chamar `get()`, o erro desaparece sem log. Use `execute` (a exceção vai para o handler da thread e aparece no log), trate as exceções dentro da própria tarefa, ou verifique os `Future`s.

## Desligamento

Pools não desligados impedem a JVM de terminar (threads não daemon) ou perdem tarefas no meio de um deploy. O padrão acima (`shutdown`, esperar, `shutdownNow`) termina o trabalho em andamento com um prazo. Desde o Java 19, `ExecutorService` é `AutoCloseable`: num `try-with-resources`, o `close()` faz o desligamento e espera as tarefas.

## No Spring

Configure pools via `ThreadPoolTaskExecutor` (com limites, fila e nomes) em vez de usar o executor padrão, e exponha métricas pelo Micrometer (threads ativas, tamanho da fila, tarefas rejeitadas). Uma fila que cresce é o primeiro sinal de que o pool não está dando conta. Um pool por tipo de trabalho (um para notificações, outro para relatórios) isola falhas: uma dependência lenta não ocupa as threads de tudo (*bulkhead*, aula 12.5). Para tarefas agendadas (`@Scheduled`), lembre que o padrão do Spring é uma única thread para todos os agendamentos; um job lento atrasa os outros.

**Exercício:** crie um pool com fila sem limite e outro com fila limitada e `CallerRunsPolicy`. Envie tarefas mais rápido do que elas são processadas e observe, nos dois casos, memória, latência de cada tarefa e comportamento de quem envia.

- [ ] Sei dimensionar pools para CPU e para I/O
- [ ] Sei por que filas sem limite são perigosas e as políticas de rejeição
- [ ] Sei quando o `ThreadPoolExecutor` cria threads além do mínimo
- [ ] Sei desligar um executor corretamente e não perder exceções
- [ ] Sei configurar pools no Spring com métricas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-12 — Open collection cases for overdue invoices](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-12-open-collection-cases-for-overdue-invoices.md)

---

[← 3.4 Atomics e coleções concorrentes](04-atomics-e-colecoes-concorrentes.md) · [← Índice](README.md) · [3.6 CompletableFuture →](06-completablefuture.md)

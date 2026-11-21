# 3.6 CompletableFuture

`CompletableFuture` representa um resultado que ainda vai existir, e permite compor operações assíncronas como uma cadeia ("quando isto terminar, faça aquilo"), sem bloquear uma thread esperando cada etapa. O uso mais comum em backend é chamar várias dependências **em paralelo** e juntar os resultados, reduzindo a latência total de "soma dos tempos" para "o tempo da mais lenta".

## Os métodos principais

| Método | Para quê |
| --- | --- |
| `supplyAsync(fn, executor)` | Iniciar uma tarefa assíncrona que devolve um valor |
| `thenApply(fn)` | Transformar o resultado (como `map`) |
| `thenCompose(fn)` | Encadear outra operação assíncrona que depende do resultado (como `flatMap`) |
| `thenCombine(outro, fn)` | Juntar o resultado de duas tarefas independentes |
| `allOf(...)` / `anyOf(...)` | Esperar todas ou a primeira |
| `exceptionally(fn)` / `handle(fn)` | Tratar erro / tratar resultado ou erro |
| `orTimeout(t)` / `completeOnTimeout(v, t)` | Falhar ou usar um valor padrão após um tempo |
| `join()` / `get()` | Bloquear até o resultado (no fim da cadeia, não no meio) |

**`thenApply` ou `thenCompose`?** Se a função devolve um valor comum, `thenApply`. Se devolve outro `CompletableFuture` (outra chamada assíncrona), `thenCompose`; com `thenApply` você ficaria com um `CompletableFuture<CompletableFuture<T>>`. É a mesma diferença entre `map` e `flatMap` em `Optional` e streams.

## Exemplo: chamadas em paralelo com timeout e fallback

```java
// Buscar cliente e faturas em paralelo, com timeout e fallback
var cliente = CompletableFuture.supplyAsync(() -> clienteApi.buscar(id), ioExecutor);
var faturas = CompletableFuture.supplyAsync(() -> faturaApi.listar(id), ioExecutor)
    .completeOnTimeout(List.of(), 1, TimeUnit.SECONDS);    // sem faturas, ainda mostramos o cliente

Resumo resumo = cliente
    .thenCombine(faturas, Resumo::new)
    .orTimeout(2, TimeUnit.SECONDS)
    .exceptionally(e -> Resumo.indisponivel())
    .join();
```

As duas chamadas começam imediatamente, em paralelo. Se cada uma leva 500 ms, o total é perto de 500 ms, não 1 segundo.

## Cuidados que um sênior precisa conhecer

- **Qual executor roda cada etapa.** Sem passar um executor, `supplyAsync` usa o `ForkJoinPool.commonPool()`, compartilhado com a aplicação inteira (streams paralelos e outras bibliotecas) e dimensionado para CPU (núcleos menos um). Fazer I/O bloqueante nele pode esgotar as poucas threads e travar partes não relacionadas do sistema. **Sempre passe um executor próprio para I/O.** As versões sem `Async` (`thenApply`) rodam na thread que completou a etapa anterior, ou na thread que chamou o método, se a etapa já estava pronta; as versões `...Async` rodam no executor informado.
- **Exceções embrulhadas.** Dentro da cadeia, o erro chega como `CompletionException`; use `e.getCause()` para a exceção original. `join()` lança `CompletionException`; `get()` lança `ExecutionException` (checada).
- **`exceptionally` engole o erro** e devolve um valor; se o fallback esconder falhas reais, registre o erro (log e métrica) antes de devolver o padrão.
- **Timeouts não cancelam o trabalho.** `orTimeout` completa o future com erro, mas a chamada HTTP continua rodando na thread até terminar. Configure também o timeout do próprio cliente HTTP (tópico 12). Da mesma forma, `cancel` num `CompletableFuture` não interrompe a tarefa que está rodando.
- **Contexto não se propaga.** `ThreadLocal`s (contexto de segurança do Spring, MDC dos logs, transação) ficam na thread original. Numa etapa assíncrona, o usuário autenticado e o ID da requisição desaparecem dos logs. Use executores que copiam o contexto (o Spring oferece decorators de tarefas para isso) ou scoped values (aula 3.8).
- **Transações não atravessam threads.** Uma consulta feita numa etapa assíncrona não participa da transação aberta pela thread original.

## Quando não usar

`CompletableFuture` deixa o código mais difícil de ler e depurar: stack traces quebrados entre threads, erros embrulhados, contexto perdido. Use quando há ganho real de latência com chamadas independentes em paralelo. Para uma sequência de chamadas que dependem umas das outras, código sequencial simples é melhor. Com virtual threads (aula 3.7), muitos usos de `CompletableFuture` podem ser substituídos por código sequencial bloqueante ou por structured concurrency (aula 3.8), que é mais fácil de ler e trata erros e cancelamento de forma mais segura.

**Exercício:** monte uma tela de "resumo do devedor" que busca em paralelo dados cadastrais, dívidas, acordos e histórico de contatos (simule cada um com atrasos e falhas aleatórias). Requisitos: tempo total limitado a 1,5 s; se o histórico falhar, a tela aparece sem ele; se o cadastro falhar, a tela inteira falha.

- [ ] Sei a diferença entre `thenApply` e `thenCompose`
- [ ] Sei tratar erros, timeouts e valores padrão numa cadeia
- [ ] Sei por que não bloquear o common pool e em qual thread cada etapa roda
- [ ] Sei que timeouts não cancelam o trabalho e que contexto e transações não se propagam

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-13 — Debtor overview with parallel calls and a time budget](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-13-debtor-overview-with-parallel-calls-and-a-time-budget.md)

---

[← 3.5 Executors e pools de threads](05-executors-e-pools-de-threads.md) · [← Índice](README.md) · [3.7 Virtual threads →](07-virtual-threads.md)

# 3.8 Structured concurrency e scoped values

Com `ExecutorService` e `CompletableFuture`, subtarefas vivem de forma independente de quem as criou. Isso causa três problemas: se uma subtarefa falha, as outras continuam rodando à toa, gastando recursos; se quem as iniciou é cancelado (a requisição HTTP caiu), elas não ficam sabendo; e num thread dump não se vê qual tarefa pertence a qual requisição. Structured concurrency e scoped values atacam esses problemas e combinam naturalmente com virtual threads (aula 3.7).

## Structured concurrency

A ideia vem da programação estruturada: assim como um bloco `{ }` tem início e fim claros, um grupo de subtarefas concorrentes também deveria ter. Structured concurrency trata um grupo de subtarefas como uma unidade:

- elas começam dentro de um **escopo**;
- o escopo **não termina** antes de todas terminarem (nenhuma tarefa "escapa");
- se uma falha, as outras são **canceladas** automaticamente;
- se o escopo é cancelado, todas são canceladas;
- no thread dump, as subtarefas aparecem ligadas à tarefa que as criou.

`StructuredTaskScope` ainda é **preview** e a API muda a cada versão. Use para estudar e prepare-se para adotá-la quando for definitiva; em produção, use `CompletableFuture` ou virtual threads com cuidado. Para comparar:

| | Preview de `StructuredTaskScope` | `ScopedValue` |
| --- | --- | --- |
| Java 21 a 24 | Preview (JEP 453, 462, 480, 499) | Preview (até o 24) |
| Java 25 | 5º preview (JEP 505): construtores trocados por `open()` e `Joiner` | **Definitivo** (JEP 506) |
| Java 26 | 6º preview (JEP 525): `Joiner.anySuccessfulResultOrThrow()` vira `anySuccessfulOrThrow()`, `onTimeout()` novo | Definitivo |
| Java 27 (GA em 15/09/2026) | 7º preview (JEP 533): `join()` passa a lançar `ExecutionException` (ou a exceção que você indicar), `awaitAll()` sai e `onTimeout()` vira `timeout()` | Definitivo |

O código abaixo é da forma do Java 25; para compilar e rodar, use `javac --release 25 --enable-preview` e `java --enable-preview`. Nas versões 26 e 27, espere ajustes pequenos de nome e de exceção (veja a nota depois do exemplo).

```java
// API de preview do Java 25
Resumo resumo(String id) throws InterruptedException {
    try (var scope = StructuredTaskScope.open()) {         // padrão: falha se qualquer subtarefa falhar
        var cliente = scope.fork(() -> clienteApi.buscar(id));
        var faturas = scope.fork(() -> faturaApi.listar(id));
        scope.join();                                     // espera; se uma falhou, cancela a outra e lança
        return new Resumo(cliente.get(), faturas.get());
    }
}
```

Compare com a versão em `CompletableFuture` da aula 3.6: aqui o código é sequencial, cada subtarefa roda numa virtual thread própria, e não existe a possibilidade de "esquecer" uma tarefa rodando depois que o método retornou. Quanto às exceções, o `join()` **não** lança a exceção original diretamente: no Java 25 ele lança `StructuredTaskScope.FailedException` (não checada) com a exceção da subtarefa como **causa** (`e.getCause()`); no Java 27 passa a ser `ExecutionException`, ou a exceção que você escolher. Chamar `get()` numa subtarefa que não terminou com sucesso lança `IllegalStateException`, então sempre chame `join()` antes.

Outras políticas se escolhem passando um `Joiner` a `open(...)`: por exemplo, `Joiner.anySuccessfulResultOrThrow()` (no Java 26 em diante, `anySuccessfulOrThrow()`) devolve o primeiro resultado bem-sucedido e cancela o resto, útil para consultar duas réplicas e ficar com a mais rápida; `Joiner.awaitAllSuccessfulOrThrow()` espera todas sem devolver valor, para quando as subtarefas têm tipos de resultado diferentes.

## Scoped values

**Scoped values** (definitivos no Java 25) substituem o `ThreadLocal` para passar **contexto imutável** (usuário autenticado, ID da requisição, tenant) por uma cadeia de chamadas, sem precisar passar o valor como parâmetro em todos os métodos.

```java
static final ScopedValue<String> TENANT = ScopedValue.newInstance();

void processar(Requisicao req) {
    ScopedValue.where(TENANT, req.tenant()).run(() -> servico.executar());
}
// Em qualquer ponto da cadeia: TENANT.get()
```

As diferenças em relação ao `ThreadLocal`:

| | `ThreadLocal` | `ScopedValue` |
| --- | --- | --- |
| Duração | Até alguém chamar `remove()` (fácil de esquecer em pools) | Exatamente o bloco `run`/`call` |
| Mutabilidade | Qualquer código pode chamar `set` | Imutável dentro do escopo; um escopo interno pode redefinir o valor só para si |
| Herança por subtarefas | Só com `InheritableThreadLocal`, que copia o valor | Automática **só** para subtarefas de `StructuredTaskScope` (preview), sem cópia; com `ExecutorService` ou `new Thread` o valor **não** é herdado |
| Custo com milhões de virtual threads | Alto (uma cópia por thread) | Baixo |

O fato de o valor deixar de existir ao fim do bloco elimina uma classe inteira de bugs: o "vazamento" de contexto de uma requisição para a próxima que reutiliza a mesma thread de pool, um problema real em sistemas multi-tenant (tópico 31).

**`ScopedValue.get()` fora de um escopo** lança exceção. Isso é desejável: código que exige um tenant e não o encontra deve falhar, não usar um padrão silencioso (aula 31.3). Use `isBound()` quando o valor for realmente opcional.

Ou seja: no Java 25, sem `--enable-preview`, um scoped value existe só na thread que abriu o escopo e não atravessa para outras threads. Com `StructuredTaskScope` (preview), as subtarefas o enxergam.

**E o contexto do Spring (segurança, transação, MDC)?** Esses mecanismos ainda usam `ThreadLocal` por baixo. Scoped values são uma ferramenta para o seu próprio contexto; a ponte com o ecossistema é feita à mão: dentro do escopo, copie o valor para o MDC (veja o filtro abaixo), para que os logs continuem mostrando o ID da requisição.

**Na prática, num filtro HTTP.** O ponto natural para abrir o escopo é um filtro, que envolve a requisição inteira. `run` não aceita exceção checada, e `chain.doFilter` lança `IOException` e `ServletException`, então use `call`, que aceita:

```java
static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

@Override
public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
        throws IOException, ServletException {
    var id = UUID.randomUUID().toString();
    try {
        ScopedValue.where(REQUEST_ID, id).call(() -> {
            MDC.put("requestId", id);             // ponte para o log, que ainda lê o MDC (ThreadLocal)
            try {
                chain.doFilter(req, res);
                return null;
            } finally {
                MDC.remove("requestId");
            }
        });
    } catch (IOException | ServletException | RuntimeException e) {
        throw e;
    } catch (Exception e) {                       // call() declara Exception
        throw new IllegalStateException(e);
    }
}
```

**Exercício:** reescreva o exercício da aula 3.6 com `StructuredTaskScope` (ativando preview) e compare o código e o comportamento quando uma das chamadas falha. Depois passe o ID da requisição por um `ScopedValue` e mostre que ele chega às subtarefas.

- [ ] Sei o problema que structured concurrency resolve
- [ ] Sei usar `StructuredTaskScope` (em preview) para tarefas paralelas, como as exceções chegam (`FailedException` com a causa) e que não deve ir para produção ainda
- [ ] Sei o status por versão: scoped values definitivos no Java 25, structured concurrency ainda em preview no 27
- [ ] Sei a diferença entre `ThreadLocal` e scoped values, e que a herança por subtarefas depende de `StructuredTaskScope`
- [ ] Sei por que scoped values evitam vazamento de contexto entre requisições

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-15 — Request id through `ScopedValue`](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-15-request-id-through-scopedvalue.md)

**Versões verificadas em nov/2026:** Java 25 (Scoped Values definitivo, JEP 506; Structured Concurrency em 5º preview, JEP 505), Java 26 (JEP 525) e Java 27 (JEP 533), com Structured Concurrency ainda em preview

---

[← 3.7 Virtual threads](07-virtual-threads.md) · [← Índice](README.md) · [3.9 Deadlock, livelock e starvation →](09-deadlock-livelock-e-starvation.md)

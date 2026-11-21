# 3.8 Structured concurrency e scoped values

Com `ExecutorService` e `CompletableFuture`, subtarefas vivem de forma independente de quem as criou. Isso causa três problemas: se uma subtarefa falha, as outras continuam rodando à toa, gastando recursos; se quem as iniciou é cancelado (a requisição HTTP caiu), elas não ficam sabendo; e num thread dump não se vê qual tarefa pertence a qual requisição. Structured concurrency e scoped values atacam esses problemas e combinam naturalmente com virtual threads (aula 3.7).

## Structured concurrency

A ideia vem da programação estruturada: assim como um bloco `{ }` tem início e fim claros, um grupo de subtarefas concorrentes também deveria ter. Structured concurrency trata um grupo de subtarefas como uma unidade:

- elas começam dentro de um **escopo**;
- o escopo **não termina** antes de todas terminarem (nenhuma tarefa "escapa");
- se uma falha, as outras são **canceladas** automaticamente;
- se o escopo é cancelado, todas são canceladas;
- no thread dump, as subtarefas aparecem ligadas à tarefa que as criou.

No Java 25 a API `StructuredTaskScope` ainda está em **preview** (exige `--enable-preview` e mudou entre versões). Use para estudar e prepare-se para adotá-la quando for definitiva; em produção, use `CompletableFuture` ou virtual threads com cuidado.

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

Compare com a versão em `CompletableFuture` da aula 3.6: aqui o código é sequencial, as exceções são as originais, cada subtarefa roda numa virtual thread própria, e não existe a possibilidade de "esquecer" uma tarefa rodando depois que o método retornou. Outras políticas permitem, por exemplo, devolver o primeiro resultado bem-sucedido e cancelar o resto (útil para consultar duas réplicas e ficar com a mais rápida).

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
| Herança por subtarefas | Só com `InheritableThreadLocal`, que copia o valor | Automática para subtarefas de structured concurrency, sem cópia |
| Custo com milhões de virtual threads | Alto (uma cópia por thread) | Baixo |

O fato de o valor deixar de existir ao fim do bloco elimina uma classe inteira de bugs: o "vazamento" de contexto de uma requisição para a próxima que reutiliza a mesma thread de pool, um problema real em sistemas multi-tenant (tópico 31).

**`ScopedValue.get()` fora de um escopo** lança exceção. Isso é desejável: código que exige um tenant e não o encontra deve falhar, não usar um padrão silencioso (aula 31.3). Use `isBound()` quando o valor for realmente opcional.

**E o contexto do Spring (segurança, transação, MDC)?** Esses mecanismos ainda usam `ThreadLocal` por baixo. Scoped values são uma ferramenta para o seu próprio contexto; a integração com o ecossistema vai acontecer aos poucos.

**Exercício:** reescreva o exercício da aula 3.6 com `StructuredTaskScope` (ativando preview) e compare o código e o comportamento quando uma das chamadas falha. Depois passe o ID da requisição por um `ScopedValue` e mostre que ele chega às subtarefas.

- [ ] Sei o problema que structured concurrency resolve
- [ ] Sei usar `StructuredTaskScope` (em preview) para tarefas paralelas, e sei que não deve ir para produção ainda
- [ ] Sei a diferença entre `ThreadLocal` e scoped values
- [ ] Sei por que scoped values evitam vazamento de contexto entre requisições

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-15 — Request id through `ScopedValue`](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-15-request-id-through-scopedvalue.md)

---

[← 3.7 Virtual threads](07-virtual-threads.md) · [← Índice](README.md) · [3.9 Deadlock, livelock e starvation →](09-deadlock-livelock-e-starvation.md)

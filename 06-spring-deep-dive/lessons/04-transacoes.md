# 6.4 Transações

O `@Transactional` parece simples, mas boa parte dos bugs de dados em aplicações Spring vem de entender mal três coisas: como as transações se combinam (propagação), quando acontece rollback, e o que fica fora do controle da transação (efeitos externos). Lembre que tudo isso funciona via proxy (aula 6.2), com as mesmas limitações.

## Propagação

**Propagação** define o que acontece quando um método transacional é chamado e já existe (ou não) uma transação em andamento:

| Propagação | Comportamento | Uso típico |
| --- | --- | --- |
| `REQUIRED` (padrão) | Entra na transação existente ou cria uma | A grande maioria dos casos |
| `REQUIRES_NEW` | Suspende a atual e cria uma independente | Gravar auditoria ou log de tentativa mesmo se o resto falhar |
| `NESTED` | Cria um savepoint dentro da atual | Desfazer só uma parte, com JDBC puro (`DataSourceTransactionManager`). Com JPA, evite: o `JpaTransactionManager` lança `NestedTransactionNotSupportedException` por padrão e, mesmo habilitando `nestedTransactionAllowed`, só a conexão JDBC volta ao savepoint; o `EntityManager` não é revertido e as entidades gerenciadas continuam "sujas" |
| `SUPPORTS` | Usa a atual se existir; senão roda sem | Leituras que funcionam com ou sem transação |
| `MANDATORY` | Exige uma transação existente | Métodos que nunca devem ser chamados sozinhos |
| `NOT_SUPPORTED` / `NEVER` | Roda sem transação / falha se houver uma | Casos raros |

Um cuidado com `REQUIRES_NEW`: ele usa uma **segunda conexão** do pool enquanto a primeira continua presa. Com pool pequeno e alta concorrência, isso pode causar esgotamento do pool e até travamento: se todas as 10 conexões estão presas em transações externas, esperando uma conexão para a transação interna, ninguém avança.

**A armadilha do `REQUIRED` e do rollback-only.** Com `REQUIRED`, o método interno participa da **mesma** transação. Se ele lança uma exceção, a transação inteira é marcada como "só rollback", mesmo que o método externo capture a exceção e continue. No fim, o commit falha com `UnexpectedRollbackException`. Capturar a exceção não "salva" a transação. Se uma parte pode falhar sem afetar o resto, ela precisa de uma transação própria (`REQUIRES_NEW`) ou de um savepoint.

## Rollback

Por padrão, só acontece em exceções unchecked (`RuntimeException`) e `Error`. Exceções **checked fazem commit**, o que surpreende muita gente. Use `rollbackFor = Exception.class` se precisar (e `noRollbackFor` para o caminho inverso: uma exceção unchecked que você quer que faça commit). A lógica histórica é que exceções checked representariam situações "de negócio" esperadas; na prática, é mais seguro tratar qualquer exceção que sai do método como falha. Outro atributo útil é o `timeout` (em segundos), que limita quanto a transação pode durar.

## Isolamento e somente leitura

`@Transactional(isolation = ...)` define o nível de isolamento do banco (aula 7.4). Na maioria dos casos, o padrão do banco (`READ COMMITTED` no PostgreSQL) com locks explícitos onde necessário (aula 7.5) é melhor do que subir o isolamento de forma geral. Quando a transação falha por conflito de serialização ou por `@Version`, o Spring traduz o erro do driver para exceções como `CannotSerializeTransactionException` e `OptimisticLockingFailureException`, e a aplicação decide se repete a operação (de preferência numa transação nova, aula 6.2).

**`readOnly = true`** avisa o Hibernate para não fazer dirty checking (economiza memória e CPU) e pode direcionar a consulta para uma réplica (se você configurar um roteamento de `DataSource` por esse atributo). No PostgreSQL, também abre a transação como `READ ONLY`, e qualquer escrita falha.

A transação também **não atravessa threads**: o contexto transacional fica preso à thread que abriu a transação. Um `@Async`, um `CompletableFuture` ou uma thread nova que chame um método `@Transactional` abre uma transação própria, independente da chamadora (e, se a chamadora fizer rollback, o trabalho da outra thread não é desfeito).

## Onde colocar `@Transactional`

Na camada de aplicação (os casos de uso), delimitando uma unidade de trabalho de negócio, e não nos repositórios nem nos controllers. Uma transação deve ser **curta**: enquanto ela está aberta, uma conexão do pool fica presa e os locks ficam mantidos.

## Transações e efeitos externos

Nunca faça chamadas HTTP lentas ou envie e-mails dentro de uma transação. A conexão com o banco fica presa o tempo todo, e, se a transação fizer rollback, o e-mail já terá sido enviado. Para agir só depois do commit:

```java
@Transactional
public void quitar(Long faturaId) {
    var fatura = repo.findById(faturaId).orElseThrow();
    fatura.quitar(LocalDate.now(clock));
    eventos.publishEvent(new FaturaQuitada(faturaId));     // publicado, mas ainda não entregue
}

@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
void enviarRecibo(FaturaQuitada e) { emailService.enviarRecibo(e.faturaId()); }   // só roda se o commit deu certo
```

Note que, se o envio falhar depois do commit, nada tenta de novo. Para garantia de entrega, use o padrão Outbox (tópico 9).

Dois detalhes do `@TransactionalEventListener`: se o evento for publicado **sem** transação ativa, o listener simplesmente não roda (a não ser com `fallbackExecution = true`); e, na fase `AFTER_COMMIT`, a transação já terminou, então gravar algo no banco ali exige uma transação nova (`REQUIRES_NEW`).

**Exercício:** escreva testes que demonstrem: (1) uma exceção checked fazendo commit; (2) `REQUIRES_NEW` gravando auditoria mesmo com rollback da transação externa; (3) o `@TransactionalEventListener` não rodando quando a transação faz rollback.

- [ ] Sei quando usar cada propagação, e o risco de `REQUIRES_NEW` com o pool
- [ ] Sei em quais exceções acontece rollback (e como usar `rollbackFor`/`noRollbackFor`)
- [ ] Sei executar ações somente após o commit
- [ ] Sei por que capturar uma exceção não evita o `UnexpectedRollbackException`
- [ ] Sei que a transação não atravessa threads e que `NESTED` não funciona de verdade com JPA
- [ ] Mantenho transações curtas e sem chamadas externas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-31 — Case history (audit trail of state changes)](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-31-case-history-audit-trail-of-state-changes.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (vale também para 4.1), Spring Framework 7.1

---

[← 6.3 Auto-configuration](03-auto-configuration.md) · [← Índice](README.md) · [6.5 Spring Data JPA e Hibernate →](05-spring-data-jpa-e-hibernate.md)

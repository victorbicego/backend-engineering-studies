# 6.2 Proxies e AOP

Muitas anotações do Spring (`@Transactional`, `@Cacheable`, `@Async`, `@Retryable`, `@PreAuthorize`) funcionam do mesmo jeito: o Spring coloca um **proxy** na frente do seu bean. Quem injeta o seu serviço recebe, na verdade, o proxy. Quando alguém chama um método, o proxy executa a lógica extra (abrir a transação, verificar o cache) e então chama o método real.

```text
Controller  ──►  Proxy de AcordoService  ──►  AcordoService real
                 (abre transação,              (seu código)
                  commit ou rollback)
```

Isso é **AOP** (programação orientada a aspectos): comportamentos transversais, que se repetem em muitos métodos (transação, cache, segurança, métricas), ficam num lugar só, em vez de espalhados pelo código de negócio. O proxy é criado por um `BeanPostProcessor` na inicialização (aula 6.1).

Existem dois tipos: **proxies JDK** (implementam as mesmas interfaces do bean) e **proxies CGLIB** (criam uma subclasse do bean em tempo de execução; padrão no Spring Boot). Por isso o CGLIB exige que a classe e os métodos interceptados não sejam `final`. Você verá a subclasse em stack traces e no depurador, com nomes como `AcordoService$$SpringCGLIB$$0`.

## Chamadas internas ignoram o proxy

A consequência mais importante: **chamadas de dentro da própria classe não passam pelo proxy**, então a anotação é ignorada.

```java
@Service
class CobrancaService {
    public void processarLote(List<Long> ids) {
        ids.forEach(this::processar);          // this é o objeto real, não o proxy: @Transactional NÃO é aplicado
    }

    @Transactional
    public void processar(Long id) { ... }
}
```

O proxy só existe "do lado de fora". Quando o código já está dentro do objeto real, `this` aponta para ele mesmo, e o proxy não fica sabendo da chamada. O mesmo vale para todas as anotações baseadas em proxy: um `@Cacheable` chamado internamente não usa o cache; um `@Async` chamado internamente roda na mesma thread; um `@PreAuthorize` chamado internamente **não verifica a permissão**, o que é um risco de segurança.

O mesmo acontece com métodos `private` (não podem ser interceptados) e, com CGLIB, com métodos `final`. (Desde o Spring 6, métodos `protected` e *package-private* de classes com proxy CGLIB **podem** ser transacionais; só `private` e `final` ficam de fora.) Soluções, da melhor para a pior:

1. **Mover o método para outro bean** (normalmente é também um design melhor).
2. **Controle programático** com `TransactionTemplate`:

```java
@Service
class CobrancaService {
    private final TransactionTemplate tx;
    CobrancaService(PlatformTransactionManager tm) { this.tx = new TransactionTemplate(tm); }

    public void processarLote(List<Long> ids) {
        ids.forEach(id -> tx.executeWithoutResult(status -> processar(id)));   // uma transação por item
    }
}
```

3. Injetar o próprio bean em si mesmo (funciona, mas é confuso; evite).

O `TransactionTemplate` também deixa explícito, no código, onde a transação começa e termina, o que é útil em fluxos como esse (lote com uma transação por item, para que uma falha não desfaça o lote inteiro).

**E se eu precisar mesmo de self-invocation?** Existem duas saídas "pesadas": `AopContext.currentProxy()` (exige `@EnableAspectJAutoProxy(exposeProxy = true)` e amarra o seu código ao Spring AOP; evite) e **AspectJ de verdade** (`@EnableTransactionManagement(mode = AdviceMode.ASPECTJ)` com *weaving* em compilação ou carga), em que o comportamento é tecido no próprio bytecode e não há proxy para contornar. Funciona, mas complica o build; na prática, mover o método para outro bean resolve quase sempre.

## Outras armadilhas

- **Ordem dos proxies:** com várias anotações no mesmo método (`@Retryable` e `@Transactional`, por exemplo), a ordem importa. O retry precisa ficar **fora** da transação, para que cada tentativa abra uma transação nova; se ficar dentro, ele repete o trabalho numa transação que já está marcada para rollback. Como isso é garantido depende de qual `@Retryable` você usa:
  - **`@Retryable` do Spring Framework 7** (habilitado com `@EnableResilientMethods`): o retry fica **sempre fora** de `@Transactional` e de `@Cacheable`, por construção; o atributo `order` não muda isso. Ele só afeta a relação com `@Async`: por padrão o `@Async` fica por fora (a chamada volta na hora e todas as tentativas rodam na thread assíncrona), e inverter a ordem faz o retry enxergar apenas o `Future`, o que raramente é o que você quer.
  - **Spring Retry** (biblioteca separada, sem dependency management no Spring Boot 4): vale a ordem do advice; o padrão de `@EnableRetry` já deixa o retry fora da transação, e você ajusta com `@EnableRetry(order = ...)`.
- **Objetos criados com `new`** não passam pelo container e não ganham proxy. Uma entidade JPA com `@Transactional` não tem efeito nenhum.
- **Exceções engolidas:** se o método captura a exceção e não a relança, o proxy de transação não vê falha nenhuma e faz commit.

## Aspectos próprios

Você pode criar os seus aspectos com `@Aspect` (AspectJ), por exemplo para medir o tempo de todos os métodos de casos de uso ou registrar auditoria. No Spring Boot 4, as anotações do AspectJ só chegam ao classpath com o `spring-boot-starter-aspectj` (o antigo `spring-boot-starter-aop` foi renomeado). Use com moderação: comportamento escondido em aspectos é difícil de descobrir lendo o código. Para métricas e traces, a API de Observation do Micrometer (aula 6.8) costuma ser mais clara.

**Exercício:** escreva um teste de integração que prove que `@Transactional` não é aplicado numa chamada interna (por exemplo, verificando que uma exceção no meio não desfaz o que foi gravado). Corrija com as duas primeiras soluções acima.

- [ ] Sei explicar como um proxy aplica `@Transactional`
- [ ] Sei os casos em que a anotação é ignorada
- [ ] Sei usar `TransactionTemplate` para controle programático
- [ ] Sei que o mesmo problema afeta `@Cacheable`, `@Async` e `@PreAuthorize`
- [ ] Sei por que a ordem entre retry e transação importa
- [ ] Sei o que fazer quando preciso mesmo de self-invocation (outro bean, `TransactionTemplate` ou AspectJ)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (vale também para 4.1), Spring Framework 7.1, Spring Retry 2.0

---

[← 6.1 O container IoC](01-o-container-ioc.md) · [← Índice](README.md) · [6.3 Auto-configuration →](03-auto-configuration.md)

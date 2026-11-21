# 3.10 Testando código concorrente

Bugs de concorrência são intermitentes: o teste passa 99 vezes e falha na centésima, ou só falha em produção, com mais núcleos e mais carga. Um teste unitário comum, que roda o código numa única thread, não encontra nenhum deles. Testar concorrência exige outra mentalidade: **aumentar a chance** de que intercalações problemáticas aconteçam, e separar a lógica de negócio da mecânica de concorrência para testar cada uma do jeito certo.

Cinco técnicas, da mais simples à mais especializada.

## 1. Testes de estresse com largada simultânea

Várias threads esperam um sinal e começam ao mesmo tempo, maximizando a chance de intercalação. Sem a largada, a primeira thread costuma terminar antes de a última começar, e o teste não testa nada.

```java
@RepeatedTest(20)
void transferencias_concorrentes_preservam_o_saldo_total() throws Exception {
    var a = new Conta("A", new BigDecimal("10000"));
    var b = new Conta("B", new BigDecimal("10000"));
    var largada = new CountDownLatch(1);
    try (var executor = Executors.newFixedThreadPool(16)) {
        var tarefas = new ArrayList<Future<?>>();
        for (int i = 0; i < 1_000; i++) {
            boolean ida = i % 2 == 0;
            tarefas.add(executor.submit(() -> {
                largada.await();                                   // todas começam juntas
                servico.transferir(ida ? a : b, ida ? b : a, BigDecimal.ONE);
                return null;
            }));
        }
        largada.countDown();
        for (var t : tarefas) t.get(10, TimeUnit.SECONDS);         // timeout: um deadlock vira falha, não um teste travado
    }
    assertThat(a.saldo().add(b.saldo())).isEqualByComparingTo("20000");
}
```

O que torna esse teste útil:

- **Uma invariante** a verificar no fim (o saldo total não muda), em vez de um valor exato que depende da ordem.
- **Timeout** em cada `get`: um deadlock vira uma falha clara, não um build que nunca termina.
- **`get()` em todas as tarefas:** sem isso, exceções dentro das tarefas sumiriam (aula 3.5).
- **Repetição** (`@RepeatedTest`) e **mais threads que núcleos** aumentam a chance de pegar o problema.

Um teste desses que passa **não prova** que o código é correto; um que falha prova que não é. Por isso, quando você corrige um bug de concorrência, escreva primeiro um teste que falha com o código antigo.

Os mesmos princípios valem para testes de integração contra o banco real (Testcontainers, aula 5.5): duas requisições concorrentes de pagamento na mesma cobrança, duas instâncias do job rodando juntas. É ali que estão os bugs de concorrência mais comuns em serviços de backend (aula 3.1).

## 2. Awaitility para código assíncrono

Em vez de `Thread.sleep(2000)` (lento quando sobra tempo, instável quando falta), espere uma condição com prazo máximo:

```java
eventos.publicar(new PagamentoRegistrado(faturaId, valor));

await().atMost(Duration.ofSeconds(5))
       .untilAsserted(() -> assertThat(faturas.buscar(faturaId).status()).isEqualTo(PAGA));
```

O teste termina assim que a condição é verdadeira (em geral em milissegundos) e só falha se o prazo estourar. Testes com `sleep` são a principal fonte de testes intermitentes (*flaky*) em suítes com Kafka e tarefas assíncronas.

## 3. Tornar o código determinístico para testes

Injete o `Executor` (nos testes, um que roda na própria thread, como `Runnable::run`) e o `Clock` (aula 5.4). Assim a **lógica** é testada de forma determinística, sem concorrência, e a **concorrência** é testada à parte, com os testes de estresse. Misturar as duas coisas em todos os testes gera suítes lentas e instáveis.

## 4. jcstress

O **jcstress** (*Java Concurrency Stress*), ferramenta da equipe do OpenJDK, testa pequenos trechos milhões de vezes em combinações de threads e informa quais resultados apareceram e quais são aceitáveis. É a forma de verificar código de baixo nível que depende do Java Memory Model (flags, publicação de objetos, contadores sem lock), onde um teste de estresse comum raramente reproduz o problema.

```java
@JCStressTest
@Outcome(id = "2", expect = Expect.ACCEPTABLE, desc = "Os dois incrementos foram aplicados")
@Outcome(id = "1", expect = Expect.FORBIDDEN, desc = "Um incremento se perdeu")
@State
public class ContadorTest {
    int contador;                       // troque por AtomicInteger e o resultado "1" desaparece
    @Actor public void ator1() { contador++; }
    @Actor public void ator2() { contador++; }
    @Arbiter public void resultado(I_Result r) { r.r1 = contador; }
}
```

## 5. Lincheck

O **Lincheck**, da JetBrains (usável a partir de Java), verifica se uma estrutura de dados concorrente se comporta como alguma execução sequencial das mesmas operações (*linearizabilidade*), explorando intercalações de forma sistemática e mostrando a sequência exata que quebrou.

## O que usar no dia a dia

Para o código de aplicação (serviços Spring, consumidores Kafka, jobs agendados), as técnicas 1 a 3 cobrem quase tudo. jcstress e Lincheck são para quem escreve estruturas concorrentes próprias ou bibliotecas. E lembre que a melhor forma de ter menos bugs de concorrência para testar é ter menos estado compartilhado: imutabilidade, confinamento a uma thread e delegação ao banco.

**Exercício:** escreva o teste de estresse acima contra uma `Conta` sem sincronização e veja-o falhar (ou travar, com o timeout acusando o deadlock da aula 3.9); corrija e confirme que passa em 50 repetições. Depois escreva o teste com jcstress para o contador e rode-o com `int`, `volatile int` e `AtomicInteger`, comparando os resultados.

- [ ] Sei escrever testes de estresse com largada simultânea, invariante e timeout
- [ ] Uso Awaitility em vez de `Thread.sleep` em testes assíncronos
- [ ] Sei separar o teste da lógica do teste da concorrência
- [ ] Sei quando usar jcstress ou Lincheck

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-16 — Stress tests for the case-opening job](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-16-stress-tests-for-the-case-opening-job.md)

---

[← 3.9 Deadlock, livelock e starvation](09-deadlock-livelock-e-starvation.md) · [← Índice](README.md)

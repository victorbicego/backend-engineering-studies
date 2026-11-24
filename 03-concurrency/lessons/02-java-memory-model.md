# 3.2 Java Memory Model

O Java Memory Model (JMM) é o contrato que define quando uma escrita feita por uma thread é **garantidamente** vista por outra. Ele existe porque CPUs, caches e o JIT reordenam e guardam valores de formas diferentes em cada hardware; o JMM diz o que o programador pode esperar em qualquer um deles. A regra central é a relação **happens-before**: se a ação A happens-before a ação B, tudo o que aconteceu até A é visível para quem executa B. Sem essa relação não há garantia nenhuma, mesmo que "na prática quase sempre funcione".

## O que cria happens-before

- **Ordem no programa:** dentro de uma mesma thread, cada ação happens-before a seguinte. (Para a própria thread, tudo parece sequencial.)
- **Locks:** liberar um lock happens-before qualquer aquisição posterior do mesmo lock (vale para `synchronized` e para `Lock`). Por isso, tudo o que uma thread escreveu antes de sair de um `synchronized` é visível para a próxima que entrar no mesmo lock.
- **`volatile`:** escrever numa variável volatile happens-before qualquer leitura posterior dela. E também tudo o que a thread escreveu **antes** daquela escrita volatile fica visível para quem lê a variável.
- **Threads:** `Thread.start()` happens-before tudo o que a thread nova faz; tudo o que uma thread fez happens-before o retorno de um `join()` nela.
- **Campos `final`:** valores atribuídos no construtor são vistos corretamente por qualquer thread que receba o objeto, desde que o `this` não "escape" durante a construção (por exemplo, registrando o objeto como listener dentro do construtor). A garantia (*freeze*) alcança também os objetos que são acessíveis a partir do campo `final`, como o conteúdo de uma lista `final` preenchida no construtor, mas só o que foi escrito até o fim do construtor. Ela **não** substitui happens-before para o que for alterado depois: uma lista `final` que recebe `add` mais tarde continua precisando de sincronização.
- **Classes do `java.util.concurrent`:** colocar algo numa `BlockingQueue` happens-before alguém retirar; completar um `Future` happens-before o `get()`; operações das coleções concorrentes têm garantias equivalentes.

A relação é **transitiva**: se A happens-before B e B happens-before C, então A happens-before C. É isso que permite raciocinar sobre cadeias de comunicação entre threads.

## O que `volatile` garante e o que não garante

`volatile` garante **visibilidade** (toda leitura vê a última escrita) e impede reordenações ao redor da variável. Mas **não** garante atomicidade de operações compostas: `volatile int x; x++` continua errado, porque ler, somar e escrever ainda são três passos. Use `volatile` para:

- flags de parada ou de estado, escritas por uma thread e lidas por outras;
- publicar uma referência a um objeto **imutável** (ao trocar a configuração inteira, por exemplo).

Para contadores e atualizações compostas, use atomics ou locks (aulas 3.3 e 3.4).

## Double-checked locking

```java
// Double-checked locking: só é correto com volatile
private static volatile Configuracao instancia;
static Configuracao get() {
    var local = instancia;
    if (local == null) {
        synchronized (Configuracao.class) {
            local = instancia;
            if (local == null) instancia = local = carregar();
        }
    }
    return local;
}
```

Sem `volatile`, outra thread pode ver a referência antes de o objeto estar completamente construído (problema de ordenação, aula 3.1). Na prática, prefira alternativas mais simples: o **idiom do holder estático** (a JVM garante que a inicialização de uma classe acontece uma única vez, de forma segura) ou deixe o Spring gerenciar o singleton.

```java
class ConfiguracaoHolder {
    private static class Holder { static final Configuracao INSTANCIA = carregar(); }
    static Configuracao get() { return Holder.INSTANCIA; }   // carregada na primeira chamada, uma vez
}
```

## Formas seguras de publicar um objeto

*Publicar* é tornar um objeto visível a outras threads (guardá-lo num campo compartilhado, passá-lo a uma fila). Estas são as formas que garantem que a outra thread veja o objeto **completo**:

| Forma | Por que é segura |
| --- | --- |
| Inicializador estático (`static final X = ...`, holder estático) | A JVM garante que a inicialização da classe acontece uma vez, antes de qualquer uso |
| Campo `final` com construtor sem escape do `this` | O *freeze* do `final` (veja acima) |
| Campo `volatile` ou `AtomicReference` | A escrita volatile happens-before a leitura |
| Campo lido e escrito sempre sob o mesmo lock | Liberar happens-before adquirir |
| Coleção concorrente, `BlockingQueue`, `Future` | As garantias de happens-before do `java.util.concurrent` |

Fora dessa lista, publicar um objeto mutável com uma atribuição simples a um campo comum é publicação insegura (aula 3.1).

## VarHandle (só o conceito)

`VarHandle` (Java 9) é a API que dá acesso a variáveis com **modos de memória** explícitos; várias classes do JDK (`AtomicReference`, `CompletableFuture`, `ConcurrentLinkedQueue`) a usam por dentro. Os modos, do mais fraco ao mais forte: *plain* (sem garantia), *opaque* (cada leitura e escrita da variável acontece de fato e em ordem coerente para aquela variável, mas sem ordenação em relação às outras), *acquire/release* (uma escrita *release* happens-before uma leitura *acquire* que a vê, mais barato que `volatile`) e *volatile* (o que você já conhece). Em código de aplicação você não precisa dele: use `volatile`, atomics e locks. Saber que existe ajuda a ler o código do JDK e a entender por que `volatile` não é a única opção de baixo nível.

## Imutabilidade: a saída mais simples

A forma mais simples de escapar de tudo isso é a **imutabilidade**: um objeto imutável (todos os campos `final`, sem alteração depois do construtor, sem `this` escapando) pode ser lido por qualquer número de threads sem nenhuma sincronização. Records com componentes imutáveis (aula 1.1) são ideais. Quando o estado precisa mudar, troque o objeto inteiro por um novo e publique a referência com `volatile` ou `AtomicReference` (aula 3.4).

## Data race e resultados "impossíveis"

Um *data race* acontece quando duas threads acessam o mesmo campo, pelo menos uma escreve, e não há happens-before entre os acessos. Com data races, o JMM permite resultados que parecem impossíveis lendo o código: valores antigos, operações aparentemente fora de ordem e, para `long` e `double` não volatile, até valores "rasgados" (metade de uma escrita e metade de outra, em JVMs de 32 bits). Um programa sem data races, por outro lado, se comporta como se as threads executassem intercaladas em alguma ordem sequencial, o que é bem mais fácil de entender.

## Por que estudar isso se uso Spring e bibliotecas prontas

Porque o problema aparece em código "comum": um campo de cache num bean, uma flag de configuração recarregada, um objeto montado numa thread e usado em outra (um `CompletableFuture`, um listener de Kafka). Saber qual mecanismo cria a visibilidade permite revisar esse código com segurança, em vez de depender de "parece funcionar".

**Exercício:** explique por escrito, com happens-before, por que cada uma destas versões é correta ou incorreta: (1) flag `boolean` sem volatile; (2) flag `volatile`; (3) `volatile int` com `++`; (4) objeto imutável publicado num campo volatile; (5) `HashMap` preenchido antes de `Thread.start()` e só lido depois.

- [ ] Sei explicar happens-before e o que o cria
- [ ] Sei o que `volatile` garante e o que não garante
- [ ] Sei por que o double-checked locking precisa de `volatile` e conheço o holder estático
- [ ] Sei por que imutabilidade elimina problemas de concorrência
- [ ] Sei as formas seguras de publicar um objeto e o que o `final` garante (e não garante)
- [ ] Sei o que é um data race

---

[← 3.1 Os três problemas básicos](01-os-tres-problemas-basicos.md) · [← Índice](README.md) · [3.3 Locks e sincronização →](03-locks-e-sincronizacao.md)

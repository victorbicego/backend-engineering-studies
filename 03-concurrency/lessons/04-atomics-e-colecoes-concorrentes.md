# 3.4 Atomics e coleções concorrentes

O pacote `java.util.concurrent` oferece estruturas que já resolvem a sincronização por dentro, muitas vezes sem locks. Usá-las bem elimina boa parte do código de concorrência escrito à mão, desde que você entenda o que cada uma garante e, principalmente, o que **não** garante.

## Atomics e CAS

As classes atômicas (`AtomicInteger`, `AtomicLong`, `AtomicBoolean`, `AtomicReference`) usam a instrução **CAS** (*compare-and-swap*) da CPU: "troque o valor de A para B somente se ele ainda for A". Se outra thread mudou o valor no meio, a operação falha e tenta de novo, com o valor atualizado. Não há bloqueio: nenhuma thread fica parada esperando outra, o que costuma ser mais rápido que locks quando a disputa é moderada.

```java
AtomicReference<Limite> limite = new AtomicReference<>(Limite.inicial());
// Atualização atômica de um objeto imutável inteiro
limite.updateAndGet(atual -> atual.consumir(valor));   // a função pode rodar mais de uma vez: sem efeitos colaterais!
```

Esse padrão (um objeto **imutável** dentro de um `AtomicReference`, trocado inteiro a cada mudança) é uma forma elegante de manter um estado com vários campos consistente sem locks. A função passada para `updateAndGet` pode ser executada várias vezes se houver disputa, então ela não pode enviar e-mails, gravar no banco ou ter qualquer outro efeito colateral.

## `LongAdder`: contadores sob disputa

Sob alta disputa (muitas threads incrementando o mesmo contador), o CAS falha muito, as threads ficam tentando de novo e o contador vira um gargalo. O **`LongAdder`** resolve espalhando o valor em várias células (uma thread tende a usar sempre a mesma) e somando só na leitura. O preço: a leitura é mais cara e o valor lido não é um "instantâneo" exato se houver incrementos acontecendo. É perfeito para contadores e métricas; não serve quando cada incremento precisa saber o valor resultante (como gerar números sequenciais). Por dentro, cada célula do `LongAdder` fica numa linha de cache própria (o JDK usa uma anotação interna, `@Contended`, para dar um espaçamento): sem isso haveria **false sharing**, em que duas threads escrevem em variáveis diferentes que dividem a mesma linha de cache (tipicamente 64 bytes) e os núcleos se atrapalham, invalidando a linha um do outro. Para outras operações além da soma, existe o `LongAccumulator`, que recebe uma função associativa e comutativa:

```java
var maiorValor = new LongAccumulator(Long::max, Long.MIN_VALUE);   // maior valor pago observado
maiorValor.accumulate(valorPago);
long maximo = maiorValor.get();
```

## O problema ABA

O CAS só compara o valor: "ainda é A?". Se outra thread mudou A → B → A no meio do caminho, o CAS tem sucesso, embora o estado tenha mudado (por exemplo, um nó retirado e recolocado numa pilha sem lock, com o resto da estrutura diferente). Em contadores é inofensivo; em estruturas encadeadas sem lock pode corromper dados. A defesa é comparar também uma versão: `AtomicStampedReference` guarda a referência e um carimbo (*stamp*) inteiro que o CAS confere junto. O mesmo raciocínio é o do lock otimista com coluna de versão no banco (tópico 7).

## Coleções concorrentes

| Coleção | Uso | Cuidado |
| --- | --- | --- |
| `ConcurrentHashMap` | Mapa compartilhado; use `compute`, `merge` e `computeIfAbsent` para operações atômicas | Não aceita chaves nem valores `null` |
| `CopyOnWriteArrayList` | Muitas leituras e raríssimas escritas (listas de listeners) | Cada escrita copia o array inteiro |
| `ArrayBlockingQueue` / `LinkedBlockingQueue` | Produtor-consumidor com limite e espera | Defina sempre um limite |
| `ConcurrentLinkedQueue` | Fila sem bloqueio e sem limite | Pode crescer sem fim |
| `ConcurrentSkipListMap` | Mapa ordenado concorrente | Mais lento que o `ConcurrentHashMap` |

O `ConcurrentHashMap` não trava o mapa inteiro. Por dentro, ele é um array de *bins* (baldes): para inserir numa posição **vazia**, usa um CAS, sem lock; se o bin já tem elementos, trava (`synchronized`) só o **primeiro nó daquele bin** durante a alteração; leituras normalmente não bloqueiam (leem campos `volatile`). Quando um bin acumula muitas colisões (a partir de 8 elementos, em tabelas com 64 posições ou mais), a lista encadeada vira uma árvore balanceada, para que o pior caso não seja linear. Por isso escala bem com muitas threads.

## Detalhes que derrubam muita gente

- Uma coleção concorrente garante **cada operação individual**, não **sequências** de operações. `containsKey` seguido de `put` continua sendo um check-then-act errado (aula 3.1). As operações compostas atômicas (`putIfAbsent`, `computeIfAbsent`, `merge`, `compute`) existem justamente para isso.
- A função passada para `computeIfAbsent` e `compute` roda **segurando um lock interno** daquela parte do mapa: ela deve ser rápida, nunca fazer I/O longo e **nunca alterar o mesmo mapa** (isso pode lançar exceção ou travar). Para carregar valores caros de forma concorrente, use um cache como o Caffeine (tópico 11), que trata isso corretamente.
- **Iteração** sobre coleções concorrentes não lança `ConcurrentModificationException`, mas também não é um instantâneo: ela pode ou não refletir mudanças feitas durante a iteração. `size()` é uma estimativa num mapa em uso.
- `Collections.synchronizedMap` trava o mapa inteiro em cada operação e exige sincronização manual (`synchronized (mapa) { ... }`) para iterar. Raramente é a melhor escolha em código novo.

```java
ConcurrentHashMap<String, LongAdder> tentativasPorCliente = new ConcurrentHashMap<>();
tentativasPorCliente.computeIfAbsent(clienteId, k -> new LongAdder()).increment();
long total = tentativasPorCliente.values().stream().mapToLong(LongAdder::sum).sum();
```

## Quando usar cada abordagem

| Situação | Ferramenta |
| --- | --- |
| Um contador ou métrica muito disputada | `LongAdder` |
| Um valor único que muda com pouca disputa | `AtomicLong`, `AtomicReference` |
| Vários campos que precisam mudar juntos | Objeto imutável em `AtomicReference`, ou um lock |
| Mapa compartilhado | `ConcurrentHashMap` com operações compostas |
| Cache com expiração e limite | Caffeine (tópico 11), não um mapa manual |
| Passar trabalho entre threads | `BlockingQueue` com limite |

Lembre que tudo isso protege a memória **de uma instância** do serviço. Contadores que precisam ser globais entre réplicas (por exemplo, o limite semanal de contatos por devedor) precisam de um armazenamento compartilhado, como o banco ou o Redis.

**Exercício:** implemente um contador de tentativas de contato por devedor de três formas (`synchronized` num `HashMap`, `ConcurrentHashMap` com `merge`, e `ConcurrentHashMap` com `LongAdder`). Meça com JMH usando 1, 4 e 16 threads (a anotação `@Threads(4)` do JMH define quantas threads executam o benchmark; aula 2.7) e explique os resultados.

- [ ] Sei o que é CAS, o problema ABA e quando atomics substituem locks
- [ ] Sei por que `LongAdder` vence `AtomicLong` sob disputa (inclusive false sharing), e quando não serve
- [ ] Sei usar as operações atômicas do `ConcurrentHashMap`, como ele funciona por dentro e seus limites
- [ ] Sei por que a função de `computeIfAbsent` deve ser rápida e não alterar o mapa

---

[← 3.3 Locks e sincronização](03-locks-e-sincronizacao.md) · [← Índice](README.md) · [3.5 Executors e pools de threads →](05-executors-e-pools-de-threads.md)

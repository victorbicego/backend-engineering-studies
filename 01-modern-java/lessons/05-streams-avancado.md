# 1.5 Streams avançado

Streams descrevem **o que** fazer com uma sequência de elementos (filtrar, transformar, agrupar), e não **como** iterar. Uma stream tem três partes: uma **fonte** (`lista.stream()`), operações **intermediárias** (`filter`, `map`, `sorted`...) que montam um pipeline, e uma operação **terminal** (`collect`, `toList`, `count`...) que executa tudo. O poder real está nos coletores, usados com `collect`.

## Os coletores mais úteis no dia a dia

```java
// Versão simplificada: aqui Status é um enum. Nas aulas 1.2 a 1.4, quando cada estado
// carrega dados, o estado é uma hierarquia selada (StatusCobranca).
record Cobranca(String clienteId, Dinheiro valor, LocalDate vencimento, Status status) {}

// 1. Agrupar e somar: total em aberto por cliente e por moeda
Map<String, Map<Currency, BigDecimal>> totalPorClienteEMoeda = cobrancas.stream()
    .filter(c -> c.status() == Status.ABERTA)
    .collect(Collectors.groupingBy(Cobranca::clienteId,
             Collectors.groupingBy(c -> c.valor().moeda(),
                 Collectors.mapping(c -> c.valor().valor(),
                     Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)))));

// 2. Separar em dois grupos
Map<Boolean, List<Cobranca>> vencidasOuNao = cobrancas.stream()
    .collect(Collectors.partitioningBy(c -> c.vencimento().isBefore(hoje)));

// 3. Mapa por chave, decidindo o que fazer com chaves repetidas
Map<String, Cobranca> maisAntigaPorCliente = cobrancas.stream()
    .collect(Collectors.toMap(Cobranca::clienteId, c -> c,
             (a, b) -> a.vencimento().isBefore(b.vencimento()) ? a : b));

// 4. Dois resultados numa única passada (aqui, cobranças já filtradas para uma única moeda)
record Resumo(long quantidade, BigDecimal total) {}
Resumo resumo = cobrancas.stream().collect(Collectors.teeing(
    Collectors.counting(),
    Collectors.mapping(c -> c.valor().valor(), Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)),
    Resumo::new));

// 5. Achatar: todas as parcelas de todos os acordos
List<Parcela> todas = acordos.stream().flatMap(a -> a.parcelas().stream()).toList();

// 6. Mapa ordenado por chave (o padrão é HashMap, sem ordem)
Map<YearMonth, Long> porMes = cobrancas.stream()
    .collect(Collectors.groupingBy(c -> YearMonth.from(c.vencimento()), TreeMap::new, Collectors.counting()));
```

Repare que o exemplo 1 agrupa **também por moeda**. Somar só o `BigDecimal` de cobranças de moedas diferentes soma euros com francos suíços sem nenhum erro, algo que o `Dinheiro` da aula 1.1 proíbe de propósito. Quando uma moeda só for esperada, reduza com `Dinheiro::somar`, que valida a moeda, ou filtre antes por moeda, como no exemplo 4.

**Coletor de segundo nível (downstream)** é o segundo argumento de `groupingBy`: ele decide o que fazer com os elementos de cada grupo (contar, somar, mapear, pegar o máximo). Sem ele, cada grupo vira uma `List`. Combinando coletores dá para responder perguntas como "total por cliente e por mês" em uma expressão; mas, a partir de dois níveis de aninhamento, avalie se um `for` ou um record intermediário não fica mais claro.

## Pontos que diferenciam um sênior

- **`toMap` sem função de merge lança `IllegalStateException`** se houver chaves repetidas. Sempre pense se a chave pode repetir. E `toMap` também lança `NullPointerException` se algum **valor** for `null`, um erro que surpreende muita gente.
- **`groupingBy` devolve `HashMap`** por padrão, sem ordem. Para ordem por chave, passe `TreeMap::new`; para manter a ordem de chegada, `LinkedHashMap::new`.
- **`toList()` (Java 16) devolve uma lista imutável** (e aceita elementos `null`); `Collectors.toList()` não garante imutabilidade; `Collectors.toUnmodifiableList()` é imutável e rejeita `null`.
- **Somas de dinheiro:** use `BigDecimal` com `reducing(BigDecimal.ZERO, BigDecimal::add)`, nunca `summingDouble`. Para contagens e inteiros, `mapToLong(...).sum()` evita boxing.
- **Gatherers** (Java 24, `Stream.gather`) permitem operações intermediárias próprias. Os prontos em `Gatherers` incluem janelas fixas (`windowFixed(500)` agrupa em lotes de 500, útil para gravar ou enviar em batch), janelas deslizantes (`windowSliding`), acumulações (`scan`, `fold`) e `mapConcurrent`, que aplica uma função em paralelo com virtual threads e um limite de concorrência, mantendo a ordem.
- **Streams paralelos** dividem o trabalho no `ForkJoinPool` comum, compartilhado com toda a aplicação. Num servidor, que já processa várias requisições ao mesmo tempo, um `parallelStream` disputa CPU com as outras requisições e raramente melhora a latência total. Só valem para muito processamento de CPU sobre muitos dados, medido com benchmark (aula 2.7).
- **Streams são preguiçosos:** nada acontece até a operação terminal, e os elementos passam um a um pelo pipeline inteiro. Por isso `filter` antes de `map` economiza trabalho. E uma stream **não pode ser reutilizada** depois da operação terminal.
- **Operações com estado** (`sorted`, `distinct`) precisam ver todos os elementos antes de seguir; numa stream enorme, consomem memória proporcional ao tamanho.

## Exceções checadas e efeitos colaterais

Lambdas de `map`/`filter` não podem lançar exceções checadas (como `IOException`). As opções são: tratar dentro do lambda, embrulhar numa exceção não checada, ou usar um `for`. Se o código fica cheio de `try/catch` dentro de lambdas, o `for` é a escolha certa.

Evite efeitos colaterais no meio da cadeia (gravar no banco, enviar e-mail, alterar uma lista externa dentro de `map` ou `peek`). Eles tornam o código difícil de entender e quebram de formas sutis em streams paralelos. `peek` existe para depuração, não para lógica. O lugar de um efeito colateral é no fim: `forEach`, ou depois de coletar.

## Desempenho

Para coleções pequenas e médias, a diferença entre stream e `for` é desprezível perto de qualquer acesso a banco ou rede. Escolha pelo que fica mais claro. Em laços muito quentes sobre números (milhões de elementos), prefira `IntStream`/`LongStream` ou um `for` e meça com JMH (aula 2.7).

## Vantagens e desvantagens

| Vantagens | Desvantagens |
| --- | --- |
| Expressam a intenção (filtrar, agrupar, somar) em vez da mecânica da iteração | Pipelines longos ficam difíceis de ler e de depurar |
| Coletores resolvem agrupamentos e agregações comuns em poucas linhas | Exceções checadas e efeitos colaterais não combinam com lambdas |
| Composição fácil e sem estado mutável compartilhado | Armadilhas sutis (`toMap` com chaves repetidas ou valores nulos, ordem de `groupingBy`) |
| Gatherers permitem lotes e janelas sem código manual | Paralelismo "de graça" é uma ilusão num servidor |

**Evite streams quando:** há efeitos colaterais no meio da cadeia; a lógica precisa de interrupção complexa (sair no meio com várias condições); ou um `for` simples fica mais claro. Legibilidade vence elegância.

**Exercício:** dado uma lista de pagamentos (cliente, valor, data, meio), produza com streams: (1) total pago por mês e por meio de pagamento (mapa aninhado); (2) os 3 maiores devedores; (3) a lista de clientes que pagaram em pelo menos 3 meses diferentes; (4) os pagamentos em lotes de 100 com gatherers. Depois reescreva o item (1) com `for` e compare a legibilidade.

- [ ] Sei usar `groupingBy` com coletores de segundo nível
- [ ] Sei usar `toMap` com função de merge e `teeing`
- [ ] Sei controlar a ordem do mapa resultante (`TreeMap::new`, `LinkedHashMap::new`)
- [ ] Sei quando um `for` simples é melhor
- [ ] Sei por que `parallelStream` costuma ser má ideia num servidor
- [ ] Sei usar gatherers para processar em lotes

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-05 — Creditor portfolio summary](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-05-creditor-portfolio-summary.md)

**Versões verificadas em nov/2026:** Java 25 (`toList()` desde o Java 16; gatherers finais desde o Java 24)

---

[← 1.4 Data-oriented programming](04-data-oriented-programming.md) · [← Índice](README.md) · [1.6 Optional →](06-optional.md)

# 29.2 Complexidade e as coleções do Java

A notação **Big-O** descreve como o tempo (ou a memória) cresce quando a entrada cresce, ignorando constantes. Ela responde à pergunta que importa: "se a entrada for 100 vezes maior, o que acontece?".

| Complexidade | Nome | Exemplo | Com n = 1 milhão |
| --- | --- | --- | --- |
| O(1) | Constante | Acesso a um índice de array; `HashMap.get` | Instantâneo |
| O(log n) | Logarítmica | Busca binária; operação num `TreeMap` | Cerca de 20 passos |
| O(n) | Linear | Percorrer uma lista uma vez | 1 milhão de passos |
| O(n log n) |  | Ordenação eficiente | Cerca de 20 milhões |
| O(n²) | Quadrática | Dois laços aninhados sobre a entrada | 1 trilhão: inviável |
| O(2ⁿ) | Exponencial | Testar todos os subconjuntos | Inviável já com n = 40 |

O **tamanho máximo da entrada** costuma revelar a complexidade esperada. Como regra prática, um computador faz algo como 100 milhões de operações simples por segundo:

| Tamanho da entrada | Complexidade que cabe |
| --- | --- |
| n ≤ 10 a 11 | O(n!) (todas as permutações) |
| n ≤ 20 a 25 | O(2ⁿ) ou O(2ⁿ·n) (todos os subconjuntos, backtracking) |
| n ≤ 500 | O(n³) |
| n ≤ 5.000 | O(n²) |
| n ≤ 1 milhão | O(n log n) ou O(n) |
| n muito maior | O(log n) ou O(1) |

Como analisar um código:

```java
// O(n): um laço sobre a entrada
for (int x : nums) soma += x;

// O(n²): laço dentro de laço, ambos sobre a entrada
for (int i = 0; i < n; i++)
    for (int j = i + 1; j < n; j++) ...

// O(log n): o problema cai pela metade a cada passo
while (n > 1) n /= 2;

// O(n²) escondido: contains numa lista é O(n), dentro de um laço O(n)
for (String s : lista) if (outraLista.contains(s)) ...      // troque outraLista por um HashSet: O(n)

// O(n²) escondido: concatenar String num laço copia tudo a cada vez
String r = ""; for (String s : partes) r += s;              // use StringBuilder: O(n)
```

**Espaço** também conta: estruturas auxiliares (um `HashMap` com n entradas é O(n)) e a **pilha da recursão** (uma recursão com profundidade n usa O(n) de memória, mesmo sem nenhuma estrutura).

**Complexidade amortizada:** o `add` do `ArrayList` às vezes precisa copiar o array inteiro para um maior (O(n)), mas como a capacidade cresce de forma geométrica (cerca de 1,5× no `ArrayList` do OpenJDK; é o `HashMap` que dobra), a média por operação continua O(1).

As operações das coleções do Java que você vai usar o tempo todo:

| Estrutura | Operação | Complexidade |
| --- | --- | --- |
| `ArrayList` | `get(i)`, `set`, `add` no fim | O(1) (add amortizado) |
| `ArrayList` | `add(0, x)`, `remove(0)`, `contains` | O(n) |
| `HashMap` / `HashSet` | `get`, `put`, `containsKey`, `remove` | O(1) em média |
| `TreeMap` / `TreeSet` | `get`, `put`, `floorKey`, `ceilingKey`, `first`, `last` | O(log n) |
| `ArrayDeque` | `offer`/`poll`/`push`/`pop` nas duas pontas | O(1) |
| `PriorityQueue` | `offer`, `poll` | O(log n) |
| `PriorityQueue` | `peek` | O(1) |
| `PriorityQueue` | `remove(objeto)`, `contains` | O(n) |
| `Arrays.sort`, `List.sort` | ordenar | O(n log n) |
| `LinkedList` | `add`/`remove` nas pontas; `get(i)` | O(1); O(n) |
| `ArrayList` | `add(i, x)` no meio | O(n) |
| `PriorityQueue` | `new PriorityQueue<>(colecao)` (construir de uma vez) | O(n) |
| `ConcurrentHashMap` | `get`, `put` | O(1) em média, seguro para várias threads |
| `ConcurrentSkipListMap` | `get`, `put`, `floorKey` | O(log n), ordenado e seguro para várias threads |
| `EnumMap` | `get`, `put` | O(1), array indexado pelo `ordinal()` |

**Um pouco de vocabulário e de análise de recursão.** O(f) é um limite superior, Ω(f) um limite inferior e Θ(f) quando os dois coincidem; em entrevista, "O(n)" quase sempre quer dizer o pior caso justo. A base do log não importa (muda só uma constante). Para uma recursão, desenhe a árvore de chamadas e some o trabalho por nível: o merge sort divide a entrada ao meio (log n níveis) e, em cada nível, faz O(n) de trabalho para mesclar; logo, O(n log n). (A fórmula geral para isso é o teorema mestre; para entrevista, a árvore de chamadas basta.)

**Por que ignorar as constantes?** Porque, com entradas grandes, o formato do crescimento domina: um algoritmo O(n) com uma constante 10 vezes maior ainda vence um O(n²) a partir de algumas dezenas de elementos. Para entradas pequenas, as constantes importam, e é por isso que, em código real, a medição (JMH, aula 2.7) decide entre duas opções com a mesma complexidade.

**Pior caso ou caso médio?** Em entrevistas, diga os dois quando forem diferentes: o `HashMap.get` é O(1) amortizado; no pior caso (muitas colisões), um bucket com 8 ou mais entradas vira árvore (se a tabela tiver pelo menos 64 posições; senão a tabela só é redimensionada), e a busca fica O(log n) se as chaves forem `Comparable`, mas pode degradar para O(n) se não forem. Por isso `hashCode` ruim ou controlado por um atacante (*hash flooding*) é um vetor de DoS. O quicksort "de livro" é O(n log n) em média e O(n²) no pior caso (veja na aula 29.8 o que o `Arrays.sort` faz de diferente).

**Exercício:** para cada trecho do bloco de código acima, escreva a complexidade de tempo e de espaço. Depois procure no seu projeto de trabalho um `contains` de lista dentro de um laço e calcule a complexidade real com o tamanho dos dados de produção.

- [ ] Sei estimar a complexidade de tempo e de espaço de um código
- [ ] Sei deduzir a complexidade esperada pelo tamanho da entrada
- [ ] Sei a complexidade das operações das principais coleções do Java
- [ ] Sei deduzir O(n log n) do merge sort desenhando a árvore de chamadas
- [ ] Sei distinguir pior caso, caso médio e custo amortizado

**Versões verificadas em nov/2026:** Java 25 (comportamento de `HashMap` e `ArrayList` conferido no código do OpenJDK 25)

---

[← 29.1 Como as entrevistas de código funcionam](01-como-as-entrevistas-de-codigo-funcionam.md) · [← Índice](README.md) · [29.3 Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo →](03-arrays-e-strings-dois-ponteiros-janela-deslizante-e-somas-de.md)

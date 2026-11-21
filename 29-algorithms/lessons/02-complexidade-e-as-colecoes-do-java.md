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
| n ≤ 20 | O(2ⁿ) ou O(n!) (backtracking) |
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

**Complexidade amortizada:** o `add` do `ArrayList` às vezes precisa copiar o array inteiro para um maior (O(n)), mas como a capacidade dobra, a média por operação continua O(1).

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

**Por que ignorar as constantes?** Porque, com entradas grandes, o formato do crescimento domina: um algoritmo O(n) com uma constante 10 vezes maior ainda vence um O(n²) a partir de algumas dezenas de elementos. Para entradas pequenas, as constantes importam, e é por isso que, em código real, a medição (JMH, aula 2.7) decide entre duas opções com a mesma complexidade.

**Pior caso ou caso médio?** Em entrevistas, diga os dois quando forem diferentes: o `HashMap.get` é O(1) em média e O(log n) no pior caso no Java 8+ (com muitas colisões, os buckets viram árvores); o quicksort é O(n log n) em média e O(n²) no pior caso.

**Exercício:** para cada trecho do bloco de código acima, escreva a complexidade de tempo e de espaço. Depois procure no seu projeto de trabalho um `contains` de lista dentro de um laço e calcule a complexidade real com o tamanho dos dados de produção.

- [ ] Sei estimar a complexidade de tempo e de espaço de um código
- [ ] Sei deduzir a complexidade esperada pelo tamanho da entrada
- [ ] Sei a complexidade das operações das principais coleções do Java
- [ ] Sei distinguir pior caso, caso médio e custo amortizado

---

[← 29.1 Como as entrevistas de código funcionam](01-como-as-entrevistas-de-codigo-funcionam.md) · [← Índice](README.md) · [29.3 Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo →](03-arrays-e-strings-dois-ponteiros-janela-deslizante-e-somas-de.md)

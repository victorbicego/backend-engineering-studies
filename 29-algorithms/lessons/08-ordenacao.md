# 29.8 Ordenação

Raramente se pede para implementar um algoritmo de ordenação do zero, mas é preciso conhecer as propriedades deles e, principalmente, reconhecer quando **ordenar primeiro** torna o problema fácil.

| Algoritmo | Tempo médio | Pior caso | Espaço | Estável? |
| --- | --- | --- | --- | --- |
| Merge sort | O(n log n) | O(n log n) | O(n) | Sim |
| Quicksort | O(n log n) | O(n²) | O(log n) | Não |
| Heapsort | O(n log n) | O(n log n) | O(1) | Não |
| Counting sort | O(n + k) | O(n + k) | O(k) | Sim |
| Insertion sort | O(n²) | O(n²) | O(1) | Sim (rápido em listas pequenas ou quase ordenadas) |

**Estabilidade** significa que elementos iguais mantêm a ordem original, o que importa ao ordenar por vários critérios em etapas. No Java, `Arrays.sort` para tipos primitivos usa um quicksort de dois pivôs (não estável, irrelevante para primitivos); para objetos, e em `List.sort`, usa o TimSort, estável e muito rápido em dados parcialmente ordenados.

O merge sort vale a pena saber escrever, porque a ideia de "dividir, resolver e combinar" aparece em vários outros problemas:

```java
void mergeSort(int[] a, int[] aux, int lo, int hi) {      // ordena a[lo..hi)
    if (hi - lo <= 1) return;
    int meio = (lo + hi) >>> 1;
    mergeSort(a, aux, lo, meio);
    mergeSort(a, aux, meio, hi);
    int i = lo, j = meio, k = lo;
    while (i < meio && j < hi) aux[k++] = (a[i] <= a[j]) ? a[i++] : a[j++];   // <= mantém a estabilidade
    while (i < meio) aux[k++] = a[i++];
    while (j < hi) aux[k++] = a[j++];
    System.arraycopy(aux, lo, a, lo, hi - lo);
}
// uso: mergeSort(a, new int[a.length], 0, a.length);
```

No dia a dia e nas entrevistas, o que mais se usa é **ordenar com `Comparator`**:

```java
// Faturas: vencimento mais antigo primeiro; empate -> maior valor primeiro
faturas.sort(Comparator.comparing(Fatura::vencimento)
                       .thenComparing(Fatura::valor, Comparator.reverseOrder()));

// Cuidado: comparar inteiros com subtração pode estourar (overflow)
Comparator<int[]> errado = (x, y) -> x[0] - y[0];          // com valores extremos, o sinal se inverte
Comparator<int[]> certo  = Comparator.comparingInt(x -> x[0]);
```

**Ordenar e depois varrer** resolve a família dos problemas de **intervalos**:

```java
record Intervalo(int inicio, int fim) {}

// Juntar intervalos sobrepostos: [[1,3],[2,6],[8,10]] -> [[1,6],[8,10]]
List<Intervalo> mesclar(List<Intervalo> intervalos) {
    var ordenados = new ArrayList<>(intervalos);
    ordenados.sort(Comparator.comparingInt(Intervalo::inicio));
    var resultado = new ArrayList<Intervalo>();
    for (var atual : ordenados) {
        if (!resultado.isEmpty() && resultado.getLast().fim() >= atual.inicio()) {
            var ultimo = resultado.removeLast();
            resultado.add(new Intervalo(ultimo.inicio(), Math.max(ultimo.fim(), atual.fim())));
        } else {
            resultado.add(atual);
        }
    }
    return resultado;
}
```

Um exemplo real no domínio de cobrança: juntar os períodos em que uma dívida esteve suspensa (contestação, acordo ativo, processo judicial) para calcular corretamente os dias de atraso.

**Por que o `Arrays.sort` usa algoritmos diferentes para primitivos e objetos?** Para primitivos, usa um quicksort com dois pivôs (rápido, sem estabilidade, que não importa para números iguais). Para objetos, usa o TimSort, que é estável (necessário quando a ordem original de elementos iguais tem significado) e muito rápido em dados parcialmente ordenados, comuns no mundo real.

**Por que não `a - b` num `Comparator`?** Porque a subtração pode estourar o `int` (um número muito negativo menos um muito positivo) e inverter o sinal. Use `Integer.compare(a, b)` ou `Comparator.comparingInt`.

**Problemas para praticar:** Sort Colors, Merge Intervals, Insert Interval, Meeting Rooms (e Meeting Rooms II), Non-overlapping Intervals, Largest Number, Kth Largest Element in an Array, Sort an Array (implementando merge sort).

**Exercício:** implemente o merge sort e o quicksort, e compare o tempo dos dois e do `Arrays.sort` com JMH (tópico 2) em arrays aleatórios, ordenados e com muitos valores repetidos. Depois resolva os problemas de intervalos da lista.

- [ ] Sei as propriedades dos principais algoritmos de ordenação
- [ ] Sei montar Comparators compostos sem overflow
- [ ] Reconheço problemas que ficam fáceis depois de ordenar
- [ ] Sei por que o Java usa algoritmos diferentes para primitivos e objetos

---

[← 29.7 Busca binária](07-busca-binaria.md) · [← Índice](README.md) · [29.9 Recursão e backtracking →](09-recursao-e-backtracking.md)

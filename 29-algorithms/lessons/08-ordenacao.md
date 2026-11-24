# 29.8 Ordenação

Raramente se pede para implementar um algoritmo de ordenação do zero, mas é preciso conhecer as propriedades deles e, principalmente, reconhecer quando **ordenar primeiro** torna o problema fácil.

| Algoritmo | Tempo médio | Pior caso | Espaço | Estável? |
| --- | --- | --- | --- | --- |
| Merge sort | O(n log n) | O(n log n) | O(n) | Sim |
| Quicksort | O(n log n) | O(n²) | O(log n) | Não |
| Heapsort | O(n log n) | O(n log n) | O(1) | Não |
| Counting sort | O(n + k) | O(n + k) | O(k) | Sim |
| Insertion sort | O(n²) | O(n²) | O(1) | Sim (rápido em listas pequenas ou quase ordenadas) |

**Estabilidade** significa que elementos iguais mantêm a ordem original, o que importa ao ordenar por vários critérios em etapas. No Java, `Arrays.sort` para tipos primitivos usa um quicksort de dois pivôs (não estável, irrelevante para primitivos) que, desde o JDK 14, troca para heapsort quando a recursão fica profunda demais e mescla trechos já ordenados, o que garante O(n log n) mesmo no pior caso (o O(n²) da tabela é do quicksort "de livro"); para ordenar arrays enormes usando vários núcleos existe `Arrays.parallelSort`; para objetos, e em `List.sort`, usa o TimSort, estável e muito rápido em dados parcialmente ordenados.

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

O quicksort vale o mesmo cuidado, e o **quickselect** (a mesma partição, mas seguindo só um dos lados) acha o k-ésimo menor em O(n) em média, sem ordenar tudo (Kth Largest Element). Esta versão usa pivô aleatório (evita o pior caso em dados ordenados) e partição em três faixas (menores, iguais, maiores), que não degrada com muitos valores repetidos:

```java
void trocar(int[] a, int i, int j) { int t = a[i]; a[i] = a[j]; a[j] = t; }

// Reorganiza a[lo..hi] em três faixas: [lo, lt) < pivô, [lt, gt] == pivô, (gt, hi] > pivô
int[] particionar(int[] a, int lo, int hi, Random rnd) {
    int pivo = a[lo + rnd.nextInt(hi - lo + 1)];
    int lt = lo, i = lo, gt = hi;
    while (i <= gt) {
        if (a[i] < pivo) trocar(a, lt++, i++);
        else if (a[i] > pivo) trocar(a, i, gt--);
        else i++;
    }
    return new int[]{lt, gt};
}

void quicksort(int[] a, int lo, int hi, Random rnd) {
    while (lo < hi) {
        int[] faixa = particionar(a, lo, hi, rnd);
        if (faixa[0] - lo < hi - faixa[1]) { quicksort(a, lo, faixa[0] - 1, rnd); lo = faixa[1] + 1; }
        else { quicksort(a, faixa[1] + 1, hi, rnd); hi = faixa[0] - 1; }   // recursa no lado menor: pilha O(log n)
    }
}

// k-ésimo menor (k começa em 0), O(n) em média; altera o array
int quickselect(int[] a, int k, Random rnd) {
    int lo = 0, hi = a.length - 1;
    while (lo < hi) {
        int[] faixa = particionar(a, lo, hi, rnd);
        if (k < faixa[0]) hi = faixa[0] - 1;
        else if (k > faixa[1]) lo = faixa[1] + 1;
        else return a[k];
    }
    return a[k];
}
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

Em Java anterior ao 21, `List` não tem `getLast()`/`removeLast()` (vêm de `SequencedCollection`, Java 21+); em editores de entrevista com versão mais antiga, use `get(size() - 1)` e `remove(size() - 1)`. Confirme a versão no início da entrevista.

Outra variante é a **varredura de eventos**: para "quantas salas são necessárias para estas reuniões" (Meeting Rooms II), transforme cada intervalo em dois eventos (início = +1, fim = −1), ordene (no empate, o fim vem antes) e acompanhe o máximo do contador:

```java
int salasNecessarias(List<Intervalo> reunioes) {
    int[][] eventos = new int[reunioes.size() * 2][];
    int n = 0;
    for (var r : reunioes) { eventos[n++] = new int[]{r.inicio(), 1}; eventos[n++] = new int[]{r.fim(), -1}; }
    Arrays.sort(eventos, Comparator.<int[]>comparingInt(e -> e[0]).thenComparingInt(e -> e[1]));
    int atual = 0, maximo = 0;
    for (var e : eventos) { atual += e[1]; maximo = Math.max(maximo, atual); }
    return maximo;
}
```

Um exemplo real no domínio de cobrança: juntar os períodos em que uma dívida esteve suspensa (contestação, acordo ativo, processo judicial) para calcular corretamente os dias de atraso.

**Por que o `Arrays.sort` usa algoritmos diferentes para primitivos e objetos?** Para primitivos, usa um quicksort com dois pivôs, com proteções contra o pior caso (rápido, sem estabilidade, que não importa para números iguais). Para objetos, usa o TimSort, que é estável (necessário quando a ordem original de elementos iguais tem significado) e muito rápido em dados parcialmente ordenados, comuns no mundo real.

**Por que não `a - b` num `Comparator`?** Porque a subtração pode estourar o `int` (um número muito negativo menos um muito positivo) e inverter o sinal. Use `Integer.compare(a, b)` ou `Comparator.comparingInt`.

**Problemas para praticar.** Núcleo (faça estes): Sort Colors (a partição em três faixas acima), Merge Intervals, Meeting Rooms II, Non-overlapping Intervals (a técnica gulosa está na aula 29.14), Kth Largest Element in an Array (quickselect, ou heap na aula 29.11). Opcionais: Insert Interval (variante do mesclar), Meeting Rooms, Largest Number, Sort an Array (implementando merge sort).

**Exercício:** implemente o merge sort (e, com o código acima como ponto de partida, o quicksort sem olhar), e compare o tempo dos dois e do `Arrays.sort` com JMH (tópico 2) em arrays aleatórios, ordenados e com muitos valores repetidos. Depois resolva os problemas núcleo.

- [ ] Sei as propriedades dos principais algoritmos de ordenação
- [ ] Sei montar Comparators compostos sem overflow
- [ ] Reconheço problemas que ficam fáceis depois de ordenar
- [ ] Sei por que o Java usa algoritmos diferentes para primitivos e objetos

**Versões verificadas em nov/2026:** Java 25 (`Arrays.sort` com fallback para heapsort desde o JDK 14; `List.getLast()`/`removeLast()` desde o Java 21)

---

[← 29.7 Busca binária](07-busca-binaria.md) · [← Índice](README.md) · [29.9 Recursão e backtracking →](09-recursao-e-backtracking.md)

# 29.11 Heaps e filas de prioridade

Um **heap** é uma árvore guardada num array que mantém sempre o menor (min-heap) ou o maior (max-heap) elemento no topo. Ver o topo custa O(1); inserir e remover o topo custam O(log n). Por dentro, o nó no índice i tem os filhos em `2i + 1` e `2i + 2` e o pai em `(i - 1) / 2`; inserir coloca o elemento no fim e o faz **subir** (*sift-up*) enquanto for menor que o pai; remover o topo move o último elemento para a raiz e o faz **descer** (*sift-down*), trocando sempre com o menor dos filhos. Cada operação percorre no máximo a altura da árvore, O(log n). Construir um heap de uma vez com *heapify* (aplicar `descer` do meio do array até o início) é O(n), e não O(n log n): é o que o construtor `new PriorityQueue<>(colecao)` faz. Em Java, é a `PriorityQueue`, que por padrão é um **min-heap**; para max-heap, passe `Comparator.reverseOrder()`.

O padrão mais comum é o **top k**: para encontrar os k maiores, mantenha um **min-heap de tamanho k** e descarte o menor sempre que passar de k. Custo O(n log k), bem melhor que ordenar tudo (O(n log n)) quando k é pequeno, e funciona com dados que chegam aos poucos.

```java
// As k maiores dívidas
List<Divida> maioresDividas(List<Divida> dividas, int k) {
    PriorityQueue<Divida> heap = new PriorityQueue<>(Comparator.comparing(Divida::valor));   // min-heap pelo valor
    for (Divida d : dividas) {
        heap.offer(d);
        if (heap.size() > k) heap.poll();               // remove a menor: sobram as k maiores
    }
    var resultado = new ArrayList<>(heap);              // a ordem interna do heap não é ordenada
    resultado.sort(Comparator.comparing(Divida::valor).reversed());
    return resultado;
}

// Intercalar k listas ordenadas: O(n log k)
No intercalarK(List<No> listas) {
    PriorityQueue<No> heap = new PriorityQueue<>(Comparator.comparingInt(n -> n.valor));
    for (No cabeca : listas) if (cabeca != null) heap.offer(cabeca);
    No sentinela = new No(0), fim = sentinela;
    while (!heap.isEmpty()) {
        No menor = heap.poll();
        fim.proximo = menor;
        fim = menor;
        if (menor.proximo != null) heap.offer(menor.proximo);
    }
    return sentinela.proximo;
}
```

Implementar o heap à mão é uma pergunta recorrente, e cabe em poucas linhas:

```java
class MinHeap {
    private int[] a = new int[16];
    private int tamanho;

    void offer(int x) {
        if (tamanho == a.length) a = Arrays.copyOf(a, tamanho * 2);
        a[tamanho] = x;
        subir(tamanho++);
    }

    int poll() {
        if (tamanho == 0) throw new NoSuchElementException();
        int topo = a[0];
        a[0] = a[--tamanho];                              // o último vai para a raiz e desce
        descer(0);
        return topo;
    }

    private void subir(int i) {
        while (i > 0 && a[i] < a[(i - 1) / 2]) { trocar(i, (i - 1) / 2); i = (i - 1) / 2; }
    }

    private void descer(int i) {
        while (true) {
            int menor = i, esq = 2 * i + 1, dir = 2 * i + 2;
            if (esq < tamanho && a[esq] < a[menor]) menor = esq;
            if (dir < tamanho && a[dir] < a[menor]) menor = dir;
            if (menor == i) return;
            trocar(i, menor);
            i = menor;
        }
    }

    private void trocar(int i, int j) { int t = a[i]; a[i] = a[j]; a[j] = t; }
}
```

Com **dois heaps** se mantém a mediana de um fluxo de números: um max-heap com a metade menor e um min-heap com a metade maior.

```java
class Mediana {
    private final PriorityQueue<Integer> menores = new PriorityQueue<>(Comparator.reverseOrder()); // max-heap
    private final PriorityQueue<Integer> maiores = new PriorityQueue<>();                          // min-heap

    void adicionar(int x) {
        menores.offer(x);
        maiores.offer(menores.poll());                  // garante: todo valor de 'menores' <= todo de 'maiores'
        if (maiores.size() > menores.size()) menores.offer(maiores.poll());   // equilibra os tamanhos
    }

    double mediana() {
        return menores.size() > maiores.size()
            ? menores.peek()
            : (menores.peek() + maiores.peek()) / 2.0;
    }
}
```

No trabalho, heaps aparecem em agendadores (a próxima tarefa a executar), em filas com prioridade (casos mais urgentes primeiro) e no algoritmo de Dijkstra (aula 29.12). Um cuidado: `PriorityQueue.remove(objeto)` e `contains` são O(n), e o `PriorityQueue` **não é estável** (elementos com a mesma prioridade saem em ordem qualquer; para desempatar por ordem de chegada, inclua um contador no comparador). Duas alternativas ao heap para o top k: o **quickselect** da aula 29.8 acha o k-ésimo em O(n) médio quando todos os dados cabem na memória, e, quando k é próximo de n, ordenar tudo costuma compensar.

**Por que um heap de tamanho k para os k maiores?** Porque, com um min-heap de k elementos, o topo é o menor dos k maiores vistos até agora: cada novo elemento só entra se for maior que ele. O custo é O(n log k), bem melhor que ordenar tudo (O(n log n)) quando k é pequeno, e a memória é O(k), o que permite processar um fluxo enorme sem guardá-lo inteiro.

**Na prática:** o `PriorityQueue` não é thread-safe e a sua iteração não segue a ordem de prioridade (só o `poll` segue). Para concorrência, existe o `PriorityBlockingQueue`; para tarefas com horário, o `DelayQueue` ou um `ScheduledExecutorService` (aula 3.5).

**Problemas para praticar.** Núcleo (faça estes): Kth Largest Element in a Stream, Last Stone Weight, K Closest Points to Origin, Top K Frequent Elements (heap de tamanho k sobre a contagem de frequências, que é um `HashMap` da aula 29.4), Merge k Sorted Lists. Opcionais: Kth Largest Element in an Array, Task Scheduler, Find Median from Data Stream (difícil).

**Exercício:** resolva os problemas núcleo e escreva testes para o `MinHeap` acima (vazio, repetidos, mil números aleatórios comparados com `Arrays.sort`). Depois implemente um agendador de lembretes simples em memória: tarefas com horário, um método que devolve as tarefas vencidas até um instante, com `PriorityQueue` ordenada pelo horário, e testes.

- [ ] Sei usar PriorityQueue como min-heap e max-heap
- [ ] Sei o padrão top k com heap de tamanho k
- [ ] Sei manter a mediana com dois heaps
- [ ] Sei por que o padrão top k usa um heap de tamanho k
- [ ] Sei como o heap funciona por dentro (índices, subir e descer) e quando preferir quickselect ou ordenação

---

[← 29.10 Árvores](10-arvores.md) · [← Índice](README.md) · [29.12 Grafos →](12-grafos.md)

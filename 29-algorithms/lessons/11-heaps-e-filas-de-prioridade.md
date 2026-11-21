# 29.11 Heaps e filas de prioridade

Um **heap** é uma árvore guardada num array que mantém sempre o menor (min-heap) ou o maior (max-heap) elemento no topo. Ver o topo custa O(1); inserir e remover o topo custam O(log n). Em Java, é a `PriorityQueue`, que por padrão é um **min-heap**; para max-heap, passe `Comparator.reverseOrder()`.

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

No trabalho, heaps aparecem em agendadores (a próxima tarefa a executar), em filas com prioridade (casos mais urgentes primeiro) e no algoritmo de Dijkstra (aula 29.12). Um cuidado: `PriorityQueue.remove(objeto)` e `contains` são O(n).

**Por que um heap de tamanho k para os k maiores?** Porque, com um min-heap de k elementos, o topo é o menor dos k maiores vistos até agora: cada novo elemento só entra se for maior que ele. O custo é O(n log k), bem melhor que ordenar tudo (O(n log n)) quando k é pequeno, e a memória é O(k), o que permite processar um fluxo enorme sem guardá-lo inteiro.

**Na prática:** o `PriorityQueue` não é thread-safe e a sua iteração não segue a ordem de prioridade (só o `poll` segue). Para concorrência, existe o `PriorityBlockingQueue`; para tarefas com horário, o `DelayQueue` ou um `ScheduledExecutorService` (aula 3.5).

**Problemas para praticar:** Kth Largest Element in a Stream, Last Stone Weight, K Closest Points to Origin, Kth Largest Element in an Array, Top K Frequent Elements, Task Scheduler, Merge k Sorted Lists, Find Median from Data Stream (difícil).

**Exercício:** resolva os problemas da lista. Depois implemente um agendador de lembretes simples em memória: tarefas com horário, um método que devolve as tarefas vencidas até um instante, com `PriorityQueue` ordenada pelo horário, e testes.

- [ ] Sei usar PriorityQueue como min-heap e max-heap
- [ ] Sei o padrão top k com heap de tamanho k
- [ ] Sei manter a mediana com dois heaps
- [ ] Sei por que o padrão top k usa um heap de tamanho k

---

[← 29.10 Árvores](10-arvores.md) · [← Índice](README.md) · [29.12 Grafos →](12-grafos.md)

# 29.6 Pilhas e filas

Uma **pilha** (LIFO: o último que entra é o primeiro que sai) aparece sempre que há **aninhamento** ou quando é preciso "voltar" ao elemento anterior: parênteses, expressões, desfazer operações, recursão convertida em iteração. Uma **fila** (FIFO) aparece em processamento por ordem de chegada e na busca em largura (aulas 29.10 e 29.12).

Em Java, use **`ArrayDeque`** para as duas: `push`/`pop`/`peek` como pilha, `offer`/`poll`/`peek` como fila. A classe `Stack` é antiga e sincronizada sem necessidade; `LinkedList` é mais lenta.

```java
// Parênteses balanceados
boolean parentesesValidos(String s) {
    Deque<Character> pilha = new ArrayDeque<>();
    Map<Character, Character> abrePara = Map.of(')', '(', ']', '[', '}', '{');
    for (char c : s.toCharArray()) {
        if (c == '(' || c == '[' || c == '{') {
            pilha.push(c);
        } else if (abrePara.containsKey(c)) {
            if (pilha.isEmpty() || pilha.pop() != abrePara.get(c).charValue()) return false;
        }
    }
    return pilha.isEmpty();             // sobrou algo aberto?
}
```

**Pilha monotônica:** uma pilha mantida sempre em ordem crescente ou decrescente. Resolve em O(n) os problemas de "próximo maior" ou "próximo menor" elemento, que na força bruta são O(n²). Cada índice entra e sai da pilha uma única vez.

```java
// Para cada dia, quantos dias até uma temperatura maior (0 se nunca)
int[] diasAteEsquentar(int[] temperaturas) {
    int[] resposta = new int[temperaturas.length];
    Deque<Integer> pilha = new ArrayDeque<>();          // índices ainda sem resposta, temperaturas decrescentes
    for (int i = 0; i < temperaturas.length; i++) {
        while (!pilha.isEmpty() && temperaturas[i] > temperaturas[pilha.peek()]) {
            int j = pilha.pop();
            resposta[j] = i - j;                        // o dia i resolve o dia j
        }
        pilha.push(i);
    }
    return resposta;
}
```

**Deque monotônico:** a mesma ideia com uma fila de duas pontas, para o máximo (ou mínimo) de uma janela deslizante em O(n):

```java
int[] maximoDaJanela(int[] nums, int k) {
    if (k <= 0 || k > nums.length) throw new IllegalArgumentException("k inválido");
    int[] resultado = new int[nums.length - k + 1];
    Deque<Integer> deque = new ArrayDeque<>();          // índices, valores decrescentes da frente para trás
    for (int i = 0; i < nums.length; i++) {
        if (!deque.isEmpty() && deque.peekFirst() <= i - k) deque.pollFirst();      // saiu da janela
        while (!deque.isEmpty() && nums[deque.peekLast()] <= nums[i]) deque.pollLast(); // nunca mais serão máximos
        deque.offerLast(i);
        if (i >= k - 1) resultado[i - k + 1] = nums[deque.peekFirst()];
    }
    return resultado;
}
```

**Largest Rectangle in Histogram** é a mesma ideia com a pilha em ordem **crescente**: quando uma barra menor chega, as maiores da pilha não podem mais se estender, então calculamos o retângulo de cada uma (a largura vai da barra anterior da pilha, exclusive, até a atual, exclusive).

```java
int maiorRetangulo(int[] alturas) {
    Deque<Integer> pilha = new ArrayDeque<>();          // índices, alturas crescentes
    int melhor = 0;
    for (int i = 0; i <= alturas.length; i++) {
        int atual = (i == alturas.length) ? 0 : alturas[i];     // altura 0 no fim esvazia a pilha
        while (!pilha.isEmpty() && alturas[pilha.peek()] >= atual) {
            int altura = alturas[pilha.pop()];
            int esquerda = pilha.isEmpty() ? -1 : pilha.peek();
            melhor = Math.max(melhor, altura * (i - esquerda - 1));
        }
        pilha.push(i);
    }
    return melhor;
}
```

**Projetar uma pilha com mínimo em O(1)** é outro clássico: guarde, junto de cada elemento, o mínimo até aquele ponto.

```java
class PilhaComMinimo {
    private final Deque<int[]> pilha = new ArrayDeque<>();     // {valor, mínimo até aqui}
    void push(int x) { pilha.push(new int[]{x, pilha.isEmpty() ? x : Math.min(x, pilha.peek()[1])}); }
    int pop() { return pilha.pop()[0]; }
    int topo() { return pilha.peek()[0]; }
    int minimo() { return pilha.peek()[1]; }
}
```

**Por que `ArrayDeque` e não `Stack`?** A classe `Stack` é antiga, estende `Vector` (com métodos sincronizados, desnecessariamente lentos) e expõe operações de lista que quebram a ideia de pilha. O `ArrayDeque` é mais rápido e serve como pilha (`push`/`pop`) e como fila (`offer`/`poll`). Ele não aceita `null`, o que costuma ser uma vantagem.

**Por que a pilha monotônica é O(n), se tem um laço dentro de outro?** Porque cada elemento entra na pilha uma vez e sai no máximo uma vez: o total de operações do laço interno, somado ao longo de toda a execução, é no máximo n. É um exemplo de análise amortizada.

**Problemas para praticar.** Núcleo (faça estes): Valid Parentheses, Min Stack, Daily Temperatures, Sliding Window Maximum. Opcionais: Evaluate Reverse Polish Notation, Next Greater Element I, Car Fleet (ordene por posição e aplique a mesma ideia de pilha sobre os tempos de chegada), Largest Rectangle in Histogram (difícil).

**Exercício:** resolva os problemas núcleo. Para o Daily Temperatures, mostre num desenho o estado da pilha a cada passo com a entrada `[73, 74, 75, 71, 69, 72, 76, 73]`.

- [ ] Uso ArrayDeque como pilha e como fila
- [ ] Reconheço problemas de "próximo maior/menor" e uso pilha monotônica
- [ ] Sei projetar uma pilha com mínimo em O(1)
- [ ] Sei explicar por que a pilha monotônica é O(n)

---

[← 29.5 Listas ligadas](05-listas-ligadas.md) · [← Índice](README.md) · [29.7 Busca binária →](07-busca-binaria.md)

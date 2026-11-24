# 29.12 Grafos

Grafos modelam relações: serviços e suas dependências, pessoas e seus contatos, cidades e estradas, ou as células de uma grade. Muitos problemas de entrevista são grafos disfarçados ("ilhas num mapa", "ordem dos cursos"), e reconhecer isso é metade da solução.

Representações:

- **Lista de adjacência** (`Map<Integer, List<Integer>>` ou `List<List<Integer>>`): a mais usada; memória proporcional ao número de arestas.
- **Matriz de adjacência:** rápida para "existe aresta entre a e b?", mas usa O(V²) de memória.
- **Grade implícita:** cada célula é um vértice, ligada às quatro vizinhas.

Os algoritmos essenciais:

| Algoritmo | Para quê | Complexidade |
| --- | --- | --- |
| DFS (busca em profundidade) | Explorar tudo o que é alcançável; componentes conectados; detectar ciclos | O(V + E) |
| BFS (busca em largura) | Menor caminho em grafos **sem peso** | O(V + E) |
| Ordenação topológica | Ordem que respeita dependências; detectar ciclos | O(V + E) |
| Dijkstra | Menor caminho com pesos **não negativos** | O((V + E) log V) |
| Union-Find | Agrupar elementos conectados, dinamicamente | O(α(n)) amortizado por operação (α cresce tão devagar que é praticamente constante) |

```java
// DFS numa grade: contar ilhas ('1' = terra, '0' = água)
int contarIlhas(char[][] grade) {
    int ilhas = 0;
    for (int l = 0; l < grade.length; l++)
        for (int c = 0; c < grade[0].length; c++)
            if (grade[l][c] == '1') { ilhas++; afundar(grade, l, c); }
    return ilhas;
}

// Atenção: este DFS recursivo pode estourar a pilha numa grade grande (com ~10⁵ células conectadas já é arriscado
// na pilha padrão da JVM) e altera a entrada. Pergunte se pode mutar a entrada; senão, use uma matriz 'visitado'.
void afundar(char[][] grade, int l, int c) {
    if (l < 0 || c < 0 || l >= grade.length || c >= grade[0].length || grade[l][c] != '1') return;
    grade[l][c] = '0';                                    // marca como visitado
    afundar(grade, l + 1, c); afundar(grade, l - 1, c);
    afundar(grade, l, c + 1); afundar(grade, l, c - 1);
}

// Versão iterativa (pilha explícita): sem risco de StackOverflowError
void afundarIterativo(char[][] grade, int linha, int coluna) {
    Deque<int[]> pilha = new ArrayDeque<>();
    pilha.push(new int[]{linha, coluna});
    while (!pilha.isEmpty()) {
        int[] p = pilha.pop();
        int l = p[0], c = p[1];
        if (l < 0 || c < 0 || l >= grade.length || c >= grade[0].length || grade[l][c] != '1') continue;
        grade[l][c] = '0';
        pilha.push(new int[]{l + 1, c}); pilha.push(new int[]{l - 1, c});
        pilha.push(new int[]{l, c + 1}); pilha.push(new int[]{l, c - 1});
    }
}

// BFS: menor número de passos de 'origem' até 'destino' num grafo sem pesos
int menorCaminho(Map<Integer, List<Integer>> grafo, int origem, int destino) {
    Deque<Integer> fila = new ArrayDeque<>(List.of(origem));
    Map<Integer, Integer> distancia = new HashMap<>(Map.of(origem, 0));
    while (!fila.isEmpty()) {
        int v = fila.poll();
        if (v == destino) return distancia.get(v);
        for (int vizinho : grafo.getOrDefault(v, List.of())) {
            if (!distancia.containsKey(vizinho)) {         // primeira visita = menor distância
                distancia.put(vizinho, distancia.get(v) + 1);
                fila.offer(vizinho);
            }
        }
    }
    return -1;
}
```

Duas variações de BFS que aparecem muito. **BFS de várias fontes** (Rotting Oranges): enfileire todas as fontes de uma vez, com distância 0, e rode a BFS normalmente; o resultado é a distância até a fonte mais próxima. **Reconstruir o caminho:** guarde, para cada vértice, de quem ele foi descoberto (`pai.put(vizinho, v)`) e, ao chegar ao destino, volte pelos pais até a origem. Memória: a lista de adjacência usa O(V + E), e a fila da BFS ou a pilha do DFS, O(V).

**Detectar ciclos** depende do tipo de grafo. Num grafo **direcionado**, o Kahn (abaixo) já detecta: se sobrarem vértices sem grau zero, há ciclo; no DFS, marque cada vértice com três cores (não visitado, na pilha da recursão atual, concluído) e há ciclo se uma aresta chegar a um vértice "na pilha". Num grafo **não direcionado**, há ciclo quando uma aresta liga dois vértices que já estão no mesmo grupo: é exatamente o `unir(a, b)` do Union-Find devolver `false` (Redundant Connection).

A **ordenação topológica** (algoritmo de Kahn) resolve problemas de dependência, que aparecem muito na vida real: ordem de execução de migrações, de jobs, de deploy de serviços.

```java
// tarefa -> tarefas que dependem dela. Lança exceção se houver dependência circular
List<String> ordemDeExecucao(Map<String, List<String>> dependentes) {
    Map<String, Integer> grauEntrada = new HashMap<>();   // quantas dependências cada tarefa ainda espera
    dependentes.forEach((tarefa, seguintes) -> {
        grauEntrada.putIfAbsent(tarefa, 0);
        for (String s : seguintes) grauEntrada.merge(s, 1, Integer::sum);
    });
    Deque<String> prontas = new ArrayDeque<>();
    grauEntrada.forEach((tarefa, grau) -> { if (grau == 0) prontas.offer(tarefa); });
    List<String> ordem = new ArrayList<>();
    while (!prontas.isEmpty()) {
        String tarefa = prontas.poll();
        ordem.add(tarefa);
        for (String s : dependentes.getOrDefault(tarefa, List.of()))
            if (grauEntrada.merge(s, -1, Integer::sum) == 0) prontas.offer(s);   // todas as dependências atendidas
    }
    if (ordem.size() != grauEntrada.size()) throw new IllegalStateException("dependência circular");
    return ordem;
}
```

**Dijkstra** encontra os menores caminhos com pesos não negativos, usando um heap para sempre expandir o vértice mais próximo ainda não finalizado:

```java
record Aresta(int destino, int peso) {}

int[] menoresDistancias(List<List<Aresta>> grafo, int origem) {
    int[] dist = new int[grafo.size()];
    Arrays.fill(dist, Integer.MAX_VALUE);
    dist[origem] = 0;
    PriorityQueue<int[]> heap = new PriorityQueue<>(Comparator.comparingInt(e -> e[1]));   // {vértice, distância}
    heap.offer(new int[]{origem, 0});
    while (!heap.isEmpty()) {
        int[] atual = heap.poll();
        int v = atual[0];
        if (atual[1] > dist[v]) continue;                 // entrada desatualizada: já achamos caminho melhor
        for (Aresta a : grafo.get(v)) {
            int nova = dist[v] + a.peso();
            if (nova < dist[a.destino()]) {
                dist[a.destino()] = nova;
                heap.offer(new int[]{a.destino(), nova});
            }
        }
    }
    return dist;
}
```

**Union-Find** (conjuntos disjuntos) mantém grupos de elementos conectados e responde "estes dois estão no mesmo grupo?" quase em O(1). Uma aplicação real: identificar cadastros duplicados de devedores (registros que compartilham e-mail, telefone ou IBAN pertencem à mesma pessoa, mesmo indiretamente).

```java
class UniaoBusca {
    private final int[] pai, tamanho;

    UniaoBusca(int n) {
        pai = new int[n]; tamanho = new int[n];
        for (int i = 0; i < n; i++) { pai[i] = i; tamanho[i] = 1; }
    }

    int raiz(int x) {
        while (pai[x] != x) {
            pai[x] = pai[pai[x]];                         // path halving (variante da compressão de caminho): achata a árvore
            x = pai[x];
        }
        return x;
    }

    boolean unir(int a, int b) {
        int ra = raiz(a), rb = raiz(b);
        if (ra == rb) return false;                       // já estavam no mesmo grupo
        if (tamanho[ra] < tamanho[rb]) { int t = ra; ra = rb; rb = t; }
        pai[rb] = ra;                                     // o menor grupo vai para baixo do maior
        tamanho[ra] += tamanho[rb];
        return true;
    }
}
```

**DFS ou BFS?** BFS quando a pergunta é sobre a **menor distância** em número de passos (num grafo sem pesos), porque ela visita os vértices em ordem de distância. DFS quando a pergunta é sobre explorar tudo, detectar ciclos ou percorrer componentes; é mais simples de escrever recursivamente. Para "contar ilhas", as duas funcionam.

**Por que o Dijkstra não funciona com pesos negativos?** Porque ele assume que, quando um vértice sai do heap, a distância dele é definitiva; com uma aresta negativa, um caminho mais longo poderia chegar depois com custo menor. Para pesos negativos, existe o Bellman-Ford (O(V·E), que também detecta ciclos negativos). Outros nomes que vale reconhecer, sem implementar: **Floyd-Warshall** (menor caminho entre todos os pares, O(V³)), **0-1 BFS** (pesos só 0 ou 1, com um deque) e **árvore geradora mínima** (conectar todos os vértices com o menor custo total: Kruskal, que é ordenar as arestas e usar o `UniaoBusca` acima para ignorar as que fecham ciclo, ou Prim, que usa um heap como o Dijkstra).

**Problemas para praticar.** Núcleo (faça estes): Number of Islands, Rotting Oranges, Course Schedule II, Redundant Connection, Network Delay Time. Opcionais: Max Area of Island, Clone Graph (DFS com um `Map` do vértice original para a cópia), Pacific Atlantic Water Flow, Course Schedule, Number of Connected Components in an Undirected Graph, Word Ladder (difícil). Este é o tópico mais denso do plano: reserve o tempo previsto na aula 29.17.

**Exercício:** resolva os problemas núcleo. Depois implemente a deduplicação de devedores com Union-Find: dada uma lista de cadastros (id, e-mail, telefone), agrupe os que compartilham qualquer contato, direta ou indiretamente, com testes para cadeias como A-B por e-mail e B-C por telefone.

- [ ] Sei representar grafos e reconhecer problemas que são grafos disfarçados
- [ ] Sei implementar DFS, BFS e ordenação topológica
- [ ] Sei detectar ciclos em grafos direcionados e não direcionados
- [ ] Sei quando usar Dijkstra e Union-Find, e que existem Bellman-Ford, Floyd-Warshall e árvore geradora mínima
- [ ] Sei escolher entre BFS e DFS pela pergunta do problema

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-01 — Duplicate debtor detection](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-01-duplicate-debtor-detection.md)

---

[← 29.11 Heaps e filas de prioridade](11-heaps-e-filas-de-prioridade.md) · [← Índice](README.md) · [29.13 Programação dinâmica →](13-programacao-dinamica.md)

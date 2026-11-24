# 29.10 Árvores

Uma árvore binária é formada por nós com até dois filhos. Quase todo problema de árvore se resolve com **recursão**: a resposta para um nó é calculada a partir das respostas dos filhos. Os percursos básicos:

| Percurso | Ordem | Uso típico |
| --- | --- | --- |
| Pré-ordem (DFS) | nó, esquerda, direita | Copiar ou serializar a árvore |
| Em ordem (DFS) | esquerda, nó, direita | Numa árvore de busca, visita os valores em ordem crescente |
| Pós-ordem (DFS) | esquerda, direita, nó | Calcular algo que depende dos filhos (altura, tamanho) |
| Por nível (BFS) | nível por nível, com uma fila | Menor profundidade, visão lateral, nós por nível |

```java
class NoArvore {
    int valor;
    NoArvore esq, dir;
    NoArvore(int valor) { this.valor = valor; }
}

// Altura: pós-ordem, a resposta vem dos filhos. Tempo O(n); espaço de pilha O(h), com h a altura
// (O(n) numa árvore degenerada, que é só uma lista). Todos os percursos abaixo são O(n) de tempo.
int altura(NoArvore no) {
    if (no == null) return 0;
    return 1 + Math.max(altura(no.esq), altura(no.dir));
}

// Percurso por nível com fila
List<List<Integer>> porNivel(NoArvore raiz) {
    List<List<Integer>> niveis = new ArrayList<>();
    if (raiz == null) return niveis;
    Deque<NoArvore> fila = new ArrayDeque<>();
    fila.offer(raiz);
    while (!fila.isEmpty()) {
        int tamanhoDoNivel = fila.size();               // quantos nós pertencem a este nível
        List<Integer> nivel = new ArrayList<>();
        for (int i = 0; i < tamanhoDoNivel; i++) {
            NoArvore no = fila.poll();
            nivel.add(no.valor);
            if (no.esq != null) fila.offer(no.esq);
            if (no.dir != null) fila.offer(no.dir);
        }
        niveis.add(nivel);
    }
    return niveis;
}
```

O percurso **em ordem iterativo**, com uma pilha explícita, é o molde para o iterador de BST e para Kth Smallest Element in a BST (basta parar no k-ésimo):

```java
List<Integer> emOrdemIterativo(NoArvore raiz) {
    List<Integer> valores = new ArrayList<>();
    Deque<NoArvore> pilha = new ArrayDeque<>();
    NoArvore atual = raiz;
    while (atual != null || !pilha.isEmpty()) {
        while (atual != null) { pilha.push(atual); atual = atual.esq; }   // desce o máximo possível à esquerda
        atual = pilha.pop();
        valores.add(atual.valor);                                         // visita
        atual = atual.dir;                                                // depois vai para a direita
    }
    return valores;
}
```

Uma **árvore binária de busca** (BST) tem todos os valores da subárvore esquerda menores que o nó, e todos os da direita maiores. Buscar, inserir e remover custam O(altura): O(log n) se a árvore estiver balanceada, O(n) no pior caso. O `TreeMap` e o `TreeSet` do Java são árvores rubro-negras, que se mantêm balanceadas sozinhas (AVL é outra árvore balanceada; implementá-las raramente é pedido). A remoção numa BST tem três casos: folha (só remove), um filho (o filho ocupa o lugar) e dois filhos (troca pelo sucessor em ordem e remove este). **Por que os bancos de dados usam B-tree e não uma BST?** Uma B-tree tem centenas de filhos por nó, e cada nó é uma página de disco: com poucos níveis (3 ou 4 para milhões de linhas), uma busca lê poucas páginas, enquanto uma BST binária teria dezenas de níveis, cada um um acesso ao disco (aula 7.2).

Um erro clássico é validar uma BST comparando cada nó só com os filhos diretos. A regra vale para a **subárvore inteira**, então é preciso propagar os limites:

```java
// Errado: aceita uma árvore com 5 na raiz, 3 à esquerda e 7 como filho direito do 3 (7 > 5!)
// Certo: cada nó precisa estar entre um mínimo e um máximo herdados dos ancestrais
boolean ehBstValida(NoArvore no, long minimo, long maximo) {
    if (no == null) return true;
    if (no.valor <= minimo || no.valor >= maximo) return false;
    return ehBstValida(no.esq, minimo, no.valor) && ehBstValida(no.dir, no.valor, maximo);
}
// Chamada: ehBstValida(raiz, Long.MIN_VALUE, Long.MAX_VALUE)  (long: evita problemas com Integer.MIN_VALUE)

// Menor ancestral comum de dois nós numa árvore binária qualquer
NoArvore ancestralComum(NoArvore no, NoArvore p, NoArvore q) {
    if (no == null || no == p || no == q) return no;
    NoArvore esq = ancestralComum(no.esq, p, q);
    NoArvore dir = ancestralComum(no.dir, p, q);
    if (esq != null && dir != null) return no;          // um de cada lado: este é o ancestral
    return esq != null ? esq : dir;
}
```

Uma técnica útil para problemas mais difíceis é a função recursiva **devolver uma informação e atualizar outra**: no "diâmetro da árvore", cada chamada devolve a altura da subárvore e, ao mesmo tempo, atualiza o maior diâmetro encontrado (a soma das alturas esquerda e direita).

**Por que validar uma BST só comparando cada nó com os filhos está errado?** Porque a propriedade vale para a subárvore inteira: todos os nós à esquerda precisam ser menores que o nó, não só o filho imediato. Um nó neto pode estar do lado certo do pai e do lado errado do avô. A solução é passar um intervalo permitido (mínimo e máximo) na recursão, ou verificar que o percurso em ordem é crescente.

**Problemas para praticar.** Núcleo (faça estes): Maximum Depth of Binary Tree, Invert Binary Tree, Diameter of Binary Tree, Binary Tree Level Order Traversal, Validate Binary Search Tree, Kth Smallest Element in a BST, Lowest Common Ancestor of a Binary Tree. Opcionais: Same Tree, Subtree of Another Tree, Balanced Binary Tree, Binary Tree Right Side View, Construct Binary Tree from Preorder and Inorder Traversal, Serialize and Deserialize Binary Tree (difícil).

**Exercício:** resolva os problemas núcleo. Implemente os três percursos em profundidade de forma recursiva; depois o em ordem iterativo (acima) e o pré-ordem iterativo (empilhe o filho direito antes do esquerdo), e compare.

- [ ] Sei os quatro percursos e quando usar cada um
- [ ] Sei as propriedades de uma BST, validar uma corretamente e por que bancos usam B-tree
- [ ] Sei resolver problemas de árvore com recursão que combina os resultados dos filhos
- [ ] Sei por que validar uma BST exige um intervalo, e não só os filhos

---

[← 29.9 Recursão e backtracking](09-recursao-e-backtracking.md) · [← Índice](README.md) · [29.11 Heaps e filas de prioridade →](11-heaps-e-filas-de-prioridade.md)

# 29.9 Recursão e backtracking

Uma função recursiva resolve um problema chamando a si mesma para versões menores dele. Toda recursão precisa de duas coisas: um **caso base** (onde ela para) e um **passo** que se aproxima do caso base. Para pensar sobre ela, confie que a chamada recursiva resolve corretamente o subproblema, e concentre-se em como combinar o resultado.

Cuidados: cada chamada ocupa um frame na pilha; recursões com profundidade de dezenas de milhares podem causar `StackOverflowError` (tópico 2). Nesses casos, converta para iteração com uma pilha explícita. E recursões que recalculam os mesmos subproblemas explodem exponencialmente, o que a programação dinâmica resolve (aula 29.13).

**Backtracking** é recursão para explorar **todas as combinações** possíveis: subconjuntos, permutações, combinações que somam um valor, preencher um tabuleiro. O modelo é sempre o mesmo: **escolher, explorar, desfazer**.

```java
// Todos os subconjuntos: [1,2,3] -> [], [1], [1,2], [1,2,3], [1,3], [2], [2,3], [3]
// Tempo O(n · 2ⁿ): são 2ⁿ subconjuntos e copiar cada um custa até n
List<List<Integer>> subconjuntos(int[] nums) {
    List<List<Integer>> resultado = new ArrayList<>();
    gerarSubconjuntos(nums, 0, new ArrayList<>(), resultado);
    return resultado;
}

void gerarSubconjuntos(int[] nums, int inicio, List<Integer> atual, List<List<Integer>> resultado) {
    resultado.add(new ArrayList<>(atual));               // cópia: 'atual' continua mudando
    for (int i = inicio; i < nums.length; i++) {
        atual.add(nums[i]);                              // escolher
        gerarSubconjuntos(nums, i + 1, atual, resultado); // explorar
        atual.removeLast();                              // desfazer
    }
}

// Todas as permutações. Tempo O(n · n!)
void permutar(int[] nums, boolean[] usado, List<Integer> atual, List<List<Integer>> resultado) {
    if (atual.size() == nums.length) { resultado.add(new ArrayList<>(atual)); return; }
    for (int i = 0; i < nums.length; i++) {
        if (usado[i]) continue;
        usado[i] = true;  atual.add(nums[i]);
        permutar(nums, usado, atual, resultado);
        usado[i] = false; atual.removeLast();
    }
}
```

A **poda** corta caminhos que não podem levar a uma resposta, e faz enorme diferença na prática. Um exemplo próximo do domínio de cobrança: quais combinações de valores de parcela (podendo repetir) somam exatamente o valor de um acordo?

```java
List<List<Integer>> combinacoes(int[] valores, int alvo) {
    int[] ordenados = valores.clone();                    // não altera o array do chamador
    Arrays.sort(ordenados);                               // ordenar permite podar
    List<List<Integer>> resultado = new ArrayList<>();
    buscarCombinacoes(ordenados, alvo, 0, new ArrayList<>(), resultado);
    return resultado;
}

void buscarCombinacoes(int[] valores, int restante, int inicio, List<Integer> atual, List<List<Integer>> resultado) {
    if (restante == 0) { resultado.add(new ArrayList<>(atual)); return; }
    for (int i = inicio; i < valores.length; i++) {
        if (valores[i] > restante) break;                 // poda: os próximos são maiores, também não cabem
        atual.add(valores[i]);
        buscarCombinacoes(valores, restante - valores[i], i, atual, resultado);   // i, não i + 1: pode repetir
        atual.removeLast();
    }
}
```

A complexidade do backtracking é exponencial (2ⁿ subconjuntos, n! permutações); no das combinações, ela é limitada pela profundidade (até `alvo` dividido pelo menor valor) elevada à ramificação (até n opções por nível), e a poda só reduz o caso médio. Por isso ele só aparece com entradas pequenas (aula 29.2: n! até cerca de 10, 2ⁿ até cerca de 20). Na entrevista, diga isso explicitamente.

Duas observações. Para entradas **com valores repetidos** (Subsets II), ordene antes e, no começo do corpo do laço, pule o valor igual ao anterior no mesmo nível: `if (i > inicio && nums[i] == nums[i - 1]) continue;`. E, quando a mesma sub-resposta é recalculada por ramos diferentes (como no Fibonacci recursivo), guarde os resultados num `Map` ou array (**memoização**): é a ponte para a programação dinâmica da aula 29.13. Nota de versão: `removeLast()` em `List` exige Java 21+; em ambientes mais antigos use `atual.remove(atual.size() - 1)`.

**E o estouro de pilha?** Cada chamada recursiva ocupa um quadro na pilha da thread; com profundidade de dezenas de milhares (uma lista ligada longa, um grafo profundo), o Java lança `StackOverflowError`. Em backtracking, a profundidade costuma ser pequena (o tamanho da entrada, que é pequena), mas em DFS sobre grafos grandes vale saber converter para uma versão iterativa com uma pilha explícita.

**Por que "desfazer" a escolha?** Porque a mesma estrutura (a lista com a combinação atual) é reaproveitada por todos os ramos da busca. Se a escolha não for desfeita ao voltar, o ramo seguinte começa com lixo do anterior. E, ao guardar uma resposta, guarde uma **cópia** (`new ArrayList<>(atual)`), senão todas as respostas apontam para a mesma lista.

**Problemas para praticar.** Núcleo (faça estes): Subsets, Subsets II, Permutations, Combination Sum, Word Search, Generate Parentheses. Opcionais: Combination Sum II, Letter Combinations of a Phone Number, Palindrome Partitioning, N-Queens (difícil).

**Exercício:** resolva os problemas núcleo. Para o Subsets II, explique por escrito como evitar subconjuntos repetidos (ordenar e pular valores iguais no mesmo nível). Desenhe a árvore de recursão do Combination Sum para `valores = [2, 3, 5]` e `alvo = 8`, marcando onde a poda acontece.

- [ ] Sei escrever recursões com caso base e passo claros
- [ ] Uso o modelo escolher, explorar, desfazer
- [ ] Sei podar a busca e estimar a complexidade do backtracking
- [ ] Guardo cópias das respostas no backtracking e sei quando a recursão pode estourar a pilha

**Versões verificadas em nov/2026:** Java 25 (`List.removeLast()` desde o Java 21)

---

[← 29.8 Ordenação](08-ordenacao.md) · [← Índice](README.md) · [29.10 Árvores →](10-arvores.md)

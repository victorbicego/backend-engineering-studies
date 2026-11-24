# 29.13 Programação dinâmica

Programação dinâmica (DP) é o tema que mais assusta, mas segue um roteiro previsível. Ela se aplica quando o problema tem duas propriedades:

- **Subproblemas sobrepostos:** a solução ingênua recalcula os mesmos subproblemas muitas vezes.
- **Subestrutura ótima:** a resposta ótima pode ser montada a partir das respostas ótimas de subproblemas.

Sinais típicos no enunciado: "de quantas formas", "o mínimo ou o máximo", "é possível", sobre sequências ou escolhas que se acumulam.

O exemplo mais simples mostra a ideia toda. Quantas formas existem de subir uma escada de n degraus, subindo 1 ou 2 por vez?

```java
// 1. Recursão ingênua: exponencial (limite superior O(2ⁿ); exato, Θ(φⁿ) com φ ≈ 1,618), recalcula formas(n-2) várias vezes
long formas(int n) {
    if (n <= 1) return 1;
    return formas(n - 1) + formas(n - 2);
}

// 2. Top-down com memoização: guarda cada resultado na primeira vez. O(n)
long formasMemo(int n, long[] memo) {
    if (n <= 1) return 1;
    if (memo[n] != 0) return memo[n];
    return memo[n] = formasMemo(n - 1, memo) + formasMemo(n - 2, memo);
}

// 3. Bottom-up: preenche do menor para o maior. O(n) tempo; aqui, O(1) espaço
long formasIterativo(int n) {
    long anterior = 1, atual = 1;                       // formas(0), formas(1)
    for (int i = 2; i <= n; i++) {
        long proximo = atual + anterior;
        anterior = atual;
        atual = proximo;
    }
    return atual;
}
```

Um cuidado: `formas` devolve `long`, e a sequência de Fibonacci estoura o `long` silenciosamente a partir de n = 93 (use `BigInteger` ou o enunciado dá um módulo). Outro: ao memoizar com `HashMap`, não chame `computeIfAbsent` com uma função que, recursivamente, altera o mesmo mapa: no Java 9+ isso lança `ConcurrentModificationException`; faça `get`, calcule e depois `put`, ou use um array.

O roteiro para qualquer problema de DP:

1. **Defina o estado** em palavras, com precisão: "`dp[v]` é o menor número de moedas para formar o valor v".
2. **Escreva a transição:** como `dp[v]` depende de estados menores.
3. **Defina os casos base.**
4. **Escolha a ordem de cálculo** (bottom-up) ou use memoização (top-down).
5. **Onde está a resposta** (`dp[n]`, o máximo de `dp`, etc.).
6. **Otimize o espaço**, se a transição só usa as últimas linhas ou posições.

```java
// Troco: menor número de moedas para formar o valor (-1 se impossível)
// Tempo O(valor · moedas.length), espaço O(valor)
int menorNumeroDeMoedas(int[] moedas, int valor) {
    int[] dp = new int[valor + 1];                      // dp[v] = menor número de moedas para v
    Arrays.fill(dp, Integer.MAX_VALUE);
    dp[0] = 0;
    for (int v = 1; v <= valor; v++)
        for (int m : moedas)
            if (m <= v && dp[v - m] != Integer.MAX_VALUE)
                dp[v] = Math.min(dp[v], dp[v - m] + 1);
    return dp[valor] == Integer.MAX_VALUE ? -1 : dp[valor];
}

// Maior subsequência comum entre duas strings (base do diff e de comparação de textos)
// Tempo e espaço O(m · n). Como dp[i] só olha a linha i - 1, dá para guardar só duas linhas: espaço O(min(m, n))
int maiorSubsequenciaComum(String a, String b) {
    int[][] dp = new int[a.length() + 1][b.length() + 1];   // dp[i][j]: prefixos a[0..i) e b[0..j)
    for (int i = 1; i <= a.length(); i++)
        for (int j = 1; j <= b.length(); j++)
            dp[i][j] = a.charAt(i - 1) == b.charAt(j - 1)
                ? dp[i - 1][j - 1] + 1                       // mesmo caractere: estende a subsequência
                : Math.max(dp[i - 1][j], dp[i][j - 1]);      // senão, descarta um dos dois
    return dp[a.length()][b.length()];
}
```

Atenção à **ordem dos laços** quando a pergunta muda de "menor número" para "de quantas formas" (Coin Change II). Com as **moedas por fora** e os valores por dentro, cada conjunto de moedas é contado uma vez (combinações: 1+2 e 2+1 são a mesma); com os **valores por fora** e as moedas por dentro, conta-se cada ordem (permutações, o Combination Sum IV):

```java
// Combinações de moedas que formam o valor (ordem não importa)
int combinacoesDeMoedas(int[] moedas, int valor) {
    int[] dp = new int[valor + 1];
    dp[0] = 1;                                          // uma forma de formar 0: nenhuma moeda
    for (int m : moedas)
        for (int v = m; v <= valor; v++) dp[v] += dp[v - m];
    return dp[valor];
}
```

Os exemplos devolvem só o **valor** da resposta. Para reconstruir a solução (quais moedas), guarde junto de cada estado a escolha que o produziu (por exemplo, `escolha[v] = m`) e, no final, volte de `dp[valor]` seguindo `v -= escolha[v]`. E a maior subsequência crescente (LIS) tem a DP O(n²) usual (`dp[i]` = tamanho da maior terminando em i) e uma versão O(n log n) que guarda, para cada tamanho, o menor valor final possível e usa o `limiteInferior` da aula 29.7 para achar onde encaixar cada número.

A **mochila 0/1** é a família de "escolher itens com custo e valor, sem passar de um limite". No domínio de cobrança: escolher quais dívidas incluir numa campanha de cartas, com um orçamento fixo, maximizando o valor esperado de recuperação.

```java
int melhorCampanha(int[] custo, int[] retornoEsperado, int orcamento) {
    int[] dp = new int[orcamento + 1];                  // dp[c] = melhor retorno usando até c de orçamento
    for (int i = 0; i < custo.length; i++)
        for (int c = orcamento; c >= custo[i]; c--)     // de trás para frente: cada dívida entra no máximo uma vez
            dp[c] = Math.max(dp[c], dp[c - custo[i]] + retornoEsperado[i]);
    return dp[orcamento];
}
```

Se o laço interno fosse de frente para trás, cada item poderia ser usado várias vezes (a "mochila ilimitada", que é exatamente o problema do troco). Entender esse detalhe mostra domínio do assunto na entrevista.

Famílias de DP para reconhecer: **sequência linear** (escada, House Robber, maior subsequência crescente), **duas sequências** (LCS, distância de edição), **mochila** (Partition Equal Subset Sum, troco), **grade** (caminhos únicos, menor soma de caminho) e **intervalos** (problemas mais difíceis, raros em entrevistas de sênior backend).

**Como reconhecer programação dinâmica?** Dois sinais: o problema pede uma contagem ("de quantas formas") ou um ótimo ("mínimo", "máximo"), e a solução pode ser montada a partir de soluções de subproblemas menores que se repetem. Se uma recursão simples recalcula as mesmas entradas muitas vezes, guardar os resultados (memoização) já é programação dinâmica.

**De cima para baixo ou de baixo para cima?** A memoização (de cima para baixo) é mais fácil de escrever a partir da recursão e calcula só os estados necessários; a tabela (de baixo para cima) evita a pilha da recursão e permite reduzir a memória, guardando só as últimas linhas. Numa entrevista, começar pela memoização e depois converter é um caminho seguro.

**Problemas para praticar.** Núcleo (faça estes): Climbing Stairs, House Robber, Coin Change, Coin Change II, Longest Increasing Subsequence, Longest Common Subsequence, Partition Equal Subset Sum. Opcionais: Min Cost Climbing Stairs, House Robber II, Word Break, Unique Paths, Decode Ways, Edit Distance (difícil).

**Exercício:** resolva os problemas núcleo seguindo os seis passos por escrito antes de codificar. Para três deles, implemente as três versões (recursiva, memoizada e bottom-up) e meça o tempo com entradas crescentes.

- [ ] Reconheço problemas de programação dinâmica pelo enunciado
- [ ] Sigo o roteiro: estado, transição, casos base, ordem, resposta
- [ ] Sei a diferença entre a mochila 0/1 e a ilimitada
- [ ] Sei converter uma recursão com memoização numa tabela
- [ ] Sei a complexidade de cada DP e como a ordem dos laços separa combinações de permutações

---

[← 29.12 Grafos](12-grafos.md) · [← Índice](README.md) · [29.14 Algoritmos gulosos →](14-algoritmos-gulosos.md)

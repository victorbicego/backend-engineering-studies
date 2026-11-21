# 29.3 Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo

Metade dos problemas de entrevista envolve arrays ou strings, e três padrões resolvem a maioria deles, quase sempre transformando uma força bruta O(n²) em O(n).

**Dois ponteiros.** Dois índices que andam pelo array, normalmente um de cada ponta (em arrays ordenados) ou um mais rápido que o outro (para modificar no lugar). Sinal típico: array **ordenado** e uma condição sobre **pares**.

```java
// Existe um par que soma o alvo num array ORDENADO? O(n) tempo, O(1) espaço
boolean temParComSoma(int[] ordenado, int alvo) {
    int i = 0, j = ordenado.length - 1;
    while (i < j) {
        int soma = ordenado[i] + ordenado[j];
        if (soma == alvo) return true;
        if (soma < alvo) i++;          // precisa de mais: avança o menor
        else j--;                      // precisa de menos: recua o maior
    }
    return false;
}

// Remove duplicatas de um array ordenado, no lugar; devolve o novo tamanho
int removerDuplicatas(int[] ordenado) {
    if (ordenado.length == 0) return 0;
    int escrita = 1;                   // ponteiro lento: onde escrever o próximo valor único
    for (int leitura = 1; leitura < ordenado.length; leitura++) {
        if (ordenado[leitura] != ordenado[escrita - 1]) ordenado[escrita++] = ordenado[leitura];
    }
    return escrita;
}
```

**Janela deslizante.** Para problemas sobre um **trecho contíguo** (subarray ou substring) que satisfaz uma condição: a janela cresce pela direita e encolhe pela esquerda quando a condição é violada. Cada elemento entra e sai no máximo uma vez: O(n).

```java
// Maior substring sem caracteres repetidos
int maiorSemRepeticao(String s) {
    Map<Character, Integer> ultimaPosicao = new HashMap<>();
    int inicio = 0, melhor = 0;
    for (int fim = 0; fim < s.length(); fim++) {
        char c = s.charAt(fim);
        Integer anterior = ultimaPosicao.get(c);
        if (anterior != null && anterior >= inicio) inicio = anterior + 1;   // pula a repetição
        ultimaPosicao.put(c, fim);
        melhor = Math.max(melhor, fim - inicio + 1);
    }
    return melhor;
}

// Janela de tamanho fixo: maior soma de k dias consecutivos de pagamentos
long maiorSomaDeKDias(int[] pagamentosPorDia, int k) {
    long soma = 0;
    for (int i = 0; i < k; i++) soma += pagamentosPorDia[i];
    long melhor = soma;
    for (int i = k; i < pagamentosPorDia.length; i++) {
        soma += pagamentosPorDia[i] - pagamentosPorDia[i - k];   // entra um, sai outro
        melhor = Math.max(melhor, soma);
    }
    return melhor;
}
```

**Somas de prefixo.** `prefixo[i]` guarda a soma dos i primeiros elementos; a soma de qualquer intervalo vira uma subtração O(1). Combinado com um `HashMap`, resolve "quantos subarrays têm soma k", inclusive com números negativos (onde a janela deslizante não funciona).

```java
// Soma do intervalo [i, j] em O(1), depois de O(n) de preparação
long[] prefixo = new long[nums.length + 1];
for (int i = 0; i < nums.length; i++) prefixo[i + 1] = prefixo[i] + nums[i];
long somaIntervalo = prefixo[j + 1] - prefixo[i];

// Quantos subarrays contíguos somam exatamente k? O(n)
int subarraysComSoma(int[] nums, int k) {
    Map<Integer, Integer> contagemPrefixos = new HashMap<>();
    contagemPrefixos.put(0, 1);                        // prefixo vazio
    int soma = 0, total = 0;
    for (int x : nums) {
        soma += x;
        total += contagemPrefixos.getOrDefault(soma - k, 0);   // prefixos anteriores que fecham k
        contagemPrefixos.merge(soma, 1, Integer::sum);
    }
    return total;
}
```

Dicas de Java para strings: `s.toCharArray()` para percorrer e modificar; `int[26]` para contar letras minúsculas (`contagem[c - 'a']++`), mais rápido que um `HashMap`; `StringBuilder` para montar resultados; `Character.isLetterOrDigit` e `Character.toLowerCase` para normalizar.

**Como saber qual dos três usar?** Dois ponteiros, quando há ordem (array ordenado, ou comparar as duas pontas) e a decisão de mover um ponteiro é óbvia a cada passo. Janela deslizante, quando o enunciado fala em trecho **contíguo** e a condição é "monótona" (aumentar a janela só piora ou só melhora a condição). Somas de prefixo, quando são pedidas somas de intervalos, especialmente com números negativos, que quebram a lógica da janela (aumentar a janela pode diminuir a soma).

**Problemas para praticar:** Valid Palindrome, Two Sum II, 3Sum, Container With Most Water, Best Time to Buy and Sell Stock, Longest Substring Without Repeating Characters, Longest Repeating Character Replacement, Minimum Window Substring, Product of Array Except Self, Subarray Sum Equals K.

**Exercício:** resolva os dez problemas da lista. Para cada um, anote qual padrão usou, a complexidade da força bruta e a da sua solução. Para o 3Sum, explique por escrito como evitar trios repetidos.

- [ ] Reconheço quando usar dois ponteiros
- [ ] Sei implementar janelas de tamanho fixo e variável
- [ ] Sei usar somas de prefixo com HashMap
- [ ] Sei escolher entre dois ponteiros, janela deslizante e somas de prefixo

---

[← 29.2 Complexidade e as coleções do Java](02-complexidade-e-as-colecoes-do-java.md) · [← Índice](README.md) · [29.4 Hashing →](04-hashing.md)

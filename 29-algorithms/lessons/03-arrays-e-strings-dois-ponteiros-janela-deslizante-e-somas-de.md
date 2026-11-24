# 29.3 Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo

Metade dos problemas de entrevista envolve arrays ou strings, e três padrões resolvem a maioria deles, quase sempre transformando uma força bruta O(n²) ou O(n³) em O(n) (ou em O(n²), no caso do 3Sum, que ordena antes).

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

// 3Sum: todos os trios distintos que somam zero. Ordena, fixa o i e usa dois ponteiros: O(n²)
List<List<Integer>> tresSomas(int[] nums) {
    int[] a = nums.clone();
    Arrays.sort(a);
    List<List<Integer>> trios = new ArrayList<>();
    for (int i = 0; i < a.length - 2; i++) {
        if (i > 0 && a[i] == a[i - 1]) continue;           // pula o mesmo valor fixo: evita trios repetidos
        int j = i + 1, k = a.length - 1;
        while (j < k) {
            int soma = a[i] + a[j] + a[k];
            if (soma < 0) j++;
            else if (soma > 0) k--;
            else {
                trios.add(List.of(a[i], a[j], a[k]));
                j++; k--;
                while (j < k && a[j] == a[j - 1]) j++;      // pula o mesmo valor no ponteiro esquerdo
            }
        }
    }
    return trios;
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

// Molde da janela de tamanho variável: expande à direita; enquanto a janela for inválida, encolhe à esquerda.
// Aqui: maior trecho com no máximo k caracteres diferentes. O(n)
int maiorComNoMaximoKDistintos(String s, int k) {
    Map<Character, Integer> contagem = new HashMap<>();
    int inicio = 0, melhor = 0;
    for (int fim = 0; fim < s.length(); fim++) {
        contagem.merge(s.charAt(fim), 1, Integer::sum);                   // expande
        while (contagem.size() > k) {                                      // inválida: encolhe
            char saiu = s.charAt(inicio++);
            if (contagem.merge(saiu, -1, Integer::sum) == 0) contagem.remove(saiu);
        }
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
    Map<Long, Integer> contagemPrefixos = new HashMap<>();
    contagemPrefixos.put(0L, 1);                       // prefixo vazio
    long soma = 0;                                     // long: evita estouro silencioso em somas grandes
    int total = 0;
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

**Problemas para praticar.** Núcleo (faça estes): Two Sum II, 3Sum, Longest Substring Without Repeating Characters, Longest Repeating Character Replacement, Subarray Sum Equals K. Opcionais: Valid Palindrome, Container With Most Water, Minimum Window Substring, Product of Array Except Self. (Best Time to Buy and Sell Stock fica na aula 29.14.) Longest Repeating Character Replacement e Minimum Window Substring usam o molde da janela variável acima, com contagens de letras.

**Exercício:** resolva os problemas núcleo (e os opcionais, se o cronograma da aula 29.17 permitir). Para cada um, anote qual padrão usou, a complexidade da força bruta e a da sua solução. Para o 3Sum, explique por escrito por que ordenar e pular valores iguais evita trios repetidos.

- [ ] Reconheço quando usar dois ponteiros
- [ ] Sei implementar janelas de tamanho fixo e variável
- [ ] Sei usar somas de prefixo com HashMap
- [ ] Sei escolher entre dois ponteiros, janela deslizante e somas de prefixo

---

[← 29.2 Complexidade e as coleções do Java](02-complexidade-e-as-colecoes-do-java.md) · [← Índice](README.md) · [29.4 Hashing →](04-hashing.md)

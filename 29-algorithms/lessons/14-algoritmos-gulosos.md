# 29.14 Algoritmos gulosos

Um algoritmo **guloso** faz, a cada passo, a escolha que parece melhor naquele momento, sem voltar atrás. Quando funciona, é simples e rápido (normalmente O(n) ou O(n log n), com uma ordenação). O difícil é saber **quando** funciona: a escolha local precisa levar à melhor resposta global.

O exemplo clássico de que o guloso pode falhar é o troco. Com moedas de 1, 3 e 4, para formar 6, o guloso pega a maior moeda possível (4 + 1 + 1 = 3 moedas), mas a melhor resposta é 3 + 3 = 2 moedas. Por isso o troco da aula anterior usa DP. Uma boa prática na entrevista: antes de confiar num guloso, tente um contraexemplo pequeno.

Uma forma de convencer-se de que o guloso está certo é o **argumento da troca**: se uma solução ótima fizesse uma escolha diferente da gulosa, daria para trocá-la pela gulosa sem piorar o resultado.

```java
// Quantos intervalos (por exemplo, janelas de contato com devedores) cabem sem sobreposição?
// Guloso correto: escolher sempre o que TERMINA primeiro, deixando mais espaço para os seguintes
int maximoSemSobreposicao(List<Intervalo> intervalos) {
    var ordenados = new ArrayList<>(intervalos);
    ordenados.sort(Comparator.comparingInt(Intervalo::fim));
    int quantidade = 0, fimAtual = Integer.MIN_VALUE;
    for (var i : ordenados) {
        if (i.inicio() >= fimAtual) { quantidade++; fimAtual = i.fim(); }
    }
    return quantidade;
}
// (Ordenar pelo início, ou pelo menor tamanho, NÃO funciona; tente achar os contraexemplos.)

// Jump Game: cada posição diz quantos passos se pode pular; é possível chegar ao fim?
boolean consegueChegarAoFim(int[] saltos) {
    int alcance = 0;                                    // posição mais distante alcançável até agora
    for (int i = 0; i < saltos.length; i++) {
        if (i > alcance) return false;                  // posição inalcançável
        alcance = Math.max(alcance, i + saltos[i]);
    }
    return true;
}

// Melhor lucro comprando e vendendo uma ação uma vez: guardar o menor preço visto
int melhorLucro(int[] precos) {
    int menor = Integer.MAX_VALUE, lucro = 0;
    for (int p : precos) {
        menor = Math.min(menor, p);
        lucro = Math.max(lucro, p - menor);
    }
    return lucro;
}
```

**Como saber se o guloso está certo?** Procure um contraexemplo pequeno antes de codificar: se a escolha local ótima pode impedir um resultado global melhor, o guloso falha. O clássico: dar troco com moedas de 1, 3 e 4 para o valor 6; o guloso pega 4 + 1 + 1 (três moedas), mas 3 + 3 usa duas. Quando nenhum contraexemplo aparece e há um argumento de troca ("trocar a escolha gulosa por outra nunca melhora"), o guloso costuma estar certo. Se aparecer, o problema provavelmente é de programação dinâmica.

**Problemas para praticar:** Best Time to Buy and Sell Stock, Maximum Subarray (algoritmo de Kadane), Jump Game, Jump Game II, Gas Station, Hand of Straights, Non-overlapping Intervals, Minimum Number of Arrows to Burst Balloons, Partition Labels.

**Exercício:** resolva os problemas da lista. Para o Non-overlapping Intervals, escreva os contraexemplos que mostram por que ordenar pelo início ou pelo tamanho falha. Para o Maximum Subarray, explique por escrito por que o algoritmo de Kadane funciona.

- [ ] Sei quando um algoritmo guloso funciona e procuro contraexemplos
- [ ] Conheço os gulosos clássicos de intervalos e de alcance
- [ ] Testo o guloso com contraexemplos pequenos antes de codificar

---

[← 29.13 Programação dinâmica](13-programacao-dinamica.md) · [← Índice](README.md) · [29.15 Tries e manipulação de bits →](15-tries-e-manipulacao-de-bits.md)

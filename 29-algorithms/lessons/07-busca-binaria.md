# 29.7 Busca binária

A busca binária descarta metade das possibilidades a cada passo: O(log n). Encontrar um valor num array ordenado de um bilhão de elementos leva cerca de 30 passos. O conceito é simples; a dificuldade está nos detalhes (limites, condição de parada, laços infinitos), por isso vale ter um **modelo único** e sempre o mesmo.

```java
// Primeiro índice com valor >= alvo (ou n, se não houver). Intervalo meio-aberto [lo, hi)
int limiteInferior(int[] ordenado, int alvo) {
    int lo = 0, hi = ordenado.length;
    while (lo < hi) {
        int meio = lo + (hi - lo) / 2;           // evita overflow de (lo + hi) com arrays enormes
        if (ordenado[meio] < alvo) lo = meio + 1;  // a resposta está à direita
        else hi = meio;                            // meio pode ser a resposta
    }
    return lo;
}
// Existe? limiteInferior(a, x) < a.length && a[limiteInferior(a, x)] == x
```

Esse modelo de "primeira posição onde a condição é verdadeira" funciona para qualquer **condição monótona** (falsa, falsa, falsa, verdadeira, verdadeira...). Isso abre o padrão mais poderoso: **busca binária na resposta**. Quando o problema pede "o menor valor X tal que algo é possível", e se X funciona então qualquer valor maior também funciona, busque X por busca binária e verifique cada candidato.

```java
// Menor capacidade diária para processar os lotes de cobrança (na ordem) em até 'dias' dias
int capacidadeMinima(int[] lotes, int dias) {
    int lo = Arrays.stream(lotes).max().orElse(0);    // precisa caber o maior lote
    int hi = Arrays.stream(lotes).sum();               // tudo num dia só
    while (lo < hi) {
        int capacidade = lo + (hi - lo) / 2;
        if (diasNecessarios(lotes, capacidade) <= dias) hi = capacidade;   // funciona: tentar menor
        else lo = capacidade + 1;
    }
    return lo;
}

int diasNecessarios(int[] lotes, int capacidade) {
    int dias = 1, carga = 0;
    for (int lote : lotes) {
        if (carga + lote > capacidade) { dias++; carga = 0; }
        carga += lote;
    }
    return dias;
}
```

Variante clássica: array ordenado e depois **rotacionado** (por exemplo, `[4, 5, 6, 7, 0, 1, 2]`). A cada passo, pelo menos uma das metades está ordenada; verifique se o alvo está dentro dela.

```java
int buscarRotacionado(int[] nums, int alvo) {
    int lo = 0, hi = nums.length - 1;
    while (lo <= hi) {
        int meio = lo + (hi - lo) / 2;
        if (nums[meio] == alvo) return meio;
        if (nums[lo] <= nums[meio]) {                     // a metade esquerda está ordenada
            if (nums[lo] <= alvo && alvo < nums[meio]) hi = meio - 1;
            else lo = meio + 1;
        } else {                                          // a metade direita está ordenada
            if (nums[meio] < alvo && alvo <= nums[hi]) lo = meio + 1;
            else hi = meio - 1;
        }
    }
    return -1;
}
```

No Java, `Arrays.binarySearch` e `Collections.binarySearch` existem, mas com valores repetidos devolvem qualquer uma das posições. O `TreeMap` (com `floorKey`, `ceilingKey`, `headMap`) resolve muitos problemas de "o maior valor menor ou igual a X" sem implementar nada, como "qual faixa de juros vale para este número de dias de atraso".

**Por que tantos bugs em busca binária?** Por causa dos limites: `<` ou `<=`, `hi = meio` ou `hi = meio - 1`, e o laço infinito quando o intervalo para de diminuir. A forma mais segura é usar sempre o mesmo modelo (o `limiteInferior` desta aula) e pensar na pergunta como uma condição que é falsa até um ponto e verdadeira a partir dele: a busca encontra o primeiro verdadeiro. A "busca na resposta" é exatamente isso, com a condição "esta resposta é possível?".

**Problemas para praticar:** Binary Search, Search Insert Position, First Bad Version, Search a 2D Matrix, Koko Eating Bananas, Capacity To Ship Packages Within D Days, Find Minimum in Rotated Sorted Array, Search in Rotated Sorted Array, Time Based Key-Value Store.

**Exercício:** resolva os problemas da lista usando sempre o mesmo modelo de `limiteInferior`. Para cada um, escreva qual é a condição monótona. Depois implemente a busca da faixa de juros por dias de atraso com `TreeMap.floorEntry`.

- [ ] Tenho um modelo de busca binária sem bugs de limite
- [ ] Reconheço problemas de busca binária na resposta
- [ ] Sei usar TreeMap para buscas por faixa
- [ ] Penso a busca binária como encontrar o primeiro valor em que a condição vira verdadeira

---

[← 29.6 Pilhas e filas](06-pilhas-e-filas.md) · [← Índice](README.md) · [29.8 Ordenação →](08-ordenacao.md)

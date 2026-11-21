# 29.5 Listas ligadas

Numa lista ligada, cada nó guarda um valor e uma referência para o próximo. Inserir ou remover um nó conhecido é O(1), mas acessar a posição i é O(n). No dia a dia em Java, o `ArrayList` quase sempre é melhor que o `LinkedList` (por causa do cache da CPU); em entrevistas, listas ligadas aparecem porque testam a manipulação cuidadosa de referências.

Três técnicas resolvem a maioria dos problemas:

- **Nó sentinela** (dummy): um nó falso antes da cabeça, que elimina os casos especiais de "lista vazia" e "remover o primeiro".
- **Ponteiros lento e rápido:** um anda de um em um, o outro de dois em dois. Encontram o meio da lista e detectam ciclos.
- **Inversão no lugar**, com três referências (anterior, atual, próximo).

```java
class No {
    int valor;
    No proximo;
    No(int valor) { this.valor = valor; }
}

// Inverter a lista: O(n) tempo, O(1) espaço
No inverter(No cabeca) {
    No anterior = null, atual = cabeca;
    while (atual != null) {
        No proximo = atual.proximo;     // guarda antes de perder a referência
        atual.proximo = anterior;       // inverte a seta
        anterior = atual;
        atual = proximo;
    }
    return anterior;                    // a antiga cauda é a nova cabeça
}

// Detectar ciclo (algoritmo de Floyd): se houver ciclo, o rápido alcança o lento
boolean temCiclo(No cabeca) {
    No lento = cabeca, rapido = cabeca;
    while (rapido != null && rapido.proximo != null) {
        lento = lento.proximo;
        rapido = rapido.proximo.proximo;
        if (lento == rapido) return true;
    }
    return false;
}

// Intercalar duas listas ordenadas, com nó sentinela
No intercalar(No a, No b) {
    No sentinela = new No(0), fim = sentinela;
    while (a != null && b != null) {
        if (a.valor <= b.valor) { fim.proximo = a; a = a.proximo; }
        else { fim.proximo = b; b = b.proximo; }
        fim = fim.proximo;
    }
    fim.proximo = (a != null) ? a : b;  // o que sobrou já está ordenado
    return sentinela.proximo;
}

// Remover o n-ésimo nó a partir do fim, numa única passada
No removerDoFim(No cabeca, int n) {
    No sentinela = new No(0);
    sentinela.proximo = cabeca;
    No rapido = sentinela, lento = sentinela;
    for (int i = 0; i <= n; i++) rapido = rapido.proximo;   // distância de n + 1 entre os dois
    while (rapido != null) { rapido = rapido.proximo; lento = lento.proximo; }
    lento.proximo = lento.proximo.proximo;                    // lento para logo antes do alvo
    return sentinela.proximo;
}
```

Desenhe sempre as caixas e setas no papel (ou num comentário) antes de codificar: a maioria dos bugs em listas ligadas é perder uma referência ou esquecer de tratar `null`.

**Por que listas ligadas caem em entrevistas, se quase não as usamos?** Porque testam manipulação cuidadosa de referências, o tipo de detalhe em que bugs aparecem (um ponteiro perdido, um laço infinito). No Java real, o `ArrayList` vence o `LinkedList` em quase tudo, até em inserções no meio para tamanhos comuns, porque os dados contíguos aproveitam o cache da CPU. Saber dizer isso numa entrevista também conta.

**Problemas para praticar:** Reverse Linked List, Merge Two Sorted Lists, Linked List Cycle, Middle of the Linked List, Remove Nth Node From End of List, Reorder List, Add Two Numbers, Copy List with Random Pointer.

**Exercício:** resolva os problemas da lista. Para o Reorder List, combine as três técnicas (encontrar o meio, inverter a segunda metade, intercalar) e escreva testes para listas com 0, 1, 2 e 5 elementos.

- [ ] Sei usar nó sentinela e ponteiros lento e rápido
- [ ] Sei inverter uma lista no lugar sem perder referências
- [ ] Testo sempre os casos de lista vazia e de um elemento
- [ ] Sei por que ArrayList costuma vencer LinkedList na prática

---

[← 29.4 Hashing](04-hashing.md) · [← Índice](README.md) · [29.6 Pilhas e filas →](06-pilhas-e-filas.md)

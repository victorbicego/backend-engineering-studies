# 29.16 Projetar estruturas de dados

Uma categoria comum em entrevistas para sênior é "projete uma estrutura com estas operações e estas complexidades": um cache LRU, um rate limiter, um armazenamento chave-valor com versões no tempo. A estratégia é quase sempre **combinar duas estruturas**, cada uma resolvendo uma operação em O(1) ou O(log n).

O exemplo mais pedido é o **cache LRU** (remove o item usado há mais tempo quando enche; tópico 11), com `get` e `put` em O(1): um `HashMap` encontra o nó pela chave, e uma **lista duplamente ligada** mantém a ordem de uso, permitindo mover e remover nós em O(1).

```java
class CacheLru {
    private static class No {
        int chave, valor;
        No anterior, proximo;
        No(int chave, int valor) { this.chave = chave; this.valor = valor; }
    }

    private final int capacidade;
    private final Map<Integer, No> porChave = new HashMap<>();
    private final No cabeca = new No(0, 0), cauda = new No(0, 0);   // sentinelas: mais recente / menos recente

    CacheLru(int capacidade) {
        this.capacidade = capacidade;
        cabeca.proximo = cauda;
        cauda.anterior = cabeca;
    }

    int get(int chave) {
        No no = porChave.get(chave);
        if (no == null) return -1;
        moverParaFrente(no);                           // usado agora: passa a ser o mais recente
        return no.valor;
    }

    void put(int chave, int valor) {
        No existente = porChave.get(chave);
        if (existente != null) {
            existente.valor = valor;
            moverParaFrente(existente);
            return;
        }
        if (porChave.size() == capacidade) {
            No menosRecente = cauda.anterior;
            desligar(menosRecente);
            porChave.remove(menosRecente.chave);
        }
        No novo = new No(chave, valor);
        porChave.put(chave, novo);
        inserirNaFrente(novo);
    }

    private void moverParaFrente(No no) { desligar(no); inserirNaFrente(no); }

    private void desligar(No no) {
        no.anterior.proximo = no.proximo;
        no.proximo.anterior = no.anterior;
    }

    private void inserirNaFrente(No no) {
        no.proximo = cabeca.proximo;
        no.anterior = cabeca;
        cabeca.proximo.anterior = no;
        cabeca.proximo = no;
    }
}
```

Na vida real, o Java já oferece isso pronto, e vale mencionar na entrevista depois de mostrar a versão manual:

```java
class CacheLruSimples<K, V> extends LinkedHashMap<K, V> {
    private final int capacidade;
    CacheLruSimples(int capacidade) {
        super(16, 0.75f, true);                         // true = ordem de acesso, não de inserção
        this.capacidade = capacidade;
    }
    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> maisAntigo) {
        return size() > capacidade;
    }
}
// Em produção, com concorrência e estatísticas: Caffeine (tópico 11)
```

Outro exemplo útil: um armazenamento chave-valor com **histórico no tempo**, que responde "qual era o valor desta chave no instante t?". `HashMap` da chave para um `TreeMap` do instante para o valor; a consulta usa `floorEntry(t)`, em O(log n). É exatamente a pergunta "qual era o status deste acordo em 31 de março?".

```java
class HistoricoChaveValor {
    private final Map<String, TreeMap<Long, String>> dados = new HashMap<>();

    void gravar(String chave, String valor, long instante) {
        dados.computeIfAbsent(chave, k -> new TreeMap<>()).put(instante, valor);
    }

    Optional<String> valorEm(String chave, long instante) {
        var versoes = dados.get(chave);
        if (versoes == null) return Optional.empty();
        return Optional.ofNullable(versoes.floorEntry(instante)).map(Map.Entry::getValue);
    }
}
```

Para esses problemas, comece listando as operações e as complexidades exigidas, escolha uma estrutura para cada operação, e explique como elas ficam sincronizadas. Pergunte também se a estrutura precisa ser **thread-safe** (tópico 3): é uma pergunta de seguimento muito comum para sênior.

**Por que o LRU precisa de duas estruturas?** O `HashMap` encontra a entrada em O(1), mas não sabe a ordem de uso; a lista duplamente ligada mantém a ordem e move ou remove um nó em O(1), mas não encontra nada rápido. Juntas, com o mapa apontando para os nós da lista, todas as operações ficam O(1). No Java, o `LinkedHashMap` com `accessOrder = true` e `removeEldestEntry` já é isso; em entrevistas, normalmente pedem a versão do zero, mas mencionar a pronta mostra conhecimento.

**Problemas para praticar:** LRU Cache, Min Stack, Time Based Key-Value Store, Design Hit Counter, Insert Delete GetRandom O(1), LFU Cache (difícil), Design Twitter.

**Exercício:** resolva os problemas da lista. Depois torne o `CacheLru` thread-safe de duas formas (um lock simples e um `ReentrantReadWriteLock`), explique por que o `get` também precisa de lock de escrita no LRU, e compare com o Caffeine num benchmark JMH.

- [ ] Sei combinar estruturas para atingir as complexidades pedidas
- [ ] Sei implementar um cache LRU do zero
- [ ] Considero concorrência quando projeto uma estrutura
- [ ] Sei explicar por que o LRU combina HashMap e lista duplamente ligada

---

[← 29.15 Tries e manipulação de bits](15-tries-e-manipulacao-de-bits.md) · [← Índice](README.md) · [29.17 Plano de prática e reconhecimento de padrões →](17-plano-de-pratica-e-reconhecimento-de-padroes.md)

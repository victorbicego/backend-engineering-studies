# 29.16 Projetar estruturas de dados

Uma categoria comum em entrevistas para sênior é "projete uma estrutura com estas operações e estas complexidades": um cache LRU, um rate limiter, um armazenamento chave-valor com versões no tempo. A estratégia é quase sempre **combinar duas estruturas**, cada uma resolvendo uma operação em O(1) ou O(log n).

No módulo `29-algorithms`, o `LruCache` implementa a versão curta (com `LinkedHashMap`, a mesma ideia do `CacheLruSimples` mostrado adiante) e tem testes; a versão do zero abaixo (`CacheLru`) é o exercício a ser feito por você, sem equivalente pronto no módulo.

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
        if (capacidade <= 0) throw new IllegalArgumentException("capacidade deve ser > 0");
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

O **rate limiter** (limitador de requisições, por exemplo, no máximo 100 consultas por minuto por cliente) segue o mesmo raciocínio. O **token bucket** guarda quantos "tokens" restam e os reabastece com o passar do tempo; permite rajadas até a capacidade do balde. A **janela deslizante** guarda os instantes das últimas requisições num deque e descarta os antigos. Recebem o instante como parâmetro, o que facilita testar sem esperar:

```java
class TokenBucket {
    private final long capacidade;
    private final double tokensPorSegundo;
    private double tokens;
    private long ultimoNanos;

    TokenBucket(long capacidade, double tokensPorSegundo, long agoraNanos) {
        this.capacidade = capacidade;
        this.tokensPorSegundo = tokensPorSegundo;
        this.tokens = capacidade;
        this.ultimoNanos = agoraNanos;
    }

    synchronized boolean permitir(long agoraNanos) {
        double decorrido = (agoraNanos - ultimoNanos) / 1_000_000_000.0;
        tokens = Math.min(capacidade, tokens + decorrido * tokensPorSegundo);    // reabastece
        ultimoNanos = agoraNanos;
        if (tokens < 1) return false;
        tokens -= 1;
        return true;
    }
}

class JanelaDeslizante {
    private final int limite;
    private final long janelaMs;
    private final Deque<Long> instantes = new ArrayDeque<>();

    JanelaDeslizante(int limite, long janelaMs) { this.limite = limite; this.janelaMs = janelaMs; }

    synchronized boolean permitir(long agoraMs) {
        while (!instantes.isEmpty() && instantes.peekFirst() <= agoraMs - janelaMs) instantes.pollFirst();
        if (instantes.size() >= limite) return false;
        instantes.addLast(agoraMs);                     // memória O(limite) por cliente
        return true;
    }
}
```

Outro clássico é o **conjunto com remoção e sorteio em O(1)** (Insert Delete GetRandom O(1)): uma lista guarda os elementos (o sorteio é um índice aleatório) e um mapa guarda a posição de cada um; para remover, troque o elemento removido pelo último da lista (*swap-remove*), para não deixar um buraco:

```java
class ConjuntoAleatorio {
    private final List<Integer> itens = new ArrayList<>();
    private final Map<Integer, Integer> posicao = new HashMap<>();
    private final Random sorteio = new Random();

    boolean inserir(int x) {
        if (posicao.containsKey(x)) return false;
        posicao.put(x, itens.size());
        itens.add(x);
        return true;
    }

    boolean remover(int x) {
        Integer i = posicao.remove(x);
        if (i == null) return false;
        int ultimo = itens.remove(itens.size() - 1);
        if (ultimo != x) { itens.set(i, ultimo); posicao.put(ultimo, i); }   // o último ocupa o lugar do removido
        return true;
    }

    int aleatorio() { return itens.get(sorteio.nextInt(itens.size())); }
}
```

Para esses problemas, comece listando as operações e as complexidades exigidas, escolha uma estrutura para cada operação, e explique como elas ficam sincronizadas. Pergunte também se a estrutura precisa ser **thread-safe** (tópico 3): é uma pergunta de seguimento muito comum para sênior. No LRU, a armadilha é que o `get` **escreve** (move o nó para a frente; no `LinkedHashMap` com ordem de acesso, até o `get` modifica a estrutura), então nem leituras concorrentes são seguras sem sincronização. As opções: `Collections.synchronizedMap` ou um único lock (simples, mas todas as threads se serializam); dividir o cache em N pedaços por hash da chave, cada um com o seu lock (*lock striping*, um LRU aproximado); ou usar o Caffeine, que evita o lock no caminho de leitura e usa a política W-TinyLFU (aula 11.4).

**Por que o LRU precisa de duas estruturas?** O `HashMap` encontra a entrada em O(1), mas não sabe a ordem de uso; a lista duplamente ligada mantém a ordem e move ou remove um nó em O(1), mas não encontra nada rápido. Juntas, com o mapa apontando para os nós da lista, todas as operações ficam O(1). No Java, o `LinkedHashMap` com `accessOrder = true` e `removeEldestEntry` já é isso; em entrevistas, normalmente pedem a versão do zero, mas mencionar a pronta mostra conhecimento.

**Problemas para praticar.** Núcleo (faça estes): LRU Cache, Time Based Key-Value Store, Insert Delete GetRandom O(1), Design Hit Counter (a janela deslizante acima, com contagem de acertos em vez de bloqueio). Opcionais: Min Stack (aula 29.6), LFU Cache (difícil; uma contagem de uso por chave mais listas por frequência), Design Twitter.

**Exercício:** resolva os problemas núcleo. Depois torne o `CacheLru` thread-safe de duas formas (um lock simples e um `ReentrantReadWriteLock`), explique por que o `get` também precisa de lock de escrita no LRU, e compare com o Caffeine num benchmark JMH.

- [ ] Sei combinar estruturas para atingir as complexidades pedidas
- [ ] Sei implementar um cache LRU do zero
- [ ] Sei implementar um rate limiter (token bucket e janela deslizante) e um conjunto com sorteio em O(1)
- [ ] Considero concorrência quando projeto uma estrutura
- [ ] Sei explicar por que o LRU combina HashMap e lista duplamente ligada

---

[← 29.15 Tries e manipulação de bits](15-tries-e-manipulacao-de-bits.md) · [← Índice](README.md) · [29.17 Plano de prática e reconhecimento de padrões →](17-plano-de-pratica-e-reconhecimento-de-padroes.md)

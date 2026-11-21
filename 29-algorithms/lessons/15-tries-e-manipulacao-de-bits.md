# 29.15 Tries e manipulação de bits

Uma **trie** (árvore de prefixos) guarda palavras caractere por caractere, compartilhando os prefixos comuns. Buscar uma palavra ou um prefixo custa O(tamanho da palavra), independentemente de quantas palavras existem. Usos: autocompletar (nomes de devedores, cidades), verificação de prefixos, dicionários de palavras.

```java
class Trie {
    private final Map<Character, Trie> filhos = new HashMap<>();
    private boolean fimDePalavra;

    void inserir(String palavra) {
        Trie no = this;
        for (char c : palavra.toCharArray()) no = no.filhos.computeIfAbsent(c, k -> new Trie());
        no.fimDePalavra = true;
    }

    boolean contem(String palavra) {
        Trie no = descer(palavra);
        return no != null && no.fimDePalavra;
    }

    boolean temPrefixo(String prefixo) {
        return descer(prefixo) != null;
    }

    // Todas as palavras com o prefixo (para autocompletar)
    List<String> comPrefixo(String prefixo) {
        List<String> resultado = new ArrayList<>();
        Trie no = descer(prefixo);
        if (no != null) coletar(no, new StringBuilder(prefixo), resultado);
        return resultado;
    }

    private void coletar(Trie no, StringBuilder atual, List<String> resultado) {
        if (no.fimDePalavra) resultado.add(atual.toString());
        for (var filho : no.filhos.entrySet()) {
            atual.append(filho.getKey());
            coletar(filho.getValue(), atual, resultado);
            atual.deleteCharAt(atual.length() - 1);     // backtracking
        }
    }

    private Trie descer(String s) {
        Trie no = this;
        for (char c : s.toCharArray()) {
            no = no.filhos.get(c);
            if (no == null) return null;
        }
        return no;
    }
}
```

**Manipulação de bits** aparece menos em entrevistas de backend, mas alguns truques são clássicos e aparecem em código real (flags de permissões, máscaras, hashes):

| Operação | Resultado |
| --- | --- |
| `x & 1` | 1 se x for ímpar |
| `x & (x - 1)` | Remove o bit 1 mais à direita; `x > 0 && (x & (x - 1)) == 0` testa se x é potência de 2 |
| `a ^ a == 0`, `a ^ 0 == a` | O XOR cancela pares iguais |
| `1 << k` | Máscara com apenas o bit k ligado |
| `Integer.bitCount(x)` | Quantos bits 1 existem em x |

```java
// Todos os números aparecem duas vezes, exceto um: XOR de tudo sobra o único. O(n) tempo, O(1) espaço
int unicoSemPar(int[] nums) {
    int r = 0;
    for (int x : nums) r ^= x;
    return r;
}

// Permissões como bits
final int LER = 1, ESCREVER = 1 << 1, APROVAR_DESCONTO = 1 << 2;
int permissoes = LER | ESCREVER;
boolean podeAprovar = (permissoes & APROVAR_DESCONTO) != 0;   // false

// Enumerar todos os subconjuntos de n elementos com uma máscara (alternativa ao backtracking, n pequeno)
for (int mascara = 0; mascara < (1 << n); mascara++) {
    for (int i = 0; i < n; i++) if ((mascara & (1 << i)) != 0) { /* elemento i está no subconjunto */ }
}
```

No Java, lembre que `int` tem 32 bits com sinal: `>>` propaga o sinal e `>>>` preenche com zeros; para máscaras com mais de 31 bits, use `long` e `1L << k`.

**Trie ou `TreeMap` para prefixos?** Para buscar por prefixo, um `TreeMap<String, ...>` com `subMap(prefixo, prefixo + '\uffff')` resolve muitos casos com uma estrutura pronta. A trie compensa quando há muitas consultas de prefixo sobre muitas palavras, quando é preciso caminhar caractere por caractere (como no Word Search II), ou quando o problema pede a estrutura explicitamente. Em produção, para buscar nomes de devedores, um índice no banco (aula 13.8) costuma ser a resposta certa.

**`>>` ou `>>>`?** O `>>` preserva o sinal (números negativos continuam negativos); o `>>>` preenche com zeros. Para calcular o meio de dois índices sem overflow, `(lo + hi) >>> 1` funciona porque trata a soma estourada como um número sem sinal.

**Problemas para praticar:** Implement Trie (Prefix Tree), Design Add and Search Words Data Structure, Word Search II (difícil), Single Number, Number of 1 Bits, Counting Bits, Missing Number, Reverse Bits.

**Exercício:** resolva os problemas da lista. Implemente um autocompletar de nomes de devedores com a trie acima, que devolve no máximo 10 sugestões em ordem alfabética (troque o `HashMap` por um `TreeMap` nos filhos e explique por que isso resolve a ordenação).

- [ ] Sei implementar uma trie com busca por prefixo
- [ ] Conheço os truques de bits mais comuns e os operadores de deslocamento do Java
- [ ] Sei quando um TreeMap substitui uma trie

---

[← 29.14 Algoritmos gulosos](14-algoritmos-gulosos.md) · [← Índice](README.md) · [29.16 Projetar estruturas de dados →](16-projetar-estruturas-de-dados.md)

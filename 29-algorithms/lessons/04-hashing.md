# 29.4 Hashing

`HashMap` e `HashSet` são a ferramenta mais usada em entrevistas: transformam buscas O(n) em O(1) em média, trocando tempo por memória. Por dentro, o `HashMap` usa o `hashCode()` da chave para escolher um **bucket** num array, e o `equals()` para encontrar a chave certa dentro do bucket. O que acontece num `put`:

1. Calcula o hash: `h ^ (h >>> 16)` (mistura os bits altos nos baixos).
2. Escolhe o bucket: `hash & (n - 1)`, porque o tamanho `n` do array é sempre uma potência de 2.
3. Percorre o bucket comparando com `equals`: se achar a chave, substitui o valor; senão, insere no fim.
4. Se o bucket passa de 8 entradas, vira árvore, mas só se o array já tiver pelo menos 64 posições (senão o array apenas cresce). A busca na árvore é O(log n) se as chaves forem `Comparable`; do contrário, pode degradar para O(n).
5. Quando o mapa passa de 75% da capacidade (o **load factor**), o array dobra e tudo é redistribuído: um **resize** custa O(n). Se você sabe o tamanho final, evite-o com `new HashMap<>(capacidade)` ou `HashMap.newHashMap(n)` (Java 19+).

O `HashSet` é um `HashMap` por baixo (as chaves são os elementos). A ordem de iteração do `HashMap` **não é garantida**: use `LinkedHashMap` (ordem de inserção ou de acesso) ou `TreeMap` (ordenado pela chave, O(log n)). O `HashMap` também **não é thread-safe**: para várias threads, use `ConcurrentHashMap`.

Consequências práticas:

- **`equals` e `hashCode` precisam ser consistentes:** objetos iguais devem ter o mesmo hash. Records geram os dois a partir dos componentes, o que está certo quando os componentes são imutáveis e têm `equals` adequado (um componente array compara por referência, e uma lista mutável muda o hash); classes comuns precisam sobrescrever os dois.
- **Nunca altere uma chave depois de inseri-la:** o hash muda, e o mapa não a encontra mais.
- **Arrays não servem como chave** (o `equals` compara referências); use `List.of(...)`, um `String` ou um record.

Padrões típicos:

```java
// 1. Contar frequências
Map<String, Integer> frequencia = new HashMap<>();
for (String palavra : palavras) frequencia.merge(palavra, 1, Integer::sum);

// 2. Agrupar por uma chave calculada: anagramas têm as mesmas letras ordenadas
List<List<String>> agruparAnagramas(String[] palavras) {
    Map<String, List<String>> grupos = new HashMap<>();
    for (String p : palavras) {
        char[] letras = p.toCharArray();
        Arrays.sort(letras);
        grupos.computeIfAbsent(new String(letras), k -> new ArrayList<>()).add(p);
    }
    return new ArrayList<>(grupos.values());
}

// 3. Maior sequência de números consecutivos em O(n), sem ordenar
int maiorSequenciaConsecutiva(int[] nums) {
    Set<Integer> conjunto = new HashSet<>();
    for (int x : nums) conjunto.add(x);
    int melhor = 0;
    for (int x : conjunto) {
        if (conjunto.contains(x - 1)) continue;        // só começa a contar no início de uma sequência
        int tamanho = 1;
        while (conjunto.contains(x + tamanho)) tamanho++;
        melhor = Math.max(melhor, tamanho);
    }
    return melhor;
}

// 4. Primeiro caractere que não se repete (LinkedHashMap preserva a ordem de inserção)
Optional<Character> primeiroUnico(String s) {
    Map<Character, Integer> contagem = new LinkedHashMap<>();
    for (char c : s.toCharArray()) contagem.merge(c, 1, Integer::sum);
    return contagem.entrySet().stream().filter(e -> e.getValue() == 1).map(Map.Entry::getKey).findFirst();
}
```

No exemplo 3, o laço interno parece deixar o algoritmo O(n²), mas não deixa: cada número só é percorrido pelo `while` a partir do início da sua própria sequência, então cada número é visitado no máximo duas vezes no total.

No trabalho, o mesmo raciocínio aparece o tempo todo: trocar buscas repetidas em listas por um mapa indexado, ou detectar duplicatas (pagamentos com a mesma referência) com um `Set`.

**Por que o `hashCode` precisa ser consistente com o `equals`?** Porque o `HashMap` usa o hash para escolher o bucket e só depois compara com `equals` dentro dele. Dois objetos iguais com hashes diferentes caem em buckets diferentes, e a busca não encontra a chave que está lá. E se um campo usado no hash muda depois de o objeto ser inserido, ele fica "perdido" no bucket antigo. Records e value objects imutáveis (aula 21.7) evitam os dois problemas.

**Problemas para praticar.** Núcleo (faça estes): Contains Duplicate, Valid Anagram, Group Anagrams, Longest Consecutive Sequence. Opcionais: Top K Frequent Elements (volte depois da aula 29.11, que ensina heap e bucket sort), Valid Sudoku, Encode and Decode Strings, First Unique Character in a String.

**Exercício:** resolva os problemas núcleo. Depois escreva uma classe `Iban` sem record, use-a como chave de um `HashMap` sem sobrescrever `hashCode`, e escreva um teste que mostra a busca falhando; corrija. Por fim, com a classe corrigida, altere um campo da chave depois do `put` e mostre o `get` falhando; explique o que aconteceu nos dois casos.

- [ ] Sei como o HashMap funciona por dentro
- [ ] Sei os cuidados com equals, hashCode e chaves mutáveis
- [ ] Reconheço os padrões de contagem, agrupamento e busca de complemento
- [ ] Sei explicar por que uma chave mutável se perde no HashMap

**Versões verificadas em nov/2026:** Java 25 (`HashMap.newHashMap` existe desde o Java 19)

---

[← 29.3 Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo](03-arrays-e-strings-dois-ponteiros-janela-deslizante-e-somas-de.md) · [← Índice](README.md) · [29.5 Listas ligadas →](05-listas-ligadas.md)

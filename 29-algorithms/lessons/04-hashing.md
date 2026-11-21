# 29.4 Hashing

`HashMap` e `HashSet` são a ferramenta mais usada em entrevistas: transformam buscas O(n) em O(1) em média, trocando tempo por memória. Por dentro, o `HashMap` usa o `hashCode()` da chave para escolher um **bucket** num array, e o `equals()` para encontrar a chave certa dentro do bucket. Quando o mapa passa de 75% da capacidade (o **load factor**), o array dobra de tamanho e tudo é redistribuído. Buckets com muitas colisões viram árvores balanceadas, o que limita o pior caso.

Consequências práticas:

- **`equals` e `hashCode` precisam ser consistentes:** objetos iguais devem ter o mesmo hash. Records já fazem isso certo; classes comuns precisam sobrescrever os dois.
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

**Problemas para praticar:** Contains Duplicate, Valid Anagram, Group Anagrams, Top K Frequent Elements, Longest Consecutive Sequence, Valid Sudoku, Encode and Decode Strings, First Unique Character in a String.

**Exercício:** resolva os problemas da lista. Depois escreva uma classe `Iban` sem record, use-a como chave de um `HashMap` sem sobrescrever `hashCode`, e escreva um teste que mostra a busca falhando; corrija e explique o que aconteceu.

- [ ] Sei como o HashMap funciona por dentro
- [ ] Sei os cuidados com equals, hashCode e chaves mutáveis
- [ ] Reconheço os padrões de contagem, agrupamento e busca de complemento
- [ ] Sei explicar por que uma chave mutável se perde no HashMap

---

[← 29.3 Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo](03-arrays-e-strings-dois-ponteiros-janela-deslizante-e-somas-de.md) · [← Índice](README.md) · [29.5 Listas ligadas →](05-listas-ligadas.md)

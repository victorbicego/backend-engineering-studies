# 1.7 Outros recursos do dia a dia

Esta aula reúne recursos menores, introduzidos entre o Java 9 e o 21, que aparecem em quase todo código moderno. Cada um resolve um incômodo específico; conhecer os detalhes evita armadilhas pequenas, mas frequentes.

## Text blocks (Java 15)

Text blocks deixam SQL, JSON e templates legíveis, sem `+` nem `\n`:

```java
String sql = """
    SELECT f.id, f.valor
    FROM fatura f
    WHERE f.cliente_id = ? AND f.status = 'ABERTA'
    ORDER BY f.vencimento
    """;

String json = """
    {"clienteId": "%s", "valor": %s}
    """.formatted(clienteId, valor);   // ótimo para testes; em produção, prefira Jackson
```

Como funcionam:

- A **indentação comum** a todas as linhas é removida automaticamente. A posição das aspas de fechamento também conta: se elas estão mais à esquerda que o texto, essa diferença vira indentação no resultado.
- Espaços no **fim das linhas** são removidos. Se você precisar deles, use `\s`.
- Uma `\` no fim da linha **junta** a linha com a seguinte, útil para frases longas sem quebra no resultado.
- O resultado é uma `String` comum, criada em tempo de compilação: não há custo extra em tempo de execução.

Um cuidado importante: `formatted` **não protege contra SQL injection**. Para SQL com valores, use sempre parâmetros (`?` ou `:nome`); text blocks servem para deixar a consulta legível, não para montá-la com valores.

## `var` (Java 10)

`var` deixa o compilador inferir o tipo de uma **variável local** a partir do lado direito. O tipo continua estático e verificado; só não é escrito.

Reduz ruído quando o tipo é óbvio (`var mapa = new HashMap<String, List<Fatura>>()`, `for (var entrada : mapa.entrySet())`). Prejudica quando esconde o tipo (`var resultado = servico.processar(x)`): quem lê precisa abrir outro arquivo para entender. Uma boa regra: use `var` quando o nome da variável e o lado direito juntos deixam o tipo claro.

Limites e armadilhas:

- Só para variáveis locais (inclusive em `for` e try-with-resources). Não vale para campos, parâmetros ou retornos.
- Não funciona sem inicializador, com `null`, com lambdas (`var f = x -> x` não compila) nem com inicializadores de array (`var a = {1, 2}`).
- `var lista = new ArrayList<>();` infere `ArrayList<Object>`: com `var`, escreva o tipo genérico do lado direito.
- `var` infere o tipo **concreto**: `var lista = new ArrayList<String>()` é `ArrayList<String>`, não `List<String>`. Normalmente não importa numa variável local.

## Coleções imutáveis com fábricas (Java 9)

`List.of(...)`, `Set.of(...)`, `Map.of(k1, v1, ...)` e `Map.ofEntries(...)` criam coleções **imutáveis** em uma linha. Detalhes que surpreendem:

- Rejeitam `null` (lançam `NullPointerException`), tanto em elementos quanto em chaves e valores.
- `Set.of` e `Map.of` lançam exceção com elementos ou chaves **duplicados**.
- A **ordem de iteração** de `Set.of` e `Map.of` não é garantida e pode mudar entre execuções. Não escreva testes que dependem dela.
- `List.copyOf`, `Set.copyOf` e `Map.copyOf` criam cópias imutáveis (usados em records, aula 1.1).
- Tentar alterar lança `UnsupportedOperationException` em tempo de execução, não erro de compilação: a interface `List` continua tendo `add`.

## Sequenced collections (Java 21)

Padronizaram o acesso às pontas de coleções que têm ordem definida: `lista.getFirst()`, `lista.getLast()`, `lista.reversed()`, `linkedHashMap.firstEntry()`, `linkedHashMap.pollLastEntry()`, `linkedHashSet.addFirst(...)`. Antes, cada tipo tinha um jeito (`lista.get(lista.size() - 1)`, `deque.peekLast()`...). `reversed()` devolve uma **visão** invertida, sem copiar a coleção.

## Switch expressions (Java 14)

Com `->`, não há fall-through (um caso não "cai" no seguinte) e o switch **devolve valor**. Para devolver valor de um bloco com várias linhas, use `yield`:

```java
int prazo = switch (canal) {
    case EMAIL, SMS -> 1;
    case CARTA -> {
        int dias = correios.prazoMedio();
        yield dias + 2;
    }
};
```

Um switch expression sobre enum precisa ser exaustivo: sem `default`, uma constante nova no enum gera erro de compilação, exatamente como com tipos selados (aula 1.3).

## `HttpClient` nativo (Java 11)

Suporta HTTP/1.1 e HTTP/2, chamadas síncronas e assíncronas, e funciona muito bem com virtual threads. Dois cuidados: crie **uma instância e reutilize** (ela é thread-safe e mantém o pool de conexões), e configure **timeouts** explicitamente, porque o padrão espera indefinidamente pela resposta: `connectTimeout` no builder do cliente e `timeout` em cada requisição (tópico 12). Em aplicações Spring, o normal é usar o `RestClient` (aula 6.9), que pode usar o `HttpClient` por baixo.

## Novidades em `String` e em `Objects`

- `isBlank()`, `strip()` (remove espaços Unicode, ao contrário de `trim()`, que só remove caracteres até o código 32), `lines()`, `repeat(n)`, `formatted(...)`, `indent(n)`.
- `Objects.requireNonNull(x, "mensagem")` para validação no início de construtores; `Objects.requireNonNullElse(x, padrao)` para um valor padrão.

## Mensagens de `NullPointerException` detalhadas

Ativadas por padrão desde o Java 15, dizem exatamente qual parte da expressão era nula (`Cannot invoke "Contato.email()" because the return value of "Cliente.contatoFinanceiro()" is null`). Isso acelera muito a investigação de erros em produção, especialmente em cadeias de chamadas numa única linha. Elas não mostram valores das variáveis, então não vazam dados nos logs.

**Exercício:** reescreva 3 queries nativas do seu projeto com text blocks, 1 switch antigo com fall-through como switch expression, e revise os usos de `var` de um arquivo com a regra acima.

- [ ] Uso text blocks para SQL e JSON, sem montar SQL com valores
- [ ] Tenho um critério claro para usar ou não `var`, e conheço os seus limites
- [ ] Conheço as fábricas de coleções imutáveis e os seus cuidados (nulos, duplicados, ordem)
- [ ] Conheço as sequenced collections e os novos métodos de `String`
- [ ] Sei configurar timeouts e reutilizar o `HttpClient`

---

[← 1.6 Optional](06-optional.md) · [← Índice](README.md) · [1.8 Versões e LTS →](08-versoes-e-lts.md)

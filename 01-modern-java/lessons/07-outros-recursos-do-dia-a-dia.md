# 1.7 Outros recursos do dia a dia

Esta aula reúne recursos menores, introduzidos entre o Java 9 e o 25 (a versão de cada um está no título ou no texto), que aparecem em quase todo código moderno. Cada um resolve um incômodo específico; conhecer os detalhes evita armadilhas pequenas, mas frequentes.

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

## Coleções imutáveis com fábricas (Java 9; `copyOf` no Java 10)

`List.of(...)`, `Set.of(...)`, `Map.of(k1, v1, ...)` e `Map.ofEntries(...)` criam coleções **imutáveis** em uma linha. Detalhes que surpreendem:

- Rejeitam `null` (lançam `NullPointerException`), tanto em elementos quanto em chaves e valores. Até perguntar `List.of(1, 2).contains(null)` lança `NullPointerException`, em vez de devolver `false`.
- `Set.of` e `Map.of` lançam exceção com elementos ou chaves **duplicados**.
- A **ordem de iteração** de `Set.of` e `Map.of` não é garantida e pode mudar entre execuções. Não escreva testes que dependem dela.
- `List.copyOf`, `Set.copyOf` e `Map.copyOf` criam cópias imutáveis (usados em records, aula 1.1). Já `Collections.unmodifiableList(lista)` devolve só uma **visão** que não deixa alterar: se alguém mudar a lista original, a visão muda junto. Para proteger um valor guardado num objeto, a cópia (`List.copyOf`) é a escolha segura.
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

- `isBlank()`, `strip()` (remove espaços Unicode, ao contrário de `trim()`, que só remove caracteres até o código 32), `lines()` e `repeat(n)` (Java 11); `indent(n)` (Java 12); `formatted(...)` (Java 15).
- `Objects.requireNonNull(x, "mensagem")` para validação no início de construtores; `Objects.requireNonNullElse(x, padrao)` (Java 9) para um valor padrão.
- Desde o Java 18, o charset padrão da JVM é **UTF-8** em qualquer sistema operacional (JEP 400). Ao migrar de versões mais antigas, arquivos lidos sem charset explícito podem passar a ser interpretados de outro jeito; na dúvida, informe o charset (`StandardCharsets.UTF_8`).

## Relógio injetável (`Clock`)

Regras de vencimento e prescrição dependem de "hoje". Se o código chama `LocalDate.now()` por dentro, o teste passa num dia e falha no outro. A solução é receber um `Clock` e passá-lo a `now`:

```java
class AvaliadorDeVencimento {
    private final Clock relogio;                       // em produção: Clock.systemUTC() ou a zona do negócio
    AvaliadorDeVencimento(Clock relogio) { this.relogio = relogio; }

    boolean vencida(LocalDate vencimento) {
        return vencimento.isBefore(LocalDate.now(relogio));
    }
}
// no teste: Clock.fixed(Instant.parse("2026-11-23T10:00:00Z"), ZoneOffset.UTC)
```

É o `relogio` usado nos exemplos da aula 1.3. Use os tipos de `java.time` (`LocalDate`, `Instant`, `Duration`), nunca `Date` ou `Calendar`.

## Mensagens de `NullPointerException` detalhadas

Ativadas por padrão desde o Java 15, dizem exatamente qual parte da expressão era nula (`Cannot invoke "Contato.email()" because the return value of "Cliente.contatoFinanceiro()" is null`). Isso acelera muito a investigação de erros em produção, especialmente em cadeias de chamadas numa única linha. Elas não mostram valores das variáveis, então não vazam dados nos logs.

## Java 22 a 25 no dia a dia

Recursos finais que você já pode usar no Java 25:

- **Variáveis sem nome `_`** (final no Java 22): `catch (NumberFormatException _)`, `case Paga(var data, var _) -> ...`, ou um lambda que ignora o argumento (`_ -> 0`).
- **Código antes de `super()`/`this()` em construtores** (*flexible constructor bodies*, final no 25), para validar argumentos antes de chamar o construtor da classe pai.
- **`import module`** (final no 25): `import module java.base;` importa de uma vez todos os pacotes exportados do módulo, o que ajuda em scripts e exemplos.
- **Classes de arquivo único com `void main()` de instância** (JEP 512, final no 25): o "Hello World" deixa de precisar de `public static void main(String[] args)`. Útil para scripts e testes rápidos, não para aplicações.

**Exercício:** reescreva 3 queries nativas do seu projeto com text blocks, 1 switch antigo com fall-through como switch expression, e revise os usos de `var` de um arquivo com a regra acima. Depois escreva um teste de uma regra de vencimento usando `Clock.fixed`.

- [ ] Uso text blocks para SQL e JSON, sem montar SQL com valores
- [ ] Tenho um critério claro para usar ou não `var`, e conheço os seus limites
- [ ] Conheço as fábricas de coleções imutáveis e os seus cuidados (nulos, duplicados, ordem), e a diferença entre `List.copyOf` e `Collections.unmodifiableList`
- [ ] Conheço as sequenced collections e os novos métodos de `String`
- [ ] Sei configurar timeouts e reutilizar o `HttpClient`
- [ ] Sei injetar um `Clock` para testar regras que dependem da data de hoje
- [ ] Conheço o que ficou final entre o Java 22 e o 25 (`_`, construtores flexíveis, `import module`, `main` de instância) e que UTF-8 é o charset padrão desde o Java 18

**Versões verificadas em nov/2026:** Java 25 (text blocks 15, `var` 10, sequenced collections 21, switch expressions 14, `HttpClient` 11, NPE detalhado 15, UTF-8 padrão 18, `_` 22, flexible constructor bodies 25, `import module` 25, instance `main` 25)

---

[← 1.6 Optional](06-optional.md) · [← Índice](README.md) · [1.8 Versões e LTS →](08-versoes-e-lts.md)

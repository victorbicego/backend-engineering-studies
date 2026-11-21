# 1.9 Generics na prática

Generics permitem escrever código que funciona com vários tipos mantendo a verificação do compilador: uma `List<Fatura>` só aceita faturas, e o que sai dela já é `Fatura`, sem cast. Eles aparecem em todo código Java (coleções, `Optional`, repositórios do Spring, streams), mas poucos desenvolvedores dominam as regras que tornam as assinaturas flexíveis e seguras. É um assunto frequente em code reviews de bibliotecas internas e em entrevistas.

## Invariância

`List<Integer>` **não** é um subtipo de `List<Number>`, mesmo que `Integer` seja subtipo de `Number`. Se fosse, daria para fazer isto:

```java
List<Integer> inteiros = new ArrayList<>();
List<Number> numeros = inteiros;   // não compila, e ainda bem:
numeros.add(3.14);                 // senão, um Double entraria numa lista de Integer
```

Arrays em Java são o contrário (covariantes): `Number[] n = new Integer[1]` compila, e `n[0] = 3.14` só falha em tempo de execução com `ArrayStoreException`. Generics foram desenhados para pegar esse erro em tempo de compilação.

## Wildcards e a regra PECS

**Wildcards** relaxam a invariância de forma controlada:

- `? extends T` (covariante): a coleção **produz** valores do tipo T. Você pode ler como T, mas não pode adicionar (exceto `null`), porque o compilador não sabe qual subtipo exato a lista aceita.
- `? super T` (contravariante): a coleção **consome** valores do tipo T. Você pode adicionar T, mas só lê `Object`.

A regra mnemônica é **PECS: Producer Extends, Consumer Super**.

```java
// Lê de uma lista de qualquer subtipo de Dinheiro: produtor -> extends
static Dinheiro somar(List<? extends Dinheiro> valores) {
    return valores.stream().reduce(Dinheiro.ZERO, Dinheiro::somar);
}

// Escreve numa coleção que aceita Parcela ou um supertipo: consumidor -> super
static void gerarParcelas(Acordo acordo, Collection<? super Parcela> destino) {
    for (int i = 1; i <= acordo.quantidadeParcelas(); i++) destino.add(acordo.parcela(i));
}

// A própria API do Java segue PECS:
// Collections.copy(List<? super T> dest, List<? extends T> src)
// Stream.max(Comparator<? super T> comparator)
```

Por que `Comparator<? super T>` em `max`? Porque um comparador de `Object` (ou de um supertipo de `Fatura`, como `Documento`) também sabe comparar faturas. Aceitar `? super` permite reutilizar comparadores mais genéricos.

**Não use wildcards no tipo de retorno.** Um método que devolve `List<? extends Fatura>` obriga quem chama a lidar com o wildcard. Wildcards ficam nos **parâmetros**; retornos usam tipos concretos.

## Métodos genéricos e limites

O tipo pode ser declarado no próprio método e restringido com `extends`:

```java
// Funciona para qualquer tipo comparável consigo mesmo (ou com um supertipo)
static <T extends Comparable<? super T>> T maior(List<? extends T> itens) {
    return itens.stream().max(Comparator.naturalOrder()).orElseThrow();
}

// Repositório genérico: o tipo da entidade e do ID ficam explícitos
interface Repositorio<T, ID> {
    Optional<T> buscar(ID id);
    T salvar(T entidade);
}

// Records e interfaces seladas também podem ser genéricos
record Pagina<T>(List<T> itens, String proximoCursor) {}
sealed interface Resultado<T> permits Sucesso, Falha {}
record Sucesso<T>(T valor) implements Resultado<T> {}
record Falha<T>(String motivo) implements Resultado<T> {}
```

A assinatura `<T extends Comparable<? super T>>` parece assustadora, mas resolve um problema real: se `Fatura` implementa `Comparable<Documento>`, uma assinatura `<T extends Comparable<T>>` não aceitaria `Fatura`. O `? super T` aceita.

Normalmente o compilador **infere** o tipo do método genérico pelos argumentos e pelo destino. Quando não consegue, você pode informar: `Collections.<String>emptyList()`.

## Type erasure

Os tipos genéricos existem só em tempo de compilação. No bytecode, `List<String>` e `List<Integer>` são a mesma classe `List` (o tipo é "apagado"). Isso foi feito para manter a compatibilidade com código anterior ao Java 5. Consequências práticas:

- Não dá para fazer `new T()`, `instanceof List<String>` nem criar arrays genéricos (`new T[10]`).
- Não dá para ter duas sobrecargas que diferem só no tipo genérico: `void processar(List<String>)` e `void processar(List<Integer>)` não compilam juntas, porque depois do apagamento têm a mesma assinatura.
- Bibliotecas que precisam do tipo em tempo de execução pedem um `Class<T>` (`objectMapper.readValue(json, Fatura.class)`) ou um *type token*, como o `ParameterizedTypeReference` do Spring ou o `TypeReference` do Jackson:

```java
List<FaturaDto> faturas = restClient.get().uri("/faturas")
    .retrieve()
    .body(new ParameterizedTypeReference<List<FaturaDto>>() {});   // preserva o tipo genérico
```

O truque funciona porque a subclasse anônima (`{}`) guarda o tipo genérico na sua declaração, e isso **não** é apagado: pode ser lido por reflexão.

## Raw types, avisos e heap pollution

- **Raw types** (`List` sem parâmetro) desligam a verificação do compilador e existem só por compatibilidade. Nunca use em código novo.
- Avisos **unchecked** indicam que o compilador não consegue garantir a segurança de tipos. Trate-os como erros; se tiver certeza de que um cast é seguro, isole-o num método pequeno com `@SuppressWarnings("unchecked")` e um comentário explicando por quê.
- **Varargs genéricos** (`static <T> List<T> listaDe(T... itens)`) criam um array genérico por baixo, o que pode causar *heap pollution* (um objeto do tipo errado dentro de uma coleção genérica, que só falha mais tarde). Se o método não armazena nem expõe o array, marque-o com `@SafeVarargs`.

## Vantagens e desvantagens

| Vantagens | Desvantagens |
| --- | --- |
| Erros de tipo encontrados em tempo de compilação, sem casts | Assinaturas com wildcards e limites podem ficar difíceis de ler |
| Código reutilizável (repositórios, resultados, páginas) | Type erasure impede usar o tipo em tempo de execução sem tokens |
| APIs flexíveis com PECS | Mensagens de erro do compilador com generics podem ser confusas |

No código de aplicação, quase sempre basta o tipo concreto (`List<Fatura>`). Wildcards e limites valem a pena em **APIs reutilizáveis**: bibliotecas internas, utilitários compartilhados, classes base. Se uma assinatura genérica precisa de três parágrafos para ser explicada no code review, provavelmente está genérica demais.

**Exercício:** escreva uma classe utilitária com: `somar` (soma de qualquer lista de subtipos de `Dinheiro`), `copiarVencidas` (copia as faturas vencidas de uma lista para uma coleção que aceite `Fatura` ou supertipos) e `maiorPor` (o maior elemento segundo um `Comparator` que aceite supertipos). Escreva testes que provem que as assinaturas aceitam os casos que deveriam aceitar, e explique por escrito por que cada wildcard está ali.

- [ ] Sei explicar por que `List<Integer>` não é `List<Number>`
- [ ] Sei aplicar PECS em assinaturas de métodos
- [ ] Sei por que não usar wildcards em tipos de retorno
- [ ] Sei as consequências do type erasure e como contorná-las com type tokens
- [ ] Sei o que são raw types, avisos unchecked e `@SafeVarargs`

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-07 — Typed identifiers](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-07-typed-identifiers.md)

---

[← 1.8 Versões e LTS](08-versoes-e-lts.md) · [← Índice](README.md)

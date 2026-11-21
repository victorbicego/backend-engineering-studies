# 4.9 Nulabilidade e contratos

O `NullPointerException` continua sendo um dos erros mais comuns em produção. O problema de fundo é que, em Java, a assinatura `Fatura buscar(Long id)` não diz se o retorno pode ser `null`, nem se o parâmetro aceita `null`. Cada desenvolvedor adivinha, e cada um adivinha diferente. Linguagens como Kotlin resolvem isso no sistema de tipos (`String` e `String?` são tipos diferentes); em Java, a solução é uma convenção verificada por ferramentas.

## Uma estratégia em três partes

**1. Escolha um padrão para o projeto:** "nada é nulo, a menos que esteja marcado". Ausência de valor em retornos usa `Optional` (aula 1.6); coleções vazias em vez de `null`; e os poucos campos ou parâmetros que podem ser nulos são **anotados**. Essa escolha inverte o raciocínio: em vez de verificar `null` em todo lugar "por garantia", você verifica só onde está marcado.

**2. Anote com JSpecify.** O **JSpecify** é um padrão de anotações de nulabilidade definido em conjunto por Google, JetBrains, Oracle, Uber, a equipe do Spring e outros, para acabar com a confusão entre as várias anotações `@Nullable` existentes (javax, JetBrains, Checker Framework, Spring). O Spring Framework 7 e o Spring Boot 4 anotaram todo o seu código com ele, e o IntelliJ entende as anotações e avisa no editor.

```java
// package-info.java: tudo neste pacote é não-nulo por padrão
@NullMarked
package com.exemplo.cobranca.acordos;

import org.jspecify.annotations.NullMarked;
```

```java
public record Devedor(String nome, Email email, @Nullable Telefone telefone) {   // telefone é opcional

    public Optional<Telefone> telefoneParaSms() { return Optional.ofNullable(telefone); }
}

public interface AcordoRepository {
    Optional<Acordo> buscar(AcordoId id);     // ausência explícita no retorno
    List<Acordo> doDevedor(DevedorId id);     // nunca null: lista vazia se não houver
}
```

As anotações não mudam nada em tempo de execução: são informação para o compilador, para as ferramentas e para quem lê.

**3. Verifique no build.** O **NullAway** (um plugin do Error Prone, aula 18.4) usa as anotações para apontar, em tempo de compilação, qualquer uso que pode causar `NullPointerException`: passar um valor possivelmente nulo onde não se aceita, ou usar um retorno `@Nullable` sem verificar. Ele foi desenhado para ser rápido o bastante para rodar em toda compilação. Comece por um pacote e expanda aos poucos; em código antigo, a primeira execução costuma encontrar muitos casos reais.

## As fronteiras

Dentro do código bem anotado, o compilador ajuda. Nas **fronteiras** (dados vindos de APIs, do banco, de arquivos, de bibliotecas não anotadas, de reflexão como no Jackson e no JPA), as anotações não garantem nada: o JSON pode simplesmente não ter o campo. Nesses pontos, valide explicitamente e falhe cedo, com uma mensagem clara:

```java
public Acordo(AcordoId id, DividaId dividaId, List<Parcela> parcelas) {
    this.id = Objects.requireNonNull(id, "id");
    this.dividaId = Objects.requireNonNull(dividaId, "dividaId");
    if (parcelas.isEmpty()) throw new IllegalArgumentException("acordo sem parcelas");
    this.parcelas = List.copyOf(parcelas);       // também rejeita elementos nulos
}
```

Na API, Bean Validation (`@NotNull`, `@NotBlank`) dá ao cliente uma mensagem amigável; no domínio, a validação no construtor garante a regra em qualquer caminho (aula 1.1). As duas se complementam.

**Falhar cedo** importa porque um `null` que entra num objeto só explode muito depois, longe da origem, quando já não se sabe de onde ele veio. Um `requireNonNull` no construtor aponta exatamente a entrada errada.

## Design by contract

A ideia de **pré-condições** (o que o método exige de quem chama), **pós-condições** (o que ele garante ao terminar) e **invariantes** (o que vale sempre para o objeto; aula 21.8) é o "design by contract". Em Java, ela aparece como:

- validação no início dos métodos públicos (pré-condições);
- tipos que não aceitam valores inválidos, como value objects (aula 4.5);
- testes que verificam as garantias, inclusive com propriedades (aula 5.9);
- `assert`, que vem **desligado** por padrão em produção e por isso não deve ser usado para validar regras de negócio.

**Exercício:** marque um pacote do projeto integrador com `@NullMarked`, anote os poucos valores realmente opcionais com `@Nullable`, configure o Error Prone com o NullAway no Maven e corrija todos os avisos. Anote quantos possíveis `NullPointerException` ele encontrou.

- [ ] Tenho uma convenção clara de nulabilidade no projeto
- [ ] Sei usar JSpecify e verificar com NullAway
- [ ] Valido contratos nas fronteiras e falho cedo
- [ ] Sei por que `assert` não serve para regras de negócio

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-20 — Null safety with JSpecify and NullAway](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-20-null-safety-with-jspecify-and-nullaway.md)

---

[← 4.8 Tratamento de erros](08-tratamento-de-erros.md) · [← Índice](README.md)

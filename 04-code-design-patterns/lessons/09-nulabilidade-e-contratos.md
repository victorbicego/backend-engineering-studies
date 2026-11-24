# 4.9 Nulabilidade e contratos

O `NullPointerException` continua sendo um dos erros mais comuns em produção. O problema de fundo é que, em Java, a assinatura `Fatura buscar(Long id)` não diz se o retorno pode ser `null`, nem se o parâmetro aceita `null`. Cada desenvolvedor adivinha, e cada um adivinha diferente. Linguagens como Kotlin resolvem isso no sistema de tipos (`String` e `String?` são tipos diferentes); em Java, a solução é uma convenção verificada por ferramentas.

## Uma estratégia em três partes

**1. Escolha um padrão para o projeto:** "nada é nulo, a menos que esteja marcado". Ausência de valor em retornos usa `Optional` (aula 1.6); coleções vazias em vez de `null`; e os poucos campos ou parâmetros que podem ser nulos são **anotados**. Essa escolha inverte o raciocínio: em vez de verificar `null` em todo lugar "por garantia", você verifica só onde está marcado.

**2. Anote com JSpecify.** O **JSpecify** é um padrão de anotações de nulabilidade definido em conjunto por Google, JetBrains, Oracle, Uber, a equipe do Spring e outros, para acabar com a confusão entre as várias anotações `@Nullable` existentes (javax, JetBrains, Checker Framework, Spring). O Spring Framework 7 e o Spring Boot 4 anotaram todo o seu código com ele (o Boot gerencia a versão do `org.jspecify:jspecify`, 1.0.x), e o IntelliJ entende as anotações e avisa no editor. Não misture com as anotações antigas: no Spring 7, `org.springframework.lang.@Nullable` e `@NonNull` estão depreciadas em favor das do JSpecify.

```java
// package-info.java: tudo neste pacote é não-nulo por padrão
@NullMarked
package com.exemplo.cobranca.acordos;

import org.jspecify.annotations.NullMarked;
```

```java
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

public record Devedor(String nome, Email email, @Nullable Telefone telefone) {   // telefone é opcional

    public Optional<Telefone> telefoneParaSms() { return Optional.ofNullable(telefone); }
}

public interface AcordoRepository {
    Optional<Acordo> buscar(AcordoId id);     // ausência explícita no retorno
    List<Acordo> doDevedor(DevedorId id);     // nunca null: lista vazia se não houver
}
```

As anotações não mudam nada em tempo de execução: são informação para o compilador, para as ferramentas e para quem lê. Uma pegadinha: `@Nullable` do JSpecify é uma anotação de **tipo** (*type-use*), então em arrays e tipos qualificados a posição importa: `String @Nullable []` é um array que pode ser nulo, enquanto `@Nullable String[]` é um array não nulo de strings possivelmente nulas.

**`Optional` não é para tudo.** Use `Optional` como **retorno** para dizer "pode não haver resultado". Como campo, parâmetro ou elemento de coleção ele é anti-padrão: aumenta o código, aloca um objeto à toa e ainda pode ser `null`. Para campos e parâmetros opcionais, use `@Nullable`.

**3. Verifique no build.** O **NullAway** (um plugin do Error Prone, aula 18.4) usa as anotações para apontar, em tempo de compilação, qualquer uso que pode causar `NullPointerException`: passar um valor possivelmente nulo onde não se aceita, ou usar um retorno `@Nullable` sem verificar. Ele foi desenhado para ser rápido o bastante para rodar em toda compilação. Comece por um pacote e expanda aos poucos; em código antigo, a primeira execução costuma encontrar muitos casos reais.

Só `@NullMarked` **não liga** a checagem: é preciso ativar o NullAway. A configuração mínima no Maven (testada com Java 25; o Error Prone exige JDK 21 ou mais novo para compilar) é:

```xml
<properties>
  <error-prone.version>2.53.0</error-prone.version>
  <nullaway.version>0.14.4</nullaway.version>
</properties>

<!-- build/plugins -->
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-compiler-plugin</artifactId>
  <configuration>
    <compilerArgs>
      <arg>-XDcompilePolicy=simple</arg>
      <arg>--should-stop=ifError=FLOW</arg>
      <arg>-Xplugin:ErrorProne -Xep:NullAway:ERROR -XepOpt:NullAway:OnlyNullMarked=true</arg>
    </compilerArgs>
    <annotationProcessorPaths>
      <path>
        <groupId>com.google.errorprone</groupId>
        <artifactId>error_prone_core</artifactId>
        <version>${error-prone.version}</version>
      </path>
      <path>
        <groupId>com.uber.nullaway</groupId>
        <artifactId>nullaway</artifactId>
        <version>${nullaway.version}</version>
      </path>
    </annotationProcessorPaths>
  </configuration>
</plugin>
```

Com `OnlyNullMarked=true`, o NullAway só verifica o código marcado com `@NullMarked`, que é o que permite adotar pacote a pacote. Como o Maven roda o compilador dentro da própria JVM, o Error Prone precisa de acesso a internals do `javac`: crie o arquivo `.mvn/jvm.config` com as linhas `--add-exports jdk.compiler/com.sun.tools.javac.<pacote>=ALL-UNNAMED` (para `api`, `file`, `main`, `model`, `parser`, `processing`, `tree` e `util`) e `--add-opens jdk.compiler/com.sun.tools.javac.<pacote>=ALL-UNNAMED` (para `code` e `comp`), conforme a documentação de instalação do Error Prone. O NullAway também tem um modo JSpecify completo (`-XepOpt:NullAway:JSpecifyMode=true`, que checa genéricos e exige um `javac` recente); consulte a página de configuração dele antes de ligar, porque o suporte ainda evolui. As versões acima são as de nov/2026.

## As fronteiras

Dentro do código bem anotado, o compilador ajuda. Nas **fronteiras** (dados vindos de APIs, do banco, de arquivos, de bibliotecas não anotadas, de reflexão como no Jackson e no JPA), as anotações não garantem nada: o JSON pode simplesmente não ter o campo. Nesses pontos, valide explicitamente e falhe cedo, com uma mensagem clara:

```java
import java.util.List;
import java.util.Objects;

public class Acordo {
    private final AcordoId id;
    private final DividaId dividaId;
    private final List<Parcela> parcelas;

    public Acordo(AcordoId id, DividaId dividaId, List<Parcela> parcelas) {
        this.id = Objects.requireNonNull(id, "id");
        this.dividaId = Objects.requireNonNull(dividaId, "dividaId");
        if (parcelas.isEmpty()) throw new IllegalArgumentException("acordo sem parcelas");
        this.parcelas = List.copyOf(parcelas);       // também rejeita elementos nulos
    }
}
```

Na API, Bean Validation (`@NotNull`, `@NotBlank`) dá ao cliente uma mensagem amigável; no domínio, a validação no construtor garante a regra em qualquer caminho (aula 1.1). As duas se complementam.

Cada fronteira tem a sua forma de reforçar o contrato:

- **JSON (Jackson):** um campo ausente vira `null` em silêncio. O Jackson tem `DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES` e `FAIL_ON_NULL_CREATOR_PROPERTIES` (existem também na versão 3, usada pelo Spring Boot 4) para recusar o JSON incompleto na entrada, e a validação do construtor do record cobre o resto.
- **Banco (JPA):** alinhe a nulabilidade do campo com a coluna: campo não nulo, coluna `NOT NULL` (e `@Column(nullable = false)`, que também gera o DDL certo). Assim o banco recusa o que o código não aceita.
- **Futuro:** a plataforma Java discute tipos que dizem "não nulo" na própria linguagem (no contexto do Project Valhalla); até lá, e no Java 25, a convenção com anotações e ferramentas continua sendo o caminho.

**Falhar cedo** importa porque um `null` que entra num objeto só explode muito depois, longe da origem, quando já não se sabe de onde ele veio. Um `requireNonNull` no construtor aponta exatamente a entrada errada.

## Design by contract

A ideia de **pré-condições** (o que o método exige de quem chama), **pós-condições** (o que ele garante ao terminar) e **invariantes** (o que vale sempre para o objeto; aula 21.8) é o "design by contract". Em Java, ela aparece como:

- validação no início dos métodos públicos (pré-condições);
- tipos que não aceitam valores inválidos, como value objects (aula 4.5);
- testes que verificam as garantias, inclusive com propriedades (aula 5.9);
- `assert`, que vem **desligado por padrão na JVM** em qualquer ambiente (liga-se com `-ea`, e o Surefire liga nos testes). O código "funciona" nos testes e a verificação some em produção, por isso `assert` nunca valida entrada nem regra de negócio.

**Exercício:** marque um pacote do projeto integrador com `@NullMarked`, anote os poucos valores realmente opcionais com `@Nullable`, configure o Error Prone com o NullAway no Maven (como mostrado acima) e corrija todos os avisos. Anote quantos possíveis `NullPointerException` ele encontrou.

- [ ] Tenho uma convenção clara de nulabilidade no projeto
- [ ] Sei usar JSpecify e verificar com NullAway (`@NullMarked` sozinho não liga a checagem)
- [ ] Sei onde `Optional` cabe (retorno) e onde não (campo, parâmetro)
- [ ] Valido contratos nas fronteiras (JSON, JPA, API) e falho cedo
- [ ] Sei por que `assert` não serve para regras de negócio

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-20 — Null safety with JSpecify and NullAway](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-20-null-safety-with-jspecify-and-nullaway.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Spring Framework 7.0, JSpecify 1.0.1), Error Prone 2.53.0, NullAway 0.14.4

---

[← 4.8 Tratamento de erros](08-tratamento-de-erros.md) · [← Índice](README.md)

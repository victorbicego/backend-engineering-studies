# 1.1 Records

Um record é uma classe de dados imutável cuja identidade é dada pelos seus valores. Você declara os componentes e o compilador gera o resto. A ideia central não é economizar linhas: é declarar que aquele tipo **é apenas os seus dados**. Dois records com os mesmos valores são iguais, assim como dois números 5 são iguais, e não existe "o mesmo período com outro estado interno escondido".

## O que o compilador gera

Para `record Periodo(LocalDate inicio, LocalDate fim)`, o compilador cria:

- uma classe `final` que estende `java.lang.Record`;
- um campo `private final` para cada componente;
- o **construtor canônico**, com todos os componentes na ordem declarada;
- um método de acesso por componente, com o mesmo nome (`inicio()`, e não `getInicio()`);
- `equals` e `hashCode` que comparam todos os componentes;
- `toString` no formato `Periodo[inicio=2026-01-01, fim=2026-01-31]`.

Não há mágica em tempo de execução: o desempenho é o de uma classe comum escrita à mão. `equals`, `hashCode` e `toString` são gerados via `invokedynamic`, o que deixa o bytecode pequeno, mas o custo de executá-los é equivalente ao de uma implementação manual.

## Antes e depois

```java
// Antes: 40 linhas para um valor simples, e fácil de esquecer de atualizar equals/hashCode
public final class Periodo {
    private final LocalDate inicio;
    private final LocalDate fim;
    public Periodo(LocalDate inicio, LocalDate fim) { this.inicio = inicio; this.fim = fim; }
    public LocalDate getInicio() { return inicio; }
    public LocalDate getFim() { return fim; }
    @Override public boolean equals(Object o) { /* ... */ }
    @Override public int hashCode() { /* ... */ }
    @Override public String toString() { /* ... */ }
}

// Depois: o mesmo contrato, com validação e comportamento
public record Periodo(LocalDate inicio, LocalDate fim) {
    public Periodo {                                   // construtor compacto
        Objects.requireNonNull(inicio, "inicio");
        Objects.requireNonNull(fim, "fim");
        if (fim.isBefore(inicio)) throw new IllegalArgumentException("fim antes do início");
    }
    public long dias() { return ChronoUnit.DAYS.between(inicio, fim); }
    public boolean contem(LocalDate data) { return !data.isBefore(inicio) && !data.isAfter(fim); }
    public static Periodo doMes(YearMonth mes) { return new Periodo(mes.atDay(1), mes.atEndOfMonth()); }
}
```

O ganho mais importante do "depois" não é o tamanho: é que **não existe** um `Periodo` inválido em lugar nenhum do sistema. Se o objeto existe, a validação já passou. Quem recebe um `Periodo` não precisa revalidar.

## O construtor compacto

O construtor compacto não repete a lista de parâmetros nem atribui os campos. Você valida e, se quiser, **reatribui o parâmetro**; o compilador atribui os campos no final, com os valores que os parâmetros tiverem naquele momento:

```java
public record Dinheiro(BigDecimal valor, Currency moeda) {
    public Dinheiro {
        Objects.requireNonNull(valor, "valor");
        Objects.requireNonNull(moeda, "moeda");
        int casas = moeda.getDefaultFractionDigits();
        if (casas < 0) throw new IllegalArgumentException("moeda sem casas decimais definidas: " + moeda);
        if (valor.signum() < 0) throw new IllegalArgumentException("valor negativo: " + valor);
        valor = valor.setScale(casas, RoundingMode.UNNECESSARY);   // normaliza; rejeita casas a mais
    }
}
```

Você não pode escrever `this.valor = ...` dentro do construtor compacto; a atribuição é sempre a implícita do final. Se precisar de uma lógica muito diferente, pode declarar o construtor canônico completo (com parâmetros e atribuições explícitas), mas quase nunca é necessário.

Duas decisões de design escondidas nesse exemplo. Primeira: `getDefaultFractionDigits()` devolve `-1` para pseudomoedas (como `XXX`), e `setScale(-1, ...)` arredondaria para dezenas, então a moeda é rejeitada. Segunda: com `RoundingMode.UNNECESSARY`, `10.005` em euros lança `ArithmeticException` em vez de virar `10.00` em silêncio; num sistema financeiro, arredondar entrada sem avisar costuma esconder erro de quem chamou. Quando o arredondamento é a regra do negócio, faça-o de forma explícita onde ele acontece (por exemplo, em `multiplicar`, com `HALF_EVEN`).

O código do módulo (`01-modern-java/src`) segue essa versão, com nomes em inglês: `Money`, `plus`, `minus` e `times` correspondem a `Dinheiro`, `somar`, `subtrair` e `multiplicar`, e `Money.of("10.50", "EUR")` faz o papel de `Dinheiro.euros("10.50")`.

Construtores adicionais são permitidos, desde que chamem o canônico: `public Periodo(YearMonth mes) { this(mes.atDay(1), mes.atEndOfMonth()); }`. Na prática, **fábricas estáticas com nome** (`Periodo.doMes(...)`, `Dinheiro.euros("10.50")`) costumam ser mais legíveis que vários construtores, porque o nome explica a intenção.

## O que um record pode e não pode ter

| Pode | Não pode |
| --- | --- |
| Métodos de instância e estáticos | Estender outra classe (já estende `Record`) |
| Campos e inicializadores **estáticos** | Declarar campos de instância além dos componentes |
| Construtores adicionais e fábricas | Ser estendido (é implicitamente `final`) |
| Implementar interfaces (inclusive seladas, aula 1.2) | Ter setters que mudam o estado |
| Ser genérico: `record Pagina<T>(List<T> itens, String cursor)` | Ter campos não `final` |
| Sobrescrever os acessores, `equals`, `hashCode` e `toString` | |
| Ser declarado dentro de um método (record local) ou de outra classe (é implicitamente `static`) | |

Records locais são úteis para resultados intermediários dentro de um método, por exemplo num stream que precisa carregar dois valores juntos, sem poluir o pacote com uma classe pública.

## Vantagens

- **Correção:** `equals` e `hashCode` sempre consistentes com os campos. Um campo novo entra automaticamente nos dois, eliminando uma fonte clássica de bugs em chaves de `HashMap` e `Set`.
- **Imutabilidade por padrão:** podem ser compartilhados entre threads sem sincronização (tópico 3), usados como chave de mapa e cacheados sem medo.
- **Intenção explícita:** quem lê sabe que o tipo é um valor, sem comportamento escondido.
- **Integração com pattern matching:** records podem ser desestruturados em `switch` (aula 1.3). Classes comuns e Lombok não oferecem isso.
- **Suporte do ecossistema:** Jackson (desde a 2.12, e nativo no Jackson 3, padrão do Spring Boot 4), Bean Validation, Spring MVC, Spring Data (projeções) e Hibernate (como embeddable, desde a versão 6.2) entendem records.
- **Serialização mais segura:** a desserialização Java de records passa sempre pelo construtor canônico, então a validação não pode ser contornada.

## Desvantagens e limites

- **Imutabilidade rasa:** se um componente é uma lista, quem tem a referência original pode alterá-la. Copie no construtor compacto com `List.copyOf(itens)`, que cria uma cópia imutável e também rejeita elementos nulos.
- **Arrays como componente:** `equals` compara a referência do array, não o conteúdo, e o array continua mutável. Prefira `List`, ou sobrescreva `equals`, `hashCode` e o acessor (devolvendo uma cópia).
- **Sem herança de implementação:** não dá para fazer `record Pf extends Pessoa`. Para variações, use uma interface (de preferência selada) implementada por vários records.
- **Sem builder nativo:** records com muitos componentes ficam difíceis de construir. A linguagem ainda não tem uma forma nativa de criar uma cópia alterando um campo; escreva métodos `comVencimento(LocalDate novo)` à mão quando precisar, ou repense: um record com 12 componentes geralmente é um sinal de que faltam tipos menores.
- **`toString` expõe tudo:** um `Devedor[nome=..., email=..., iban=...]` num log vaza dados pessoais. Em records com dados sensíveis, sobrescreva `toString` mascarando os campos.
- **Não servem como entidade JPA** (detalhes abaixo).

## Records, Lombok e JPA

**Record ou Lombok `@Value`?** Os dois geram classes imutáveis com `equals`/`hashCode`. As diferenças práticas: records são da linguagem (não precisam de processador de anotações nem de plugin na IDE, e não quebram em upgrades de JDK, o problema mais comum do Lombok), funcionam com pattern matching e têm acessores sem `get`. O Lombok ainda oferece `@Builder` e `@With`, úteis para objetos grandes. Em código novo, prefira records para valores; mantenha Lombok só onde ele resolve algo que records não resolvem.

**Por que não usar record como entidade JPA?** Uma entidade tem identidade própria (o ID), muda de estado ao longo do tempo e é gerenciada pelo Hibernate, que precisa de um construtor sem argumentos, de campos mutáveis (para carregar e fazer dirty checking) e de criar proxies por subclasse para lazy loading. Records não atendem a nenhum desses requisitos e, além disso, têm igualdade por valor, enquanto duas entidades com os mesmos dados e IDs diferentes são coisas diferentes. Onde records **funcionam bem** com persistência:

- como `@Embeddable` (por exemplo, `Dinheiro` ou `Endereco` dentro de uma entidade), desde o Hibernate 6.2;
- como projeções e DTOs de consulta (`select new com.exemplo.ResumoFatura(f.id, f.valor) from Fatura f`, ou interfaces/records em métodos do Spring Data);
- com `JdbcClient`, mapeando linhas diretamente para records.

## Detalhes que costumam pegar

- **`BigDecimal` e igualdade:** `new BigDecimal("10.5").equals(new BigDecimal("10.50"))` é `false`, porque `equals` de `BigDecimal` compara também a escala. Um record com um `BigDecimal` herda esse comportamento. Por isso o exemplo de `Dinheiro` normaliza a escala no construtor compacto: depois disso, valores iguais têm a mesma representação e o `equals` do record funciona como o negócio espera.
- **Anotações nos componentes:** uma anotação escrita no componente (`record NovaFatura(@NotBlank String devedor)`) é propagada para o parâmetro do construtor, o campo e o acessor, conforme os alvos que a anotação aceita. É assim que Bean Validation e Jackson funcionam com records sem configuração extra.
- **Sobrescrever um acessor** é permitido (por exemplo, para devolver uma cópia defensiva), mas ele precisa ser `public` e ter o mesmo tipo de retorno. Use com moderação: quem chama espera que `valor()` devolva exatamente o componente.
- **Nulos:** o record não rejeita `null` por conta própria. Se um componente é obrigatório, valide no construtor compacto; se é opcional, deixe isso explícito (aula 1.6 e aula 4.9).
- **Validação no construtor e Bean Validation se complementam:** as anotações validam a entrada da API e devolvem mensagens amigáveis ao cliente; a validação no construtor protege as regras do domínio em qualquer caminho, inclusive em código que não passa pela API.

## Quando usar e quando evitar

**Use quando:** DTOs de API (requisição e resposta), value objects do domínio (`Dinheiro`, `Periodo`, `Iban`, `Email`), eventos, comandos, chaves compostas de mapas, resultados de métodos com vários valores, projeções de consulta.

**Evite quando:** o objeto tem identidade que não depende dos valores (entidades JPA, agregados), precisa mudar de estado ao longo da vida, ou precisa ser estendido por herança.

**Exercício:** crie o record `Dinheiro(BigDecimal valor, Currency moeda)` com: validação de nulos e de valor negativo; normalização para a escala da moeda (2 casas no euro), rejeitando entradas com mais casas do que a moeda aceita; métodos `somar`, `subtrair` (lançando exceção se ficar negativo) e `multiplicar(BigDecimal fator)`, que arredonda o resultado com `HALF_EVEN`; e uma fábrica `Dinheiro.euros(String valor)`. Escreva testes que provem que `Dinheiro.euros("10.5")` é igual a `Dinheiro.euros("10.50")` e que `Dinheiro.euros("10.005")` é rejeitado.

- [ ] Sei o que o compilador gera para um record
- [ ] Sei escrever um construtor compacto com validação e normalização
- [ ] Sei garantir imutabilidade profunda com `List.copyOf`
- [ ] Sei por que records não servem como entidade JPA e onde eles funcionam bem com persistência
- [ ] Sei explicar a diferença entre record e Lombok `@Value`
- [ ] Sei por que a escala do `BigDecimal` afeta o `equals` de um record, e por que rejeitar casas a mais é mais seguro do que arredondar em silêncio

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-01 — `Money` value object](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-01-money-value-object.md)
- [P1-02 — Creditors and debtors](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-02-creditors-and-debtors.md)

**Versões verificadas em nov/2026:** Java 25 (records finais desde o Java 16), Spring Boot 4.1 com Jackson 3, Hibernate (records como embeddable desde o 6.2)

---

[← Índice](README.md) · [1.2 Sealed classes e interfaces →](02-sealed-classes-e-interfaces.md)

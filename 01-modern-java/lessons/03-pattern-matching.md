# 1.3 Pattern matching

Pattern matching junta numa só operação três passos que antes eram separados: **testar o tipo**, **fazer o cast** e **extrair os dados**. O resultado é código mais curto e, principalmente, mais seguro: o compilador passa a verificar se você tratou todos os casos e se não existe um caso impossível de alcançar. Ele aparece em três formas, que se combinam.

## 1. `instanceof` com variável (Java 16)

```java
// Antes
if (obj instanceof Paga) {
    Paga p = (Paga) obj;
    registrar(p.dataPagamento());
}
// Depois
if (obj instanceof Paga p) registrar(p.dataPagamento());
```

A variável `p` só existe onde o compilador consegue provar que o teste foi verdadeiro (isso se chama *flow scoping*). Isso permite o estilo de "sair cedo" e o uso com `&&`:

```java
void processar(Object obj) {
    if (!(obj instanceof Paga p)) return;
    registrar(p.dataPagamento());              // p está disponível aqui
}

boolean pagaAte(Object obj, LocalDate limite) {
    return obj instanceof Paga p && !p.dataPagamento().isAfter(limite);   // vale também com &&
}
```

A regra por trás do primeiro exemplo: quando o `if` não completa normalmente (termina em `return` ou `throw`), a variável fica disponível no **resto do bloco**. Por isso, nesse mesmo bloco, escrever outro `obj instanceof Paga p` não compila (`variable p is already defined`).

## 2. `switch` com padrões de tipo e guards (Java 21)

```java
String descricao(StatusCobranca status) {
    return switch (status) {
        case Aberta a when a.vencimento().isBefore(LocalDate.now(relogio)) -> "Vencida desde " + a.vencimento();
        case Aberta a        -> "Vence em " + a.vencimento();
        case EmNegociacao n  -> "Acordo em " + n.parcelas() + " parcelas";
        case Paga p          -> "Paga em " + p.dataPagamento();
        case Cancelada c     -> "Cancelada: " + c.motivo();
    };
}
```

Cada `case` testa o tipo e já entrega a variável com o tipo certo. O `when` é um **guard**: uma condição extra que precisa ser verdadeira para o caso valer.

## 3. Record patterns (Java 21)

Record patterns desestruturam um record nos seus componentes, inclusive de forma aninhada:

```java
BigDecimal taxaMensal(StatusCobranca status, LocalDate hoje) {
    return switch (status) {
        case Aberta(var venc) when venc.isBefore(hoje)   -> new BigDecimal("0.02");   // vencida
        case Aberta _                                     -> BigDecimal.ZERO;
        case EmNegociacao(int parcelas, var _) when parcelas > 12 -> new BigDecimal("0.015");
        case EmNegociacao _                               -> new BigDecimal("0.01");
        case Paga _, Cancelada _                          -> BigDecimal.ZERO;
    };
}

// Desestruturação aninhada
record Endereco(String cidade, String pais) {}
record Devedor(String nome, Endereco endereco) {}

String canal(Devedor d) {
    return switch (d) {
        case Devedor(var nome, Endereco(var cidade, var pais)) when pais.equals("DE") -> "carta";
        case Devedor _ -> "email";
    };
}
```

`var` dentro do padrão infere o tipo do componente; você também pode escrever o tipo explicitamente (`int parcelas`). Record patterns funcionam em `switch` e em `instanceof` (`if (d instanceof Devedor(var nome, Endereco(_, var pais)))`).

**Padrão de tipo ou record pattern?** Use o padrão de tipo (`case Paga p`) quando precisa do objeto inteiro ou de muitos componentes; use o record pattern quando precisa de poucos componentes, ou quando quer testar algo dentro de um componente aninhado. Desestruturar um record com oito componentes para usar um só deixa o código pior, não melhor.

## As regras que o compilador aplica

- **Exaustividade:** um `switch` que devolve valor (switch expression) ou que tem padrões precisa cobrir todos os casos possíveis. Sobre um tipo selado, isso significa tratar todos os subtipos permitidos.
- **Dominância:** um caso que nunca poderia ser alcançado é erro de compilação. `case Aberta a` antes de `case Aberta a when ...` não compila, porque o primeiro já captura tudo. Por isso, casos **mais específicos (com `when`) vêm antes** dos gerais.
- **Guards não contam para a exaustividade:** `case Aberta a when ...` sozinho não cobre `Aberta`; é preciso também um `case Aberta a` (ou `Aberta _`) sem guard.
- **`_` (Java 22+)** marca componentes ou variáveis que você não vai usar, e deixa explícito para quem lê que aquilo é ignorado de propósito.

## Por que evitar `default` em switch sobre tipos selados

Com `default`, o código continua compilando quando surge um subtipo novo, e o caso novo cai silenciosamente no `default`, quase sempre com o comportamento errado. Sem `default`, o compilador lista todos os lugares que precisam decidir o que fazer com o caso novo. Essa é a principal vantagem de combinar sealed com pattern matching; um `default` joga ela fora.

O mesmo vale para switch sobre **enums** usado como expressão: sem `default`, uma constante nova gera erro de compilação.

## Detalhes importantes

- **`null`:** um `switch` com padrões lança `NullPointerException` se o valor for `null`, a menos que exista `case null` (que pode ser combinado: `case null, default -> ...`). Na prática, o melhor é não deixar `null` chegar ao switch: valide antes ou use tipos que não aceitam `null` (aula 4.9).
- **E se um subtipo for adicionado sem recompilar o código que faz o switch?** Isso só acontece quando partes do sistema são compiladas separadamente (por exemplo, uma biblioteca atualizada sem recompilar a aplicação). Nesse caso, em tempo de execução, o switch lança `MatchException` em vez de executar um caso errado. Dentro de um mesmo serviço compilado junto, o compilador já impede o problema.
- **`MatchException` também por acessor:** na desestruturação de um record pattern o Java chama os acessores do record; se um deles lançar exceção, o `switch` lança `MatchException` (com a causa original) em vez de propagar a exceção diretamente.
- **Desempenho:** o switch com padrões é compilado para uma instrução `invokedynamic` que o JIT otimiza. Espere desempenho comparável ao de uma cadeia de `instanceof` escrita à mão; a implementação interna mudou entre versões do JDK, então, se isso importar no seu caminho crítico, meça com JMH (aula 2.7) em vez de assumir que um é mais rápido.
- **Pattern matching não substitui polimorfismo em todos os casos.** Ele brilha quando as variações são fechadas e as operações ficam fora dos tipos (aula 1.4). Se cada tipo tem comportamento próprio e complexo, um método polimórfico continua sendo a melhor escolha.
- **Tipos primitivos em padrões** (`case int i when i > 10`) ainda estão em preview no Java 25; não use em produção.

## Vantagens e desvantagens

| Vantagens | Desvantagens |
| --- | --- |
| Menos código e nenhum cast manual (nenhum `ClassCastException` possível) | Requer Java 21+ para switch com padrões e record patterns |
| Exaustividade e dominância verificadas pelo compilador | Desestruturação de records grandes fica verbosa e frágil a mudanças na ordem dos componentes |
| Lógica de cada caso fica visível num só lugar | Fácil de abusar: switches enormes espalhados pelo código podem esconder que faltava um tipo ou um método |
| Funciona muito bem com records e sealed | Se um acessor lança exceção durante a desestruturação, o resultado é `MatchException` |

**Exercício:** escreva um switch exaustivo que gera o texto de uma notificação para cada `StatusCobranca`, usando record patterns para extrair os dados de cada estado. Depois adicione o estado `Protestada(LocalDate data, String cartorio)` e corrija os erros de compilação que aparecerem.

- [ ] Sei usar as três formas de pattern matching
- [ ] Sei usar record patterns aninhados e guards `when`
- [ ] Sei por que evitar `default` em switch sobre tipos selados
- [ ] Sei como o switch com padrões trata `null`
- [ ] Sei explicar dominância e por que guards não contam para a exaustividade
- [ ] Sei quando preferir padrão de tipo a record pattern

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-03 — Invoice status as a sealed interface](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-03-invoice-status-as-a-sealed-interface.md)

**Versões verificadas em nov/2026:** Java 25 (`instanceof` com padrão final no 16; switch com padrões e record patterns finais no 21; `_` final no 22; padrões com tipos primitivos ainda em preview no 25 e no 27)

---

[← 1.2 Sealed classes e interfaces](02-sealed-classes-e-interfaces.md) · [← Índice](README.md) · [1.4 Data-oriented programming →](04-data-oriented-programming.md)

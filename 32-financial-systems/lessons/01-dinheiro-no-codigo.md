# 32.1 Dinheiro no código

Erros com dinheiro são caros, difíceis de detectar e, num sistema de cobrança, têm consequências jurídicas. As regras básicas (tópicos 1 e 7) são: `BigDecimal` no Java e `numeric` no banco, nunca `double`; sempre com a moeda; e um value object `Dinheiro` que concentra essas regras. Os detalhes que diferenciam um especialista:

- **Escala e arredondamento explícitos.** Defina quando arredondar (ao final de cada cálculo? só no valor final?) e como (`HALF_EVEN`, o arredondamento bancário, reduz o viés em grandes volumes; `HALF_UP` é o que muitas pessoas esperam). A regra precisa ser a mesma em todo o sistema e, muitas vezes, é definida por contrato ou por lei.
- **`BigDecimal.equals` compara a escala:** `new BigDecimal("10.0").equals(new BigDecimal("10.00"))` é `false`. Use `compareTo`, ou normalize a escala no construtor do value object.
- **Moedas têm casas decimais diferentes:** o euro e o franco suíço têm 2; o iene tem 0. Use `Currency.getDefaultFractionDigits()`.
- **Nunca some moedas diferentes** sem uma conversão explícita, com a taxa e a data registradas.
- **Divisão sem perder centavos:** dividir 100,00 em 3 parcelas não dá 33,33 três vezes (somaria 99,99). Distribua o resto de forma determinística:

```java
// Divide um valor em n parcelas que somam exatamente o total
List<Dinheiro> dividir(Dinheiro total, int parcelas) {
    int casas = total.moeda().getDefaultFractionDigits();
    long menorUnidade = total.valor().movePointRight(casas).longValueExact();   // centavos
    long base = menorUnidade / parcelas;
    long resto = menorUnidade % parcelas;
    var resultado = new ArrayList<Dinheiro>();
    for (int i = 0; i < parcelas; i++) {
        long valor = base + (i < resto ? 1 : 0);           // os primeiros recebem um centavo a mais
        resultado.add(new Dinheiro(BigDecimal.valueOf(valor, casas), total.moeda()));
    }
    return resultado;
}
// dividir(100,00 EUR, 3) -> [33,34, 33,33, 33,33]

// Divisão proporcional (por exemplo, um pagamento distribuído entre principal, juros e custas)
// segue a mesma ideia: calcular cada parte arredondada para baixo e distribuir os centavos restantes.
```

- **Valores com mais precisão internamente:** taxas de juros e de câmbio têm mais casas que o dinheiro (por exemplo, 0,0412 ou 1,0837). Calcule com mais precisão e arredonde **uma vez**, no valor final em dinheiro.
- **Bibliotecas:** a JSR 354 (com a implementação Moneta) oferece tipos de dinheiro e conversão; muitos sistemas preferem um value object próprio, simples e com as regras do negócio.

**Por que `BigDecimal` com `String` no construtor?** Porque `new BigDecimal(0.1)` recebe o `double` já impreciso e guarda exatamente esse valor impreciso (0.1000000000000000055511151231257827...). Use `new BigDecimal("0.1")` ou `BigDecimal.valueOf(0.1)`, que parte da representação textual. E, de preferência, nunca deixe o dinheiro passar por `double` em nenhum ponto: nem no JSON (aula 9.8), nem no banco (aula 7.6).

**E guardar em centavos como `long`?** É uma alternativa válida e rápida, usada por muitos sistemas de pagamento, desde que a moeda (e as suas casas decimais) esteja sempre junto. O cuidado é com cálculos que geram frações (juros, divisões): eles precisam de mais precisão e de uma regra de arredondamento explícita antes de voltar para centavos.

**Exercício:** complete o record `Dinheiro` do tópico 1 com: escala pela moeda, `compareTo`, proibição de operações entre moedas diferentes, `dividir` em parcelas e `distribuirProporcionalmente` (um pagamento entre principal, juros e custas, na proporção de cada um). Escreva testes de propriedade (tópico 5) provando que as partes sempre somam o total.

- [ ] Sei as regras de escala, arredondamento e moeda
- [ ] Sei dividir e distribuir valores sem perder centavos
- [ ] Arredondo uma vez, no valor final
- [ ] Sei por que nunca criar BigDecimal a partir de double

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-19 — `Money`: currency scale, split and proportional allocation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-19-money-currency-scale-split-and-proportional-allocation.md)

---

[← Índice](README.md) · [32.2 Contabilidade de partidas dobradas e ledgers →](02-contabilidade-de-partidas-dobradas-e-ledgers.md)

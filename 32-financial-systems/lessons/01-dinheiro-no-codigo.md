# 32.1 Dinheiro no código

Erros com dinheiro são caros, difíceis de detectar e, num sistema de cobrança, têm consequências jurídicas. As regras básicas (tópicos 1 e 7) são: `BigDecimal` no Java e `numeric` no banco, nunca `double`; sempre com a moeda; e um value object `Dinheiro` que concentra essas regras. Os detalhes que diferenciam um especialista:

- **Escala e arredondamento explícitos.** Defina quando arredondar (ao final de cada cálculo? só no valor final?) e como (`HALF_EVEN`, o arredondamento bancário, reduz o viés em grandes volumes; `HALF_UP` é o que muitas pessoas esperam). A regra precisa ser a mesma em todo o sistema e, muitas vezes, é definida por contrato ou por lei.
- **`BigDecimal.equals` compara a escala:** `new BigDecimal("10.0").equals(new BigDecimal("10.00"))` é `false`. Use `compareTo`, ou normalize a escala no construtor do value object.
- **Moedas têm casas decimais diferentes:** o euro e o franco suíço têm 2; o iene tem 0. Use `Currency.getDefaultFractionDigits()`, e rejeite o resultado `-1`, que o JDK devolve para pseudomoedas (como `XXX` e `XAU`).
- **Nunca some moedas diferentes** sem uma conversão explícita, com a taxa e a data registradas.
- **Divisão sem perder centavos:** dividir 100,00 em 3 parcelas não dá 33,33 três vezes (somaria 99,99). Distribua o resto de forma determinística, trabalhando com o valor absoluto e reaplicando o sinal (estornos e notas de crédito são totais negativos):

```java
// Divide um valor em n parcelas que somam exatamente o total (aceita total negativo ou zero)
List<Dinheiro> dividir(Dinheiro total, int parcelas) {
    if (parcelas <= 0) throw new IllegalArgumentException("parcelas deve ser maior que zero");
    int casas = total.moeda().getDefaultFractionDigits();
    long menorUnidade = total.valor().movePointRight(casas).longValueExact();   // centavos, pode ser negativo
    long sinal = Long.signum(menorUnidade);
    long abs = Math.absExact(menorUnidade);
    long base = abs / parcelas;
    long resto = abs % parcelas;
    var resultado = new ArrayList<Dinheiro>();
    for (int i = 0; i < parcelas; i++) {
        long valor = sinal * (base + (i < resto ? 1 : 0));   // os primeiros recebem uma unidade a mais, no sinal do total
        resultado.add(new Dinheiro(BigDecimal.valueOf(valor, casas), total.moeda()));
    }
    return resultado;
}
// dividir(100,00 EUR, 3)  -> [33,34, 33,33, 33,33]
// dividir(-100,00 EUR, 3) -> [-33,34, -33,33, -33,33]   (sem tratar o sinal, o resto seria perdido e a soma daria -99,99)
```

Dividir **não** é a mesma coisa que distribuir um pagamento entre componentes de uma dívida. São dois problemas diferentes:

- **Alocação por prioridade (um pagamento entre custas, juros e principal):** não é proporcional. Cada componente é quitado inteiro, na ordem, até o dinheiro acabar. A ordem é definida por lei ou por contrato (na Alemanha, a regra supletiva do § 367 BGB aplica o pagamento insuficiente primeiro às custas, depois aos juros e por último ao principal; confirme com o jurídico), e por isso deve ser configurável:

```java
enum Componente { CUSTAS, JUROS, PRINCIPAL }
record Alocacao(Map<Componente, BigDecimal> porComponente, BigDecimal sobra) {}

Alocacao alocarPorPrioridade(BigDecimal pagamento, Map<Componente, BigDecimal> emAberto, List<Componente> ordem) {
    var alocado = new EnumMap<Componente, BigDecimal>(Componente.class);
    var restante = pagamento;
    for (var componente : ordem) {
        var parte = restante.min(emAberto.getOrDefault(componente, BigDecimal.ZERO));
        alocado.put(componente, parte);
        restante = restante.subtract(parte);
    }
    return new Alocacao(alocado, restante);   // a sobra vira crédito ou devolução
}
```

- **Rateio proporcional (por exemplo, um valor repartido entre vários credores, na proporção de cada crédito):** aqui sim se calcula cada parte proporcional ao peso, arredondada para baixo, e os centavos que sobraram vão para as partes com os **maiores restos** (empate: o menor índice, para o resultado ser determinístico):

```java
// Rateia o total (em unidades menores) na proporção dos pesos; as partes somam exatamente o total
long[] ratear(long total, long[] pesos) {
    long somaPesos = Arrays.stream(pesos).sum();
    if (somaPesos <= 0 || Arrays.stream(pesos).anyMatch(p -> p < 0)) throw new IllegalArgumentException("pesos inválidos");
    long sinal = Long.signum(total);
    long abs = Math.absExact(total);
    long[] partes = new long[pesos.length];
    long[] restos = new long[pesos.length];
    long distribuido = 0;
    for (int i = 0; i < pesos.length; i++) {
        long produto = Math.multiplyExact(abs, pesos[i]);
        partes[i] = produto / somaPesos;                      // arredonda para baixo
        restos[i] = produto % somaPesos;
        distribuido += partes[i];
    }
    var porMaiorResto = new ArrayList<Integer>();
    for (int i = 0; i < pesos.length; i++) porMaiorResto.add(i);
    porMaiorResto.sort(Comparator.comparingLong((Integer i) -> restos[i]).reversed().thenComparingInt(i -> i));
    for (int k = 0; k < abs - distribuido; k++) partes[porMaiorResto.get(k)]++;
    for (int i = 0; i < partes.length; i++) partes[i] *= sinal;
    return partes;
}
// ratear(10, {1, 2}) -> {3, 7};  ratear(-100, {1, 1, 1}) -> {-34, -33, -33}
```

- **Valores com mais precisão internamente:** taxas de juros e de câmbio têm mais casas que o dinheiro (por exemplo, 0,0412 ou 1,0837). Calcule com mais precisão e arredonde **uma vez**, no valor final em dinheiro.
- **Bibliotecas:** a JSR 354 (com a implementação Moneta) oferece tipos de dinheiro e conversão; muitos sistemas preferem um value object próprio, simples e com as regras do negócio.

**Por que `BigDecimal` com `String` no construtor?** Porque `new BigDecimal(0.1)` recebe o `double` já impreciso e guarda exatamente esse valor impreciso (0.1000000000000000055511151231257827...). Use `new BigDecimal("0.1")` ou `BigDecimal.valueOf(0.1)`, que parte da representação textual. E, de preferência, nunca deixe o dinheiro passar por `double` em nenhum ponto: nem no JSON (aula 9.8), nem no banco (aula 7.6). No JSON, envie o valor como **string decimal** (`"19.90"`) ou como inteiro em unidades menores junto da moeda (`{"amountMinor": 1990, "currency": "EUR"}`): números JSON viram `double` em consumidores JavaScript e perdem precisão acima de 2^53.

**E guardar em centavos como `long`?** É uma alternativa válida e rápida, usada por muitos sistemas de pagamento, desde que a moeda (e as suas casas decimais) esteja sempre junto. O cuidado é com cálculos que geram frações (juros, divisões): eles precisam de mais precisão e de uma regra de arredondamento explícita antes de voltar para centavos.

**Franco suíço:** o arredondamento a 0,05 CHF (5 Rappen) existe só para dinheiro em espécie; valores contábeis e de cobrança seguem as 2 casas normais.

**Exercício:** complete o record `Dinheiro` do tópico 1 com: escala pela moeda, `compareTo`, proibição de operações entre moedas diferentes, `dividir` em parcelas, `alocarPorPrioridade` (um pagamento entre custas, juros e principal) e `ratear` (um valor entre vários credores, pelos maiores restos). Escreva testes de propriedade (tópico 5) provando que as partes sempre somam o total; o gerador de totais deve incluir **valores negativos e zero**, e os testes devem cobrir `parcelas <= 0`, JPY (0 casas) e uma pseudomoeda.

- [ ] Sei as regras de escala, arredondamento e moeda
- [ ] Sei dividir (inclusive totais negativos) e ratear valores sem perder centavos
- [ ] Sei a diferença entre alocar um pagamento por prioridade e ratear proporcionalmente
- [ ] Arredondo uma vez, no valor final
- [ ] Sei por que nunca criar BigDecimal a partir de double

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-19 — `Money`: currency scale, split and proportional allocation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-19-money-currency-scale-split-and-proportional-allocation.md)

**Versões verificadas em nov/2026:** Java 25 (`BigDecimal`, `Currency`), JSR 354 com Moneta 1.4.5.

---

[← Índice](README.md) · [32.2 Contabilidade de partidas dobradas e ledgers →](02-contabilidade-de-partidas-dobradas-e-ledgers.md)

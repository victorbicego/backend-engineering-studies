# 32.7 Juros, prazos e calendários

Cálculos com datas são uma fonte frequente de diferenças de centavos, e de reclamações. Pontos que precisam estar definidos explicitamente (normalmente pelo jurídico, pelo contrato ou por lei):

- **Convenção de contagem de dias:** como contar o período e o ano. As mais comuns são **ACT/365** (dias reais, ano de 365), **ACT/360** (dias reais, ano de 360; comum em mercados financeiros) e **30/360** (todo mês tem 30 dias). A mesma taxa dá valores diferentes em cada uma.
- **Juros simples ou compostos**, e com que periodicidade.
- **Data de início e de fim:** o dia do vencimento conta? O dia do pagamento conta?
- **Taxas variáveis no tempo:** na Alemanha, por exemplo, os juros de mora legais são definidos como pontos percentuais acima da taxa básica (Basiszinssatz), que o Bundesbank publica e que pode mudar a cada semestre; com consumidores e entre empresas, os pontos são diferentes (§ 288 do BGB). Um período que atravessa uma mudança de taxa precisa ser dividido.
- **Dias úteis, feriados e horários de corte:** vencimentos que caem em fins de semana ou feriados, e pagamentos que chegam depois do horário de corte do banco, só contam no dia útil seguinte. O calendário TARGET dos pagamentos em euro e os feriados estaduais alemães são diferentes entre si.
- **Fuso horário:** datas de negócio são `LocalDate` no fuso da operação (`Europe/Berlin`); instantes são `Instant`. Um pagamento feito à 0h30 em Berlim ainda é o dia anterior em UTC; converter instantes em datas no fuso errado move pagamentos de dia e, com isso, altera juros e prazos.

```java
// Juros simples ACT/365, dividindo o período quando a taxa muda
Dinheiro juros(Dinheiro principal, LocalDate de, LocalDate ate, NavigableMap<LocalDate, BigDecimal> taxaAnualDesde) {
    BigDecimal total = BigDecimal.ZERO;
    LocalDate inicio = de;
    while (inicio.isBefore(ate)) {
        BigDecimal taxa = taxaAnualDesde.floorEntry(inicio).getValue();          // taxa vigente no início do trecho
        LocalDate proximaMudanca = Optional.ofNullable(taxaAnualDesde.higherKey(inicio)).orElse(ate);
        LocalDate fim = proximaMudanca.isBefore(ate) ? proximaMudanca : ate;
        long dias = ChronoUnit.DAYS.between(inicio, fim);
        total = total.add(principal.valor().multiply(taxa).multiply(BigDecimal.valueOf(dias)));   // precisão total
        inicio = fim;
    }
    // divide pelo ano e arredonda UMA vez, no final (aula 32.1)
    return new Dinheiro(total.divide(BigDecimal.valueOf(365), 2, RoundingMode.HALF_EVEN), principal.moeda());
}

LocalDate proximoDiaUtil(LocalDate data, Set<LocalDate> feriados) {
    var dia = data;
    while (dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY || feriados.contains(dia)) {
        dia = dia.plusDays(1);
    }
    return dia;
}
```

Teste esses cálculos com **casos de referência** calculados e validados pela área responsável (planilhas aprovadas pelo jurídico ou pelo financeiro), incluindo anos bissextos, mudanças de taxa no meio do período, vencimentos em feriados e virada de ano. E com testes de propriedade (tópico 5): mais dias de atraso nunca geram menos juros.

**Por que tantos detalhes de calendário?** Porque uma diferença de um dia em milhões de dívidas é dinheiro de verdade, e porque as regras vêm de leis e contratos que precisam ser cumpridos exatamente. Cada convenção (contagem de dias, inclusão do primeiro e do último dia, feriados) deve ser explícita no código, com testes baseados em exemplos validados pelo jurídico ou pela área financeira, e nunca deduzida de um cálculo "que parece certo".

**Exercício:** implemente o cálculo de juros de mora com taxa variável por semestre e o ajuste para o próximo dia útil com os feriados de Berlim. Escreva 15 casos de referência, incluindo os casos de borda acima, e compare o resultado com uma planilha feita por você. Depois troque para ACT/360 e explique a diferença.

- [ ] Conheço as convenções de contagem de dias e o efeito de cada uma
- [ ] Trato mudanças de taxa, dias úteis, feriados e horários de corte
- [ ] Valido cálculos com casos de referência aprovados pelo negócio
- [ ] Testo cálculos de juros com exemplos validados pela área financeira ou jurídica

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-26 — Interest with day-count conventions, variable base rate and business days](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-26-interest-with-day-count-conventions-variable-base-rate-and-b.md)

---

[← 32.6 Consistência e idempotência em sistemas de pagamento](06-consistencia-e-idempotencia-em-sistemas-de-pagamento.md) · [← Índice](README.md) · [32.8 Auditoria, controles e regulação →](08-auditoria-controles-e-regulacao.md)

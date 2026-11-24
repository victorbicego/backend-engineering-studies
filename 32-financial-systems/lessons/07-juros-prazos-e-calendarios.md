# 32.7 Juros, prazos e calendários

Cálculos com datas são uma fonte frequente de diferenças de centavos, e de reclamações. Pontos que precisam estar definidos explicitamente (normalmente pelo jurídico, pelo contrato ou por lei):

- **Convenção de contagem de dias:** como contar o período e o ano. A mesma taxa dá valores diferentes em cada uma (tabela abaixo).
- **Juros simples ou compostos**, e com que periodicidade. Nos juros de mora alemães, a resposta é dada pela lei: **juros de mora não rendem juros** (§ 289 do BGB, a proibição de juros sobre juros), então o cálculo é simples, sobre o principal em aberto.
- **Data de início e de fim:** o dia do vencimento conta? O dia do pagamento conta?
- **Taxas variáveis no tempo:** na Alemanha, os juros de mora legais são definidos como pontos percentuais acima da taxa básica (*Basiszinssatz*), que o Bundesbank publica e que pode mudar a cada semestre (1º de janeiro e 1º de julho). Um período que atravessa uma mudança de taxa precisa ser dividido.
- **Pagamentos parciais:** cada pagamento reduz a base dos juros a partir da data em que foi recebido, e a lei define em que ordem ele é imputado (abaixo). Um cálculo com principal constante cobra juros sobre dinheiro que já foi pago.
- **Dias úteis, feriados e horários de corte:** vencimentos que caem em fins de semana ou feriados, e pagamentos que chegam depois do horário de corte do banco, só contam no dia útil seguinte. O calendário TARGET dos pagamentos em euro e os feriados estaduais alemães são diferentes entre si.
- **Fuso horário:** datas de negócio são `LocalDate` no fuso da operação (`Europe/Berlin`); instantes são `Instant`. Um pagamento feito à 0h30 em Berlim ainda é o dia anterior em UTC; converter instantes em datas no fuso errado move pagamentos de dia e, com isso, altera juros e prazos.

## Convenções de contagem de dias

| Convenção | Dias no período | Ano | Exemplo: 100.000 € a 5% de 31/01/2026 a 31/03/2026 |
|---|---|---|---|
| **ACT/365 Fixed** | dias reais (59) | 365 | 100.000 × 5% × 59/365 = **808,22 €** |
| **ACT/360** | dias reais (59) | 360 | 100.000 × 5% × 59/360 = **819,44 €** |
| **30/360 US** (*bond basis*) | 360 × Δanos + 30 × Δmeses + Δdias, com o dia 31 inicial tratado como 30 (e o 31 final como 30 se o inicial for 30 ou 31) | 360 | 60 dias → **833,33 €** |
| **30E/360** (*Eurobond*) | igual, mas **todo** dia 31, inicial ou final, vira 30 | 360 | 60 dias → **833,33 €** |
| **30E/360 ISDA** | como o 30E/360, e o **último dia de fevereiro** também vira 30 | 360 | difere do anterior em períodos que começam ou terminam em fevereiro |
| **ACT/ACT ISDA** | dias reais, separados por ano civil | 365 ou 366, conforme o ano | os dias de cada ano são divididos pelo tamanho daquele ano |

As variantes de 30/360 só divergem nos fins de mês e em fevereiro, e é justamente aí que aparecem as diferenças de centavos e as reclamações. Qual convenção vale para juros de mora é matéria **jurídica e contratual**: na prática alemã, é comum contar os dias reais sobre 365 (ou 366 em ano bissexto), mas confirme com o jurídico e registre a decisão.

```java
enum ConvencaoDias { ACT_365F, ACT_360, TRINTA_E_360 }

// Fração de ano entre duas datas (fim exclusivo), na convenção escolhida
BigDecimal fracaoAno(ConvencaoDias c, LocalDate de, LocalDate ate) {
    return switch (c) {
        case ACT_365F -> BigDecimal.valueOf(ChronoUnit.DAYS.between(de, ate)).divide(BigDecimal.valueOf(365), MathContext.DECIMAL128);
        case ACT_360  -> BigDecimal.valueOf(ChronoUnit.DAYS.between(de, ate)).divide(BigDecimal.valueOf(360), MathContext.DECIMAL128);
        case TRINTA_E_360 -> {
            int d1 = Math.min(de.getDayOfMonth(), 30), d2 = Math.min(ate.getDayOfMonth(), 30);
            long dias = 360L * (ate.getYear() - de.getYear()) + 30L * (ate.getMonthValue() - de.getMonthValue()) + (d2 - d1);
            yield BigDecimal.valueOf(dias).divide(BigDecimal.valueOf(360), MathContext.DECIMAL128);
        }
    };
}

// Juros simples, com a base reduzida por pagamentos e o período dividido nas mudanças de taxa
Dinheiro juros(Dinheiro principal, LocalDate de, LocalDate ate, NavigableMap<LocalDate, BigDecimal> taxaAnualDesde,
               NavigableMap<LocalDate, Dinheiro> pagamentosDeCapital, ConvencaoDias convencao) {
    if (taxaAnualDesde.floorKey(de) == null) {
        throw new IllegalArgumentException("Não há taxa cadastrada para " + de);    // erro explícito, e não um NPE
    }
    var marcos = new TreeSet<LocalDate>();                                         // onde a taxa ou a base mudam
    marcos.addAll(taxaAnualDesde.subMap(de, false, ate, false).keySet());
    marcos.addAll(pagamentosDeCapital.subMap(de, false, ate, false).keySet());
    marcos.add(ate);

    BigDecimal base = principal.valor();
    BigDecimal total = BigDecimal.ZERO;
    LocalDate inicio = de;
    for (LocalDate fim : marcos) {
        BigDecimal taxa = taxaAnualDesde.floorEntry(inicio).getValue();
        total = total.add(base.multiply(taxa).multiply(fracaoAno(convencao, inicio, fim)));   // precisão total
        if (pagamentosDeCapital.containsKey(fim)) base = base.subtract(pagamentosDeCapital.get(fim).valor());
        inicio = fim;
    }
    // arredonda UMA vez, no final, na escala da moeda (aula 32.1)
    int casas = principal.moeda().getDefaultFractionDigits();
    return new Dinheiro(total.setScale(casas, RoundingMode.HALF_EVEN), principal.moeda());
}

LocalDate proximoDiaUtil(LocalDate data, Set<LocalDate> feriados) {
    var dia = data;
    while (dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY || feriados.contains(dia)) {
        dia = dia.plusDays(1);
    }
    return dia;
}
```

O código acima recebe em `pagamentosDeCapital` só a parte de cada pagamento que abateu o **principal**. Quanto de um pagamento vai para o principal é decidido antes, pela regra de imputação (a seguir).

## Regras alemãs que viram código

Na cobrança na Alemanha, várias regras do Código Civil (BGB) se transformam diretamente em lógica de domínio. Um resumo para o desenvolvedor, que **não substitui a validação do jurídico**:

| Regra | O que diz | No código |
|---|---|---|
| **Mora (§ 286)** | o devedor entra em mora com uma *Mahnung* depois do vencimento, ou automaticamente 30 dias após o vencimento e o recebimento da fatura (para consumidores, só se a fatura avisar disso) | a data de início dos juros é calculada a partir de eventos (vencimento, recebimento, Mahnung), não informada à mão |
| **Taxa de mora (§ 288)** | consumidor: 5 pontos percentuais acima da *Basiszinssatz*; entre empresas, em créditos de pagamento por bens ou serviços: 9 pontos; entre empresas, mais uma **taxa fixa de 40 €** (§ 288, 5) | a taxa é derivada da tabela semestral do Bundesbank mais um *spread* por tipo de devedor |
| **Sem juros sobre juros (§ 289)** | juros de mora não rendem juros de mora | juros simples, sobre o principal |
| **Ordem de imputação (§ 367)** | um pagamento que não cobre tudo abate primeiro os **custos**, depois os **juros**, e só então o **principal** | o pagamento é dividido nessa ordem antes de reduzir a base dos juros |
| **Prazo no fim de semana (§ 193)** | se o último dia de um prazo cai num sábado, domingo ou feriado no local, o prazo passa para o próximo dia útil | `proximoDiaUtil`, com o calendário de feriados do estado correto |
| **Prescrição (§§ 195 e 199)** | prazo geral de 3 anos, contados a partir do **fim do ano** em que o crédito nasceu e o credor soube dele; negociações e algumas medidas suspendem ou reiniciam a contagem (§§ 203 a 212) | um cálculo bitemporal: a data de prescrição é recalculada a cada evento de suspensão ou reinício, e guardada com o histórico |

Repare que a taxa básica já foi **negativa** (entre 2013 e 2022). Com o *spread* de 5 ou 9 pontos, a taxa total continuou positiva, mas o código não deve presumir isso em todo lugar: se uma regra de piso (taxa total nunca abaixo de zero) for necessária, ela é uma regra de negócio a documentar e testar.

Teste esses cálculos com **casos de referência** calculados e validados pela área responsável (planilhas aprovadas pelo jurídico ou pelo financeiro), incluindo anos bissextos, mudanças de taxa no meio do período, pagamentos parciais, vencimentos em feriados e virada de ano. E com testes de propriedade (tópico 5): com taxa total não negativa, mais dias de atraso nunca geram menos juros.

**Por que tantos detalhes de calendário?** Porque uma diferença de um dia em milhões de dívidas é dinheiro de verdade, e porque as regras vêm de leis e contratos que precisam ser cumpridos exatamente. Cada convenção (contagem de dias, inclusão do primeiro e do último dia, feriados) deve ser explícita no código, com testes baseados em exemplos validados pelo jurídico ou pela área financeira, e nunca deduzida de um cálculo "que parece certo".

**Exercício:** implemente o cálculo de juros de mora com taxa variável por semestre, pagamentos parciais imputados na ordem do § 367 e o ajuste para o próximo dia útil com os feriados de Berlim. Escreva 15 casos de referência, incluindo os casos de borda acima (31 de janeiro, fim de fevereiro, ano bissexto, mudança de taxa no meio do período), e compare o resultado com uma planilha de referência montada de forma **independente** do seu código (idealmente, validada por alguém do financeiro). Depois calcule os mesmos casos em ACT/360 e 30E/360 e explique as diferenças.

- [ ] Conheço as convenções de contagem de dias (ACT/365, ACT/360, as variantes de 30/360, ACT/ACT) e o efeito de cada uma
- [ ] Reduzo a base dos juros com os pagamentos parciais, na ordem de imputação da lei
- [ ] Conheço as regras do BGB que viram código na cobrança (§§ 286, 288, 289, 367, 193, prescrição)
- [ ] Trato mudanças de taxa, dias úteis, feriados e horários de corte
- [ ] Valido cálculos com casos de referência aprovados pelo negócio
- [ ] Testo cálculos de juros com exemplos validados pela área financeira ou jurídica

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-26 — Interest with day-count conventions, variable base rate and business days](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-26-interest-with-day-count-conventions-variable-base-rate-and-b.md)

---

[← 32.6 Consistência e idempotência em sistemas de pagamento](06-consistencia-e-idempotencia-em-sistemas-de-pagamento.md) · [← Índice](README.md) · [32.8 Auditoria, controles e regulação →](08-auditoria-controles-e-regulacao.md)

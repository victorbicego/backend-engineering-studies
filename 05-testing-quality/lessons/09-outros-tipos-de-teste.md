# 5.9 Outros tipos de teste

Os testes baseados em exemplos (as aulas anteriores) têm um limite: eles só verificam os casos que alguém pensou. Esta aula apresenta três tipos complementares, cada um bom para um problema específico.

## Property-based testing (jqwik)

Em vez de escolher exemplos, você declara uma **propriedade** que deve valer para qualquer entrada, e a ferramenta gera centenas de casos, incluindo extremos que você não pensaria (zero, valores máximos, listas vazias). Quando encontra uma falha, ela **reduz** o caso até o menor exemplo que ainda falha.

```java
@Property
void soma_das_parcelas_igual_ao_total(
        @ForAll @BigRange(min = "100", max = "100000") @Scale(2) BigDecimal total, // valores com 2 casas, como dinheiro
        @ForAll @IntRange(min = 1, max = 24) int parcelas) {
    var acordo = Acordo.dividir(total, parcelas);
    assertThat(acordo.somaParcelas()).isEqualByComparingTo(total); // a diferença de arredondamento vai para uma parcela
}

@Property
void pagar_antecipado_nunca_custa_mais(@ForAll("dividas") Divida d, @ForAll @IntRange(min = 1, max = 60) int diasAntes) {
    var noPrazo = d.valorParaPagamentoEm(d.vencimento());
    var antecipado = d.valorParaPagamentoEm(d.vencimento().minusDays(diasAntes));
    assertThat(antecipado.valor()).isLessThanOrEqualTo(noPrazo.valor());
}

@Provide
Arbitrary<Divida> dividas() {
    var valores = Arbitraries.bigDecimals().between(new BigDecimal("10"), new BigDecimal("50000")).ofScale(2);
    var vencimentos = Arbitraries.integers().between(0, 365).map(d -> LocalDate.of(2026, 1, 1).plusDays(d));
    return Combinators.combine(valores, vencimentos).as((v, venc) -> umaDivida().comValor(v).vencendoEm(venc).build());
}
```

O `@Provide` define um **gerador** para tipos do seu domínio, combinando geradores menores. O jqwik roda como um motor do JUnit 5, e as propriedades aparecem no relatório junto com os outros testes.

**Como funciona a redução (shrinking)?** Se a propriedade falha com `total = 73.418,27` e `parcelas = 17`, o jqwik tenta valores "menores" (menos dígitos, números mais simples) que ainda falham, até chegar a algo como `total = 100,01` e `parcelas = 3`. Esse é o exemplo que você investiga, muito mais fácil de entender que o original.

**E se falhar só às vezes?** As entradas são aleatórias, mas o jqwik guarda a semente da execução que falhou e a repete na próxima vez, até a falha ser corrigida. Transforme o exemplo reduzido num teste de exemplo comum, para que o caso fique documentado.

Propriedades boas para cálculos financeiros:

- **somas que fecham:** parcelas somam o total, pagamentos alocados somam o valor pago;
- **valores nunca negativos:** saldo, juros, multa;
- **monotonicidade:** mais atraso nunca significa menos juros;
- **ida e volta:** converter e desconverter (serializar e desserializar, câmbio de ida e volta com a mesma taxa) dá o valor original;
- **equivalência com uma implementação simples:** a versão otimizada dá o mesmo resultado que uma versão lenta e obviamente correta.

O difícil no property-based testing é encontrar propriedades; não tente reescrever a regra de negócio dentro do teste (seria a mesma lógica dos dois lados). Propriedades complementam os testes de exemplo, que continuam documentando os casos concretos do negócio.

## Testes de carga (k6, Gatling)

Verificam latência e throughput sob carga realista (tópico 2). Os tipos principais: **carga** (o volume esperado, por um tempo), **estresse** (aumentar até quebrar, para conhecer o limite), **pico** (um salto repentino, como o envio em massa de lembretes) e **resistência** (carga normal por horas, para achar vazamentos de memória e de conexões). Rode num ambiente parecido com produção, com dados em volume realista, antes de lançamentos importantes e periodicamente para detectar regressões de performance. Meça percentis (p95, p99), não a média.

## Testes de aprovação (snapshot)

Comparam uma saída grande (um JSON, um PDF convertido em texto, uma carta gerada) com uma versão aprovada guardada no repositório. Quando a saída muda, você revisa a diferença e aprova a nova versão.

São úteis quando escrever asserções campo a campo seria longo demais, e quando a saída precisa ser revisada por uma pessoa (o texto de uma carta de cobrança). O risco é o hábito de aprovar diferenças sem ler: a diferença deve ser pequena e revisada no code review. Remova da saída tudo que varia a cada execução (datas, IDs aleatórios) ou substitua por valores fixos, senão o teste falha sempre.

**Exercício:** escreva três propriedades com jqwik para o cálculo de encargos do seu domínio. Introduza um bug de arredondamento de propósito e veja qual menor exemplo o jqwik encontra.

- [ ] Sei escrever propriedades com jqwik
- [ ] Sei identificar boas propriedades para regras financeiras
- [ ] Sei criar geradores para tipos do domínio e entendo a redução (shrinking)
- [ ] Sei quando usar testes de carga e de aprovação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-27 — Property-based tests for money and allocation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-27-property-based-tests-for-money-and-allocation.md)

---

[← 5.8 Testes de arquitetura com ArchUnit](08-testes-de-arquitetura-com-archunit.md) · [← Índice](README.md) · [5.10 TDD →](10-tdd.md)

# 31.7 Configuração e personalização por tenant

Todo cliente quer algo um pouco diferente: outras regras de juros, outra régua de contato, outros textos nas cartas, outro relatório. O caminho que destrói um produto multi-tenant é o código cheio de condições por cliente:

```java
// O caminho errado: cada cliente novo exige mudar e fazer deploy do código
if (tenant.equals("banco-x")) { taxa = new BigDecimal("0.015"); }
else if (tenant.equals("operadora-y") && divida.valor().maiorQue(MIL)) { taxa = ...; }
```

As alternativas, da mais simples à mais flexível:

1. **Configuração por tenant:** parâmetros guardados no banco (ou num serviço de configuração), com valores padrão e validação, carregados com cache (tópico 11). Cobre a maioria dos casos: taxas, prazos, canais, limites, textos.
2. **Feature flags por tenant** (tópico 18) para funcionalidades liberadas só para alguns clientes.
3. **Pontos de extensão:** estratégias escolhidas por configuração (o padrão Strategy, tópico 4), quando as regras mudam de forma, e não só de valor.
4. **Regras declarativas** (tabelas de decisão, um motor de regras) quando o negócio precisa mudar regras sem deploy. É poderoso e caro de manter; reserve para quando o volume de variações justificar.

```java
// Configuração tipada e validada por tenant
public record ConfiguracaoCobranca(
        BigDecimal taxaJurosMensal,
        int maxParcelas,
        Dinheiro valorMinimoParcela,
        List<EtapaRegua> regua,
        String estrategiaJuros) {          // nome de uma estratégia registrada, por exemplo "SIMPLES" ou "ESCALONADO"

    private static final BigDecimal TAXA_MAXIMA = new BigDecimal("0.05");   // exemplo: o limite real vem do jurídico

    public ConfiguracaoCobranca {
        Objects.requireNonNull(taxaJurosMensal);
        if (taxaJurosMensal.signum() < 0 || taxaJurosMensal.compareTo(TAXA_MAXIMA) > 0)
            throw new IllegalArgumentException("taxaJurosMensal fora do limite");
        if (maxParcelas < 1 || maxParcelas > 60) throw new IllegalArgumentException("maxParcelas inválido");
        regua = List.copyOf(regua);
    }
}

@Service
class CalculoDeJuros {
    private final ConfiguracoesPorTenant configuracoes;     // com cache e invalidação por evento
    private final Map<String, EstrategiaJuros> estrategias;   // Strategy registrada pelo Spring (tópico 4)

    Dinheiro juros(Divida d, LocalDate data) {
        // a configuração vigente na data do cálculo, e não a de hoje
        var config = configuracoes.vigenteEm(TenantAtual.obrigatorio(), data);
        return estrategias.get(config.estrategiaJuros()).calcular(d, data, config.taxaJurosMensal());
    }
}
```

Boas práticas: configurações versionadas e auditadas (quem mudou o quê e quando, porque afetam o que se cobra de pessoas); validação forte (uma taxa errada é um problema jurídico: os limites de juros de mora e de encargos são definidos em lei e variam por país e tipo de dívida, por exemplo o § 288 do BGB na Alemanha, então confirme os limites com o jurídico); valores padrão bem definidos; e uma tela ou API para o time de operações configurar, em vez de scripts SQL manuais.

**Vigência:** não sobrescreva a configuração, grave versões com `vigente_de` e `vigente_ate`. Recalcular uma dívida antiga exige a taxa que valia *na época*, e uma mudança de contrato só pode valer dali em diante. Com vários pods, o cache de configuração precisa ser invalidado em todos eles (evento num tópico ou Redis pub/sub) ou ter um TTL curto.

**Configuração ou código específico?** Cada `if (credor == X)` no código é um fork escondido: ninguém lembra por que existe, ele quebra quando o credor muda de regra, e se multiplica com o tempo. Diferenças entre clientes devem virar **configuração** (valores), **estratégias** escolhidas por configuração (aula 4.4) ou, no limite, pontos de extensão bem definidos. Se um cliente precisa de algo que nenhuma configuração permite, é uma decisão de produto, e não um ajuste rápido no código.

**Exercício:** remova do projeto integrador qualquer regra específica de um credor, movendo-a para uma configuração por tenant tipada e validada, com histórico de alterações e vigência (`vigente_de`/`vigente_ate`). Crie duas estratégias de juros selecionáveis por configuração e um teste que prova que dois tenants com configurações diferentes recebem cálculos diferentes.

- [ ] Evito condições por cliente no código
- [ ] Uso configuração tipada, feature flags e pontos de extensão por tenant
- [ ] Audito e valido mudanças de configuração, e uso vigência para recalcular com a regra da época
- [ ] Transformo regras específicas de cliente em configuração ou estratégias

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-16 — Typed, versioned configuration per tenant](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-16-typed-versioned-configuration-per-tenant.md)

---

[← 31.6 O vizinho barulhento](06-o-vizinho-barulhento.md) · [← Índice](README.md) · [31.8 O ciclo de vida do tenant →](08-o-ciclo-de-vida-do-tenant.md)

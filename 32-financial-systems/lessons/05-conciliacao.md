# 32.5 Conciliação

**Conciliar** é comparar o que o seu sistema acha que aconteceu com o que de fato aconteceu no banco, e tratar as diferenças. Num sistema de cobrança, a conciliação bancária é a fonte principal de verdade sobre pagamentos: o devedor faz uma transferência, e ela só aparece no extrato do banco (`camt.053` ou `camt.054`, aula 32.4), com uma referência que pode estar certa, incompleta ou totalmente errada.

O processo típico, em camadas, da correspondência mais segura para a menos segura:

1. **Referência estruturada:** a referência que o seu sistema gerou e enviou ao devedor (por exemplo, a referência de credor RF, do padrão ISO 11649, ou a referência da QR-bill suíça), com dígito verificador. Se o valor também bate, a correspondência é exata e automática; se não bate (pagamento parcial ou a maior), a **cobrança já está identificada**: o vínculo é certo, e a diferença segue para as regras de imputação, em vez de cair no texto livre.
2. **Regras heurísticas:** número da dívida ou do contrato mencionado no texto livre, combinado com valor igual e nome do pagador parecido. Gera uma **sugestão**, que pode ser automática se a confiança for alta e a regra estiver validada.
3. **Fila de exceções:** o que não tem correspondência segura vai para uma pessoa decidir. Nunca force uma correspondência duvidosa: atribuir um pagamento à dívida errada é pior do que deixá-lo pendente por um dia.

```java
public record MovimentoExtrato(String refBanco, Iban conta, Dinheiro valor, LocalDate dataLancamento, LocalDate dataValor,
                               String textoReferencia, String nomeOrdenante, Iban ibanOrdenante) {}

public sealed interface ResultadoConciliacao permits Conciliado, ValorDivergente, Sugerido, SemCorrespondencia {}
public record Conciliado(Cobranca cobranca, MovimentoExtrato movimento) implements ResultadoConciliacao {}
// a referência estruturada bate, mas o valor não: o vínculo com a cobrança é certo; o que fazer com a diferença vem depois
public record ValorDivergente(Cobranca cobranca, MovimentoExtrato movimento, Dinheiro diferenca) implements ResultadoConciliacao {}
public record Sugerido(Cobranca cobranca, MovimentoExtrato movimento, String motivo) implements ResultadoConciliacao {}
public record SemCorrespondencia(MovimentoExtrato movimento) implements ResultadoConciliacao {}

ResultadoConciliacao conciliar(MovimentoExtrato m, int ocorrencia) {
    var chave = chaveDeduplicacao(m, ocorrencia);
    if (movimentosProcessados.jaProcessado(chave)) return movimentosProcessados.resultado(chave);   // idempotente

    // 1. Referência estruturada válida: a cobrança está identificada
    var porReferencia = referencias.extrairRf(m.textoReferencia()).flatMap(cobrancas::porReferencia);
    if (porReferencia.isPresent()) {
        var cobranca = porReferencia.get();
        if (cobranca.valorEmAberto().equals(m.valor())) return new Conciliado(cobranca, m);   // Dinheiro normaliza a escala (aula 32.1)
        return new ValorDivergente(cobranca, m, m.valor().menos(cobranca.valorEmAberto()));  // negativa: parcial; positiva: a maior
    }

    // 2. Número de dívida mencionado no texto livre, com valor igual: uma única candidata
    var candidatas = cobrancas.porNumerosMencionadosEm(m.textoReferencia()).stream()
        .filter(c -> c.valorEmAberto().equals(m.valor()))
        .toList();
    if (candidatas.size() == 1) return new Sugerido(candidatas.getFirst(), m, "número no texto e valor iguais");

    // 3. Sem correspondência segura
    return new SemCorrespondencia(m);
}
```

**Como saber que um movimento já foi processado?** Não presuma um ID único e estável do banco: no `camt.053`, as referências do lançamento (`NtryRef`, `AcctSvcrRef`) são opcionais e dependem do banco; o mesmo movimento pode chegar antes no `camt.054` (ou no `camt.052`) e de novo no `camt.053`; e um extrato inteiro pode ser reenviado. Trate os três tipos como fontes de eventos com a **mesma deduplicação**, por uma chave que você calcula:

```java
// ocorrencia = quantas vezes a mesma combinação já apareceu no arquivo (dois pagamentos idênticos e legítimos no mesmo dia)
static String chaveDeduplicacao(MovimentoExtrato m, int ocorrencia) {
    var texto = String.join("|", m.conta().valor(), m.dataLancamento().toString(), m.valor().valor().toPlainString(),
        Objects.toString(m.refBanco(), ""), Objects.toString(m.textoReferencia(), ""), Integer.toString(ocorrencia));
    try {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
        throw new IllegalStateException(e);   // SHA-256 existe em todo JDK
    }
}
```

E tenha a defesa padrão contra extrato perdido ou duplicado, a **continuidade de saldos**: o saldo de fechamento (`CLBD`) de ontem tem de ser o saldo de abertura (`OPBD`) de hoje, e abertura mais os movimentos tem de dar o fechamento.

```java
record Extrato(LocalDate data, Dinheiro saldoAbertura, Dinheiro saldoFechamento, List<MovimentoExtrato> movimentos) {}

static List<String> verificarSaldos(Extrato anterior, Extrato atual) {
    var problemas = new ArrayList<String>();
    if (anterior != null && !anterior.saldoFechamento().equals(atual.saldoAbertura()))
        problemas.add("extrato de " + atual.data() + " não continua o de " + anterior.data());
    var soma = atual.movimentos().stream().map(x -> x.valor().valor()).reduce(BigDecimal.ZERO, BigDecimal::add);
    if (atual.saldoAbertura().valor().add(soma).compareTo(atual.saldoFechamento().valor()) != 0)
        problemas.add("abertura + movimentos != fechamento em " + atual.data());
    return problemas;   // qualquer problema bloqueia a conciliação do dia e gera um alerta
}
```

Casos que precisam de regras explícitas, definidas com o negócio: pagamento **parcial** (menor que o valor em aberto, `ValorDivergente` com diferença negativa); pagamento **a maior** (diferença positiva; o excedente vira crédito ou devolução); **um pagamento para várias dívidas** do mesmo devedor (a ordem de imputação, ou seja, quais dívidas e quais componentes são quitados primeiro, pode ser definida por lei ou por contrato); pagamentos **duplicados**; e **devoluções** que aparecem dias depois.

Além da conciliação bancária, existe a conciliação **entre sistemas** (o ledger bate com os saldos no sistema de cobrança e com a contabilidade?) e com **parceiros** (os relatórios do provedor de cartões batem com o que foi registrado?). Todas seguem a mesma ideia: comparar periodicamente, explicar cada diferença, e ter métricas e alertas (quantos movimentos ficaram sem correspondência, há quanto tempo).

**Por que a conciliação precisa de uma referência estruturada?** Porque, sem ela, ligar um crédito no extrato a uma dívida depende de interpretar textos livres ("pagto fatura joao silva"), nomes que não batem e valores parciais. Uma referência única, gerada pelo sistema e impressa na carta ou no QR-bill, faz a maior parte dos pagamentos conciliar automaticamente, e deixa para as pessoas só as exceções. Medir a taxa de conciliação automática é uma ótima métrica de qualidade do processo.

**Exercício:** implemente a conciliação no projeto integrador a partir de um `camt.053` de exemplo com 50 movimentos que você mesmo cria: referências corretas, referências com erro de digitação, só o número da dívida no texto, pagamentos parciais, a maior e duplicados. Inclua dois extratos seguidos, um deles reenviado, e um com um movimento faltando, para testar a deduplicação e a continuidade de saldos. Meça quantos são conciliados automaticamente, quantos viram sugestão, quantos têm valor divergente e quantos vão para exceção, e crie um endpoint para tratar as exceções.

- [ ] Sei montar uma conciliação em camadas, do mais seguro ao menos seguro
- [ ] Nunca forço correspondências duvidosas, e não perco o vínculo quando a referência bate e o valor não
- [ ] Deduplico movimentos por uma chave própria e confiro a continuidade de saldos entre extratos
- [ ] Tenho regras explícitas para pagamentos parciais, a maior, múltiplos e duplicados
- [ ] Uso referências estruturadas para maximizar a conciliação automática

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-24 — Bank reconciliation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-24-bank-reconciliation.md)

**Versões verificadas em nov/2026:** Java 25, ISO 20022 (`camt.052`, `camt.053`, `camt.054`), ISO 11649 (referência RF).

---

[← 32.4 Pagamentos na Europa e na Suíça](04-pagamentos-na-europa-e-na-suica.md) · [← Índice](README.md) · [32.6 Consistência e idempotência em sistemas de pagamento →](06-consistencia-e-idempotencia-em-sistemas-de-pagamento.md)

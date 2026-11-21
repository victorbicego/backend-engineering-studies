# 32.5 Conciliação

**Conciliar** é comparar o que o seu sistema acha que aconteceu com o que de fato aconteceu no banco, e tratar as diferenças. Num sistema de cobrança, a conciliação bancária é a fonte principal de verdade sobre pagamentos: o devedor faz uma transferência, e ela só aparece no extrato do banco (`camt.053` ou `camt.054`, aula 32.4), com uma referência que pode estar certa, incompleta ou totalmente errada.

O processo típico, em camadas, da correspondência mais segura para a menos segura:

1. **Referência estruturada:** a referência que o seu sistema gerou e enviou ao devedor (por exemplo, a referência de credor RF, do padrão ISO 11649, ou a referência da QR-bill suíça), com dígito verificador. Correspondência exata e automática.
2. **Regras heurísticas:** número da dívida ou do contrato mencionado no texto livre, combinado com valor igual e nome do pagador parecido. Gera uma **sugestão**, que pode ser automática se a confiança for alta e a regra estiver validada.
3. **Fila de exceções:** o que não tem correspondência segura vai para uma pessoa decidir. Nunca force uma correspondência duvidosa: atribuir um pagamento à dívida errada é pior do que deixá-lo pendente por um dia.

```java
public record MovimentoExtrato(String idBanco, Dinheiro valor, LocalDate dataValor,
                               String textoReferencia, String nomeOrdenante, Iban ibanOrdenante) {}

public sealed interface ResultadoConciliacao permits Conciliado, Sugerido, SemCorrespondencia {}
public record Conciliado(Cobranca cobranca, MovimentoExtrato movimento) implements ResultadoConciliacao {}
public record Sugerido(Cobranca cobranca, MovimentoExtrato movimento, String motivo) implements ResultadoConciliacao {}
public record SemCorrespondencia(MovimentoExtrato movimento) implements ResultadoConciliacao {}

ResultadoConciliacao conciliar(MovimentoExtrato m) {
    if (movimentosProcessados.jaProcessado(m.idBanco())) return movimentosProcessados.resultado(m.idBanco());   // idempotente

    // 1. Referência estruturada válida e valor igual
    var porReferencia = referencias.extrairRf(m.textoReferencia()).flatMap(cobrancas::porReferencia);
    if (porReferencia.isPresent() && porReferencia.get().valorEmAberto().equals(m.valor())) {
        return new Conciliado(porReferencia.get(), m);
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

Casos que precisam de regras explícitas, definidas com o negócio: pagamento **parcial** (menor que o valor em aberto); pagamento **a maior** (o excedente vira crédito ou devolução); **um pagamento para várias dívidas** do mesmo devedor (a ordem de imputação, ou seja, quais dívidas e quais componentes são quitados primeiro, pode ser definida por lei ou por contrato); pagamentos **duplicados**; e **devoluções** que aparecem dias depois.

Além da conciliação bancária, existe a conciliação **entre sistemas** (o ledger bate com os saldos no sistema de cobrança e com a contabilidade?) e com **parceiros** (os relatórios do provedor de cartões batem com o que foi registrado?). Todas seguem a mesma ideia: comparar periodicamente, explicar cada diferença, e ter métricas e alertas (quantos movimentos ficaram sem correspondência, há quanto tempo).

**Por que a conciliação precisa de uma referência estruturada?** Porque, sem ela, ligar um crédito no extrato a uma dívida depende de interpretar textos livres ("pagto fatura joao silva"), nomes que não batem e valores parciais. Uma referência única, gerada pelo sistema e impressa na carta ou no QR-bill, faz a maior parte dos pagamentos conciliar automaticamente, e deixa para as pessoas só as exceções. Medir a taxa de conciliação automática é uma ótima métrica de qualidade do processo.

**Exercício:** implemente a conciliação no projeto integrador a partir de um `camt.053` de exemplo com 50 movimentos que você mesmo cria: referências corretas, referências com erro de digitação, só o número da dívida no texto, pagamentos parciais, a maior e duplicados. Meça quantos são conciliados automaticamente, quantos viram sugestão e quantos vão para exceção, e crie um endpoint para tratar as exceções.

- [ ] Sei montar uma conciliação em camadas, do mais seguro ao menos seguro
- [ ] Nunca forço correspondências duvidosas
- [ ] Tenho regras explícitas para pagamentos parciais, a maior, múltiplos e duplicados
- [ ] Uso referências estruturadas para maximizar a conciliação automática

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-24 — Bank reconciliation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-24-bank-reconciliation.md)

---

[← 32.4 Pagamentos na Europa e na Suíça](04-pagamentos-na-europa-e-na-suica.md) · [← Índice](README.md) · [32.6 Consistência e idempotência em sistemas de pagamento →](06-consistencia-e-idempotencia-em-sistemas-de-pagamento.md)

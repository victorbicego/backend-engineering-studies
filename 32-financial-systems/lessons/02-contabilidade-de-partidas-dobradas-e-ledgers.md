# 32.2 Contabilidade de partidas dobradas e ledgers

A forma mais comum (e mais perigosa) de guardar dinheiro num sistema é uma coluna `saldo` que é atualizada a cada operação. Ela não explica **por que** o saldo é aquele, não mostra o histórico, e qualquer bug a corrompe silenciosamente.

A **contabilidade de partidas dobradas**, usada há mais de 500 anos, resolve isso: todo movimento de dinheiro é registrado como um **lançamento** com duas ou mais **partidas**, em contas diferentes, cuja soma é sempre **zero**. O dinheiro nunca aparece nem desaparece; ele só se move entre contas. Os saldos são **derivados** dos lançamentos.

```text
O devedor paga 100 € de uma dívida do credor X; a empresa fica com 15% de comissão:

Lançamento 1: pagamento recebido
  Banco (conta da empresa)            +100,00   (débito: o dinheiro entrou)
  A receber do devedor 4711           -100,00   (crédito: a dívida diminuiu)
                                       -------
                                         0,00
Lançamento 2: comissão e valor a repassar
  Receita de comissão                  -15,00
  A repassar ao credor X               -85,00
  Recebimentos a distribuir           +100,00
                                       -------
                                         0,00
```

(Os nomes das contas e o plano de contas real são definidos pela área contábil; o importante aqui é a mecânica.)

```sql
CREATE TABLE conta_contabil (
  id    text PRIMARY KEY,                -- "banco:principal", "receber:devedor:4711", "repassar:credor:X"
  tipo  text NOT NULL CHECK (tipo IN ('ATIVO', 'PASSIVO', 'RECEITA', 'DESPESA', 'PATRIMONIO')),
  moeda char(3) NOT NULL
);

CREATE TABLE lancamento (
  id          uuid PRIMARY KEY,
  referencia  text NOT NULL UNIQUE,      -- chave de idempotência: o mesmo evento nunca é lançado duas vezes
  descricao   text NOT NULL,
  ocorrido_em timestamptz NOT NULL,
  criado_em   timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE partida (
  lancamento_id uuid NOT NULL REFERENCES lancamento(id),
  conta_id      text NOT NULL REFERENCES conta_contabil(id),
  valor         numeric(19,2) NOT NULL CHECK (valor <> 0),   -- positivo = débito, negativo = crédito
  PRIMARY KEY (lancamento_id, conta_id)
);

-- Saldo de uma conta = soma das partidas (com saldos materializados por período, para desempenho)
SELECT sum(valor) FROM partida WHERE conta_id = 'receber:devedor:4711';
```

```java
// O lançamento valida a regra fundamental antes de existir
public record Lancamento(UUID id, String referencia, String descricao, Instant ocorridoEm, List<Partida> partidas) {
    public Lancamento {
        partidas = List.copyOf(partidas);
        if (partidas.size() < 2) throw new IllegalArgumentException("um lançamento precisa de pelo menos duas partidas");
        var soma = partidas.stream().map(Partida::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (soma.signum() != 0) throw new IllegalArgumentException("lançamento desbalanceado: " + soma);
    }
}
```

Princípios de um ledger:

- **Imutável e só de acréscimo:** lançamentos nunca são alterados nem apagados. Erros são corrigidos com um **estorno** (um lançamento inverso) e um novo lançamento correto. O histórico completo fica preservado para auditoria (é parente do event sourcing, tópico 9).
- **Idempotente:** cada lançamento tem uma referência única vinda do evento de origem.
- **Transacional:** todas as partidas de um lançamento são gravadas na mesma transação.
- **Saldos derivados**, verificáveis a qualquer momento pela soma, com saldos materializados por período para consultas rápidas.

**Por que partidas dobradas, se um campo `saldo` parece suficiente?** Porque um saldo atualizado diretamente não explica de onde veio: se ele está errado, não há como descobrir por quê. Nas partidas dobradas, todo movimento tem origem e destino, a soma de cada lançamento é zero, e qualquer saldo pode ser recalculado e verificado a partir dos lançamentos. Um erro deixa de ser um número misterioso e passa a ser um lançamento identificável, corrigido por outro lançamento (como no event sourcing, aula 9.10).

**Exercício:** implemente o ledger no projeto integrador, com as tabelas acima, o record com validação, e os lançamentos de: criação de uma dívida, juros mensais, pagamento, comissão, repasse ao credor e estorno de um pagamento devolvido. Escreva um teste que verifica que a soma de todas as partidas do sistema é sempre zero.

- [ ] Sei explicar partidas dobradas e por que a soma é sempre zero
- [ ] Sei modelar um ledger imutável e idempotente
- [ ] Corrijo erros com estornos, nunca alterando lançamentos
- [ ] Sei explicar por que partidas dobradas tornam erros rastreáveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-20 — Double-entry ledger](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-20-double-entry-ledger.md)

---

[← 32.1 Dinheiro no código](01-dinheiro-no-codigo.md) · [← Índice](README.md) · [32.3 O ciclo de vida de um pagamento →](03-o-ciclo-de-vida-de-um-pagamento.md)

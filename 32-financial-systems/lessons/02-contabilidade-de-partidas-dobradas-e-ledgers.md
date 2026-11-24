# 32.2 Contabilidade de partidas dobradas e ledgers

A forma mais comum (e mais perigosa) de guardar dinheiro num sistema é uma coluna `saldo` que é atualizada a cada operação. Ela não explica **por que** o saldo é aquele, não mostra o histórico, e qualquer bug a corrompe silenciosamente.

A **contabilidade de partidas dobradas**, usada há mais de 500 anos, resolve isso: todo movimento de dinheiro é registrado como um **lançamento** com duas ou mais **partidas**, em contas diferentes, cuja soma é sempre **zero**. O dinheiro nunca aparece nem desaparece; ele só se move entre contas. Os saldos são **derivados** dos lançamentos.

```text
O devedor paga 100 € de uma dívida do credor X; a empresa fica com 15% de comissão.
Convenção: positivo = débito, negativo = crédito.

Lançamento 1 (pagto:123:recebimento): o dinheiro entrou, mas é de terceiros
  Banco (ativo)                         +100,00   (débito: o dinheiro entrou)
  Recebimentos a distribuir (passivo)   -100,00   (crédito: a empresa deve isso ao credor X)
                                         -------
                                           0,00
Lançamento 2 (pagto:123:comissao): comissão e valor a repassar
  Recebimentos a distribuir (passivo)   +100,00   (débito: a obrigação foi dividida)
  Receita de comissão                    -15,00   (crédito: ganho da empresa)
  A repassar ao credor X (passivo)       -85,00   (crédito: a empresa deve 85 ao credor X)
                                         -------
                                           0,00
Saldos finais: Banco +100 | Recebimentos a distribuir 0 | Receita de comissão -15 | A repassar ao credor X -85
```

Numa cobrança por conta de terceiros, o crédito contra o devedor é do **credor**, não ativo da empresa. Se você quiser ver a dívida (criação, juros mensais) no ledger, trate-a como um razão auxiliar por credor, separado da contabilidade da empresa, e valide o desenho com a contabilidade. Os nomes das contas e o plano de contas real são definidos pela área contábil; o importante aqui é a mecânica.

**Multimoeda:** a soma zero vale **por moeda**. Nunca existe um lançamento `+100 EUR / -100 CHF`. Uma conversão cambial é um lançamento com partidas nas duas moedas, passando por uma conta de câmbio em cada uma (a taxa e a data ficam no lançamento): `Banco EUR -100 / Câmbio EUR +100` e `Banco CHF +94 / Câmbio CHF -94`. Cada moeda soma zero, e o saldo das contas de câmbio mostra a posição cambial da empresa.

```sql
CREATE TABLE conta_contabil (
  id    text PRIMARY KEY,                -- "banco:principal", "receber:devedor:4711", "repassar:credor:X"
  tipo  text NOT NULL CHECK (tipo IN ('ATIVO', 'PASSIVO', 'RECEITA', 'DESPESA', 'PATRIMONIO')),
  moeda char(3) NOT NULL,
  UNIQUE (id, moeda)
);

CREATE TABLE lancamento (
  id          uuid PRIMARY KEY,
  referencia  text NOT NULL UNIQUE,      -- chave de idempotência: o mesmo lançamento nunca é gravado duas vezes
  descricao   text NOT NULL,
  ocorrido_em timestamptz NOT NULL,
  criado_em   timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE partida (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,   -- permite duas partidas na mesma conta num lançamento
  lancamento_id uuid NOT NULL REFERENCES lancamento(id),
  conta_id      text NOT NULL,
  moeda         char(3) NOT NULL,                                  -- a moeda da partida precisa ser a da conta
  valor         numeric(19,4) NOT NULL CHECK (valor <> 0),         -- positivo = débito, negativo = crédito
  FOREIGN KEY (conta_id, moeda) REFERENCES conta_contabil (id, moeda)
);

-- Saldo de uma conta = soma das partidas (com saldos materializados por período, para desempenho)
SELECT sum(valor) FROM partida WHERE conta_id = 'receber:devedor:4711';
```

O banco guarda mais casas do que qualquer moeda precisa (`numeric(19,4)`); a escala certa de cada moeda (2 para EUR e CHF, 0 para JPY, aula 32.1) é imposta pelo domínio. A alternativa é guardar unidades menores num `bigint`. A **referência** é por lançamento, não por evento: um pagamento que gera os lançamentos 1 e 2 usa `pagto:123:recebimento` e `pagto:123:comissao`.

```java
public record Partida(String contaId, Currency moeda, BigDecimal valor) {
    public Partida {
        if (valor.signum() == 0) throw new IllegalArgumentException("partida com valor zero");
        if (valor.scale() > moeda.getDefaultFractionDigits())
            throw new IllegalArgumentException("casas decimais demais para " + moeda + ": " + valor);
    }
}

// O lançamento valida a regra fundamental antes de existir: a soma é zero em cada moeda
public record Lancamento(UUID id, String referencia, String descricao, Instant ocorridoEm, List<Partida> partidas) {
    public Lancamento {
        partidas = List.copyOf(partidas);
        if (partidas.size() < 2) throw new IllegalArgumentException("um lançamento precisa de pelo menos duas partidas");
        var somaPorMoeda = partidas.stream().collect(
            Collectors.groupingBy(Partida::moeda, Collectors.reducing(BigDecimal.ZERO, Partida::valor, BigDecimal::add)));
        somaPorMoeda.forEach((moeda, soma) -> {
            if (soma.signum() != 0) throw new IllegalArgumentException("lançamento desbalanceado em " + moeda + ": " + soma);
        });
    }
}
```

Princípios de um ledger:

- **Imutável e só de acréscimo:** lançamentos nunca são alterados nem apagados. Erros são corrigidos com um **estorno** (um lançamento inverso) e um novo lançamento correto. O histórico completo fica preservado para auditoria (é parente do event sourcing, tópico 9).
- **Idempotente:** cada lançamento tem uma referência única vinda do evento de origem.
- **Transacional:** todas as partidas de um lançamento são gravadas na mesma transação.
- **Saldos derivados**, verificáveis a qualquer momento pela soma. Um **saldo materializado** é uma tabela (conta, período, saldo de fechamento) calculada a partir das partidas só para acelerar consultas; a fonte de verdade continua sendo a soma das partidas, e o job de verificação (aula 32.9) confere que os dois batem.

**Defesa em profundidade.** Imutabilidade e soma zero que existem só no Java não protegem contra outro serviço, um script de SQL manual ou um DBA apressado. Proteja também no banco:

```sql
-- 1. A aplicação não tem permissão de alterar nem apagar
REVOKE UPDATE, DELETE, TRUNCATE ON lancamento, partida FROM app_role;

-- 2. Trigger de bloqueio, para quem tem mais permissões do que deveria
CREATE FUNCTION bloqueia_alteracao() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'o ledger é só de acréscimo: use um estorno'; END $$;
CREATE TRIGGER partida_imutavel BEFORE UPDATE OR DELETE ON partida
  FOR EACH ROW EXECUTE FUNCTION bloqueia_alteracao();   -- idem para lancamento

-- 3. Constraint trigger adiado até o commit: a soma por moeda de cada lançamento tem de ser zero
CREATE FUNCTION confere_lancamento() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF EXISTS (SELECT 1 FROM partida WHERE lancamento_id = NEW.lancamento_id
             GROUP BY moeda HAVING sum(valor) <> 0) THEN
    RAISE EXCEPTION 'lançamento % desbalanceado', NEW.lancamento_id;
  END IF;
  RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER partida_balanceada AFTER INSERT ON partida
  DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION confere_lancamento();
```

O terceiro item é adiado (`DEFERRABLE INITIALLY DEFERRED`) porque as partidas entram uma a uma e só a soma final precisa ser zero. Some a isso um único ponto de escrita na aplicação (uma função `lancar(...)`) e o job de verificação diária da aula 32.9.

**Conta quente e concorrência.** Quase toda operação toca `banco:principal`. Inserir partidas não disputa lock, mas qualquer regra que *lê* o saldo antes de lançar (o saldo não pode ficar negativo, limite de crédito) tem a corrida clássica: duas transações leem o mesmo saldo e as duas passam (write skew, aula 7.4). As saídas, em ordem de preferência: serializar só onde existe a invariante (saldo materializado da conta com `SELECT ... FOR UPDATE`, aula 7.5); usar `SERIALIZABLE` com retry (aula 7.4); e, para contas que viram gargalo, dividir em sub-contas (`banco:principal:0..N`) somadas na leitura. Lance sempre as contas na mesma ordem para evitar deadlock.

**Por que partidas dobradas, se um campo `saldo` parece suficiente?** Porque um saldo atualizado diretamente não explica de onde veio: se ele está errado, não há como descobrir por quê. Nas partidas dobradas, todo movimento tem origem e destino, a soma de cada lançamento é zero, e qualquer saldo pode ser recalculado e verificado a partir dos lançamentos. Um erro deixa de ser um número misterioso e passa a ser um lançamento identificável, corrigido por outro lançamento (como no event sourcing, aula 9.10).

**Exercício:** implemente o ledger no projeto integrador, com as tabelas acima, o record com validação, as proteções no banco e os lançamentos de: criação de uma dívida, juros mensais, pagamento, comissão, repasse ao credor, estorno de um pagamento devolvido e uma conversão EUR/CHF. Escreva testes que verificam que a soma de todas as partidas é zero **em cada moeda**, que um lançamento `+100 EUR / -100 CHF` é rejeitado e que um `UPDATE` ou `DELETE` direto no banco falha.

- [ ] Sei explicar partidas dobradas e por que a soma é sempre zero
- [ ] Sei modelar um ledger imutável e idempotente, com a soma zero por moeda
- [ ] Sei proteger a imutabilidade e a soma zero também no banco
- [ ] Sei por que uma conta quente exige cuidado com concorrência
- [ ] Corrijo erros com estornos, nunca alterando lançamentos
- [ ] Sei explicar por que partidas dobradas tornam erros rastreáveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-20 — Double-entry ledger](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-20-double-entry-ledger.md)

**Versões verificadas em nov/2026:** Java 25, PostgreSQL 19 (a sintaxe usada, de triggers e constraints, vale há muitas versões).

---

[← 32.1 Dinheiro no código](01-dinheiro-no-codigo.md) · [← Índice](README.md) · [32.3 O ciclo de vida de um pagamento →](03-o-ciclo-de-vida-de-um-pagamento.md)

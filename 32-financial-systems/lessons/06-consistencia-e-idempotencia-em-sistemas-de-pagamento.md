# 32.6 Consistência e idempotência em sistemas de pagamento

Os padrões dos tópicos 8, 9 e 10 ganham peso máximo quando o efeito é mover dinheiro. Os erros mais caros, e as defesas:

| Erro | Consequência | Defesa |
| --- | --- | --- |
| Cobrar duas vezes | Devolução, reclamação, risco regulatório e de reputação | Idempotency keys de ponta a ponta, inclusive com o provedor (tópico 8) |
| Registrar um pagamento que não aconteceu | Dívida quitada indevidamente | Só quitar na liquidação confirmada (aula 32.3) |
| Perder o registro de um pagamento que aconteceu | O devedor continua sendo cobrado por algo que pagou | Outbox e consumidores idempotentes (tópico 9); conciliação como rede de segurança (aula 32.5) |
| Repassar ao credor duas vezes, ou valor errado | Perda financeira direta | O envio move o valor para "em trânsito" no ledger na hora; referência única por repasse; aprovação em lote; leitura do `pain.002` e conciliação |
| Repassar dinheiro que ainda pode ser devolvido | A empresa paga o credor e o devedor reclama o débito direto | Política de retenção por meio de pagamento (adiante) |
| Corrida entre duas operações no mesmo saldo | Saldo incorreto | Locks no banco ou controle otimista (tópico 7); lançamentos imutáveis em vez de saldo atualizado |

**Idempotência na prática: a intenção, a chave e o resultado desconhecido.**

Idempotência não é uma frase, é uma tabela com uma chave única. O padrão: **gravar a intenção antes de chamar o provedor** (na mesma transação do que a originou, aula 9.5), chamar com uma **chave de idempotência** estável (aula 8.3) e, se a chamada der timeout, **consultar por essa chave** em vez de reenviar às cegas.

```sql
CREATE TABLE intencao_pagamento (
  chave      text PRIMARY KEY,   -- a mesma intenção sempre gera a mesma chave (ex.: "repasse:{id}")
  corpo_hash text NOT NULL,      -- hash do pedido: a mesma chave com outro corpo é um erro de programação
  estado     text NOT NULL CHECK (estado IN ('PENDENTE', 'ENVIADO', 'CONFIRMADO', 'DESCONHECIDO', 'FALHOU')),
  resposta   jsonb,
  criado_em  timestamptz NOT NULL DEFAULT now()
);
-- 1ª vez: insere; repetição: não insere nada e devolve 0 linhas
INSERT INTO intencao_pagamento (chave, corpo_hash, estado) VALUES (?, ?, 'PENDENTE') ON CONFLICT (chave) DO NOTHING;
```

```java
Resposta enviar(String chave, Ordem ordem) {
    var hash = hashDe(ordem);
    if (!intencoes.inserirSeAusente(chave, hash)) {             // ON CONFLICT DO NOTHING: já existe
        var existente = intencoes.buscar(chave);
        if (!existente.hash().equals(hash)) throw new ChaveReutilizadaException(chave);
        if (existente.estado() == Estado.CONFIRMADO) return existente.resposta();   // repetição: a mesma resposta
    }
    try {
        var resposta = provedor.enviar(chave, ordem);          // o provedor também recebe a chave
        intencoes.marcar(chave, Estado.CONFIRMADO, resposta);
        return resposta;
    } catch (TimeoutException e) {
        intencoes.marcar(chave, Estado.DESCONHECIDO, null);    // não sabemos se foi processado: não é "falhou"
        throw e;
    }
}

// Job de recuperação: para cada intenção DESCONHECIDA (ou PENDENTE há tempo demais)
void recuperar(Intencao i) {
    switch (provedor.consultarPorChave(i.chave())) {
        case Encontrada(var resposta) -> intencoes.marcar(i.chave(), Estado.CONFIRMADO, resposta);
        case NaoEncontrada() -> enviar(i.chave(), i.ordem());   // reenvia com a MESMA chave
    }
}
```

Cuidado com a **retenção das chaves no provedor**: alguns só lembram da chave por um tempo limitado (consulte a documentação do seu provedor). Depois disso, reenviar com a mesma chave pode ser tratado como um pedido novo e pagar duas vezes; por isso a consulta por uma referência de negócio (por exemplo, o `EndToEndId`) e a conciliação (aula 32.5) continuam sendo a rede de segurança. O consumo dos eventos de confirmação segue o mesmo princípio (aula 9.6).

**O fluxo de repasse.** O repasse junta tudo. O ponto central é que o dinheiro **sai de "a repassar" no ledger no momento do envio**, e não só quando o extrato confirma. Se a saída só fosse lançada no extrato (D+1), o fechamento do dia seguinte ainda enxergaria o valor como "a repassar" e o incluiria num segundo lote: a referência única "credor + dia" não ajuda, porque o dia é outro.

```text
Contas (convenção da aula 32.2, positivo = débito): "A repassar ao credor X" (passivo), "Repasses em trânsito" (passivo), "Banco" (ativo).

1. Fechamento diário: por credor e por MOEDA, calcula o valor a repassar a partir do LEDGER (saldo de "A repassar"),
   já líquido do que está em trânsito e sem a parte retida pela política de retenção. Saldo zero ou negativo (por exemplo,
   depois de um estorno) não gera repasse.
2. Cria o lote, com uma referência única por repasse (idempotente: rodar o fechamento duas vezes não cria um repasse novo).
3. Aprovação: o lote acima de um limite exige aprovação de uma segunda pessoa (princípio dos quatro olhos, aula 32.8).
4. Ao aprovar/enviar, lança no ledger "A repassar" +V / "Repasses em trânsito" -V (referência "repasse:{id}:envio"),
   gera o pain.001 e envia ao banco, registrando a referência do arquivo.
5. Lê o pain.002 (aceitação técnica da ordem: aceita ou rejeitada) e atualiza cada repasse. Se rejeitada, estorna o passo 4
   ("Repasses em trânsito" +V / "A repassar" -V) e o valor volta a ser repassável.
6. Lê o camt.053 do dia seguinte e concilia os débitos com os repasses enviados (pelo EndToEndId).
7. Na confirmação do extrato, lança "Repasses em trânsito" +V / "Banco" -V (referência "repasse:{id}:confirmacao").
8. Alerta para qualquer repasse que continue em trânsito depois do prazo esperado.
```

O `pain.002` informa que o banco **aceitou ou rejeitou a ordem** (validação do arquivo e da instrução, códigos como `ACTC`, `ACCP` e `RJCT`), e não que o dinheiro foi liquidado. A confirmação financeira vem do `camt.053` (ou `camt.054`); lançar a saída no `Banco` ao ler o `pain.002` seria lançar antes da hora.

```java
// Cada passo do repasse é um lançamento balanceado e idempotente pela referência
Lancamento envio(Repasse r)        { return mover(r, "envio",        "repassar:credor:" + r.credor(), "repasses:em-transito"); }
Lancamento rejeicao(Repasse r)     { return mover(r, "rejeicao",     "repasses:em-transito", "repassar:credor:" + r.credor()); }
Lancamento confirmacao(Repasse r)  { return mover(r, "confirmacao",  "repasses:em-transito", "banco:principal"); }

// debita (valor positivo) a conta de origem do movimento e credita (negativo) a de destino
private Lancamento mover(Repasse r, String passo, String debito, String credito) {
    return new Lancamento(UUID.randomUUID(), "repasse:" + r.id() + ":" + passo, "repasse " + passo, Instant.now(),
        List.of(new Partida(debito, r.moeda(), r.valor()), new Partida(credito, r.moeda(), r.valor().negate())));
}
```

**Política de retenção.** Dinheiro recebido por **débito direto** ainda pode ser devolvido: se você repassar tudo no dia seguinte e o devedor pedir a devolução (8 semanas no SDD Core, aula 32.4), a empresa já pagou o credor e fica com o prejuízo. Por isso o passo 1 aplica uma regra configurável por meio de pagamento, por exemplo: transferência SEPA liquidada (SCT), repassável no D+1; SDD B2B, também no D+1 (não tem a janela de 8 semanas); SDD Core, só depois da janela de devolução ou com uma reserva (*holdback*) retida numa conta própria até a janela fechar. Os números são decisão de risco e contratual, não técnica.

O princípio geral em sistemas financeiros: **assuma que cada passo pode falhar ou repetir, registre tudo de forma imutável, e reconcilie com uma fonte externa de verdade**. Arquiteturas que dependem de "isso nunca vai acontecer" falham em produção, com dinheiro de verdade.

**Por que a aprovação por uma segunda pessoa no repasse?** Porque repasses movem dinheiro para fora da empresa, e um erro ou uma fraude é muito difícil de reverter. O princípio dos quatro olhos (aula 32.8) garante que nenhuma pessoa sozinha consegue enviar dinheiro, e o sistema precisa garantir isso tecnicamente: quem cria o lote não pode aprová-lo, e o registro de quem aprovou fica na trilha de auditoria.

**Exercício:** implemente a tabela de intenções e o fluxo de repasse acima no projeto integrador, incluindo a aprovação por uma segunda pessoa, a política de retenção e a conciliação com o extrato. Escreva testes que simulam: o job de fechamento rodando duas vezes no mesmo dia; o fechamento do **dia seguinte** com o repasse enviado e ainda sem extrato (não pode gerar um segundo repasse); o processo caindo depois de enviar o arquivo e antes de registrar (timeout que vira `DESCONHECIDO` e se resolve pela consulta); um repasse rejeitado pelo banco (o valor volta a ser repassável); a mesma confirmação do extrato lida duas vezes; e credores com saldos em duas moedas.

- [ ] Conheço os erros mais caros em pagamentos e as defesas para cada um
- [ ] Desenho fluxos financeiros idempotentes, imutáveis e conciliados
- [ ] Sei gravar a intenção com uma chave única e tratar o resultado desconhecido por consulta, sem reenviar às cegas
- [ ] Sei por que o repasse sai de "a repassar" no envio (e não só no extrato), e que o `pain.002` não é liquidação
- [ ] Sei aplicar uma política de retenção ao dinheiro que ainda pode ser devolvido
- [ ] Aplico o princípio dos quatro olhos onde o risco justifica
- [ ] Garanto tecnicamente que quem cria um repasse não pode aprová-lo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-25 — Weekly payouts to creditors](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-25-weekly-payouts-to-creditors.md)

**Versões verificadas em nov/2026:** Java 25, PostgreSQL 19 (`ON CONFLICT`), ISO 20022 (`pain.001`, `pain.002`, `camt.053`).

---

[← 32.5 Conciliação](05-conciliacao.md) · [← Índice](README.md) · [32.7 Juros, prazos e calendários →](07-juros-prazos-e-calendarios.md)

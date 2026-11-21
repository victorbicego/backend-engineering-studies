# 32.6 Consistência e idempotência em sistemas de pagamento

Os padrões dos tópicos 8, 9 e 10 ganham peso máximo quando o efeito é mover dinheiro. Os erros mais caros, e as defesas:

| Erro | Consequência | Defesa |
| --- | --- | --- |
| Cobrar duas vezes | Devolução, reclamação, risco regulatório e de reputação | Idempotency keys de ponta a ponta, inclusive com o provedor (tópico 8) |
| Registrar um pagamento que não aconteceu | Dívida quitada indevidamente | Só quitar na liquidação confirmada (aula 32.3) |
| Perder o registro de um pagamento que aconteceu | O devedor continua sendo cobrado por algo que pagou | Outbox e consumidores idempotentes (tópico 9); conciliação como rede de segurança (aula 32.5) |
| Repassar ao credor duas vezes, ou valor errado | Perda financeira direta | Ledger com referência única por repasse; aprovação em lote; leitura do `pain.002` e conciliação |
| Corrida entre duas operações no mesmo saldo | Saldo incorreto | Locks no banco ou controle otimista (tópico 7); lançamentos imutáveis em vez de saldo atualizado |

Um fluxo completo de repasse aos credores, juntando tudo:

```text
1. Fechamento diário: calcula o valor a repassar a cada credor a partir do LEDGER (não de uma coluna de saldo).
2. Cria um lote de repasses com referência única por credor e dia (idempotente: rodar duas vezes gera o mesmo lote).
3. Aprovação: o lote acima de um limite exige aprovação de uma segunda pessoa (princípio dos quatro olhos).
4. Gera o pain.001 e envia ao banco; registra "enviado" com a referência do arquivo.
5. Lê o pain.002 (aceito ou rejeitado, por ordem) e atualiza cada repasse.
6. Lê o camt.053 do dia seguinte e concilia os débitos com os repasses enviados.
7. Lança no ledger a saída do dinheiro só para os repasses confirmados no extrato.
8. Alerta para qualquer repasse sem confirmação depois do prazo esperado.
```

O princípio geral em sistemas financeiros: **assuma que cada passo pode falhar ou repetir, registre tudo de forma imutável, e reconcilie com uma fonte externa de verdade**. Arquiteturas que dependem de "isso nunca vai acontecer" falham em produção, com dinheiro de verdade.

**Por que a aprovação por uma segunda pessoa no repasse?** Porque repasses movem dinheiro para fora da empresa, e um erro ou uma fraude é muito difícil de reverter. O princípio dos quatro olhos (aula 32.8) garante que nenhuma pessoa sozinha consegue enviar dinheiro, e o sistema precisa garantir isso tecnicamente: quem cria o lote não pode aprová-lo, e o registro de quem aprovou fica na trilha de auditoria.

**Exercício:** implemente o fluxo de repasse acima no projeto integrador, incluindo a aprovação por uma segunda pessoa e a conciliação com o extrato. Escreva testes que simulam: o job de fechamento rodando duas vezes, o processo caindo depois de enviar o arquivo e antes de registrar, e um repasse rejeitado pelo banco.

- [ ] Conheço os erros mais caros em pagamentos e as defesas para cada um
- [ ] Desenho fluxos financeiros idempotentes, imutáveis e conciliados
- [ ] Aplico o princípio dos quatro olhos onde o risco justifica
- [ ] Garanto tecnicamente que quem cria um repasse não pode aprová-lo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-25 — Weekly payouts to creditors](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-25-weekly-payouts-to-creditors.md)

---

[← 32.5 Conciliação](05-conciliacao.md) · [← Índice](README.md) · [32.7 Juros, prazos e calendários →](07-juros-prazos-e-calendarios.md)

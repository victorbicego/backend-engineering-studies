# 32.4 Pagamentos na Europa e na Suíça

Os principais meios de pagamento que um backend de cobrança ou de um banco europeu precisa conhecer:

| Meio | Como funciona | Pontos de atenção |
| --- | --- | --- |
| SEPA Credit Transfer (SCT) | Transferência iniciada pelo pagador; normalmente liquida em até um dia útil | O pagador escolhe quando e quanto pagar; a referência que ele digita pode vir errada |
| SEPA Instant (SCT Inst) | Transferência em segundos, 24 horas por dia, todos os dias | A regulação europeia de pagamentos instantâneos tornou o envio e o recebimento obrigatórios para os bancos da zona do euro, e trouxe a verificação do nome do beneficiário (Verification of Payee) |
| SEPA Direct Debit (SDD) | Débito iniciado pelo credor, com um mandato assinado pelo devedor | Mandato e identificador do credor; notificação prévia ao devedor; o devedor pode pedir a devolução de um débito autorizado por 8 semanas, e de um não autorizado por até 13 meses |
| Cartões | Autorização, captura e liquidação via adquirente | Autenticação forte do cliente (PSD2); chargebacks; o padrão PCI DSS para dados de cartão (use tokenização e nunca guarde o número do cartão) |
| QR-bill (Suíça) | Boleto com QR code padronizado, com IBAN e referência estruturada | Padrão nacional suíço; a referência permite a conciliação automática |

A comunicação com os bancos usa o padrão **ISO 20022**, com mensagens em XML. As que um sistema de cobrança mais usa:

| Mensagem | Para quê |
| --- | --- |
| `pain.001` | Enviar ordens de transferência ao banco (por exemplo, os repasses aos credores) |
| `pain.008` | Enviar débitos diretos SEPA para cobrança |
| `pain.002` | Retorno do banco sobre as ordens enviadas (aceitas, rejeitadas) |
| `camt.053` | Extrato diário da conta, com todos os movimentos |
| `camt.054` | Notificação de créditos e débitos ao longo do dia |
| `pacs.008` | Transferência entre bancos (aparece se você trabalhar dentro de um banco) |

O **IBAN** tem um dígito verificador que pega a maioria dos erros de digitação. Valide-o na entrada (e use o value object `Iban` do tópico 21):

```java
static boolean ibanValido(String entrada) {
    String iban = entrada.replace(" ", "").toUpperCase();
    if (!iban.matches("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}")) return false;
    String reorganizado = iban.substring(4) + iban.substring(0, 4);   // move país e dígitos para o fim
    int resto = 0;
    for (char c : reorganizado.toCharArray()) {
        int valor = Character.isDigit(c) ? c - '0' : c - 'A' + 10;  // A=10, B=11, ... Z=35
        resto = (valor < 10 ? resto * 10 + valor : resto * 100 + valor) % 97;
    }
    return resto == 1;                                               // regra do módulo 97
}
// O tamanho correto depende do país (DE: 22, CH: 21); uma validação completa também confere isso.
```

Na prática, use bibliotecas mantidas para gerar e ler as mensagens ISO 20022 (as versões dos schemas mudam), e sempre siga o guia de implementação do seu banco, que define detalhes obrigatórios além do padrão.

**Por que mensagens ISO 20022 em XML, se tudo hoje é JSON?** Porque o sistema bancário precisa de um padrão comum entre milhares de instituições, com campos precisos e validáveis por schema, e o ISO 20022 é esse padrão (e também a base da migração dos sistemas de pagamento internacionais). Gere e leia essas mensagens com bibliotecas e schemas oficiais (classes geradas a partir do XSD), valide-as antes de enviar, e guarde os arquivos originais para auditoria e reprocessamento.

**Exercício:** escreva um gerador de `pain.001` para os repasses aos credores e um leitor de `camt.053` que transforma os movimentos do extrato em objetos do seu domínio, usando os exemplos de arquivos do guia de implementação de um banco alemão ou suíço. Valide os arquivos gerados contra o XSD oficial nos testes.

- [ ] Conheço SCT, SCT Inst, SDD, cartões e QR-bill e os seus pontos de atenção
- [ ] Sei para que servem as principais mensagens ISO 20022
- [ ] Sei validar um IBAN
- [ ] Valido mensagens ISO 20022 pelo schema e guardo os originais

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-22 — camt.053 reader and pain.001 writer](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-22-camt-053-reader-and-pain-001-writer.md)
- [P6-23 — Structured references: RF creditor reference and Swiss QR-bill](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-23-structured-references-rf-creditor-reference-and-swiss-qr-bil.md)

---

[← 32.3 O ciclo de vida de um pagamento](03-o-ciclo-de-vida-de-um-pagamento.md) · [← Índice](README.md) · [32.5 Conciliação →](05-conciliacao.md)

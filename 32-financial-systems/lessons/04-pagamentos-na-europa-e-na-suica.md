# 32.4 Pagamentos na Europa e na Suíça

Os principais meios de pagamento que um backend de cobrança ou de um banco europeu precisa conhecer:

| Meio | Como funciona | Pontos de atenção |
| --- | --- | --- |
| SEPA Credit Transfer (SCT) | Transferência iniciada pelo pagador; normalmente liquida em até um dia útil | O pagador escolhe quando e quanto pagar; a referência que ele digita pode vir errada |
| SEPA Instant (SCT Inst) | Transferência em segundos, 24 horas por dia, todos os dias | O Regulamento (UE) 2024/886 tornou obrigatório, para os prestadores de pagamento da zona do euro, **receber** pagamentos instantâneos desde 9/jan/2025 e **enviá-los** desde 9/out/2025; para Estados-membros fora da zona do euro, os prazos são posteriores |
| SEPA Direct Debit **Core** (SDD Core) | Débito iniciado pelo credor, com um mandato assinado pelo devedor | Mandato e identificador do credor; notificação prévia ao devedor; o devedor pode pedir a devolução de um débito autorizado por 8 semanas, e de um não autorizado por até 13 meses |
| SEPA Direct Debit **B2B** | Mesmo mecanismo, só entre empresas | O mandato é confirmado com o banco do devedor, e **não há** o direito de devolução de 8 semanas do Core (o risco de devolução do repasse, aula 32.6, é menor) |
| Cartões | Autorização, captura e liquidação via adquirente | Autenticação forte do cliente (PSD2); chargebacks; o padrão PCI DSS para dados de cartão (use tokenização e nunca guarde o número do cartão) |
| QR-bill (Suíça) | Boleto com QR code padronizado, com IBAN e referência estruturada | Padrão nacional suíço; a referência permite a conciliação automática |

**Verificação do beneficiário (Verification of Payee, VoP):** não é exclusiva do SCT Inst. O mesmo regulamento a exige para **todas** as transferências SEPA em euro, instantâneas ou comuns: antes de confirmar, o banco do pagador compara o nome informado com o titular do IBAN e devolve "confere", "quase confere", "não confere" ou "indisponível". Na zona do euro vale desde 9/out/2025. Para quem cobra, o efeito prático é que o nome e o IBAN que você imprime na carta ou na fatura precisam estar corretos.

*Estado em nov/2026.* Confirme as datas e os esquemas no site do Banco Central Europeu e do European Payments Council (EPC): o SEPA Credit Transfer Rulebook 2025 está em vigor desde 5/out/2025. Dois itens em evolução: a revisão do PSD2 (PSD3 e o regulamento PSR) teve acordo político em nov/2025, mas a aplicação deve começar só cerca de 21 meses depois da publicação oficial (por volta de 2028, pelas estimativas atuais), então o PSD2 segue valendo; e a coexistência dos formatos MT e MX (ISO 20022) nos pagamentos internacionais terminou em nov/2025. O padrão de segurança para cartões, o PCI DSS, está na versão 4.0.1, com todos os requisitos "futuros" obrigatórios desde 31/mar/2025.

A comunicação com os bancos usa o padrão **ISO 20022**, com mensagens em XML. As que um sistema de cobrança mais usa:

| Mensagem | Para quê |
| --- | --- |
| `pain.001` | Enviar ordens de transferência ao banco (por exemplo, os repasses aos credores) |
| `pain.008` | Enviar débitos diretos SEPA para cobrança |
| `pain.002` | Retorno do banco sobre as ordens enviadas (aceitas, rejeitadas) |
| `camt.053` | Extrato diário da conta, com todos os movimentos e os saldos de abertura (`OPBD`) e de fechamento (`CLBD`) |
| `camt.052` | Relatório de movimentos ao longo do dia (parcial, antes do fechamento) |
| `camt.054` | Notificação de créditos e débitos ao longo do dia |
| `pacs.008` | Transferência entre bancos (aparece se você trabalhar dentro de um banco) |

O **IBAN** tem um dígito verificador que pega a maioria dos erros de digitação. Valide-o na entrada (e use o value object `Iban` do tópico 21):

```java
static int mod97(String reorganizado) {
    int resto = 0;
    for (char c : reorganizado.toCharArray()) {
        int valor = Character.isDigit(c) ? c - '0' : c - 'A' + 10;  // A=10, B=11, ... Z=35
        resto = (valor < 10 ? resto * 10 + valor : resto * 100 + valor) % 97;
    }
    return resto;
}

static boolean ibanValido(String entrada) {
    String iban = entrada.replace(" ", "").toUpperCase();
    if (!iban.matches("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}")) return false;
    return mod97(iban.substring(4) + iban.substring(0, 4)) == 1;   // move país e dígitos para o fim; regra do módulo 97
}
// O tamanho correto depende do país (DE: 22, CH: 21); uma validação completa também confere isso.
```

**Referências estruturadas.** A conciliação (aula 32.5) depende de uma referência que o seu sistema gera e o devedor repete no pagamento. Os dois formatos que importam aqui:

- **Referência de credor RF (ISO 11649):** `RF` + 2 dígitos de controle + até 21 caracteres alfanuméricos. O dígito de controle usa o **mesmo módulo 97 do IBAN**, então o código acima se reaproveita:

```java
static boolean referenciaRfValida(String entrada) {
    String rf = entrada.replace(" ", "").toUpperCase();
    if (!rf.matches("RF[0-9]{2}[A-Z0-9]{1,21}")) return false;
    return mod97(rf.substring(4) + rf.substring(0, 4)) == 1;
}

static String gerarReferenciaRf(String base) {
    String b = base.replace(" ", "").toUpperCase();
    if (!b.matches("[A-Z0-9]{1,21}")) throw new IllegalArgumentException("base inválida: " + base);
    return "RF%02d%s".formatted(98 - mod97(b + "RF00"), b);
}
// gerarReferenciaRf("539007547034") -> "RF18539007547034"
```

- **QR-bill (Suíça):** o QR code leva o IBAN e uma referência de um de três tipos: **QRR** (27 dígitos, com dígito de controle módulo 10 recursivo, que exige um **QR-IBAN**, um IBAN com identificador de instituição na faixa 30000 a 31999), **SCOR** (a referência RF acima, com IBAN comum) ou **NON** (sem referência). Valide o QR-IBAN e o tipo antes de gerar o documento, e confirme os detalhes no guia de implementação da SIX.

**Identificadores ISO 20022**, que servem de chaves de idempotência e de conciliação: `MsgId` identifica o arquivo (único por remetente; evita enviar o mesmo arquivo duas vezes); `PmtInfId` identifica um lote dentro do arquivo; `InstrId` identifica a instrução entre você e o seu banco; `EndToEndId` acompanha o pagamento até o beneficiário e volta no extrato, e por isso é o melhor elo entre uma ordem de repasse e o seu débito no `camt.053`.

Os arquivos trafegam por canais próprios, não por uma API REST qualquer: **EBICS** é o meio padrão de trocar arquivos com bancos na Alemanha, na França e na Suíça; também existem SFTP, SWIFT para o internacional e, para consultar contas e iniciar pagamentos por terceiros, as APIs do PSD2 (por exemplo, as do Berlin Group). O banco define qual usar.

Na prática, use bibliotecas mantidas para gerar e ler as mensagens ISO 20022 (as versões dos schemas mudam, e o banco define qual versão de `pain.001` e `camt.053` aceita), e sempre siga o guia de implementação do seu banco, que define detalhes obrigatórios além do padrão.

**Por que mensagens ISO 20022 em XML, se tudo hoje é JSON?** Porque o sistema bancário precisa de um padrão comum entre milhares de instituições, com campos precisos e validáveis por schema, e o ISO 20022 é esse padrão (e também a base da migração dos sistemas de pagamento internacionais). Gere e leia essas mensagens com bibliotecas e schemas oficiais (classes geradas a partir do XSD), valide-as antes de enviar, e guarde os arquivos originais para auditoria e reprocessamento.

**Exercício:** escreva um gerador de `pain.001` para os repasses aos credores, um leitor de `camt.053` que transforma os movimentos do extrato em objetos do seu domínio, e um validador e gerador de referência RF (teste com `RF18 5390 0754 7034`, que é válida, e com um dígito alterado), usando os exemplos de arquivos do guia de implementação de um banco alemão ou suíço. Valide os arquivos gerados contra o XSD oficial nos testes.

- [ ] Conheço SCT, SCT Inst, SDD (Core e B2B), cartões e QR-bill e os seus pontos de atenção
- [ ] Sei que a verificação do beneficiário vale para todas as transferências SEPA em euro
- [ ] Sei para que servem as principais mensagens ISO 20022
- [ ] Sei validar um IBAN e uma referência RF, e os tipos de referência da QR-bill
- [ ] Sei para que servem `MsgId`, `PmtInfId`, `InstrId` e `EndToEndId`
- [ ] Valido mensagens ISO 20022 pelo schema e guardo os originais

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-22 — camt.053 reader and pain.001 writer](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-22-camt-053-reader-and-pain-001-writer.md)
- [P6-23 — Structured references: RF creditor reference and Swiss QR-bill](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-23-structured-references-rf-creditor-reference-and-swiss-qr-bil.md)

**Versões verificadas em nov/2026:** ISO 20022, SEPA Credit Transfer Rulebook 2025, Regulamento (UE) 2024/886, PCI DSS 4.0.1, PSD2 (revisão PSD3/PSR em andamento).

---

[← 32.3 O ciclo de vida de um pagamento](03-o-ciclo-de-vida-de-um-pagamento.md) · [← Índice](README.md) · [32.5 Conciliação →](05-conciliacao.md)

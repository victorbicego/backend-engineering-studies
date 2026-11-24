# 32.3 O ciclo de vida de um pagamento

Um pagamento não é um evento instantâneo com resultado "sucesso ou falha". É um processo assíncrono, com vários estados, confirmações que chegam horas ou dias depois, e reversões possíveis muito tempo depois:

| Estado | Significado |
| --- | --- |
| Iniciado | O pedido foi criado no seu sistema |
| Enviado | Foi transmitido ao banco ou ao provedor |
| Autorizado | O banco ou o emissor do cartão aprovou, mas o dinheiro ainda não se moveu |
| Desconhecido | O envio deu timeout ou a resposta se perdeu: não se sabe se foi processado; é preciso consultar |
| Liquidado | O dinheiro efetivamente chegou à conta |
| Rejeitado | Recusado antes da liquidação (conta inexistente, saldo insuficiente, dados inválidos) |
| Cancelado / Expirado | Desistência antes do envio / nenhuma resposta dentro do prazo combinado |
| Devolvido | Revertido depois da liquidação: devolução de débito direto, estorno de cartão (chargeback) |

As transições válidas (qualquer outra é erro, e é isto que os testes devem cobrir):

```text
Iniciado     -> Enviado | Cancelado
Enviado      -> Autorizado | Liquidado | Rejeitado | Desconhecido | Expirado
Autorizado   -> Liquidado | Rejeitado | Expirado
Desconhecido -> Autorizado | Liquidado | Rejeitado | Expirado   (depois de consultar o provedor)
Liquidado    -> Devolvido
Rejeitado, Cancelado, Expirado, Devolvido: estados finais
```

Nem todo pagamento passa por todos os estados, e cada meio começa num ponto diferente:

| Fluxo | Caminho típico |
| --- | --- |
| Entrada por transferência SEPA (o devedor paga; o caso mais comum em cobrança) | Você não iniciou nada: o pagamento nasce **Liquidado**, a partir do extrato (aula 32.5), e só pode virar Devolvido |
| Débito direto SEPA (você inicia) | Iniciado → Enviado → Liquidado ou Rejeitado → eventualmente Devolvido |
| Cartão | Iniciado → Enviado → Autorizado → Liquidado → eventualmente Devolvido (chargeback) |
| Saída (repasse ao credor) | Iniciado → Enviado → Liquidado ou Rejeitado (aula 32.6) |

"Devolvido" junta mecanismos diferentes, que têm prazos, quem inicia e códigos próprios. Distinga-os ao registrar o motivo: o **refund** de débito direto (o devedor pede, por 8 semanas se autorizado e 13 meses se não autorizado); o **return** (o banco devolve com um código de motivo, por exemplo conta encerrada); o **recall** ou **reversal** (quem enviou pede de volta, por duplicidade, erro técnico ou fraude, em prazos curtos definidos pelo rulebook do EPC); e o **chargeback** do cartão (disputa pelo emissor, com janelas definidas pelas bandeiras e pelo adquirente). Confirme prazos e códigos no rulebook do esquema ou no contrato.

Modele os estados de forma explícita, com as transições permitidas, e cada estado carregando os dados que fazem sentido para ele (sealed types, tópico 1):

```java
public sealed interface EstadoPagamento
        permits Iniciado, Enviado, Autorizado, Desconhecido, Liquidado, Rejeitado, Cancelado, Expirado, Devolvido {}
public record Iniciado(Instant em) implements EstadoPagamento {}
public record Enviado(Instant em, String referenciaBanco) implements EstadoPagamento {}
public record Autorizado(Instant em, String codigoAutorizacao) implements EstadoPagamento {}
public record Desconhecido(Instant desde) implements EstadoPagamento {}
public record Liquidado(LocalDate dataLiquidacao, Dinheiro valorRecebido) implements EstadoPagamento {}
public record Rejeitado(String codigoMotivo, Instant em) implements EstadoPagamento {}
public record Cancelado(Instant em) implements EstadoPagamento {}
public record Expirado(Instant em) implements EstadoPagamento {}
public record Devolvido(Liquidado original, String codigoMotivo, LocalDate em) implements EstadoPagamento {}

public class Pagamento {
    private EstadoPagamento estado;

    public void registrarLiquidacao(LocalDate data, Dinheiro valor) {
        var nova = new Liquidado(data, valor);
        estado = switch (estado) {
            case Enviado _, Autorizado _, Desconhecido _ -> nova;
            case Liquidado l -> igualOuConflito(l, nova);                           // repetição idêntica: no-op
            case Devolvido d -> { igualOuConflito(d.original(), nova); yield d; }   // liquidação reenviada depois da devolução
            case Iniciado _, Rejeitado _, Cancelado _, Expirado _ ->
                throw new TransicaoInvalidaException(estado, "liquidação");
        };
    }

    public void registrarDevolucao(String motivo, LocalDate data) {
        estado = switch (estado) {
            case Liquidado l -> new Devolvido(l, motivo, data);
            case Devolvido d -> {
                if (d.codigoMotivo().equals(motivo) && d.em().equals(data)) yield d;   // mesma devolução reenviada: no-op
                throw new ConfirmacaoDivergenteException("devolução divergente: " + d + " x " + motivo + "/" + data);
            }
            default -> throw new TransicaoInvalidaException(estado, "devolução");
        };
        // quando a devolução é nova: lançamento de estorno no ledger (aula 32.2); a dívida volta a ficar em aberto
    }

    // registrarAutorizacao, registrarRejeicao e registrarTimeout seguem o mesmo padrão

    private static Liquidado igualOuConflito(Liquidado atual, Liquidado nova) {
        if (atual.equals(nova)) return atual;   // o construtor de Dinheiro normaliza a escala (aula 32.1)
        throw new ConfirmacaoDivergenteException("liquidação divergente: " + atual + " x " + nova);
    }
}
```

Repetir a mesma confirmação não pode derrubar o processamento (um `camt.054` reenviado é rotina), mas uma confirmação **diferente** para o mesmo pagamento (outro valor, outra data) não pode ser engolida em silêncio: vira exceção e alerta para investigação. Para saber que é "a mesma", use a chave natural do evento: o `EndToEndId` da ordem ou a referência do banco (aula 32.4).

Consequências para o desenho:

- **Não considere uma dívida quitada antes da liquidação** (ou de uma regra de negócio explícita para isso), e prepare-se para revertê-la se o pagamento for devolvido.
- **Confirmações chegam fora de ordem e repetidas:** o processamento precisa ser idempotente (repetição igual é no-op, repetição divergente é conflito explícito) e tolerante a ordem (tópico 9).
- **Estado desconhecido** depois de um timeout é normal (tópicos 8 e 10): consulte o provedor ou espere a confirmação; nunca reenvie sem idempotência.
- **Prazos de reversão** longos: no débito direto SEPA, o devedor pode pedir a devolução por semanas ou meses (aula 32.4), então um pagamento "liquidado" ainda não é definitivo.

**Por que tantos estados?** Porque, no mundo real, "o pagamento deu certo" acontece em etapas, e cada uma pode falhar ou ser revertida em momentos diferentes. Um sistema com só "pago" e "não pago" acaba marcando como pago algo que ainda pode ser devolvido semanas depois, ou deixando de registrar uma devolução. Modelar os estados explicitamente, com as transições permitidas (uma máquina de estados com testes, aula 21.8), torna esses casos visíveis e tratados.

**Exercício:** implemente a máquina de estados do pagamento no projeto integrador, com testes para todas as transições válidas e inválidas (a tabela de transições acima é a lista de casos), a mesma confirmação e a mesma devolução recebidas duas vezes, uma confirmação divergente, um timeout que se resolve depois pela consulta, e uma devolução 30 dias depois da liquidação que reabre a dívida e gera o estorno no ledger.

- [ ] Conheço os estados de um pagamento e o que cada um significa
- [ ] Modelo transições explícitas e idempotentes (repetição igual é no-op; repetição divergente é conflito)
- [ ] Distingo refund, return, recall e chargeback, e os fluxos de entrada, débito, cartão e saída
- [ ] Trato devoluções tardias e estados desconhecidos
- [ ] Sei por que modelar o pagamento como máquina de estados explícita

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-21 — Payment life cycle with late returns](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-21-payment-life-cycle-with-late-returns.md)

**Versões verificadas em nov/2026:** Java 25 (`sealed`, padrões `switch` e variáveis não nomeadas `_`).

---

[← 32.2 Contabilidade de partidas dobradas e ledgers](02-contabilidade-de-partidas-dobradas-e-ledgers.md) · [← Índice](README.md) · [32.4 Pagamentos na Europa e na Suíça →](04-pagamentos-na-europa-e-na-suica.md)

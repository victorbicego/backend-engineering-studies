# 32.3 O ciclo de vida de um pagamento

Um pagamento não é um evento instantâneo com resultado "sucesso ou falha". É um processo assíncrono, com vários estados, confirmações que chegam horas ou dias depois, e reversões possíveis muito tempo depois:

| Estado | Significado |
| --- | --- |
| Iniciado | O pedido foi criado no seu sistema |
| Enviado | Foi transmitido ao banco ou ao provedor |
| Autorizado | O banco ou o emissor do cartão aprovou, mas o dinheiro ainda não se moveu |
| Liquidado | O dinheiro efetivamente chegou à conta |
| Rejeitado | Recusado antes da liquidação (conta inexistente, saldo insuficiente, dados inválidos) |
| Devolvido | Revertido depois da liquidação: devolução de débito direto, estorno de cartão (chargeback) |

Modele os estados de forma explícita, com as transições permitidas, e cada estado carregando os dados que fazem sentido para ele (sealed types, tópico 1):

```java
public sealed interface EstadoPagamento
        permits Iniciado, Enviado, Liquidado, Rejeitado, Devolvido {}
public record Iniciado(Instant em) implements EstadoPagamento {}
public record Enviado(Instant em, String referenciaBanco) implements EstadoPagamento {}
public record Liquidado(LocalDate dataLiquidacao, Dinheiro valorRecebido) implements EstadoPagamento {}
public record Rejeitado(String codigoMotivo, Instant em) implements EstadoPagamento {}
public record Devolvido(String codigoMotivo, LocalDate em) implements EstadoPagamento {}

public class Pagamento {
    private EstadoPagamento estado;

    public void registrarLiquidacao(LocalDate data, Dinheiro valor) {
        estado = switch (estado) {
            case Enviado e -> new Liquidado(data, valor);
            case Liquidado l -> l;                               // confirmação repetida: idempotente
            case Iniciado _, Rejeitado _, Devolvido _ ->
                throw new TransicaoInvalidaException(estado, "liquidação");
        };
    }

    public void registrarDevolucao(String motivo, LocalDate data) {
        if (!(estado instanceof Liquidado)) throw new TransicaoInvalidaException(estado, "devolução");
        estado = new Devolvido(motivo, data);
        // e um lançamento de estorno no ledger (aula 32.2); a dívida volta a ficar em aberto
    }
}
```

Consequências para o desenho:

- **Não considere uma dívida quitada antes da liquidação** (ou de uma regra de negócio explícita para isso), e prepare-se para revertê-la se o pagamento for devolvido.
- **Confirmações chegam fora de ordem e repetidas:** o processamento precisa ser idempotente e tolerante a ordem (tópico 9).
- **Estado desconhecido** depois de um timeout é normal (tópicos 8 e 10): consulte o provedor ou espere a confirmação; nunca reenvie sem idempotência.
- **Prazos de reversão** longos: no débito direto SEPA, o devedor pode pedir a devolução por semanas ou meses (aula 32.4), então um pagamento "liquidado" ainda não é definitivo.

**Por que tantos estados?** Porque, no mundo real, "o pagamento deu certo" acontece em etapas, e cada uma pode falhar ou ser revertida em momentos diferentes. Um sistema com só "pago" e "não pago" acaba marcando como pago algo que ainda pode ser devolvido semanas depois, ou deixando de registrar uma devolução. Modelar os estados explicitamente, com as transições permitidas (uma máquina de estados com testes, aula 21.8), torna esses casos visíveis e tratados.

**Exercício:** implemente a máquina de estados do pagamento no projeto integrador, com testes para todas as transições válidas e inválidas, confirmações repetidas, e uma devolução 30 dias depois da liquidação que reabre a dívida e gera o estorno no ledger.

- [ ] Conheço os estados de um pagamento e o que cada um significa
- [ ] Modelo transições explícitas e idempotentes
- [ ] Trato devoluções tardias e estados desconhecidos
- [ ] Sei por que modelar o pagamento como máquina de estados explícita

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-21 — Payment life cycle with late returns](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-21-payment-life-cycle-with-late-returns.md)

---

[← 32.2 Contabilidade de partidas dobradas e ledgers](02-contabilidade-de-partidas-dobradas-e-ledgers.md) · [← Índice](README.md) · [32.4 Pagamentos na Europa e na Suíça →](04-pagamentos-na-europa-e-na-suica.md)

# 21.8 Invariantes

Invariantes são regras que **nunca podem ser violadas**, nem por um instante: "a soma das parcelas é igual ao valor do acordo", "um acordo quebrado não pode receber pagamentos", "um devedor tem no máximo um acordo ativo por dívida". O agregado é responsável por protegê-las: nenhum código externo altera o seu estado interno diretamente; toda mudança passa por um método da raiz, que verifica as regras antes de mudar qualquer coisa.

```java
public class Acordo {
    private final AcordoId id;
    private final List<Parcela> parcelas;
    private StatusAcordo status;
    private final List<EventoDominio> eventos = new ArrayList<>();

    public void registrarPagamento(int numeroParcela, Dinheiro valor, LocalDate data) {
        if (status != StatusAcordo.ATIVO) throw new AcordoInativoException(id);
        var parcela = parcela(numeroParcela);
        if (parcela.quitada()) throw new ParcelaJaQuitadaException(id, numeroParcela);
        if (valor.menorQue(parcela.valor())) throw new PagamentoParcialNaoPermitidoException(id);

        parcela.quitar(data);
        eventos.add(new ParcelaPaga(id, numeroParcela, valor, data));

        if (parcelas.stream().allMatch(Parcela::quitada)) {
            status = StatusAcordo.CUMPRIDO;
            eventos.add(new AcordoCumprido(id));
        }
    }

    public void quebrar(MotivoQuebra motivo, LocalDate data) {
        if (status != StatusAcordo.ATIVO) throw new AcordoInativoException(id);
        status = StatusAcordo.QUEBRADO;
        eventos.add(new AcordoQuebrado(id, motivo, data));
    }

    public List<Parcela> parcelas() { return List.copyOf(parcelas); }   // cópia: ninguém altera por fora
    // não existe setStatus() nem acesso à lista interna
}
```

Teste **cada invariante tentando violá-la**: pagar um acordo quebrado, pagar a mesma parcela duas vezes, pagar um valor menor. Esses testes são rápidos, não precisam de Spring nem de banco, e documentam as regras de negócio.

**Como o agregado se relaciona com o JPA?** O agregado `Acordo` pode ser uma entidade JPA com as parcelas mapeadas como coleção (`@OneToMany` com cascata e `orphanRemoval`), e o `@Version` na raiz protege o agregado inteiro contra alterações concorrentes. Não exponha setters nem a lista interna, mesmo que o JPA precise de acesso aos campos (ele pode usar acesso por campo). Os eventos acumulados na lista são publicados depois do salvamento; o Spring Data tem suporte com `@DomainEvents` ou `AbstractAggregateRoot`.

**Exceções ou resultados?** O exemplo lança exceções para violações. Outra opção, usada na aula 20.4, é devolver um resultado tipado (`AcordoCriado`, `ParcelasDemais`), o que deixa os casos de erro explícitos na assinatura e combina bem com sealed interfaces (aula 4.8). Para violações que indicam erro de programação (estado impossível), exceções continuam sendo adequadas.

Quando uma regra precisa de dados de **vários agregados ao mesmo tempo** (por exemplo, "o total de descontos concedidos a um credor no mês não pode passar de X"), há três saídas: rever as fronteiras dos agregados; aceitar consistência eventual com uma verificação e uma correção posterior; ou garantir a regra no banco (uma restrição, um lock), conscientemente.

**Exercício:** implemente o agregado `Acordo` acima no projeto integrador, com todas as invariantes e os eventos de domínio. Escreva um teste para cada invariante e um teste de propriedade (tópico 5) que aplica sequências aleatórias de operações e verifica que as invariantes continuam valendo.

- [ ] Sei proteger invariantes dentro do agregado
- [ ] Escrevo testes que tentam violar cada invariante
- [ ] Sei o que fazer com regras que envolvem vários agregados
- [ ] Sei mapear um agregado com JPA sem expor o estado interno

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-09 — Payment plan aggregate with invariants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-09-payment-plan-aggregate-with-invariants.md)

---

[← 21.7 DDD tático](07-ddd-tatico.md) · [← Índice](README.md) · [21.9 Modelo rico versus anêmico →](09-modelo-rico-versus-anemico.md)

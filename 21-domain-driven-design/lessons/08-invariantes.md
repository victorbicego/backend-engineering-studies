# 21.8 Invariantes

Invariantes são regras que **nunca podem ser violadas**, nem por um instante: "a soma das parcelas é igual ao valor do acordo", "um acordo quebrado não pode receber pagamentos", "uma parcela não pode ser paga duas vezes". O agregado é responsável por protegê-las: nenhum código externo altera o seu estado interno diretamente; toda mudança passa por um método da raiz, que verifica as regras antes de mudar qualquer coisa. Repare que todas essas regras dependem **só do estado do próprio agregado**; é isso que permite garanti-las numa única instância (regras que atravessam agregados aparecem mais adiante).

```java
public class Acordo {
    private static final int MAXIMO_PARCELAS = 12;

    private final AcordoId id;
    private final DividaId dividaId;
    private final Dinheiro valor;
    private final List<Parcela> parcelas;
    private StatusAcordo status = StatusAcordo.ATIVO;
    private final List<EventoDominio> eventos = new ArrayList<>();

    // Construtor privado: a única forma de criar um Acordo é propor(), e a invariante da soma vale desde o início
    private Acordo(AcordoId id, DividaId dividaId, Dinheiro valor, List<Parcela> parcelas) {
        var soma = parcelas.stream().map(Parcela::valor).reduce(Dinheiro::somar).orElseThrow();
        if (!soma.equals(valor)) throw new SomaDasParcelasInvalidaException(id);
        this.id = id;
        this.dividaId = dividaId;
        this.valor = valor;
        this.parcelas = new ArrayList<>(parcelas);
    }

    public static ResultadoAcordo propor(Divida divida, int numeroParcelas, LocalDate hoje) {
        if (numeroParcelas > MAXIMO_PARCELAS) return new ParcelasDemais(MAXIMO_PARCELAS);
        var valores = divida.saldo().dividir(numeroParcelas);   // sem perder centavos (aula 32.1)
        var parcelas = IntStream.range(0, numeroParcelas)
                .mapToObj(i -> new Parcela(new NumeroParcela(i + 1), valores.get(i), hoje.plusMonths(i + 1)))
                .toList();
        var acordo = new Acordo(AcordoId.novo(), divida.id(), divida.saldo(), parcelas);   // guarda só o ID da dívida
        acordo.eventos.add(new AcordoCriado(acordo.id, acordo.dividaId));
        return new AcordoProposto(acordo);
    }

    public void registrarPagamentoDeParcela(NumeroParcela numero, Dinheiro valor, LocalDate data) {
        if (status != StatusAcordo.ATIVO) throw new AcordoInativoException(id);
        var parcela = parcela(numero);
        if (parcela.quitada()) throw new ParcelaJaQuitadaException(id, numero);
        if (valor.menorQue(parcela.valor())) throw new PagamentoParcialNaoPermitidoException(id);

        parcela.quitar(data);
        eventos.add(new ParcelaPaga(id, numero, valor, data));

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

    public List<EventoDominio> eventosPendentes() {   // o adaptador de saída lê e publica depois de salvar
        var copia = List.copyOf(eventos);
        eventos.clear();
        return copia;
    }

    private Parcela parcela(NumeroParcela numero) {
        return parcelas.stream().filter(p -> p.numero().equals(numero)).findFirst()
                .orElseThrow(() -> new ParcelaInexistenteException(id, numero));
    }
    // não existe setStatus() nem acesso à lista interna
}
```

Estes são os nomes que as próximas aulas usam para o agregado: `Acordo.propor(...)`, `registrarPagamentoDeParcela(NumeroParcela, Dinheiro, LocalDate)`, `quebrar(MotivoQuebra, LocalDate)`, e os eventos `AcordoCriado`, `ParcelaPaga`, `AcordoCumprido` e `AcordoQuebrado`.

Teste **cada invariante tentando violá-la**: propor um acordo cujas parcelas não somam o valor, pagar um acordo quebrado, pagar a mesma parcela duas vezes, pagar um valor menor. Esses testes são rápidos, não precisam de Spring nem de banco, e documentam as regras de negócio.

**Como o agregado se relaciona com o JPA?** O agregado `Acordo` pode ser uma entidade JPA com as parcelas mapeadas como coleção (`@OneToMany` com cascata e `orphanRemoval`) e um `@Version` na raiz para a concorrência otimista (aula 7.5). Não exponha setters nem a lista interna, mesmo que o JPA precise de acesso aos campos (ele pode usar acesso por campo).

**Cuidado: o `@Version` da raiz só protege o agregado inteiro se a raiz for modificada.** Quando só uma entidade filha muda, o Hibernate não incrementa a versão da raiz. No código acima, `registrarPagamentoDeParcela` altera só a `Parcela` (a raiz só muda no último pagamento, quando o status vira `CUMPRIDO`). Imagine uma transação chamando `quebrar()` (altera a raiz) ao mesmo tempo que outra registra um pagamento (altera só o filho): as duas comitam sem conflito, e um acordo quebrado recebe o pagamento, violando a invariante. A saída é **forçar o incremento da versão da raiz** sempre que o agregado for alterado, com o modo de lock `OPTIMISTIC_FORCE_INCREMENT`:

```java
interface SpringDataAcordoRepository extends JpaRepository<AcordoEntity, UUID> {
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)   // a versão da raiz sobe no commit, mesmo que só um filho mude
    @Query("select a from AcordoEntity a where a.id = :id")
    Optional<AcordoEntity> carregarParaAlterar(@Param("id") UUID id);
}
// alternativa, no adaptador: entityManager.lock(entidade, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
```

Com isso, a segunda transação a comitar recebe uma `OptimisticLockException` (e deve ser repetida, recarregando o agregado).

**E os eventos?** Os eventos acumulados na lista são publicados depois do salvamento. O Spring Data tem suporte com `@DomainEvents` e `AbstractAggregateRoot`, mas há custos: herdar de `AbstractAggregateRoot` acopla o domínio ao Spring Data (em tensão com o domínio "Java puro" da aula 20.4), e a publicação é em memória, depois do `save`, o que **não resolve o dual write** (aula 9.5): se o processo cair entre o commit e a publicação, o evento se perde. Uma alternativa é o adaptador de saída (o `AcordoRepositoryJpa` da aula 20.4) ler `eventosPendentes()` e publicar ou gravar na Outbox, na mesma transação; para entrega confiável entre módulos, há o registro de publicação do Spring Modulith (aula 20.5).

**Exceções ou resultados?** O exemplo lança exceções para violações de invariantes. Outra opção, usada em `Acordo.propor` e na aula 20.4, é devolver um resultado tipado (`AcordoProposto`, `ParcelasDemais`), o que deixa os casos de erro explícitos na assinatura e combina bem com sealed interfaces (aula 4.8). Para violações que indicam erro de programação (estado impossível), exceções continuam sendo adequadas.

Quando uma regra precisa de dados de **vários agregados ao mesmo tempo**, ela **não** pode ser garantida por uma instância. É o caso de "uma dívida tem no máximo um acordo ativo": cada acordo é um agregado diferente, e `DividaId` é só uma referência (aula 21.7). Também é o caso de "o total de descontos concedidos a um credor no mês não pode passar de X". Há três saídas: rever as fronteiras dos agregados; aceitar consistência eventual com uma verificação e uma correção posterior; ou garantir a regra no banco (uma restrição, um lock), conscientemente. Para o acordo ativo por dívida, a terceira saída é um índice único parcial:

```sql
CREATE UNIQUE INDEX uq_acordo_ativo_por_divida ON acordo (divida_id) WHERE status = 'ATIVO';
```

**Exercício:** implemente o agregado `Acordo` acima no projeto integrador, com a fábrica `propor`, as invariantes e os eventos de domínio. Escreva um teste para cada invariante e um teste de propriedade (tópico 5) que aplica sequências aleatórias de operações e verifica que as invariantes continuam valendo. Depois mapeie o agregado com JPA e escreva um teste de concorrência com duas threads (`quebrar` contra `registrarPagamentoDeParcela`), que falha sem `OPTIMISTIC_FORCE_INCREMENT` e passa com ele. Garanta no banco a regra "um acordo ativo por dívida" com o índice único parcial.

- [ ] Sei proteger invariantes dentro do agregado, inclusive na criação
- [ ] Escrevo testes que tentam violar cada invariante
- [ ] Sei o que fazer com regras que envolvem vários agregados
- [ ] Sei mapear um agregado com JPA sem expor o estado interno
- [ ] Sei que o `@Version` da raiz não cobre mudanças só nos filhos, e uso `OPTIMISTIC_FORCE_INCREMENT`
- [ ] Sei os custos de `AbstractAggregateRoot` e por que a publicação em memória não resolve o dual write

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-09 — Payment plan aggregate with invariants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-09-payment-plan-aggregate-with-invariants.md)

**Versões verificadas em nov/2026:** Java 25, Hibernate ORM 7.4 (comportamento de `@Version` e `OPTIMISTIC_FORCE_INCREMENT` testado nesta versão), Spring Boot 4.1 (4.2 já disponível)

---

[← 21.7 DDD tático](07-ddd-tatico.md) · [← Índice](README.md) · [21.9 Modelo rico versus anêmico →](09-modelo-rico-versus-anemico.md)

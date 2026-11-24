# 22.4 Anti-corruption layer

O sistema novo precisa conversar com o legado durante toda a migração (e às vezes para sempre, com sistemas de parceiros). Sem proteção, os nomes estranhos, os códigos de status mágicos, os formatos esquisitos e as regras confusas do legado se espalham pelo código novo, que acaba ficando parecido com o antigo.

A **anti-corruption layer** (ACL) é uma camada de tradução que isola os dois modelos. Todo contato com o legado passa por ela; o resto do sistema novo só conhece o seu próprio modelo, limpo.

```java
// Porta do domínio novo (na linguagem nova)
public interface AcordoGateway {
    Optional<Acordo> buscar(AcordoId id);
}

// Adaptador com a ACL: toda a "feiura" do legado fica aqui
@Component
class LegadoAcordoAdapter implements AcordoGateway {

    private static final Map<String, StatusAcordo> STATUS = Map.of(
        "01", StatusAcordo.ATIVO, "02", StatusAcordo.CUMPRIDO,
        "03", StatusAcordo.QUEBRADO, "09", StatusAcordo.CANCELADO);

    public Optional<Acordo> buscar(AcordoId id) {
        var dto = legadoClient.consultarRV(id.valor());       // "RV" = Ratenvereinbarung, o nome antigo para acordo
        if (dto == null || "X".equals(dto.flgExcl())) return Optional.empty();   // registros "excluídos" têm flag X
        return Optional.of(Acordo.reconstituir(                // fábrica que remonta o agregado a partir de dados já validados
            id,
            Dinheiro.euros(BigDecimal.valueOf(dto.vlrTot(), 2)),   // o legado guarda centavos como long
            traduzirStatus(dto.stCd()),
            LocalDate.parse(dto.dtIni(), DateTimeFormatter.BASIC_ISO_DATE)));   // "20261007"
    }

    private StatusAcordo traduzirStatus(String codigo) {
        var status = STATUS.get(codigo);
        if (status == null) throw new StatusLegadoDesconhecidoException(codigo);   // falhar alto, não adivinhar
        return status;
    }
}
```

A ACL concentra num único lugar, bem testado, todo o conhecimento sobre as peculiaridades do legado. Quando o legado for desligado (ou trocado por outro), apenas essa camada muda ou é removida. Ela também é o lugar certo para registrar métricas sobre a qualidade dos dados recebidos (quantos status desconhecidos, quantos campos vazios).

**A ACL é mais que um Adapter.** No *Domain-Driven Design* de Evans, ela se compõe de uma **fachada** (uma interface simples sobre o legado), um **adaptador** (que chama o legado do jeito dele) e um **tradutor** (que converte entre os dois modelos). O código acima junta os três numa classe só, o que basta para um exemplo pequeno.

**Escrita e resiliência.** O exemplo só lê (legado → novo), mas a metade difícil é a escrita (novo → legado): o tradutor precisa fazer o caminho inverso, e o legado pode ter validações e efeitos colaterais próprios (um cadastro de acordo que dispara cartas, por exemplo). Além disso, a ACL é um **acoplamento síncrono**: se o legado fica lento ou fora do ar, o sistema novo sofre junto. Aplique timeout, circuit breaker e retry com cuidado (tópico 12) e decida, para cada operação, o que fazer com o legado indisponível: responder com um dado em cache, enfileirar a escrita para depois, ou falhar com uma mensagem clara.

**Por que falhar alto com um status desconhecido?** Porque adivinhar ("se não reconheço, trato como ativo") cria dados errados silenciosamente no sistema novo, e eles se espalham por relatórios, cobranças e eventos antes que alguém perceba. Falhar com uma exceção clara (e uma métrica) torna o problema visível na primeira ocorrência, e a correção é acrescentar o mapeamento que faltava. Para casos em que parar o fluxo é pior, a alternativa é um estado explícito (`DESCONHECIDO`) tratado como tal, nunca um valor real escolhido por palpite.

**Exercício:** implemente uma ACL entre o serviço novo de acordos e o legado simulado do exercício anterior, com testes para cada tradução e para os casos estranhos (status desconhecido, campos vazios, formatos de data antigos, legado fora do ar).

- [ ] Sei implementar uma anti-corruption layer
- [ ] Sei concentrar e testar o conhecimento sobre o legado na ACL
- [ ] Sei por que a ACL deve falhar alto com valores desconhecidos
- [ ] Sei tratar a escrita (novo → legado) e o legado indisponível

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-14 — Anti-corruption layer for the legacy system](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-14-anti-corruption-layer-for-the-legacy-system.md)

---

[← 22.3 Strangler Fig](03-strangler-fig.md) · [← Índice](README.md) · [22.5 Branch by abstraction →](05-branch-by-abstraction.md)

# 21.7 DDD tático

Os blocos de construção para modelar o código dentro de um bounded context:

- **Entidade:** tem uma **identidade** que persiste ao longo do tempo, mesmo que todos os atributos mudem. Uma dívida continua sendo a mesma dívida depois de mudar de valor e de status. Duas entidades são iguais se têm o mesmo ID.
- **Value object:** definido **apenas pelos valores**, imutável e sem identidade própria: Dinheiro, Período, Endereço, Iban, Percentual. Dois value objects com os mesmos valores são iguais. **Prefira value objects sempre que possível**: eles concentram validação e comportamento, eliminam a primitive obsession (tópico 4) e são naturalmente seguros para concorrência. Em Java, records são perfeitos para isso.
- **Agregado:** um grupo de entidades e value objects tratado como **uma unidade de consistência**, com uma **raiz** que é a única porta de entrada. Quem está de fora só segura referência à raiz e só altera o agregado pelos métodos dela.
- **Evento de domínio:** algo relevante que aconteceu no domínio (`AcordoQuebrado`), usado para comunicar mudanças a outras partes do sistema.
- **Repositório:** carrega e salva **agregados inteiros**, escondendo os detalhes de persistência. Um repositório por agregado, não por tabela.
- **Serviço de domínio:** uma regra de negócio que não pertence naturalmente a nenhuma entidade (por exemplo, calcular a melhor proposta de acordo considerando várias dívidas do mesmo devedor).

Regras para desenhar agregados (de Vaughn Vernon):

1. **Proteja as invariantes** que precisam ser verdadeiras imediatamente dentro do mesmo agregado (aula 21.8).
2. **Agregados pequenos:** agregados grandes causam conflitos de concorrência e carregam dados demais.
3. **Referências a outros agregados só por ID**, nunca por objeto.
4. **Uma transação altera um único agregado.** A consistência entre agregados é **eventual**, por meio de eventos de domínio.

**Por que agregados pequenos?** Cada agregado é carregado e gravado inteiro, com um único controle de versão (aula 7.5). Se a dívida contivesse todos os contatos, acordos e pagamentos, registrar um contato e registrar um pagamento ao mesmo tempo gerariam conflito, e carregar a dívida traria anos de histórico. Agregados pequenos significam menos conflitos, menos dados carregados e transações curtas.

**Por que só referência por ID?** Se o `Acordo` tivesse uma referência ao objeto `Divida`, seria possível alterar a dívida "por dentro" do acordo, numa transação que deveria alterar só o acordo, e a fronteira de consistência deixaria de existir. Com o ID, para mudar a dívida é preciso carregá-la pelo repositório dela, e fica explícito que são duas operações.

```java
// Value object
public record Iban(String valor) {
    public Iban {
        valor = valor.replace(" ", "").toUpperCase();
        if (!ValidadorIban.valido(valor)) throw new IbanInvalidoException(valor);
    }
    public String mascarado() { return valor.substring(0, 4) + " **** " + valor.substring(valor.length() - 4); }
}

// O agregado Acordo referencia a Divida (outro agregado) só pelo ID
public class Acordo {
    private final AcordoId id;
    private final DividaId dividaId;          // não: private Divida divida;
    private final List<Parcela> parcelas;     // entidades internas do agregado
    private StatusAcordo status;
    private final List<EventoDominio> eventos = new ArrayList<>();
    ...
}
```

**Exercício:** identifique no seu domínio três entidades, cinco value objects e dois agregados. Para os agregados, defina a raiz, o que fica dentro, e quais outros agregados são referenciados apenas por ID. Implemente os value objects como records com validação.

- [ ] Sei diferenciar entidade e value object
- [ ] Sei as regras de desenho de agregados
- [ ] Sei o papel de repositórios, eventos e serviços de domínio
- [ ] Sei explicar por que agregados pequenos e referências por ID

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-08 — Collection case as a proper aggregate](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-08-collection-case-as-a-proper-aggregate.md)

---

[← 21.6 Event Storming](06-event-storming.md) · [← Índice](README.md) · [21.8 Invariantes →](08-invariantes.md)

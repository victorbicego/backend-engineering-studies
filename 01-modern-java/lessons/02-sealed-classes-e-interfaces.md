# 1.2 Sealed classes e interfaces

Uma classe ou interface **selada** (`sealed`) declara, com `permits`, exatamente quais tipos podem estendê-la ou implementá-la. É uma forma de dizer ao compilador: "estas são todas as variações que existem, e nenhuma outra vai aparecer". Disponível como recurso definitivo desde o Java 17.

## Como funciona

```java
public sealed interface StatusCobranca permits Aberta, EmNegociacao, Paga, Cancelada {}
```

Cada subtipo permitido precisa escolher, explicitamente, como a hierarquia continua a partir dele:

| Modificador do subtipo | Significado | Exemplo típico |
| --- | --- | --- |
| `final` | Ninguém mais estende este tipo | Um estado concreto. Records já são implicitamente `final`. |
| `sealed` | Estende só quem este subtipo permitir | Um grupo de estados: `sealed interface Encerrada permits Paga, Cancelada` |
| `non-sealed` | Volta a ser aberto a partir daqui | Um ponto de extensão consciente dentro de uma hierarquia controlada |

Regras de onde os subtipos podem estar:

- Se todos os subtipos estão **no mesmo arquivo**, o `permits` pode ser omitido e o compilador infere a lista.
- Num projeto sem módulos (o caso da maioria das aplicações Spring), os subtipos precisam estar **no mesmo pacote** do tipo selado.
- Num projeto com módulos Java (`module-info.java`), precisam estar **no mesmo módulo**, mas podem estar em pacotes diferentes.

Enums também podem implementar uma interface selada, o que permite misturar valores fixos e records na mesma hierarquia quando faz sentido.

## Por que isso importa: exaustividade

Numa hierarquia aberta, qualquer pessoa pode criar um novo subtipo a qualquer momento, então o compilador nunca pode garantir que um `switch` tratou todos os casos; o `default` vira obrigatório e esconde esquecimentos. Numa hierarquia selada, o compilador conhece o conjunto completo e consegue verificar a **exaustividade**. Quando um subtipo novo aparece, todo `switch` que não o trata **deixa de compilar** e aponta exatamente onde a mudança precisa ser feita.

## Exemplo: estados que carregam os seus próprios dados

```java
// Antes: enum + campos opcionais que só fazem sentido em alguns estados
class Cobranca {
    Status status;                // ABERTA, EM_NEGOCIACAO, PAGA, CANCELADA
    LocalDate vencimento;         // só faz sentido se ABERTA
    Integer parcelas;             // só se EM_NEGOCIACAO
    LocalDate dataPagamento;      // só se PAGA
    String motivoCancelamento;    // só se CANCELADA
}
// Nada impede status = PAGA com dataPagamento = null.

// Depois: cada estado carrega exatamente os dados que fazem sentido para ele
public sealed interface StatusCobranca permits Aberta, EmNegociacao, Paga, Cancelada {}
public record Aberta(LocalDate vencimento) implements StatusCobranca {}
public record EmNegociacao(int parcelas, LocalDate proximoVencimento) implements StatusCobranca {}
public record Paga(LocalDate dataPagamento, Dinheiro valorPago) implements StatusCobranca {}
public record Cancelada(String motivo) implements StatusCobranca {}
```

Com essa modelagem, **estados inválidos não podem ser representados**: não existe uma cobrança paga sem data de pagamento, porque o único jeito de criar `Paga` exige a data (e o construtor compacto pode exigir que não seja nula). As validações do tipo `if (status == PAGA && dataPagamento == null)` desaparecem do código, porque o próprio tipo torna o erro impossível.

## Sealed ou enum?

| | Enum | Sealed + records |
| --- | --- | --- |
| Instâncias | Fixas e únicas (singletons) | Quantas você quiser, cada uma com os seus dados |
| Dados por caso | Iguais para todos os valores (os campos do enum) | Diferentes por caso (`Paga` tem data, `Cancelada` tem motivo) |
| Exaustividade no switch | Sim | Sim |
| Persistência e JSON | Triviais (o nome do valor) | Exigem mapeamento (abaixo) |
| Bom para | Categorias simples: moeda, canal, idioma | Estados com dados, resultados de operações, comandos e eventos |

Regra prática: se os casos diferem **só no nome**, use enum. Se diferem **nos dados que carregam**, use sealed.

## Vantagens

- **Estados inválidos impossíveis**, o que remove validações espalhadas e uma classe inteira de bugs.
- **Mudanças guiadas pelo compilador:** um caso novo vira uma lista de erros de compilação, em vez de comportamento errado silencioso em produção.
- **Documentação viva:** a declaração mostra todas as variações num só lugar.
- **Base para pattern matching exaustivo** (aula 1.3) e para o estilo orientado a dados (aula 1.4).
- **Resultados explícitos de operações:** `sealed interface ResultadoPagamento permits Aprovado, SaldoInsuficiente, ContaBloqueada` torna o tratamento de cada resultado explícito e verificado pelo compilador quando se usa um `switch` (aula 1.3). Isso não impede quem chama de simplesmente ignorar o valor devolvido; a vantagem sobre uma exceção é que os resultados possíveis aparecem no tipo, e cada um pode carregar os seus dados (aula 4.8).

## Desvantagens e limites

- **Adicionar um caso quebra quem usa o tipo**, de propósito. Dentro de um serviço, é exatamente o que você quer. Numa **biblioteca pública**, isso é uma mudança incompatível para os consumidores, que precisam recompilar e tratar o caso novo; pense nisso antes de expor tipos selados em APIs de bibliotecas compartilhadas entre times.
- **Restrição de pacote ou módulo:** os subtipos não podem ficar espalhados em pacotes diferentes num projeto sem módulos. Isso costuma ser positivo (os casos ficam juntos), mas exige organização.
- **Persistência e JSON precisam de mapeamento:** o banco e o JSON não entendem hierarquias.
  - No **JSON**, use `@JsonTypeInfo` com um campo discriminador (por exemplo `"tipo": "PAGA"`) e declare os subtipos com `@JsonSubTypes`. Declare-os explicitamente em vez de depender de detecção automática.
  - No **banco**, a forma mais simples é uma coluna de status com o nome do caso e colunas anuláveis para os dados de cada caso, convertidas num único lugar (um conversor ou o repositório). Outra opção é uma coluna JSON. Mapear a hierarquia como herança de entidades JPA raramente vale a pena para estados.
- **Não serve para pontos de extensão:** se outros times ou plugins precisam adicionar variações, a hierarquia precisa ser aberta.

## Detalhes importantes

- **Records combinam naturalmente com sealed:** como records são `final`, basta declará-los como implementações da interface selada.
- **Hierarquias em mais de um nível:** um subtipo pode ser outra interface selada, o que permite agrupar casos (`sealed interface Encerrada extends StatusCobranca permits Paga, Cancelada`). Um switch pode então tratar `Encerrada` de uma vez ou cada caso separadamente.
- **Reflexão:** `StatusCobranca.class.getPermittedSubclasses()` devolve os subtipos, útil em testes que verificam, por exemplo, que todo estado tem uma tradução ou um template de mensagem.
- **A JVM também confere:** a lista de `permits` vai para o `.class` (atributo `PermittedSubclasses`), e a JVM recusa carregar uma classe que declara estender um tipo selado sem estar na lista. Por isso, quando uma biblioteca selada é recompilada com um caso novo e a aplicação não, o problema aparece em tempo de execução (um `switch` lança `MatchException`, aula 1.3), e não silenciosamente.
- **Sealed combina com generics:** `sealed interface Resultado<T> permits Sucesso, Falha` funciona normalmente (aula 1.9).
- **No módulo de código:** `DebtEvent` (`01-modern-java/src`) é uma interface selada com três records e um `switch` exaustivo sem `default`; `InvoiceStatus` modela o `StatusCobranca` desta aula, com um dado diferente por estado.
- **Sealed não substitui encapsulamento:** ele controla quem pode **criar subtipos**, não quem pode **criar instâncias**. Qualquer código pode fazer `new Paga(...)`. Se só o domínio deve poder mudar o estado, as transições devem ficar em métodos do agregado (tópico 21).

## Quando usar e quando evitar

**Use quando:** o conjunto de variações é conhecido e controlado por você: estados com dados diferentes, resultados de operações, comandos e eventos de um domínio, árvores de expressões.

**Evite quando:** a hierarquia precisa ser estendida por código de outros times ou bibliotecas (plugins, pontos de extensão), ou quando os casos diferem só no nome (use enum).

**Exercício:** pegue um enum de status do seu projeto que tenha campos "só válidos em certos estados" e remodele com sealed interface e records. Liste quais validações e `if (campo != null)` desapareceram.

- [ ] Sei a diferença entre `final`, `sealed` e `non-sealed` nos subtipos
- [ ] Sei usar sealed types para tornar estados inválidos impossíveis
- [ ] Sei explicar por que o compilador consegue checar exaustividade
- [ ] Sei escolher entre enum e sealed
- [ ] Sei como mapear uma hierarquia selada para JSON e para o banco

**Versões verificadas em nov/2026:** Java 25 (sealed classes finais desde o Java 17)

---

[← 1.1 Records](01-records.md) · [← Índice](README.md) · [1.3 Pattern matching →](03-pattern-matching.md)

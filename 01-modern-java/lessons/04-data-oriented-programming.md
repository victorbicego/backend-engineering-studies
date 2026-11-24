# 1.4 Data-oriented programming

Data-oriented programming (programação orientada a dados) é um estilo de modelagem que combina as três aulas anteriores:

- os **dados** são records imutáveis e transparentes (aula 1.1);
- as **variações** são hierarquias seladas (aula 1.2);
- o **comportamento** fica em funções que fazem switch sobre esses tipos (aula 1.3).

Brian Goetz, arquiteto da linguagem Java, resume os princípios no artigo "Data Oriented Programming in Java" (InfoQ, 2022): modele os dados, todos os dados e nada além dos dados; mantenha-os imutáveis; valide na fronteira (no construtor); e torne estados inválidos impossíveis de representar. A recomendação de separar as operações dos dados quando elas mudam por motivos diferentes é desta aula, não do artigo, e é desenvolvida abaixo.

## Comparando com a orientação a objetos clássica

Na orientação a objetos clássica, cada subclasse implementa o seu próprio método polimórfico. Na orientação a dados, os tipos são só dados e as operações ficam juntas, fora deles.

```java
// Orientação a objetos: cada tipo sabe calcular a sua taxa
sealed interface MeioPagamento permits Cartao, Sepa, Pix {
    Dinheiro taxa(Dinheiro valor);
}
record Cartao(String bandeira) implements MeioPagamento {
    public Dinheiro taxa(Dinheiro valor) { return valor.multiplicar(new BigDecimal("0.029")); }
}
// ... e assim para cada tipo

// Orientação a dados: os tipos são só dados; as operações ficam juntas
sealed interface MeioPagamento permits Cartao, Sepa, Pix {}
record Cartao(String bandeira) implements MeioPagamento {}
record Sepa(String iban) implements MeioPagamento {}
record Pix(String chave) implements MeioPagamento {}

final class Taxas {
    static Dinheiro calcular(MeioPagamento meio, Dinheiro valor) {
        return switch (meio) {
            case Cartao c when c.bandeira().equals("AMEX") -> valor.multiplicar(new BigDecimal("0.035"));
            case Cartao _ -> valor.multiplicar(new BigDecimal("0.029"));
            case Sepa _   -> Dinheiro.euros("0.35");
            case Pix _    -> Dinheiro.euros("0.00");
        };
    }
}
```

## O "expression problem"

Nenhum dos dois estilos é sempre melhor. Esse é um problema clássico da computação, chamado **expression problem**: quando você tem um conjunto de tipos e um conjunto de operações, um dos dois eixos sempre fica mais caro de mudar.

| Mudança | Orientação a objetos | Orientação a dados |
| --- | --- | --- |
| Adicionar um **tipo** novo | Fácil: uma classe nova com todos os métodos | Mais trabalhoso: todos os switches mudam (mas o compilador aponta cada um) |
| Adicionar uma **operação** nova | Trabalhoso: um método novo em todas as classes | Fácil: uma função nova num só lugar |
| Garantia de que nada foi esquecido | O compilador exige os métodos abstratos | O compilador exige os casos no switch |

Em regras de negócio, operações novas (calcular taxa, gerar texto de notificação, validar limite, exportar para relatório, mapear para o banco) costumam aparecer bem mais do que tipos novos. Além disso, espalhar essas operações por dentro dos records misturaria lógicas de áreas diferentes no mesmo arquivo: `Cartao` passaria a conhecer taxas, textos de e-mail, regras contábeis e formatos de exportação. Com as operações fora, cada área fica num lugar próprio.

### E o padrão Visitor?

A solução clássica da orientação a objetos para facilitar **novas operações** é o padrão **Visitor**: cada tipo ganha um método `aceitar(Visitor v)`, e cada operação nova vira uma classe `Visitor` com um método por tipo. Funciona, mas exige muito código de infraestrutura (a interface do visitor, o `aceitar` em todo tipo, o *double dispatch*) e deixa a leitura mais indireta. Com sealed e switch, o compilador dá a mesma garantia de que nenhum tipo foi esquecido, sem essa cerimônia. É a pergunta típica de entrevista: "como você resolveria o expression problem?".

| | Polimorfismo | Visitor | Sealed + switch |
| --- | --- | --- | --- |
| Novo tipo | Fácil | Trabalhoso (todo visitor muda) | Trabalhoso (todo switch muda; o compilador aponta) |
| Nova operação | Trabalhoso (toda classe muda) | Fácil (um visitor novo) | Fácil (uma função nova) |
| Código de infraestrutura | Nenhum | Alto (`aceitar`, interface do visitor) | Nenhum |
| Tipos abertos a extensão por terceiros | Sim | Em parte | Não (a hierarquia é fechada) |

Um custo a lembrar: se a hierarquia selada faz parte de uma **biblioteca** consumida por outros times, adicionar um tipo obriga os consumidores a recompilar e tratar o caso novo (aula 1.2).

## Onde ficam as funções

As operações costumam ficar em:

- **classes utilitárias com métodos estáticos**, quando são cálculos puros sem dependências (`Taxas.calcular`);
- **beans do Spring**, quando dependem de configuração ou de outros serviços (um `CalculadoraDeTaxas` que lê as tarifas do credor e faz o switch).

Isso não proíbe métodos nos records. Um método que só usa os próprios dados do record e faz parte do significado do valor (`Periodo.dias()`, `Dinheiro.somar()`) continua dentro dele. O que fica fora são as operações que pertencem a outras áreas da aplicação.

## Vantagens

- **Testes simples:** funções puras sobre dados imutáveis se testam com entrada e saída, sem mocks.
- **Lógica de um assunto num só lugar:** para entender todas as taxas, você lê uma função, não cinco classes.
- **Mudanças seguras:** um tipo novo gera erros de compilação em cada operação que precisa tratá-lo.
- **Dados fáceis de transportar:** records imutáveis atravessam threads, filas e caches sem cuidado especial, e se serializam bem.

## Desvantagens e limites

- **Switches repetidos** em muitos lugares podem virar um problema se o número de tipos cresce muito. Quando cada operação nova exige tocar em dezenas de casos, o modelo provavelmente precisa ser revisto.
- **Pode levar a um modelo anêmico** (tópico 21): se as regras que protegem as invariantes de um agregado ficam espalhadas em funções externas, qualquer código pode deixar o agregado inválido. Orientação a dados funciona muito bem para **valores e cálculos**; para **agregados com invariantes** (um acordo de pagamento, uma cobrança), as transições de estado devem continuar protegidas dentro do agregado, mesmo que ele use records e sealed internamente.
- **Exige Java 21+** para ser confortável, por causa do pattern matching em switch.

## Data-oriented e DDD convivem

Uma combinação que funciona bem na prática: o **agregado** (por exemplo, `CollectionCase`) é uma classe que protege as invariantes e expõe métodos como `registrarPagamento(...)`; o **estado** dele é uma hierarquia selada de records (`Aberta`, `Paga`...); e os **cálculos e projeções** (taxas, textos, relatórios) são funções que fazem switch sobre esses records. Cada estilo é usado onde é mais forte.

## Quando usar e quando evitar

**Use quando:** o conjunto de casos é estável e as operações mudam e crescem (cálculos, validações, relatórios, mapeamentos, textos).

**Evite quando:** os tipos crescem o tempo todo e cada um tem comportamento complexo e independente (por exemplo, um sistema de plugins), ou quando a regra é uma invariante que precisa ficar protegida dentro de um agregado.

**Exercício:** implemente as duas versões do cálculo de taxas acima. Depois adicione (a) um novo meio de pagamento e (b) uma nova operação "prazo de compensação em dias". Anote quantos arquivos você mudou em cada versão e em cada caso.

- [ ] Sei explicar o "expression problem" com um exemplo, e comparar polimorfismo, Visitor e sealed + switch
- [ ] Sei quando preferir orientação a dados ou a objetos
- [ ] Consigo reescrever uma hierarquia polimórfica no estilo orientado a dados
- [ ] Sei onde colocar as funções (utilitário estático ou bean) e quais métodos continuam no record
- [ ] Sei combinar orientação a dados com agregados que protegem invariantes

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-04 — Collection case life cycle model (domain only)](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-04-collection-case-life-cycle-model-domain-only.md)

**Versões verificadas em nov/2026:** Java 25 (switch com padrões e record patterns finais desde o Java 21)

---

[← 1.3 Pattern matching](03-pattern-matching.md) · [← Índice](README.md) · [1.5 Streams avançado →](05-streams-avancado.md)

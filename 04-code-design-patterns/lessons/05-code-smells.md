# 4.5 Code smells

Code smells ("cheiros de código") são sintomas: não são necessariamente erros, e o código pode estar funcionando perfeitamente. Eles indicam onde o design provavelmente vai dificultar a próxima mudança, e por isso onde olhar com mais atenção. O termo foi popularizado por Martin Fowler e Kent Beck no livro *Refactoring*, que associa cada smell a refatorações que costumam resolvê-lo (aula 4.6).

| Smell | Sintoma | Refatoração típica |
| --- | --- | --- |
| Método longo (*Long Function* na 2ª edição) | Mais de uma tela, vários níveis de indentação | Extract method |
| Classe grande (*God class*) | Muitos campos e métodos sem relação; a classe que "sabe tudo" | Extract class |
| Feature envy | Um método usa mais dados de outra classe do que da própria | Move method |
| Primitive obsession | `String` para CPF ou IBAN, `BigDecimal` solto para dinheiro, `int` para status | Value objects (records) |
| Long parameter list | Métodos com cinco ou mais parâmetros | Introduce parameter object |
| Data clumps | Os mesmos campos sempre juntos (rua, número, cidade) | Extract class |
| Shotgun surgery | Uma mudança simples exige editar muitos arquivos | Move method, juntar responsabilidades |
| Divergent change | Uma classe muda por motivos diferentes | Extract class (Single Responsibility) |
| Comentários explicando o "o quê" | O código não se explica sozinho | Rename, extract method com nome claro |
| Código morto | Métodos, parâmetros e flags que ninguém usa | Remover (o Git guarda o histórico) |
| Switch repetido sobre o mesmo tipo (*Repeated Switches* na 2ª edição) | O mesmo `switch (tipo)` em vários lugares | Polimorfismo, Strategy ou sealed types (aula 1.4) |
| Cadeia de mensagens (*message chains*) | `a.getB().getC().getD()`: o chamador conhece o caminho todo (Lei de Demeter, aula 4.7) | Hide delegate, ou mover o método para quem tem o dado |
| Intermediário (*middle man*) | Uma classe que só repassa chamadas para outra | Remove middle man, inline |
| Dados mutáveis | Campos e setters públicos; qualquer um altera o estado de qualquer lugar | Encapsular, objetos imutáveis (records) |
| Herança recusada (*refused bequest*) | A subclasse não quer ou não usa o que herdou (aulas 4.2 e 4.3) | Trocar herança por composição |
| Modelo de domínio anêmico | Entidades só com getters e setters, e toda a regra nos `Service` (aula 21.9) | Mover a regra para dentro do objeto (Tell, Don't Ask, aula 4.7) |
| Generalidade especulativa | Abstrações e parâmetros "para o futuro" | Inline, remover (YAGNI, aula 4.7) |

Os nomes acima são os da 1ª edição de *Refactoring* (1999); a 2ª edição (2018) renomeou alguns (por exemplo, *Long Method* virou *Long Function* e *Switch Statements* virou *Repeated Switches*), então você vai ver os dois nomes em livros e ferramentas.

**Shotgun surgery e divergent change são opostos.** No primeiro, uma mudança está espalhada por muitas classes (coesão baixa no nível do pacote). No segundo, uma classe concentra muitas mudanças diferentes (coesão baixa no nível da classe). Os dois são sintomas da aula 4.1.

## Primitive obsession

Merece destaque porque é o smell mais comum em código de negócio, e o mais barato de corrigir:

```java
class PagamentosAntes {
    // Antes: tudo é String, qualquer ordem compila, e a validação se repete em vários lugares
    void registrarPagamento(String iban, String valor, String moeda, String status) { /* ... */ }

    void exemplo(String iban, String valor) {
        registrarPagamento("EUR", iban, valor, "PAGO");   // compila, mas está tudo trocado
    }
}

// Depois: tipos que se validam e não podem ser confundidos
record Iban(String valor) {
    Iban { if (!IbanValidator.valido(valor)) throw new IllegalArgumentException("IBAN inválido"); }
}

class PagamentosDepois {
    void registrarPagamento(Iban iban, Dinheiro valor, StatusPagamento status) { /* ... */ }
}
```

Os ganhos: a validação acontece uma vez, na criação; o compilador impede trocar parâmetros; o nome do tipo documenta o significado; e comportamentos ligados ao valor (formatar, mascarar para logs, comparar) ganham um lugar natural. **E o custo de criar tantos tipos?** Com records, cada um é uma linha ou poucas linhas, e o custo em tempo de execução é pequeno e frequentemente eliminado pelo JIT (aula 2.3); como o Java 25 ainda não tem value classes, cada record continua sendo uma alocação. O mapeamento para o banco e para o JSON pode ser feito com conversores, uma vez para cada tipo.

## Comentários

Nem todo comentário é smell. Comentários que explicam **por quê** (uma decisão, uma regra legal, um contorno para um bug de uma biblioteca, com o link) são valiosos. O smell é o comentário que explica **o quê** o código faz, porque o código não está claro, e que tende a ficar desatualizado quando o código muda. Antes de escrever um comentário assim, tente renomear ou extrair um método com um bom nome.

## Como usar smells na prática

- **Smells são heurísticas, não regras.** Um método de 40 linhas que lê como uma receita pode estar ótimo; um de 10 linhas com quatro níveis de `if` pode não estar. Use o bom senso.
- **Priorize pelo impacto:** um smell em código que ninguém altera há anos não atrapalha ninguém. Um smell num arquivo que muda toda semana (um *hotspot*, aula 22.2) custa caro.
- **Ferramentas ajudam a encontrar** (SonarQube aponta complexidade, duplicação e métodos longos; IntelliJ tem inspeções), mas não substituem a leitura com conhecimento do domínio.
- **Corrija quando for mexer:** a melhor hora de eliminar um smell é antes de mudar o código que o contém (aula 4.6).

**Exercício:** passe uma hora lendo a maior classe de serviço do seu projeto atual e liste todos os smells que encontrar, com a linha e a refatoração que você aplicaria. Escolha os três de maior impacto e estime o esforço de cada um.

- [ ] Sei nomear os principais smells e o que cada um indica
- [ ] Sei a refatoração típica para cada smell
- [ ] Elimino primitive obsession com value objects
- [ ] Sei diferenciar comentários úteis (o porquê) de comentários que indicam smell
- [ ] Priorizo smells pelo impacto, não pela quantidade

---

[← 4.4 Padrões de projeto mais úteis](04-padroes-de-projeto-mais-uteis.md) · [← Índice](README.md) · [4.6 Refatoração →](06-refatoracao.md)

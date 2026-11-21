# 4.3 Composição versus herança

Herança e composição são as duas formas de reaproveitar comportamento em orientação a objetos. A recomendação clássica, desde o livro *Design Patterns* de 1994, é "prefira composição a herança". Esta aula explica por quê, e quando herança continua sendo a escolha certa.

## O problema da herança: a classe base frágil

Herança de implementação cria o acoplamento mais forte que existe em orientação a objetos: a subclasse depende dos detalhes internos da superclasse, inclusive de **quais métodos chamam quais**. É o problema da **classe base frágil**: uma mudança aparentemente inofensiva na classe-mãe quebra filhas de formas inesperadas.

```java
// Herança frágil: um contador de itens adicionados
class ConjuntoContador<E> extends HashSet<E> {
    int adicionados = 0;
    @Override public boolean add(E e) { adicionados++; return super.add(e); }
    @Override public boolean addAll(Collection<? extends E> c) { adicionados += c.size(); return super.addAll(c); }
}
// O addAll herdado pelo HashSet chama add internamente: cada item é contado duas vezes!
// O comportamento correto depende de um detalhe interno que você não controla.
```

Outros problemas da herança:

- **É decidida em tempo de compilação e é única:** uma classe só estende uma outra. Combinações de comportamentos viram uma explosão de subclasses.
- **Expõe tudo:** a subclasse herda todos os métodos públicos, inclusive os que não fazem sentido para ela (é assim que surgem violações de Liskov, aula 4.2).
- **Hierarquias profundas** (três, quatro níveis) obrigam a ler várias classes para entender o comportamento de uma, pulando entre `super` e métodos sobrescritos.

## Composição

Composição é ter um objeto como campo e delegar a ele. As partes ficam independentes, combináveis, e cada uma pode ser testada sozinha. O comportamento pode até ser escolhido em tempo de execução.

```java
// Com herança, cada combinação vira uma subclasse: EmailComLog, EmailComRetry, EmailComLogERetry...
// Com composição, combine livremente
class ComLog implements NotificadorDevedor {
    private final NotificadorDevedor proximo;
    ComLog(NotificadorDevedor proximo) { this.proximo = proximo; }
    public void notificar(Devedor d, Mensagem m) {
        log.info("Notificando {}", d.id());
        proximo.notificar(d, m);
    }
}
NotificadorDevedor notificador = new ComRetry(new ComLog(new NotificadorEmail()));
```

Esse é o padrão Decorator (aula 4.4). Com n comportamentos opcionais, a herança precisaria de até 2ⁿ subclasses; a composição precisa de n classes.

O custo da composição é um pouco mais de código de delegação (métodos que só repassam a chamada) e uma indireção a mais para quem lê. Em interfaces pequenas (aula 4.2), esse custo é mínimo.

## Formas de compartilhar comportamento sem herança de estado

- **Interfaces com métodos `default`:** compartilham comportamento sem compartilhar campos. Úteis para operações derivadas de outras (`default boolean estaVencida(LocalDate hoje) { return vencimento().isBefore(hoje); }`).
- **Funções e classes utilitárias pequenas e coesas** (não um `Utils` genérico; aula 4.1).
- **Objetos colaboradores injetados:** um `CalculadoraJuros` usado por vários serviços, em vez de uma `ServicoBase` com o cálculo.

## Quando herança é a escolha certa

- Existe uma relação **"é um" verdadeira e estável**, em que o subtipo pode ser usado em qualquer lugar do tipo-base (Liskov).
- A superclasse foi **desenhada para ser estendida**: documenta quais métodos podem ser sobrescritos e o que cada um deve garantir. Se não foi, trate-a como `final`.
- Um **framework exige** (algumas classes base de testes, por exemplo).
- **Classes abstratas com o padrão Template Method** (aula 4.4), quando o esqueleto do algoritmo é realmente fixo.

Para modelar **variações de dados** (tipos de status, de meio de pagamento), interfaces seladas com records (aula 1.2) costumam ser melhores que hierarquias de classes: não há estado herdado, e o compilador verifica os casos.

**E as entidades JPA com herança?** O JPA suporta herança de entidades (tabela única, tabela por classe, joined), e às vezes ela é útil. Mas cada estratégia tem custo no banco (colunas nulas, joins, uniões), e hierarquias de entidades são difíceis de evoluir. Antes de usar, pergunte se as variações não seriam melhor modeladas como um campo de tipo ou um objeto embutido.

**Exercício:** procure no seu projeto uma hierarquia com três ou mais níveis de herança. Desenhe-a, identifique quais métodos cada nível sobrescreve, e reescreva-a usando composição e interfaces. Compare a facilidade de testar cada parte isoladamente.

- [ ] Sei explicar o problema da classe base frágil com um exemplo
- [ ] Sei substituir herança por composição e delegação
- [ ] Conheço formas de compartilhar comportamento sem herança de estado
- [ ] Sei quando herança ainda é a escolha certa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-17 — Package by feature](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-17-package-by-feature.md)

---

[← 4.2 SOLID](02-solid.md) · [← Índice](README.md) · [4.4 Padrões de projeto mais úteis →](04-padroes-de-projeto-mais-uteis.md)

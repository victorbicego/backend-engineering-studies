# 4.4 Padrões de projeto mais úteis

Padrões de projeto são soluções nomeadas para problemas recorrentes de design. O valor deles está em dois pontos: evitar reinventar uma solução que já foi pensada e testada, e dar um **vocabulário comum** ("aqui cabe um Strategy", "isso é um Decorator") que encurta discussões de design e code reviews. O catálogo clássico tem 23 padrões; estes são os que mais aparecem em backend.

| Padrão | Problema que resolve | Exemplo no dia a dia |
| --- | --- | --- |
| Strategy | Algoritmos intercambiáveis | Regras de juros por tipo de cliente |
| Factory Method (e a fábrica simples) | Criar o objeto certo sem `if` espalhado | Escolher o gateway de pagamento pelo país |
| Builder | Objetos com muitos parâmetros opcionais | Montar requisições ou objetos de teste |
| Decorator | Adicionar comportamento sem mudar a classe | Log, métricas, cache e retry em volta de um cliente |
| Adapter | Encaixar uma interface incompatível | Integração com API de terceiros |
| Observer | Notificar interessados num evento | Eventos de domínio do Spring |
| Template Method | Esqueleto fixo com passos variáveis | Importação de arquivos com etapas comuns |
| Chain of Responsibility | Passar por uma cadeia de tratadores | Validações de pagamento, filtros HTTP |

## Strategy com registro automático no Spring

No Spring, vários padrões aparecem quase de graça, porque o container sabe injetar **todas** as implementações de uma interface:

```java
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

enum TipoCliente { PESSOA_FISICA, EMPRESA }

interface RegraJuros {
    TipoCliente tipo();
    Dinheiro calcular(Divida d, LocalDate data);
}

@Component
class JurosPessoaFisica implements RegraJuros {
    @Override public TipoCliente tipo() { return TipoCliente.PESSOA_FISICA; }
    @Override public Dinheiro calcular(Divida d, LocalDate data) { return d.principal().vezes(new BigDecimal("0.01")); }
}

@Component
class JurosEmpresa implements RegraJuros {
    @Override public TipoCliente tipo() { return TipoCliente.EMPRESA; }
    @Override public Dinheiro calcular(Divida d, LocalDate data) { return d.principal().vezes(new BigDecimal("0.02")); }
}

@Component
class CalculadoraJuros {
    private final Map<TipoCliente, RegraJuros> regras;

    CalculadoraJuros(List<RegraJuros> todas) {           // o Spring injeta todas as implementações
        regras = todas.stream().collect(Collectors.toMap(
                RegraJuros::tipo, r -> r,
                (a, b) -> { throw new IllegalStateException("duas regras para " + a.tipo()); },
                () -> new EnumMap<>(TipoCliente.class)));
        if (!regras.keySet().containsAll(EnumSet.allOf(TipoCliente.class))) {
            throw new IllegalStateException("há TipoCliente sem regra de juros");
        }
    }

    Dinheiro calcular(Divida d, LocalDate data) {
        return regras.get(d.tipoCliente()).calcular(d, data);
    }
}
// Nova regra = nova classe com @Component. Nada mais muda.
```

O construtor falha na inicialização da aplicação se duas regras declararem o mesmo tipo **ou** se algum `TipoCliente` ficar sem regra, o que é desejável: o erro aparece no deploy, não numa cobrança errada. Sem a segunda verificação, um tipo sem regra só estouraria na primeira cobrança daquele cliente, em produção. Um `EnumMap` é a escolha idiomática para chave enum.

## Chain of Responsibility para validações

```java
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

record Violacao(String codigo, String mensagem) {}   // código estável para a API e a mensagem para o usuário

interface ValidacaoPagamento { Optional<Violacao> validar(Pagamento p); }   // vazio = ok, senão o motivo

@Component
class ValidadorPagamento {
    private final List<ValidacaoPagamento> validacoes;   // a ordem pode ser definida com @Order
    ValidadorPagamento(List<ValidacaoPagamento> validacoes) { this.validacoes = validacoes; }
    List<Violacao> problemas(Pagamento p) {
        return validacoes.stream().map(v -> v.validar(p)).flatMap(Optional::stream).toList();
    }
}
```

O contrato devolve uma `Violacao` estruturada (e não só um texto), para que a API responda com um código de erro estável (aula 4.8). Esta versão executa **todas** as validações e devolve todos os problemas, útil para mostrar ao usuário tudo o que está errado de uma vez. A versão clássica do padrão para no primeiro tratador que resolve; escolha conforme o caso. Os filtros do Spring Security e do Servlet são exemplos clássicos de cadeia.

## Os outros padrões, em uma frase cada

- **Factory Method:** no GoF, uma classe define um método de criação e **as subclasses decidem** qual produto ele devolve (um `ImportadorBase` com `criarLeitor()` sobrescrito por cada formato de arquivo). O que se vê no dia a dia, como "um método que escolhe o gateway pelo país para o `if (pais == DE)` existir num único lugar", é a **fábrica simples** (*simple factory*), e no Spring ela costuma virar um mapa de beans (`Map<Pais, Gateway>`), como no Strategy acima. Vale conhecer também os *static factory methods* (`Divida.vencida(...)`, item 1 do *Effective Java*) e o Abstract Factory, que cria famílias de objetos relacionados.
- **Builder:** útil para objetos com muitos campos opcionais e, principalmente, para **dados de teste** (aula 5.3). Para objetos de domínio pequenos, records com fábricas nomeadas costumam bastar.
- **Decorator:** envolve um objeto com outro da mesma interface, adicionando comportamento (aula 4.3). Os proxies do Spring (`@Transactional`, `@Cacheable`) são decorators gerados automaticamente (aula 6.2).
- **Adapter:** traduz a interface de um sistema externo para a interface que o seu domínio espera. É a base da *anti-corruption layer* (aula 22.4).
- **Observer:** quem publica um evento não conhece quem reage a ele. No Spring, `ApplicationEventPublisher` e `@EventListener`; entre serviços, mensageria (tópico 9). A armadilha clássica de entrevista: o `@EventListener` é **síncrono**, roda na **mesma thread e na mesma transação** de quem publica, então uma exceção no listener desfaz a transação do publicador (aula 6.4). Já o `@TransactionalEventListener(phase = AFTER_COMMIT)` roda depois do commit, fora da transação, e por isso o evento **se perde** se o processo cair entre o commit e a reação. Para não perder, grave o evento junto com os dados e publique depois: é o padrão outbox (aula 9.5).
- **Template Method:** uma classe abstrata define o esqueleto de um algoritmo e as subclasses preenchem os passos. Quando os passos variam muito, Strategy (composição) costuma ser mais flexível.

## Strategy ou Template Method?

Os dois resolvem "o algoritmo tem uma parte que varia". Template Method usa **herança** (a subclasse sobrescreve os passos); Strategy usa **composição** (o algoritmo recebe um objeto com a parte variável). Strategy permite trocar o comportamento em tempo de execução, combinar estratégias e testar cada uma isolada, e por isso costuma ser preferido (aula 4.3).

## Quando um padrão é exagero

A pergunta-chave antes de aplicar qualquer padrão: **qual mudança futura, provável e concreta, isto facilita?** Sem resposta, é complexidade desnecessária. Um `if` com dois casos que nunca mudam não precisa de Strategy. Padrões também podem esconder a lógica: com um Strategy, para saber "qual juros se aplica a uma empresa", é preciso encontrar qual classe declara aquele tipo. Esse custo vale quando há muitas regras que mudam com frequência, não quando há duas.

**Exercício:** implemente as regras de juros acima para três tipos de cliente com Strategy, e as validações de pagamento (valor mínimo, conta não bloqueada, dívida não prescrita, limite diário) com Chain of Responsibility. Depois adicione uma regra nova em cada um e confirme que nenhuma classe existente mudou.

- [ ] Sei implementar Strategy e Chain of Responsibility e explicar os demais padrões da tabela (incluindo a diferença entre Factory Method e fábrica simples)
- [ ] Conheço a armadilha do `@EventListener` (mesma thread e transação) e do `AFTER_COMMIT`
- [ ] Sei aproveitar a injeção de listas do Spring para Strategy e Chain
- [ ] Sei a diferença entre Strategy e Template Method
- [ ] Sei reconhecer quando um padrão é exagero

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-18 — Manual payment registration and allocation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-18-manual-payment-registration-and-allocation.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Spring Framework 7.0)

---

[← 4.3 Composição versus herança](03-composicao-versus-heranca.md) · [← Índice](README.md) · [4.5 Code smells →](05-code-smells.md)

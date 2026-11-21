# 4.2 SOLID

SOLID é um conjunto de cinco princípios de design orientado a objetos, organizados por Robert C. Martin. Cada um responde a um problema concreto de manutenção. Decorar as definições é fácil e inútil; o que importa é reconhecer o **problema** que cada princípio evita e saber quando aplicá-lo vale o custo.

## S — Single Responsibility

Uma classe deve ter **um único motivo para mudar**, ou seja, responder a um único "dono" de requisitos. Um `FaturaService` que calcula juros (regra do financeiro), gera PDF (layout do marketing) e envia e-mail (canal de comunicação) muda por três motivos diferentes, pedidos por pessoas diferentes, em momentos diferentes. Uma mudança no layout do PDF pode quebrar o cálculo de juros, e todo mundo edita o mesmo arquivo.

"Uma responsabilidade" **não** significa "um método" nem "uma coisa pequena". Significa um eixo de mudança. Uma classe que calcula juros pode ter dez métodos, desde que todos mudem pelo mesmo motivo.

## O — Open/Closed

O código deve ser **aberto para extensão e fechado para modificação**. Adicionar um novo meio de pagamento não deveria exigir editar um `switch` gigante em cinco lugares; deveria bastar adicionar uma nova implementação (Strategy, aula 4.4).

Com sealed types (aula 1.2), existe outra opção segura: modificar os switches, com o compilador apontando cada lugar. As duas abordagens são o "expression problem" da aula 1.4: aberto para novos **tipos** ou aberto para novas **operações**. Escolha conforme o que muda mais no seu domínio.

## L — Liskov Substitution

Um subtipo deve funcionar em **qualquer** lugar onde o tipo-base é esperado, sem surpresas: sem exigir mais do que o tipo-base exige e sem entregar menos do que ele promete.

```java
class Conta { void sacar(BigDecimal v) { ... } }
class ContaBloqueadaJudicialmente extends Conta {
    @Override void sacar(BigDecimal v) { throw new UnsupportedOperationException(); }  // viola Liskov
}
// Quem recebe uma Conta não espera que sacar() seja proibido. O modelo está errado:
// "bloqueada" é um estado da conta, não um subtipo.
```

Sinais de violação: subclasses que lançam `UnsupportedOperationException`, métodos sobrescritos vazios, e código que testa `instanceof` para tratar uma subclasse de forma especial. O exemplo mostra uma lição frequente: muitas violações de Liskov são **estados** modelados como **tipos**.

## I — Interface Segregation

Prefira interfaces pequenas e focadas no que cada cliente precisa. Quem só lê faturas não deveria depender de uma interface com 30 métodos de escrita: qualquer mudança nos métodos de escrita afeta (e recompila, e precisa de mocks) quem só lê. Em Spring Data, isso aparece ao expor ao domínio uma interface própria com os 3 métodos necessários, em vez do `JpaRepository` inteiro.

## D — Dependency Inversion

O código de alto nível (as regras de negócio) depende de **abstrações definidas por ele**, e os detalhes técnicos (banco, HTTP, e-mail) implementam essas abstrações. A dependência no código aponta "para dentro", para o domínio, mesmo que a execução vá do domínio para a infraestrutura. É a base da arquitetura hexagonal (tópico 20).

```java
// O domínio define o que precisa, na sua própria linguagem
public interface NotificadorDevedor { void notificar(Devedor d, Mensagem m); }

// A infraestrutura implementa; o domínio nunca importa nada de SMTP ou de HTTP
@Component
class NotificadorEmail implements NotificadorDevedor { /* detalhes de SMTP */ }
```

**Dependency Inversion não é o mesmo que injeção de dependência.** Injeção de dependência (o que o Spring faz) é uma técnica: entregar a um objeto as suas dependências de fora, em vez de ele criá-las. Inversão de dependência é um princípio sobre **quem define a interface**: se a interface está no pacote do domínio e fala a linguagem do negócio, a dependência foi invertida. Se o domínio injeta diretamente um `JavaMailSender`, há injeção, mas não há inversão.

## O custo de aplicar SOLID

SOLID não é um fim em si. Aplicar os princípios ao extremo gera dezenas de interfaces com uma única implementação e classes minúsculas que só fazem sentido juntas, igualmente difíceis de entender (aula 4.1). Alguns critérios práticos:

- **Interface com uma única implementação** só vale quando há uma fronteira real: domínio e infraestrutura, um módulo e outro, algo que precisa de um fake nos testes.
- **Extensibilidade** só vale para pontos que mudam de fato. Se em três anos ninguém adicionou um meio de pagamento, um `switch` é suficiente.
- **Use os princípios como perguntas** ("esta classe tem mais de um motivo para mudar?", "quem define esta interface?") durante o design e o code review, não como regras absolutas.

**Exercício:** encontre no seu código um exemplo de violação de cada princípio. Para cada um, escreva qual problema concreto a violação causa (ou poderia causar) e como você corrigiria.

- [ ] Consigo dar um exemplo real de violação de cada princípio
- [ ] Sei explicar "um motivo para mudar" sem confundir com "classe pequena"
- [ ] Sei aplicar Dependency Inversion separando domínio de infraestrutura
- [ ] Sei a diferença entre inversão de dependência e injeção de dependência
- [ ] Sei reconhecer quando SOLID é aplicado em excesso

---

[← 4.1 Coesão e acoplamento](01-coesao-e-acoplamento.md) · [← Índice](README.md) · [4.3 Composição versus herança →](03-composicao-versus-heranca.md)

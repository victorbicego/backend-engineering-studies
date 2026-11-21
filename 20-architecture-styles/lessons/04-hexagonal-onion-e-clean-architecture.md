# 20.4 Hexagonal, Onion e Clean Architecture

Três nomes para uma mesma ideia central: o **domínio fica no centro e não depende de nada técnico**. Toda dependência aponta **para dentro**, em direção ao domínio.

A aplicação conversa com o mundo por **portas**: interfaces definidas pelo domínio, na linguagem do domínio. Essas portas são implementadas por **adaptadores**: os de **entrada** (controllers REST, consumidores Kafka, jobs agendados) chamam a aplicação; os de **saída** (repositórios JPA, clientes HTTP, publicadores de eventos) são chamados por ela.

**Por que as interfaces ficam no domínio, e não na infraestrutura?** É a inversão de dependência (o D do SOLID, aula 4.2): quem define o contrato é quem precisa dele. O caso de uso diz "preciso de algo que salve acordos", na sua linguagem; a infraestrutura se adapta a isso. Se a interface fosse definida pela infraestrutura (um `JpaRepository` com os seus métodos), o domínio dependeria do JPA, e a seta apontaria para fora.

```text
               ┌──────────────── Adaptadores de entrada ────────────────┐
               │  AcordoController   PagamentoConsumer   LembreteJob     │
               └────────────────────────────┬───────────────────────────┘
                                            ▼
                     Aplicação (casos de uso: ProporAcordo, RegistrarPagamento)
                                            ▼
                     Domínio (Divida, Acordo, Dinheiro, RegraJuros) — Java puro
                                            ▲
                     Portas de saída (interfaces): AcordoRepository, NotificadorDevedor
                                            ▲ implementam
               ┌──────────────── Adaptadores de saída ──────────────────┐
               │  AcordoJpaRepository   NotificadorEmail   ProvedorSepaClient │
               └────────────────────────────────────────────────────────┘
```

```text
cobranca/
  dominio/          Divida, Acordo, Dinheiro, RegraJuros  (sem Spring, sem JPA)
  aplicacao/
    ProporAcordo.java                (caso de uso)
    portas/         AcordoRepository, NotificadorDevedor  (interfaces)
  adaptadores/
    entrada/        AcordoController, PagamentoConsumer
    saida/          AcordoJpaRepository, AcordoEntity, NotificadorEmail
```

```java
// Caso de uso: depende só de portas e do domínio
public class ProporAcordo {
    private final DividaRepository dividas;       // porta
    private final AcordoRepository acordos;       // porta
    private final NotificadorDevedor notificador; // porta

    public ResultadoAcordo executar(ComandoProporAcordo cmd) {
        var divida = dividas.buscar(cmd.dividaId()).orElseThrow();
        var resultado = Acordo.propor(divida, cmd.parcelas(), cmd.dataHoje());   // regra no domínio
        if (resultado instanceof AcordoCriado(var acordo)) {
            acordos.salvar(acordo);
            notificador.notificar(divida.devedor(), Mensagem.acordoCriado(acordo));
        }
        return resultado;
    }
}
```

Benefícios: o domínio e os casos de uso são testados com testes unitários rápidos, sem Spring nem banco (com fakes das portas); tecnologias podem ser trocadas (outro banco, outro provedor de e-mail) sem tocar nas regras; e o código mostra claramente o que o sistema faz.

Custos: mais classes e interfaces, e mapeamentos entre o modelo de domínio e o modelo de persistência (a entidade JPA separada do objeto de domínio). Vale muito para núcleos com regras de negócio ricas; num CRUD simples, é cerimônia sem retorno. Use **ArchUnit** (tópico 5) para garantir que as dependências continuam apontando para dentro.

**Preciso mesmo separar a entidade JPA do objeto de domínio?** É o custo mais discutido. Separar dá um domínio livre de anotações e de restrições do JPA (construtor sem argumentos, campos mutáveis, lazy loading), ao custo de mapear entre os dois. Uma posição intermediária comum é anotar as classes de domínio com JPA, aceitando essa única dependência, e manter o resto da regra pura. Escolha conscientemente e aplique de forma consistente.

**Uma porta para cada coisa?** Não. Portas fazem sentido para dependências **externas** ao domínio (persistência, envio de mensagens, outros serviços, o relógio). Criar interfaces para classes do próprio domínio, com uma única implementação, só acrescenta indireção.

**Exercício:** reorganize um caso de uso do projeto integrador (propor acordo) em arquitetura hexagonal, com o domínio e a aplicação sem nenhuma dependência de Spring ou JPA. Escreva os testes do caso de uso com fakes das portas, e uma regra ArchUnit que impede o domínio de depender dos adaptadores.

- [ ] Sei estruturar um serviço em portas e adaptadores
- [ ] Sei testar casos de uso sem Spring
- [ ] Sei quando o estilo hexagonal vale o custo
- [ ] Sei por que as portas são definidas pelo domínio
- [ ] Sei decidir se separo a entidade JPA do objeto de domínio

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-01 — Payment plan use case in hexagonal architecture](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-01-payment-plan-use-case-in-hexagonal-architecture.md)

---

[← 20.3 Arquitetura em camadas](03-arquitetura-em-camadas.md) · [← Índice](README.md) · [20.5 Monólito modular →](05-monolito-modular.md)

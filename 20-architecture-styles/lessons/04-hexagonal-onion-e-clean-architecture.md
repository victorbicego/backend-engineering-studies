# 20.4 Hexagonal, Onion e Clean Architecture

Hexagonal, Onion e Clean são **três formulações da mesma família de ideias**: inversão de dependência e **domínio no centro, sem depender de nada técnico**. Toda dependência de código aponta **para dentro**, em direção ao domínio. Cada uma acrescenta algo:

- **Hexagonal** (Alistair Cockburn, 2005, também chamada de "portas e adaptadores"): foca em isolar o núcleo das tecnologias e dá simetria entre o lado que **conduz** a aplicação (entrada: REST, mensagens) e o lado que é **conduzido** por ela (saída: banco, e-mail).
- **Onion** (Jeffrey Palermo, 2008): organiza o código em camadas concêntricas, com o modelo de domínio no centro.
- **Clean** (Robert C. Martin, 2012): também em camadas concêntricas (entidades, casos de uso, adaptadores, frameworks) e enuncia a **regra da dependência**: o código de uma camada só conhece camadas mais internas.

A aplicação conversa com o mundo por **portas**: interfaces na linguagem do negócio, declaradas na **camada de aplicação** (o lado que precisa delas) e nunca na infraestrutura. Essas portas são implementadas por **adaptadores**: os de **entrada** (controllers REST, consumidores Kafka, jobs agendados) chamam a aplicação; os de **saída** (repositórios JPA, clientes HTTP, publicadores de eventos) implementam as portas de saída e são chamados por ela, através da interface.

**Por que as interfaces ficam do lado do núcleo, e não na infraestrutura?** É a inversão de dependência (o D do SOLID, aula 4.2): quem define o contrato é quem precisa dele. O caso de uso diz "preciso de algo que salve acordos", na sua linguagem; a infraestrutura se adapta a isso. Se a interface fosse definida pela infraestrutura (um `JpaRepository` com os seus métodos), a aplicação e o domínio dependeriam do JPA, e a seta apontaria para fora.

```text
Adaptadores de entrada ──chamam──▶ Aplicação ──depende de──▶ Domínio (Java puro)
 AcordoController                   casos de uso:             Divida, Acordo, Dinheiro,
 PagamentoConsumer                  ProporAcordo,             RegraJuros
 LembreteJob                        RegistrarPagamento
                                    portas de saída (interfaces):
                                    AcordoRepository, DividaRepository, NotificadorDevedor
                                          ▲
                                          │ implementam (dependem da aplicação)
                                    Adaptadores de saída
                                    AcordoRepositoryJpa, NotificadorEmail, ProvedorSepaClient
```

```text
cobranca/
  dominio/          Divida, Acordo, Dinheiro, RegraJuros  (sem Spring, sem JPA)
  aplicacao/
    ProporAcordo.java, NotificarAcordoCriado.java    (casos de uso)
    portas/         AcordoRepository, DividaRepository, NotificadorDevedor  (interfaces)
  adaptadores/
    entrada/        AcordoController, PagamentoConsumer, AcordoCriadoConsumer
    saida/          AcordoRepositoryJpa, DividaRepositoryJpa, AcordoEntity, NotificadorEmail
```

O adaptador `AcordoRepositoryJpa` **implementa** a porta `AcordoRepository`, converte entre `Acordo` e `AcordoEntity` e delega a uma interface Spring Data interna (`SpringDataAcordoRepository`). A interface Spring Data é um detalhe do adaptador, não o adaptador.

```java
// Resultado tipado do domínio (aula 4.8): os casos de erro aparecem na assinatura (versão reduzida)
public sealed interface ResultadoAcordo {
    record AcordoProposto(Acordo acordo) implements ResultadoAcordo {}
    record ParcelasDemais(int maximo) implements ResultadoAcordo {}
}

// Caso de uso: depende só de portas e do domínio
public class ProporAcordo {
    private final DividaRepository dividas;       // porta
    private final AcordoRepository acordos;       // porta

    @Transactional   // única dependência de Spring na aplicação (veja abaixo)
    public ResultadoAcordo executar(ComandoProporAcordo cmd) {
        var divida = dividas.buscar(cmd.dividaId()).orElseThrow();
        var resultado = Acordo.propor(divida, cmd.parcelas(), cmd.dataHoje());   // regra no domínio
        if (resultado instanceof AcordoProposto(var acordo)) {
            acordos.salvar(acordo);   // grava o acordo e os eventos do agregado (AcordoCriado) na mesma transação
        }
        return resultado;
    }
}
```

Repare que `ProporAcordo` **não notifica o devedor**. Gravar o acordo e chamar um serviço externo no mesmo método seria um dual write (aula 9.5): se o e-mail sai e o commit falha, o devedor recebe a confirmação de um acordo que não existe. Em vez disso, `Acordo.propor` registra o evento de domínio `AcordoCriado`, o adaptador de saída o grava junto com o acordo (padrão Outbox, aula 9.5) e o publica depois do commit. A notificação é outro caso de uso (`NotificarAcordoCriado`), acionado por um adaptador de entrada que consome o evento, de forma idempotente (aula 9.6).

**Onde fica a transação?** Alguém precisa abrir a transação em torno de "carregar, alterar, salvar". Neste curso adotamos uma regra explícita: o **domínio é Java puro**; a **aplicação** aceita uma única dependência de Spring, o `@Transactional` (módulo `spring-tx`), como exceção consciente. Se você quiser a aplicação 100% livre de Spring, deixe o caso de uso sem anotação e faça o adaptador de entrada (ou um decorador registrado na configuração) abrir a transação em volta da chamada. O importante é decidir e manter a regra.

Benefícios: o domínio e os casos de uso são testados com testes unitários rápidos, sem Spring nem banco (com fakes das portas); tecnologias podem ser trocadas (outro banco, outro provedor de e-mail) sem tocar nas regras; e o código mostra claramente o que o sistema faz.

Custos: mais classes e interfaces, e mapeamentos entre o modelo de domínio e o modelo de persistência (a entidade JPA separada do objeto de domínio). Vale muito para núcleos com regras de negócio ricas; num CRUD simples, é cerimônia sem retorno. Use **ArchUnit** (tópico 5) para garantir que as dependências continuam apontando para dentro.

**Preciso mesmo separar a entidade JPA do objeto de domínio?** É o custo mais discutido. Separar dá um domínio livre de anotações e de restrições do JPA (construtor sem argumentos, campos mutáveis, lazy loading), ao custo de mapear entre os dois. Uma posição intermediária comum é anotar as classes de domínio com JPA, aceitando essa única dependência, e manter o resto da regra pura. Escolha conscientemente e aplique de forma consistente.

**Uma porta para cada coisa?** Não. Portas fazem sentido para dependências **externas** ao domínio (persistência, envio de mensagens, outros serviços, o relógio). Criar interfaces para classes do próprio domínio, com uma única implementação, só acrescenta indireção.

**Exercício:** reorganize um caso de uso do projeto integrador (propor acordo) em arquitetura hexagonal, com o domínio sem nenhuma dependência de Spring ou JPA e a aplicação sem Spring (ou só com o `@Transactional`, conforme a regra acima). Faça o caso de uso gravar o evento `AcordoCriado` em vez de notificar diretamente. Escreva os testes do caso de uso com fakes das portas, e uma regra ArchUnit que impede o domínio de depender da aplicação e dos adaptadores.

- [ ] Sei estruturar um serviço em portas e adaptadores
- [ ] Sei testar casos de uso sem Spring
- [ ] Sei quando o estilo hexagonal vale o custo
- [ ] Sei por que as portas são definidas do lado do núcleo, e não pela infraestrutura
- [ ] Sei o que cada uma das três formulações (hexagonal, onion, clean) acrescenta
- [ ] Sei por que o caso de uso não chama o notificador direto, e onde fica a transação
- [ ] Sei decidir se separo a entidade JPA do objeto de domínio

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-01 — Payment plan use case in hexagonal architecture](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-01-payment-plan-use-case-in-hexagonal-architecture.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (4.2 já disponível), ArchUnit 1.5

---

[← 20.3 Arquitetura em camadas](03-arquitetura-em-camadas.md) · [← Índice](README.md) · [20.5 Monólito modular →](05-monolito-modular.md)

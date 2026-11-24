# 20.7 Arquitetura orientada a eventos

Na arquitetura orientada a eventos, os componentes reagem a eventos ("dívida registrada", "pagamento recebido") em vez de chamarem uns aos outros diretamente. Há duas topologias:

- **Broker:** cada componente publica e consome eventos livremente, sem coordenador. Muito desacoplado e fácil de estender (um novo consumidor não muda nada nos outros). Mas o fluxo completo de um processo fica espalhado e é difícil de enxergar e de monitorar. É a **coreografia** das sagas (aula 9.9).
- **Mediator:** um orquestrador recebe o evento inicial e coordena os passos, enviando comandos e reagindo aos resultados. O fluxo fica explícito num lugar só, com mais controle sobre erros e ordem; o custo é o acoplamento ao orquestrador. É a **orquestração** das sagas (aula 9.9).

**"Orientado a eventos" quer dizer coisas diferentes.** Martin Fowler (*What do you mean by "Event-Driven"?*, 2017) separa quatro padrões que costumam ser confundidos, e numa entrevista vale dizer de qual deles você está falando:

| Significado | Ideia | Exemplo | Onde estudar |
| --- | --- | --- | --- |
| Event notification | O evento só avisa que algo aconteceu (fino, com poucos dados); quem precisa de mais detalhes consulta a origem | `DividaQuitada` só com o ID; o consumidor chama a API de dívidas se precisar do resto | Esta aula, aula 9.2 |
| Event-carried state transfer | O evento carrega os dados necessários, e o consumidor mantém a sua cópia local | `EnderecoDevedorAlterado` com o endereço novo, para cobrança e jurídico | Aulas 13.6 e 21.4 |
| Event sourcing | O estado é a sequência de eventos, e o estado atual é derivado dela | O histórico de um acordo é a lista de eventos | Aula 9.10 |
| CQRS | Separar o modelo de escrita do de leitura, muitas vezes alimentado por eventos | Uma tela de carteira lê de uma tabela própria | Aulas 9.10 e 13.6 |

Vantagens gerais: desacoplamento temporal (tópico 9), facilidade para adicionar novos consumidores sem mudar o produtor, absorção de picos, e um histórico natural do que aconteceu. Desafios: consistência eventual, depuração, ordem e duplicidade de mensagens, evolução dos schemas, e o risco de "eventos espaguete": dezenas de eventos encadeados que ninguém consegue entender de ponta a ponta.

Para evitar o espaguete, **documente os fluxos**: um catálogo de eventos (quem publica, quem consome, o schema e o significado de cada um), com ferramentas como **AsyncAPI** (a "OpenAPI dos eventos") ou o **EventCatalog**, e diagramas dos processos principais.

**Eventos não são chamadas disfarçadas.** Um sinal de problema é o produtor publicar um evento e ficar esperando um evento de resposta para continuar o processo: isso é uma chamada síncrona com mais etapas e menos visibilidade. Outro sinal é o evento ter um nome que diz o que o consumidor deve fazer (`EnviarEmailDeConfirmacao`), o que é um comando (aula 9.2). Eventos verdadeiros descrevem fatos e não sabem quem os consome.

```yaml
# AsyncAPI: documentação de um evento publicado pelo serviço de pagamentos
# No AsyncAPI 3, "channels" descreve onde as mensagens trafegam e "operations" diz quem envia (send) ou recebe (receive)
asyncapi: 3.0.0
info: { title: Eventos de pagamento, version: 1.2.0 }
channels:
  pagamentos:
    address: eventos-pagamento
    messages:
      PagamentoRegistrado:
        payload:
          type: object
          required: [eventoId, dividaId, valor, ocorridoEm]
          properties:
            eventoId: { type: string, format: uuid }
            dividaId: { type: string }
            valor:
              type: object
              required: [quantia, moeda]
              properties:
                quantia: { type: string, description: "Decimal como texto, por exemplo 150.00" }
                moeda: { type: string, description: "Código ISO 4217, por exemplo EUR" }
            ocorridoEm: { type: string, format: date-time }
operations:
  publicarPagamentoRegistrado:
    action: send
    channel: { $ref: '#/channels/pagamentos' }
```

**Exercício:** desenhe o fluxo de eventos do ciclo de vida de uma dívida no projeto integrador nas duas topologias, broker e mediator. Documente os eventos com AsyncAPI e escreva qual topologia escolheria e por quê.

- [ ] Sei a diferença entre as topologias broker e mediator
- [ ] Sei as vantagens e os desafios da arquitetura orientada a eventos
- [ ] Sei documentar fluxos de eventos
- [ ] Sei distinguir eventos verdadeiros de comandos e chamadas disfarçadas
- [ ] Sei os quatro significados de "orientado a eventos" (notification, state transfer, event sourcing, CQRS) e relacionar broker/mediator com coreografia/orquestração

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-03 — Event-driven architecture documented with AsyncAPI](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-03-event-driven-architecture-documented-with-asyncapi.md)

**Versões verificadas em nov/2026:** AsyncAPI 3.x (3.1 é a mais recente da especificação)

---

[← 20.6 Microsserviços](06-microsservicos.md) · [← Índice](README.md) · [20.8 Serverless →](08-serverless.md)

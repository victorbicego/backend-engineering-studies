# 20.7 Arquitetura orientada a eventos

Na arquitetura orientada a eventos, os componentes reagem a eventos ("dívida registrada", "pagamento recebido") em vez de chamarem uns aos outros diretamente. Há duas topologias:

- **Broker:** cada componente publica e consome eventos livremente, sem coordenador. Muito desacoplado e fácil de estender (um novo consumidor não muda nada nos outros). Mas o fluxo completo de um processo fica espalhado e é difícil de enxergar e de monitorar.
- **Mediator:** um orquestrador recebe o evento inicial e coordena os passos, enviando comandos e reagindo aos resultados. O fluxo fica explícito num lugar só, com mais controle sobre erros e ordem; o custo é o acoplamento ao orquestrador.

Vantagens gerais: desacoplamento temporal (tópico 9), facilidade para adicionar novos consumidores sem mudar o produtor, absorção de picos, e um histórico natural do que aconteceu. Desafios: consistência eventual, depuração, ordem e duplicidade de mensagens, evolução dos schemas, e o risco de "eventos espaguete": dezenas de eventos encadeados que ninguém consegue entender de ponta a ponta.

Para evitar o espaguete, **documente os fluxos**: um catálogo de eventos (quem publica, quem consome, o schema e o significado de cada um), com ferramentas como **AsyncAPI** (a "OpenAPI dos eventos") ou o **EventCatalog**, e diagramas dos processos principais.

**Eventos não são chamadas disfarçadas.** Um sinal de problema é o produtor publicar um evento e ficar esperando um evento de resposta para continuar o processo: isso é uma chamada síncrona com mais etapas e menos visibilidade. Outro sinal é o evento ter um nome que diz o que o consumidor deve fazer (`EnviarEmailDeConfirmacao`), o que é um comando (aula 9.2). Eventos verdadeiros descrevem fatos e não sabem quem os consome.

```yaml
# AsyncAPI: documentação de um evento publicado pelo serviço de pagamentos
asyncapi: 3.0.0
info: { title: Eventos de pagamento, version: 1.2.0 }
channels:
  pagamentos:
    address: eventos-pagamento
    messages:
      PagamentoRegistrado:
        payload:
          type: object
          required: [eventoId, faturaId, valor, ocorridoEm]
          properties:
            eventoId: { type: string, format: uuid }
            faturaId: { type: string }
            valor: { type: string, description: "Decimal com 2 casas" }
            ocorridoEm: { type: string, format: date-time }
```

**Exercício:** desenhe o fluxo de eventos do ciclo de vida de uma dívida no projeto integrador nas duas topologias, broker e mediator. Documente os eventos com AsyncAPI e escreva qual topologia escolheria e por quê.

- [ ] Sei a diferença entre as topologias broker e mediator
- [ ] Sei as vantagens e os desafios da arquitetura orientada a eventos
- [ ] Sei documentar fluxos de eventos
- [ ] Sei distinguir eventos verdadeiros de comandos e chamadas disfarçadas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-03 — Event-driven architecture documented with AsyncAPI](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-03-event-driven-architecture-documented-with-asyncapi.md)

---

[← 20.6 Microsserviços](06-microsservicos.md) · [← Índice](README.md) · [20.8 Serverless →](08-serverless.md)

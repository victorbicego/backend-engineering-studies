# 30.11 Padrões de workflows e agentes

A decisão de arquitetura mais importante numa funcionalidade com IA é **quem controla o fluxo**:

- Num **workflow**, o seu código define os passos, e o modelo é chamado em pontos específicos (classificar, resumir, extrair). É previsível, testável, barato e fácil de depurar.
- Num **agente**, o modelo decide os próximos passos e quais ferramentas usar, num ciclo (aula 30.6). É flexível para tarefas abertas, mas mais caro, mais lento, menos previsível, e os erros se acumulam a cada passo.

A recomendação, que aparece no guia *Building effective agents* (Anthropic, dezembro de 2024) e é repetida por outros fornecedores, é **começar pelo mais simples**: uma única chamada bem feita; depois um workflow; e só usar um agente quando os passos realmente não podem ser previstos. Os padrões de workflow mais úteis:

| Padrão | Como funciona | Exemplo no domínio de cobrança |
| --- | --- | --- |
| Encadeamento | Uma tarefa dividida em passos, com verificações no código entre eles | Resumir o histórico, depois verificar se o resumo só contém fatos do histórico |
| Roteamento | Classificar a entrada e enviá-la a um tratamento especializado | Contestações vão para o jurídico; pedidos de acordo, para o assistente com ferramentas |
| Paralelização | Várias chamadas independentes ao mesmo tempo, combinadas no fim | Classificar a intenção e detectar o idioma em paralelo; ou votar entre três respostas |
| Orquestrador e trabalhadores | Um modelo divide uma tarefa grande em partes e outros executam cada parte | Analisar todos os documentos de um processo, um por chamada, e consolidar |
| Avaliador e otimizador | Uma chamada gera, outra critica, e o ciclo se repete até atender aos critérios | Rascunhar uma carta e revisar contra as regras de comunicação ao devedor |

```java
// Roteamento: o modelo pequeno só classifica; cada caso segue um caminho próprio,
// e vários deles nem usam IA
ResultadoAtendimento atender(Mensagem mensagem, Devedor devedor) {
    var classificacao = classificador.classificar(mensagem.textoPseudonimizado());   // modelo pequeno e barato
    return switch (classificacao.intencao()) {
        case CONTESTACAO          -> juridico.encaminhar(mensagem, devedor);          // regra de negócio, sem IA
        case JA_PAGO              -> conciliacao.verificarPagamentosRecentes(devedor); // código determinístico
        case PEDIDO_DE_ACORDO     -> assistente.prepararProposta(devedor);            // modelo maior, com ferramentas
        case PROMESSA_DE_PAGAMENTO, OUTRO -> filaGeral.encaminhar(mensagem, devedor);
    };
}

// Encadeamento com verificação: um resumo só é mostrado se passar pela checagem
Resumo resumir(Historico historico) {
    String rascunho = resumidor.resumir(historico);
    var verificacao = verificador.verificar(rascunho, historico);   // segunda chamada: há algo inventado?
    return verificacao.fiel() ? Resumo.de(rascunho) : Resumo.indisponivel("revisar o histórico completo");
}

// Avaliador e otimizador, sempre com limite de iterações
Carta redigirCarta(Caso caso) {
    var carta = redator.redigir(caso);
    for (int tentativa = 1; tentativa <= 3; tentativa++) {
        var avaliacao = revisor.avaliar(carta, REGRAS_DE_COMUNICACAO);   // tom, informações obrigatórias, clareza
        if (avaliacao.aprovada()) return carta;
        carta = redator.revisar(carta, avaliacao.problemas());
    }
    return carta.marcarParaRevisaoHumana();                       // não convergiu: uma pessoa decide
}
```

Quando um agente faz sentido, alguns cuidados se somam aos da aula 30.6: **orçamento** máximo de passos, de tokens e de tempo por execução; **estado persistido** para tarefas longas (se o processo cair no meio, o agente retoma em vez de recomeçar; ferramentas de execução durável, como o Temporal, ajudam, como nas sagas do tópico 9); **registro de cada passo** para depuração e auditoria; e **avaliação de ponta a ponta**, porque cada passo pode estar certo e o resultado final, errado.

**Workflow ou agente?** Prefira o workflow (passos definidos pelo código, com o modelo em pontos específicos) sempre que o processo for conhecido: é mais previsível, mais barato, mais fácil de testar e de auditar. Agentes, em que o modelo decide os próximos passos, fazem sentido quando o caminho realmente não pode ser definido antes. Em sistemas regulados como cobrança, a previsibilidade costuma pesar mais.

**E os frameworks?** No ecossistema Java, o próprio Spring AI oferece os blocos para esses padrões (encadeamento com `ChatClient`, roteamento, chamada de ferramentas) e exemplos de agentes; o **LangGraph4j** modela agentes como grafos de estados; e ferramentas de execução durável, como o **Temporal**, cuidam da retomada de fluxos longos. Comece com código simples sobre o `ChatClient`: os padrões acima cabem em poucas dezenas de linhas, e um framework só compensa quando o fluxo cresce. Em qualquer caso, acrescente **guardrails** (verificações antes e depois de cada chamada: entrada permitida, saída no formato e nos valores esperados, conteúdo proibido), que são código seu, não do modelo.

**Exercício:** implemente o roteamento acima no projeto integrador, medindo quantas mensagens são resolvidas sem chamar o modelo maior. Depois implemente o encadeamento com verificação para os resumos, e crie 10 históricos de teste em que o resumidor tende a inventar algo, para ver se o verificador pega.

- [ ] Sei a diferença entre workflow e agente e começo pelo mais simples
- [ ] Conheço os cinco padrões de workflow e sei aplicá-los
- [ ] Limito iterações, custo e tempo de agentes e registro cada passo
- [ ] Prefiro workflows a agentes quando o processo é conhecido

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-09 — Routing and verified summaries](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-09-routing-and-verified-summaries.md)

---

[← 30.10 Segurança, privacidade e regulação](10-seguranca-privacidade-e-regulacao.md) · [← Índice](README.md) · [30.12 Escolher modelo, fornecedor e abordagem →](12-escolher-modelo-fornecedor-e-abordagem.md)

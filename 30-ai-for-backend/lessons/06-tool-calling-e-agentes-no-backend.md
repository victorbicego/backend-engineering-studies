# 30.6 Tool calling e agentes no backend

Com **tool calling**, a aplicação descreve ao modelo algumas funções (nome, descrição, parâmetros); o modelo pode responder "chame esta função com estes argumentos"; a **aplicação** executa a função e devolve o resultado ao modelo, que continua a resposta. É assim que um modelo consulta dados atuais ou executa ações. Um **agente** é esse ciclo repetido: o modelo decide qual ferramenta usar, observa o resultado, decide o próximo passo, até terminar.

```java
@Component
class FerramentasDoAtendente {

    private final DividaService dividas;
    private final AcordoService acordos;
    FerramentasDoAtendente(DividaService dividas, AcordoService acordos) { this.dividas = dividas; this.acordos = acordos; }

    @Tool(description = "Consulta as dívidas ativas e o saldo em aberto de um devedor")
    ResumoDividas consultarDividas(@ToolParam(description = "ID do devedor") String devedorId) {
        return dividas.resumo(DevedorId.of(devedorId));         // só leitura
    }

    @Tool(description = "Simula as opções de acordo (número de parcelas e valor) para uma dívida, sem criá-lo")
    List<OpcaoAcordo> simularAcordo(@ToolParam(description = "ID da dívida") String dividaId) {
        return acordos.simular(DividaId.of(dividaId));         // simula, não grava nada
    }
}

// Um assistente para os operadores, que responde perguntas usando as ferramentas
String resposta = chat.prompt()
    .user("Quais opções de parcelamento posso oferecer ao devedor 4711?")
    .tools(ferramentasDoAtendente)
    .call()
    .content();
```

Os riscos mudam de escala quando o modelo pode **agir**. Regras de segurança:

- **Menor privilégio:** ofereça só as ferramentas necessárias, de preferência de leitura ou de simulação.
- **A ferramenta aplica as regras, não o modelo:** autorização (o operador pode ver este devedor?), validações e limites ficam no código da ferramenta, exatamente como num endpoint. O modelo pode ser manipulado (aula 30.10); o seu código não.
- **Confirmação humana** antes de ações com efeito real (criar um acordo, enviar uma mensagem ao devedor, conceder um desconto). O modelo prepara; a pessoa confirma.
- **Limites de iterações, de tempo e de custo** no ciclo do agente, para que ele não entre em laço.
- **Auditoria:** registre quais ferramentas foram chamadas, com quais argumentos, para qual usuário.

O **MCP** (aula 30.3) padroniza a exposição de ferramentas: um serviço pode publicar as suas ferramentas como um servidor MCP, que qualquer cliente compatível consegue usar. O Spring AI tem suporte para criar clientes e servidores MCP.

**Quem executa a ferramenta?** A sua aplicação, nunca o modelo. O modelo só pede ("chame buscarAcordos com o devedor 42"); o código decide se executa, com quais permissões, e o que devolve. É aí que ficam as proteções: a ferramenta usa a identidade do operador que fez a pergunta (e não uma conta com acesso a tudo), valida os parâmetros como qualquer entrada externa, e ações com efeito (criar um acordo, enviar uma mensagem) pedem confirmação humana.

**Por que limitar o número de passos?** Porque um agente pode entrar em ciclos (chamando a mesma ferramenta repetidamente) ou seguir um caminho caro. Um limite de iterações e de custo por pedido, com registro de cada passo, mantém o comportamento previsível e auditável.

**Exercício:** implemente o assistente de operadores com as duas ferramentas acima, com verificação de autorização dentro de cada ferramenta e registro de auditoria. Depois adicione uma terceira ferramenta, `proporAcordo`, que não cria o acordo: devolve uma proposta pendente que só é efetivada quando o operador confirma pela interface.

- [ ] Sei como funciona o ciclo de tool calling
- [ ] Aplico autorização e validação dentro das ferramentas
- [ ] Exijo confirmação humana para ações com efeito real
- [ ] Sei que a aplicação, e não o modelo, controla a execução e as permissões das ferramentas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-04 — Assistant for agents with tool calling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-04-assistant-for-agents-with-tool-calling.md)

---

[← 30.5 Chamando modelos a partir do Spring](05-chamando-modelos-a-partir-do-spring.md) · [← Índice](README.md) · [30.7 RAG: respostas a partir dos seus documentos →](07-rag-respostas-a-partir-dos-seus-documentos.md)

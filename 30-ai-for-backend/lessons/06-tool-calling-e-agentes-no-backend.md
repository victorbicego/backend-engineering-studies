# 30.6 Tool calling e agentes no backend

Com **tool calling**, a aplicação descreve ao modelo algumas funções (nome, descrição, parâmetros); o modelo pode responder "chame esta função com estes argumentos"; a **aplicação** executa a função e devolve o resultado ao modelo, que continua a resposta. É assim que um modelo consulta dados atuais ou executa ações. Um **agente** é esse ciclo repetido: o modelo decide qual ferramenta usar, observa o resultado, decide o próximo passo, até terminar.

```java
@Component
class FerramentasDoAtendente {

    private final DividaService dividas;
    private final AcordoService acordos;
    private final Autorizacao autorizacao;
    FerramentasDoAtendente(DividaService dividas, AcordoService acordos, Autorizacao autorizacao) {
        this.dividas = dividas; this.acordos = acordos; this.autorizacao = autorizacao;
    }

    // Quem é o operador e qual devedor está aberto vêm da aplicação (ToolContext), não dos argumentos do modelo
    @Tool(description = "Consulta as dívidas ativas e o saldo em aberto do devedor do caso aberto")
    ResumoDividas consultarDividas(ToolContext contexto) {
        var operador = (Operador) contexto.getContext().get("operador");
        var devedor = (DevedorId) contexto.getContext().get("devedor");
        if (!autorizacao.podeVer(operador, devedor)) {
            throw new AccessDeniedException("operador sem acesso a este devedor");
        }
        return dividas.resumo(devedor);                         // só leitura
    }

    @Tool(description = "Simula as opções de acordo (número de parcelas e valor) para uma dívida, sem criá-lo")
    List<OpcaoAcordo> simularAcordo(@ToolParam(description = "ID da dívida") String dividaId, ToolContext contexto) {
        var operador = (Operador) contexto.getContext().get("operador");
        var divida = DividaId.of(dividaId);                     // o modelo escolheu este id: não confie nele
        if (!autorizacao.podeVerDivida(operador, divida)) {
            throw new AccessDeniedException("operador sem acesso a esta dívida");
        }
        return acordos.simular(divida);                         // simula, não grava nada
    }
}

// Um assistente para os operadores, que responde perguntas usando as ferramentas
String resposta = chat.prompt()
    .user("Quais opções de parcelamento posso oferecer neste caso?")
    .tools(ferramentasDoAtendente)
    .toolContext(Map.of("operador", operador, "devedor", devedorDoCaso))   // identidade explícita
    .call()
    .content();
```

Dois pontos do exemplo. Primeiro, o argumento que o **modelo** escolhe (o `dividaId`) é entrada não confiável: a ferramenta confere se o operador pode acessá-lo, e o que a aplicação já sabe (operador, caso aberto) chega pelo `ToolContext`, sem passar pelo modelo. Segundo, o `SecurityContext` do Spring Security é `ThreadLocal`: em streaming ou execução assíncrona, a ferramenta pode rodar em outra thread e perder a identidade, por isso ela vai explícita no contexto.

Os riscos mudam de escala quando o modelo pode **agir**. Regras de segurança:

- **Menor privilégio:** ofereça só as ferramentas necessárias, de preferência de leitura ou de simulação.
- **A ferramenta aplica as regras, não o modelo:** autorização (o operador pode ver este devedor?), validações e limites ficam no código da ferramenta, exatamente como num endpoint. O modelo pode ser manipulado (aula 30.10); o seu código não.
- **Confirmação humana** antes de ações com efeito real (criar um acordo, enviar uma mensagem ao devedor, conceder um desconto). O modelo prepara; a pessoa confirma.
- **Limites de iterações, de tempo e de custo** no ciclo do agente, para que ele não entre em laço.
- **Auditoria:** registre quais ferramentas foram chamadas, com quais argumentos, para qual usuário.

O **MCP** (aula 30.3) padroniza a exposição de ferramentas: um serviço pode publicar as suas ferramentas como um servidor MCP, que qualquer cliente compatível consegue usar. O Spring AI tem suporte para criar clientes e servidores MCP (a versão 2.1 suporta a especificação 2026-07-28). Em produção, um servidor MCP é **um endpoint como qualquer outro**:

- **Transporte e autenticação:** além do STDIO (local), o transporte para serviços é HTTP (Streamable HTTP); a especificação prevê autorização com OAuth 2.1. Exponha-o com a mesma autenticação, autorização e auditoria de uma API REST, nunca aberto "porque é só para a IA".
- **Identidade:** o servidor deve agir com a identidade e as permissões do usuário final, não com uma conta de serviço com acesso a tudo.
- **Servidores de terceiros:** descrições de ferramentas e resultados podem conter instruções maliciosas (*tool poisoning*, uma forma de prompt injection). Trate um servidor MCP externo como uma dependência não confiável: revise, fixe a versão e dê acesso mínimo.

**Quem executa a ferramenta?** Nas ferramentas que você define (*client tools*, como as acima), a sua aplicação, nunca o modelo. O modelo só pede ("chame simularAcordo com a dívida 42"); o código decide se executa, com quais permissões, e o que devolve. É aí que ficam as proteções: a ferramenta usa a identidade do operador que fez a pergunta (e não uma conta com acesso a tudo), valida os parâmetros como qualquer entrada externa, e ações com efeito (criar um acordo, enviar uma mensagem) pedem confirmação humana.

Atenção: alguns fornecedores oferecem também ferramentas **executadas do lado do provedor** (busca na web, execução de código, conectores MCP). Nelas, a chamada acontece na infraestrutura dele, fora do seu código e dos seus controles de autorização e auditoria; só as habilite sabendo que dados saem do seu ambiente.

**Por que limitar o número de passos?** Porque um agente pode entrar em ciclos (chamando a mesma ferramenta repetidamente) ou seguir um caminho caro. Um limite de iterações e de custo por pedido, com registro de cada passo, mantém o comportamento previsível e auditável.

**Exercício:** implemente o assistente de operadores com as duas ferramentas acima, com verificação de autorização dentro de cada ferramenta e registro de auditoria, usando o `ToolContext` para a identidade do operador. Depois adicione uma terceira ferramenta, `proporAcordo`, que não cria o acordo: devolve uma proposta pendente que só é efetivada quando o operador confirma pela interface.

- [ ] Sei como funciona o ciclo de tool calling
- [ ] Aplico autorização e validação dentro das ferramentas, sem confiar nos ids escolhidos pelo modelo
- [ ] Sei que um servidor MCP é um endpoint (mesma autenticação, autorização e auditoria) e que servidores de terceiros não são confiáveis
- [ ] Exijo confirmação humana para ações com efeito real
- [ ] Sei que a aplicação, e não o modelo, controla a execução e as permissões das ferramentas (e que há ferramentas executadas do lado do fornecedor)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-04 — Assistant for agents with tool calling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-04-assistant-for-agents-with-tool-calling.md)

**Versões verificadas em nov/2026:** Spring AI 2.1.0 (Spring Boot 4.2), MCP spec 2026-07-28.

---

[← 30.5 Chamando modelos a partir do Spring](05-chamando-modelos-a-partir-do-spring.md) · [← Índice](README.md) · [30.7 RAG: respostas a partir dos seus documentos →](07-rag-respostas-a-partir-dos-seus-documentos.md)

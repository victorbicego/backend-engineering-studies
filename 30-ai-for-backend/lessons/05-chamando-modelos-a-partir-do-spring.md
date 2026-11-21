# 30.5 Chamando modelos a partir do Spring

O **Spring AI** oferece uma API única para vários fornecedores de modelos (Anthropic, OpenAI, Google, Azure, Amazon Bedrock, modelos locais com Ollama), no estilo que você já conhece do Spring: auto-configuration, beans, propriedades. Uma alternativa popular é o **LangChain4j**. Também é possível chamar a API HTTP do fornecedor diretamente com o `RestClient`, o que dá controle total ao custo de mais código.

O princípio mais importante: trate o modelo como uma **dependência externa não confiável**, com tudo o que você estudou nos tópicos 8 e 12 (timeouts, retries, circuit breaker, fallback, idempotência, custo por chamada), e com uma camada que traduz as respostas dele para o seu modelo de domínio.

O uso mais seguro e mais útil em sistemas de negócio é a **saída estruturada**: o modelo devolve dados num formato definido (um record), e não texto livre.

```java
public enum Intencao { PROMESSA_DE_PAGAMENTO, PEDIDO_DE_ACORDO, CONTESTACAO, JA_PAGO, OUTRO }

public record Classificacao(Intencao intencao, double confianca, String justificativa) {}

@Service
class ClassificadorDeRespostas {

    private final ChatClient chat;

    ClassificadorDeRespostas(ChatClient.Builder builder,
                             @Value("classpath:prompts/classificar-resposta-v3.st") Resource instrucoes) {
        this.chat = builder.defaultSystem(instrucoes).build();   // instruções versionadas num arquivo
    }

    Classificacao classificar(String mensagemDoDevedor) {
        var resultado = chat.prompt()
            .user(u -> u.text("<mensagem>{mensagem}</mensagem>").param("mensagem", mensagemDoDevedor))
            .call()
            .entity(Classificacao.class);                       // JSON convertido em record

        // Nunca confie cegamente: valide como qualquer entrada externa
        if (resultado == null || resultado.intencao() == null || resultado.confianca() < 0.6) {
            return new Classificacao(Intencao.OUTRO, 0, "baixa confiança: revisão humana");
        }
        return resultado;
    }
}
```

```yaml
# application.yml (o fornecedor e o modelo são configuração, não código)
spring.ai.anthropic:
  api-key: ${ANTHROPIC_API_KEY}            # do gerenciador de segredos, nunca no repositório
  chat.options:
    model: <modelo escolhido>
    temperature: 0.0                        # classificação: consistência acima de criatividade
    max-tokens: 300                         # limita custo e tempo de resposta
```

O desenho da funcionalidade importa tanto quanto o código. No exemplo, o resultado da classificação **não toma decisões sozinho**: ele prioriza a fila dos operadores, que decidem. Uma contestação classificada errado como "promessa de pagamento" não pode gerar uma cobrança automática.

**Streaming.** Para respostas longas mostradas a pessoas (um resumo, uma resposta do assistente), envie o texto à medida que é gerado, em vez de fazer o usuário esperar vários segundos pela resposta completa:

```java
// Server-Sent Events: a interface do operador recebe o resumo palavra por palavra
@GetMapping(value = "/devedores/{id}/resumo", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
Flux<String> resumir(@PathVariable String id) {
    var historico = historicos.pseudonimizado(DevedorId.of(id));   // sem dados pessoais (aula 30.10)
    return chat.prompt()
        .system("Resuma o histórico de contatos em até 5 itens, do mais recente para o mais antigo.")
        .user(historico)
        .stream()
        .content();
}
```

**Memória de conversa.** O modelo não lembra de nada entre chamadas (aula 30.1). Para um assistente com várias perguntas seguidas, a aplicação guarda as mensagens de cada conversa e as reenvia. No Spring AI, isso é feito por um advisor de memória; limite o tamanho (as mensagens mais antigas saem) para controlar o custo, e em produção guarde a memória num banco, com prazo de retenção.

```java
ChatMemory memoria = MessageWindowChatMemory.builder()
    .chatMemoryRepository(jdbcChatMemoryRepository)   // em produção: persistida no banco
    .maxMessages(20)                                   // janela: só as 20 mensagens mais recentes
    .build();

ChatClient assistente = builder
    .defaultAdvisors(MessageChatMemoryAdvisor.builder(memoria).build())
    .build();

String resposta = assistente.prompt()
    .user(pergunta)
    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversaId))   // uma conversa por operador e por caso
    .call()
    .content();
```

**Por que pedir saída estruturada?** Porque o código precisa usar a resposta: um JSON com um schema (ou um record do Java, convertido pelo framework) pode ser validado, e uma resposta fora do formato vira um erro tratável, em vez de um texto que alguém precisa interpretar. Mesmo com saída estruturada, valide os valores (uma intenção que não existe no enum, uma confiança fora de 0 a 1) e defina o que fazer quando a validação falha.

**Chamar o modelo é como chamar qualquer API externa?** Sim, com as mesmas proteções do tópico 12: timeout, retry com backoff só para erros transitórios, circuit breaker, e um fallback definido com o negócio (por exemplo, encaminhar a mensagem para um operador quando o modelo não responder). O fornecedor tem limites de taxa e indisponibilidades como qualquer outro (aula 8.8).

**Exercício:** implemente o classificador no projeto integrador com o Spring AI (com um modelo local via Ollama para não ter custo, ou uma API paga com limite de orçamento). Envolva a chamada com timeout, retry e circuit breaker (tópico 12), e defina o comportamento quando o modelo estiver indisponível.

- [ ] Sei chamar um modelo com o Spring AI e obter saída estruturada
- [ ] Trato o modelo como dependência externa não confiável
- [ ] Desenho funcionalidades em que a IA apoia decisões, com validação e revisão humana quando necessário
- [ ] Trato a chamada ao modelo como uma integração externa, com timeouts, fallback e validação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-03 — Classify incoming debtor emails](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-03-classify-incoming-debtor-emails.md)

---

[← 30.4 Trabalhar com agentes de código](04-trabalhar-com-agentes-de-codigo.md) · [← Índice](README.md) · [30.6 Tool calling e agentes no backend →](06-tool-calling-e-agentes-no-backend.md)

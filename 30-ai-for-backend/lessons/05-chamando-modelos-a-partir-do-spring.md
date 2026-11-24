# 30.5 Chamando modelos a partir do Spring

O **Spring AI** oferece uma API única para vários fornecedores de modelos (Anthropic, OpenAI, Google, Azure, Amazon Bedrock, modelos locais com Ollama), no estilo que você já conhece do Spring: auto-configuration, beans, propriedades. Uma alternativa popular é o **LangChain4j**. Os exemplos desta aula usam o Spring AI 2.x (a linha 2.0 roda no Spring Boot 4.0/4.1; a 2.1 exige o Boot 4.2); o Spring AI 1.x é a linha do Boot 3.x. Os nomes de classes e de propriedades mudam entre versões, então rode o exemplo na sua versão antes de copiá-lo. Também é possível chamar a API HTTP do fornecedor diretamente com o `RestClient`, o que dá controle total ao custo de mais código.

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

        // Nunca confie cegamente: valide o formato como qualquer entrada externa
        if (resultado == null || resultado.intencao() == null
                || resultado.confianca() < 0 || resultado.confianca() > 1) {
            throw new RespostaInvalidaDoModeloException();      // o chamador decide o fallback
        }
        return resultado;
    }
}
```

A regra de negócio "confiança baixa vai para revisão humana" **não mora no adapter**: mora na triagem, que é domínio e é a que a aula 30.8 testa com um fake.

```java
class TriagemDeMensagens {
    // limiar vem de configuração e é calibrado com o conjunto de avaliação (aula 30.8)
    void processar(Mensagem mensagem) {
        var c = modelo.classificar(mensagem.texto());
        if (c.confianca() < limiarDeConfianca) {
            filas.enviarParaRevisaoHumana(mensagem);
        } else {
            filas.enviarPara(c.intencao(), mensagem);
        }
    }
}
```

**Cuidado com a `confianca`:** ela é um número que o próprio modelo declara, e confiança verbalizada costuma ser mal calibrada. Um limiar fixo (0,6, 0,5...) dá falsa segurança se ninguém o validou. Escolha-o medindo no conjunto de avaliação (para cada limiar, quantas mensagens ficam automáticas e quantas dessas estão certas) e prefira sinais mais robustos quando existirem: regras determinísticas, concordância entre várias chamadas ou probabilidades reais (a partir da 2.1, o Spring AI traz *Decision Models*, que devolvem a probabilidade de cada opção; confira a documentação). O prompt `.st` também pede cuidado: o StringTemplate trata `{...}` como variável, então chaves de exemplos JSON dentro da instrução precisam de escape (consulte a documentação do template).

```yaml
# application.yml (o fornecedor e o modelo são configuração, não código)
spring.ai.anthropic:
  api-key: ${ANTHROPIC_API_KEY}            # do gerenciador de segredos, nunca no repositório
  chat:
    model: <modelo escolhido>
    max-tokens: 300                         # limita custo e tempo de resposta
```

Repare que não há `temperature`: os modelos atuais da Anthropic só aceitam o valor padrão e a API version 2026-10-21 rejeita o parâmetro (aula 30.1); o Spring AI 2.1 descarta esses campos com um aviso. A consistência da classificação vem de instrução precisa, exemplos, saída estruturada e avaliação (aula 30.8). Em modelos que aceitam a temperatura (como os locais, via Ollama), `0.0` ainda é o ponto de partida para classificar. Se o modelo usar raciocínio, os tokens de raciocínio contam no custo e no limite de saída: confirme o `max-tokens` com testes. As propriedades antigas sob `chat.options.*` são um alias legado.

O desenho da funcionalidade importa tanto quanto o código. No exemplo, o resultado da classificação **não toma decisões sozinho**: ele prioriza a fila dos operadores, que decidem. Uma contestação classificada errado como "promessa de pagamento" não pode gerar uma cobrança automática.

**Streaming.** Para respostas longas mostradas a pessoas (um resumo, uma resposta do assistente), envie o texto à medida que é gerado, em vez de fazer o usuário esperar vários segundos pela resposta completa:

```java
// Server-Sent Events: a interface do operador recebe o resumo palavra por palavra
@GetMapping(value = "/devedores/{id}/resumo", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
Flux<String> resumir(@PathVariable String id, @AuthenticationPrincipal Operador operador) {
    var devedor = DevedorId.of(id);
    if (!autorizacao.podeVer(operador, devedor)) {               // evita acesso a devedor alheio (BOLA)
        throw new AccessDeniedException("operador sem acesso a este devedor");
    }
    var historico = historicos.pseudonimizado(devedor);          // pseudonimizado: continua sendo dado pessoal (aula 30.10)
    return chat.prompt()
        .system("Resuma o histórico de contatos em até 5 itens, do mais recente para o mais antigo.")
        .user(historico)
        .stream()
        .content();
}
```

A autorização roda antes de abrir o fluxo, na thread da requisição, onde o contexto de segurança existe. Em streaming, retry e circuit breaker são mais delicados: depois que parte do texto foi enviada, não dá para "tentar de novo" sem repetir o início para o usuário; decida o que mostrar quando o fluxo cair no meio.

**Memória de conversa.** O modelo não lembra de nada entre chamadas (aula 30.1). Para um assistente com várias perguntas seguidas, a aplicação guarda as mensagens de cada conversa e as reenvia. No Spring AI, isso é feito por um advisor de memória; limite o tamanho (as mensagens mais antigas saem) para controlar o custo, e em produção guarde a memória num banco, com prazo de retenção. **Esta API está em transição:** segundo as notas de versão, no Spring AI 2.1 `ChatMemory`, `MessageWindowChatMemory` e os advisors de memória foram marcados como *deprecated* (remoção prevista para a 3.0) em favor da nova **Session API**, com log de eventos e compactação. O código abaixo funciona na 2.0 e ainda na 2.1, mas em projeto novo comece pela documentação da Session API.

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

**Chamar o modelo é como chamar qualquer API externa?** Sim, com as mesmas proteções do tópico 12: timeout, retry com backoff só para erros transitórios, circuit breaker, e um fallback definido com o negócio (por exemplo, encaminhar a mensagem para um operador quando o modelo não responder). O fornecedor tem limites de taxa e indisponibilidades como qualquer outro (aula 8.8). Atenção: o Spring AI **já faz retry por conta própria** (`spring.ai.retry.*`; nos padrões da documentação, várias tentativas com backoff exponencial, e sem retry para erros 4xx; confirme os valores na sua versão). Somar o retry do Resilience4j ao do Spring AI multiplica as chamadas (e o custo) durante uma indisponibilidade: configure retry em **um só nível** e respeite o 429 e o cabeçalho `Retry-After` do fornecedor.

**Exercício:** implemente o classificador no projeto integrador com o Spring AI (com um modelo local via Ollama para não ter custo, ou uma API paga com limite de orçamento). Envolva a chamada com timeout, retry (em um só nível) e circuit breaker (tópico 12), e defina o comportamento quando o modelo estiver indisponível.

- [ ] Sei chamar um modelo com o Spring AI e obter saída estruturada
- [ ] Trato o modelo como dependência externa não confiável
- [ ] Desenho funcionalidades em que a IA apoia decisões, com validação e revisão humana quando necessário
- [ ] Trato a chamada ao modelo como uma integração externa, com timeouts, fallback e validação
- [ ] Coloco a regra de "confiança baixa → revisão humana" na triagem (domínio) e calibro o limiar com o conjunto de avaliação
- [ ] Configuro retry em um só nível (Spring AI ou Resilience4j), sem multiplicar chamadas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-03 — Classify incoming debtor emails](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-03-classify-incoming-debtor-emails.md)

**Versões verificadas em nov/2026:** Spring AI 2.1.0 (Spring Boot 4.2; a linha 2.0.x roda no Boot 4.0/4.1; `ChatMemory` deprecated em favor da Session API), LangChain4j 1.19.x, API Anthropic version 2026-10-21 (sem `temperature`).

---

[← 30.4 Trabalhar com agentes de código](04-trabalhar-com-agentes-de-codigo.md) · [← Índice](README.md) · [30.6 Tool calling e agentes no backend →](06-tool-calling-e-agentes-no-backend.md)

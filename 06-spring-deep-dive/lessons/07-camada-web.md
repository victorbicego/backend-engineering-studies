# 6.7 Camada web

A camada web traduz HTTP para chamadas à aplicação e de volta. Ela deve ser fina: receber, validar o formato, chamar o caso de uso e traduzir o resultado (ou o erro) em resposta HTTP. Regra de negócio num controller é difícil de testar e de reaproveitar (por exemplo, num consumidor Kafka que faz a mesma operação).

## O caminho de uma requisição

O caminho de uma requisição no Spring MVC:

1. **Filtros do servlet** (inclusive os de segurança).
2. **`DispatcherServlet`**, o controlador central.
3. **Handler mapping:** encontra o método do controller pela URL e pelo verbo HTTP.
4. **Interceptors** (antes).
5. **Resolução de argumentos:** converte path variables, query params e o corpo JSON (Jackson) em objetos; roda a validação (`@Valid`).
6. **O seu controller.**
7. **Conversão do retorno** em JSON.
8. **Exception handlers**, se algo falhou.

**Filtro ou interceptor?** Filtros são do Servlet e veem toda requisição, antes do Spring MVC (bons para coisas genéricas: correlation ID, log de acesso, compressão). Interceptors são do Spring MVC e sabem qual método do controller vai ser chamado (bons para lógica que depende do handler, como uma anotação no método). Para segurança, use o Spring Security, não um filtro próprio.

## Erros com Problem Details

Padronize erros com **Problem Details** (RFC 9457), suportado nativamente:

```java
@RestControllerAdvice
class ErrosHandler extends ResponseEntityExceptionHandler {   // trata os erros do próprio Spring MVC (400, 404, 405, 415...)

    private static final Logger log = LoggerFactory.getLogger(ErrosHandler.class);

    @ExceptionHandler(AcordoInvalidoException.class)
    ProblemDetail acordoInvalido(AcordoInvalidoException e) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
        pd.setTitle("Acordo inválido");
        pd.setType(URI.create("https://api.empresa.de/erros/acordo-invalido"));
        pd.setProperty("codigo", e.codigo());
        return pd;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        log.error("Erro inesperado", e);                         // detalhes no log, nunca na resposta
        return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
```

Por que estender `ResponseEntityExceptionHandler`? Sem isso, o `@ExceptionHandler(Exception.class)` captura também as exceções do próprio Spring MVC (`MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `HttpRequestMethodNotSupportedException`, `NoResourceFoundException`) e devolve **500** no lugar de 400, 405 ou 404. A classe base já mapeia cada uma delas para o status certo, em Problem Details, e o handler mais específico vence o catch-all. Com `spring.mvc.problemdetails.enabled=true`, o Spring Boot registra um handler assim por você, mas ele recua assim que você declara o seu próprio `ResponseEntityExceptionHandler`. (O Spring Framework 7.1 também permite renderizar qualquer exceção não tratada como Problem Details, sem herdar nada, com `configureProblemDetails(configurer -> configurer.renderUnhandledExceptions(true))` num `WebMvcConfigurer`; a mensagem da exceção nunca é exposta.)

Os campos têm significados definidos: `type` identifica o tipo de erro (uma URI estável, que pode apontar para a documentação), `title` é um resumo fixo para aquele tipo, `detail` explica esta ocorrência, `instance` identifica esta ocorrência específica do problema. Até o Framework 7.0, o Spring preenchia o `instance` com o caminho da requisição; a partir do 7.1 isso não acontece mais (a RFC 9457 pede um identificador da ocorrência, e um caminho não cumpre esse papel), então defina-o você mesmo se quiser. Os clientes devem decidir pelo `type` (ou por um `codigo` próprio), nunca pelo texto da mensagem.

Os erros de validação (`MethodArgumentNotValidException`) já saem em Problem Details com o handler base; para incluir a lista de campos, sobrescreva `handleMethodArgumentNotValid` e adicione uma propriedade `erros` com campo e mensagem. Não inclua o valor recebido de volta na resposta se ele puder conter dados pessoais.

**Fora do alcance do `@ControllerAdvice`:** ele só vê o que acontece dentro do Spring MVC. Erros lançados em **filtros** (inclusive o 401 e o 403 do Spring Security, aula 6.6) não passam por ele; para devolvê-los em Problem Details, configure o `AuthenticationEntryPoint` e o `AccessDeniedHandler` na cadeia de segurança.

**Por que 422 e não 400?** Uma convenção comum: 400 quando a requisição está malformada (JSON inválido, campo obrigatório ausente, tipo errado), 422 quando o formato está certo mas uma regra de negócio impede a operação (no Spring 7, a constante é `HttpStatus.UNPROCESSABLE_CONTENT`; a antiga `UNPROCESSABLE_ENTITY` está deprecada, porque a RFC 9110 renomeou o status). O importante é a API ser consistente e documentar a escolha (tópico 8).

## Validação

Use Bean Validation nos DTOs de entrada (`@NotNull`, `@Positive`, `@Size`, validadores próprios) com `@Valid` no controller, para rejeitar entradas malformadas cedo. Desde o Spring 6.1 a validação também vale **direto nos parâmetros** do método (`@RequestParam @Min(1) int pagina`, `@PathVariable @Positive Long id`), sem precisar de `@Validated` na classe; a falha vira `HandlerMethodValidationException` (400), que o `ResponseEntityExceptionHandler` também trata. Regras de negócio ("o valor mínimo do acordo depende do credor") ficam no domínio, não em anotações.

O motivo: a validação de entrada só protege a porta HTTP. A mesma operação chamada por um consumidor de mensagens ou por um job não passaria pelas anotações do DTO. Regras que garantem a consistência do domínio precisam estar no próprio domínio (construtores e métodos que recusam estados inválidos, aula 21.8), onde valem para qualquer entrada.

Mantenha DTOs de entrada e saída separados das entidades JPA: expor a entidade diretamente acopla o contrato da API ao modelo do banco, e permite que um cliente altere campos que não deveria (*mass assignment*). Records são ótimos para DTOs.

## WebFlux

**WebFlux** (o modelo reativo) só compensa em casos específicos: streaming, altíssima concorrência com pouca memória, ou quando todo o stack é reativo. Com virtual threads, o modelo bloqueante do Spring MVC atende quase tudo com código mais simples de escrever, ler e depurar.

O custo do reativo não é só a curva de aprendizado: stack traces pouco úteis, `ThreadLocal` (e, portanto, MDC e contexto de segurança) exigindo cuidados próprios, e a obrigação de usar drivers reativos em tudo (um único bloqueio num event loop trava o servidor). Com virtual threads (tópico 3), o MVC atende milhares de requisições simultâneas bloqueadas em I/O sem esse custo. Duas ressalvas: o gargalo não some, ele muda de lugar, para o pool de conexões e os serviços downstream (aula 7.7; para limitar a concorrência numa operação, o Framework 7 tem o `@ConcurrencyLimit`, aula 6.10); e o *pinning* por `synchronized`, que travava a thread de plataforma, só foi resolvido no JDK 24 (JEP 491), o que já vale no Java 25.

**Exercício:** padronize todos os erros de uma API sua com Problem Details, incluindo erros de validação (com a lista de campos inválidos) e erros inesperados sem vazar stack trace. Escreva testes com MockMvc para cada tipo de erro.

- [ ] Sei descrever o caminho de uma requisição até o controller
- [ ] Padronizo erros com Problem Details (e sei por que estender `ResponseEntityExceptionHandler`)
- [ ] Sei separar validação de entrada de regras de negócio
- [ ] Sei quando usar filtro e quando usar interceptor
- [ ] Sei que erros de filtros (como o 401/403 do Spring Security) não passam pelo `@ControllerAdvice`
- [ ] Não exponho entidades JPA diretamente na API

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-34 — Problem Details for every error](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-34-problem-details-for-every-error.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (vale também para 4.1), Spring Framework 7.1 (o `instance` automático existia até o 7.0)

---

[← 6.6 Spring Security](06-spring-security.md) · [← Índice](README.md) · [6.8 Operação: Actuator, métricas e configuração →](08-operacao-actuator-metricas-e-configuracao.md)

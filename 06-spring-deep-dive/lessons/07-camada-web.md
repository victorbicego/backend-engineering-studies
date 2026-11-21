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
class ErrosHandler {

    @ExceptionHandler(AcordoInvalidoException.class)
    ProblemDetail acordoInvalido(AcordoInvalidoException e) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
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
// spring.mvc.problemdetails.enabled=true também padroniza os erros do próprio Spring
```

Os campos têm significados definidos: `type` identifica o tipo de erro (uma URI estável, que pode apontar para a documentação), `title` é um resumo fixo para aquele tipo, `detail` explica esta ocorrência, `instance` identifica a requisição. Os clientes devem decidir pelo `type` (ou por um `codigo` próprio), nunca pelo texto da mensagem.

Para que os erros de validação do Spring (`MethodArgumentNotValidException`) também saiam em Problem Details com a lista de campos, estenda `ResponseEntityExceptionHandler` ou trate a exceção e adicione uma propriedade `erros` com campo e mensagem. Não inclua o valor recebido de volta na resposta se ele puder conter dados pessoais.

**Por que 422 e não 400?** Uma convenção comum: 400 quando a requisição está malformada (JSON inválido, campo obrigatório ausente, tipo errado), 422 quando o formato está certo mas uma regra de negócio impede a operação. O importante é a API ser consistente e documentar a escolha (tópico 8).

## Validação

Use Bean Validation nos DTOs de entrada (`@NotNull`, `@Positive`, `@Size`, validadores próprios) com `@Valid` no controller, para rejeitar entradas malformadas cedo. Regras de negócio ("o valor mínimo do acordo depende do credor") ficam no domínio, não em anotações.

O motivo: a validação de entrada só protege a porta HTTP. A mesma operação chamada por um consumidor de mensagens ou por um job não passaria pelas anotações do DTO. Regras que garantem a consistência do domínio precisam estar no próprio domínio (construtores e métodos que recusam estados inválidos, aula 21.8), onde valem para qualquer entrada.

Mantenha DTOs de entrada e saída separados das entidades JPA: expor a entidade diretamente acopla o contrato da API ao modelo do banco, e permite que um cliente altere campos que não deveria (*mass assignment*). Records são ótimos para DTOs.

## WebFlux

**WebFlux** (o modelo reativo) só compensa em casos específicos: streaming, altíssima concorrência com pouca memória, ou quando todo o stack é reativo. Com virtual threads, o modelo bloqueante do Spring MVC atende quase tudo com código mais simples de escrever, ler e depurar.

O custo do reativo não é só a curva de aprendizado: stack traces pouco úteis, `ThreadLocal` (e, portanto, MDC e contexto de segurança) exigindo cuidados próprios, e a obrigação de usar drivers reativos em tudo (um único bloqueio num event loop trava o servidor). Com virtual threads (tópico 3), o MVC atende milhares de requisições simultâneas bloqueadas em I/O sem esse custo.

**Exercício:** padronize todos os erros de uma API sua com Problem Details, incluindo erros de validação (com a lista de campos inválidos) e erros inesperados sem vazar stack trace. Escreva testes com MockMvc para cada tipo de erro.

- [ ] Sei descrever o caminho de uma requisição até o controller
- [ ] Padronizo erros com Problem Details
- [ ] Sei separar validação de entrada de regras de negócio
- [ ] Sei quando usar filtro e quando usar interceptor
- [ ] Não exponho entidades JPA diretamente na API

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-34 — Problem Details for every error](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-34-problem-details-for-every-error.md)

---

[← 6.6 Spring Security](06-spring-security.md) · [← Índice](README.md) · [6.8 Operação: Actuator, métricas e configuração →](08-operacao-actuator-metricas-e-configuracao.md)

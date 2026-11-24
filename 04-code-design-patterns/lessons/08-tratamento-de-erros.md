# 4.8 Tratamento de erros

Tratamento de erros é onde muito código "funciona no caminho feliz" e falha mal no resto: erros engolidos, mensagens inúteis, logs duplicados, clientes recebendo stack traces. A base de uma boa estratégia é separar dois tipos de erro, porque eles merecem tratamentos diferentes.

## Dois tipos de erro

- **Erros de negócio esperados:** o pagamento foi recusado por saldo insuficiente; o acordo já foi quebrado; o valor está abaixo do mínimo; a fatura não existe. Fazem parte do fluxo normal: o sistema sabe exatamente o que aconteceu, e quem chama precisa tratar cada caso (mostrar uma mensagem, tomar outro caminho).
- **Falhas técnicas:** o banco está fora, a chamada deu timeout, um bug causou `NullPointerException`. Normalmente não há o que fazer no ponto onde acontecem; devem subir até um tratamento central, que registra o erro e devolve uma resposta genérica. Algumas são temporárias e podem ser tentadas de novo (tópico 12).

## Erros de negócio como resultados selados

Para erros de negócio, um resultado selado obriga quem chama a tratar cada caso, com ajuda do compilador:

```java
import java.net.URI;
import java.time.LocalDate;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

sealed interface ResultadoAcordo permits AcordoProposto, ValorAbaixoDoMinimo, ParcelasDemais, DividaPrescrita {}
record AcordoProposto(Acordo acordo) implements ResultadoAcordo {}
record ValorAbaixoDoMinimo(Dinheiro minimo) implements ResultadoAcordo {}
record ParcelasDemais(int maximo) implements ResultadoAcordo {}
record DividaPrescrita(LocalDate desde) implements ResultadoAcordo {}

class AcordoController {
    private final AcordoServico servico;

    AcordoController(AcordoServico servico) { this.servico = servico; }

    // No controller, cada caso vira uma resposta HTTP
    ResponseEntity<?> propor(PropostaDeAcordo cmd) {
        return switch (servico.proporAcordo(cmd)) {
            case AcordoProposto(var a)        -> ResponseEntity.created(uri(a)).body(dto(a));
            case ValorAbaixoDoMinimo(var min) -> problema(422, "Valor mínimo: " + min);
            case ParcelasDemais(var max)      -> problema(422, "Máximo de parcelas: " + max);
            case DividaPrescrita(var desde)   -> problema(409, "Dívida prescrita desde " + desde);
        };
    }

    private ResponseEntity<ProblemDetail> problema(int status, String detalhe) {
        return ResponseEntity.status(status)
                .body(ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), detalhe));
    }

    private URI uri(Acordo a) { return URI.create("/acordos/" + a.id()); }
    private AcordoDto dto(Acordo a) { return new AcordoDto(a.id()); }
}
```

No agregado, a fábrica `Acordo.propor(divida, numeroParcelas, hoje)` (aula 21.8) devolve esse mesmo resultado selado para as regras que só ele conhece (como o número de parcelas); o serviço acrescenta as que dependem de outros dados. Vantagens: a assinatura do método documenta todos os resultados possíveis; um caso novo gera erro de compilação em quem não o trata; e cada resultado carrega os dados úteis para a resposta (o valor mínimo, a data).

## Resultados selados ou exceções de negócio?

As duas abordagens funcionam, e muitos projetos usam exceções de negócio unchecked (`AcordoInvalidoException`) mapeadas para HTTP num `@RestControllerAdvice`.

| | Resultado selado | Exceção de negócio unchecked |
| --- | --- | --- |
| Visível na assinatura | Sim | Não (só na documentação) |
| O compilador obriga a tratar | Sim | Não |
| Atravessa várias camadas sem código | Não (cada camada repassa) | Sim |
| Rollback automático de `@Transactional` | Não (é um retorno normal) | Sim, por padrão |
| Custo | Um objeto comum | Criação do stack trace (pequeno, mas existe; para erros de negócio muito frequentes dá para desligá-lo no construtor da exceção com `super(msg, null, false, false)`, que desativa a supressão e o stack trace) |

Uma regra prática: use resultados selados quando quem chama **precisa** decidir algo diferente para cada caso (o fluxo principal de um caso de uso), e exceções para condições que só precisam virar um erro HTTP no topo (por exemplo, "recurso não encontrado"). O importante é o projeto ter uma convenção, não misturar estilos ao acaso. Atenção à interação com transações: se um caso de uso devolve `ValorAbaixoDoMinimo` depois de já ter gravado algo, nada é desfeito automaticamente (aula 6.4); valide antes de gravar. Se não der, marque a transação para rollback explicitamente (`TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`), lembrando que o `@Transactional` só desfaz por padrão em exceções unchecked.

**E as exceções checked do Java?** Para erros de negócio, elas poluem as assinaturas de todas as camadas, não combinam com lambdas e streams (as interfaces funcionais, como `Function.apply`, não declaram `throws`, então é preciso um *wrapper* que embrulhe a exceção checked numa unchecked), e na prática acabam embrulhadas ou engolidas. Por isso o ecossistema moderno (Spring incluído) usa quase só exceções unchecked.

## Classificar para decidir

Separar "negócio" de "técnica" é o primeiro corte. O segundo, que decide **retry e código HTTP**, é entre erro **transitório** (pode funcionar se tentar de novo: timeout, 503, deadlock no banco) e **permanente** (tentar de novo não adianta: violação de regra, 4xx do provedor, dado inválido). Só o primeiro tipo deve ser repetido (aula 12.3); repetir um erro permanente só gasta recursos.

| Situação | HTTP para o cliente | Retentável? | Nível de log |
| --- | --- | --- | --- |
| Regra de negócio violada (valor abaixo do mínimo) | 422 | Não | INFO ou nenhum |
| Conflito com o estado atual (dívida prescrita, acordo já quebrado) | 409 | Não, até o estado mudar | INFO |
| Recurso não encontrado | 404 | Não | DEBUG ou INFO |
| Provedor externo com timeout ou 503 | 502 ou 503 | Sim, com backoff | WARN |
| Bug (`NullPointerException`) | 500 | Não | ERROR |

O critério usado aqui para **409 × 422**: 409 quando o pedido é válido, mas conflita com o **estado atual** do recurso; 422 quando o pedido, mesmo bem formado, viola uma regra semântica independentemente do estado. Qualquer critério consistente serve, desde que o projeto escolha um.

Outras duas regras: **traduza exceções na fronteira**. Um `DataIntegrityViolationException` ou um `SQLException` não deve vazar para o domínio; o adaptador de infraestrutura converte para um erro do vocabulário do domínio (ou para uma falha técnica genérica com a causa preservada). E em **contexto assíncrono** não há cliente para receber um 500: uma mensagem "venenosa" (que sempre falha) precisa ir para uma fila de mensagens mortas depois de algumas tentativas, em vez de bloquear a fila (aula 9.7).

## Falhas técnicas: tratamento central

Use exceções unchecked e trate num ponto central (por exemplo, `@RestControllerAdvice`), registrando o erro com contexto e devolvendo uma resposta genérica no formato Problem Details (RFC 9457, suportado pelo Spring com a classe `ProblemDetail`; aula 6.7), sem stack trace nem detalhes internos para o cliente. Regras gerais:

- **Nunca engula exceções** com `catch` vazio ou só com `printStackTrace` (que escreve na saída de erro, fora do sistema de logs).
- **Ao relançar, preserve a causa original:** `new FalhaIntegracaoException("consulta ao provedor X", e)`. Sem a causa, o stack trace do problema real se perde.
- **Não use exceções para controle de fluxo comum:** são mais lentas que um `if` e escondem a lógica.
- **Registre o erro uma vez**, no ponto onde ele é tratado, e não em cada camada que o relança. Logs duplicados confundem a investigação e enchem o armazenamento.
- **Capture exceções específicas**, não `Exception` genérica, a menos que esteja no ponto de tratamento central.
- **Cuidado com dados pessoais** nas mensagens de exceção: elas acabam em logs (tópico 17).

## Mensagens de erro úteis

Uma boa mensagem diz o que aconteceu, com os identificadores necessários para investigar, sem dados sensíveis: "Não foi possível registrar o pagamento da cobrança 8f3a...: a cobrança está encerrada (Paga desde 2026-03-02)" em vez de "Erro ao processar". Para o cliente da API, a mensagem deve ajudar a corrigir a requisição; para o log, deve ajudar quem está de plantão.

**Exercício:** escolha um caso de uso do seu projeto que hoje usa exceções para erros de negócio e reescreva com um resultado selado, incluindo o mapeamento para respostas HTTP. Revise também o tratamento de exceções técnicas: existe um handler central? As causas são preservadas?

- [ ] Sei separar erros de negócio de falhas técnicas
- [ ] Sei modelar resultados com sealed types e tratá-los com switch
- [ ] Sei quando preferir resultados selados ou exceções de negócio, e o efeito de cada um nas transações
- [ ] Sei classificar um erro (negócio ou técnico, transitório ou permanente) para decidir resposta HTTP, retry e nível de log
- [ ] Sei tratar exceções de forma centralizada, sem engolir nem duplicar logs
- [ ] Escrevo mensagens de erro úteis e sem dados sensíveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-19 — Creditor withdraws a case; business errors as results](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-19-creditor-withdraws-a-case-business-errors-as-results.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Spring Framework 7.0, com `ProblemDetail` conforme a RFC 9457)

---

[← 4.7 Princípios práticos](07-principios-praticos.md) · [← Índice](README.md) · [4.9 Nulabilidade e contratos →](09-nulabilidade-e-contratos.md)

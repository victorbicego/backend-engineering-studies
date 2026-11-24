# 8.1 REST bem feito

Uma API é uma interface com pessoas que você talvez nunca conheça: times de outros serviços, parceiros, front-ends. Ela é mais difícil de mudar que o código interno, porque cada mudança precisa ser coordenada com quem a usa (aula 8.6). Por isso vale seguir convenções que qualquer desenvolvedor já conhece: elas reduzem perguntas, erros de integração e documentação.

## Recursos e métodos

REST modela **recursos** (substantivos: faturas, acordos, pagamentos), identificados por URLs e manipulados por métodos HTTP com significado definido:

| Método | Significado | Seguro | Idempotente |
| --- | --- | --- | --- |
| `GET` | Ler | Sim | Sim |
| `POST` | Criar ou executar uma ação | Não | Não |
| `PUT` | Substituir o recurso inteiro | Não | Sim |
| `PATCH` | Alterar parcialmente | Não | Depende |
| `DELETE` | Remover | Não | Sim |

"Seguro" quer dizer que a semântica do método é **somente leitura** (o cliente não pede nenhuma mudança de estado; o servidor ainda pode gravar log e métricas); "idempotente", que repetir a chamada tem o mesmo efeito que chamar uma vez. Essas propriedades importam porque clientes, proxies e bibliotecas fazem retry automático de métodos idempotentes.

Algumas dúvidas comuns:

- **`DELETE` é idempotente, mas a segunda chamada devolve 404?** Sim, e não há contradição: idempotência é sobre o **efeito** no servidor (o recurso continua removido), não sobre a resposta ser igual. Algumas APIs preferem responder 204 também na segunda vez; as duas formas são aceitas, o importante é documentar.
- **Por que o `PATCH` "depende"?** Com *JSON Merge Patch* (RFC 7396, enviar só os campos que mudam: `{"telefone": "..."}`), repetir dá o mesmo resultado. Com operações relativas (`{"op": "incrementar", "campo": "tentativas"}`), não. Prefira o formato merge, mas conheça os limites dele: `null` significa "apagar o campo" (não dá para gravar um `null` de verdade) e um array é substituído por inteiro. Quando precisar alterar um item de uma lista ou mover valores, use *JSON Patch* (RFC 6902, uma lista de operações `add`/`remove`/`replace`).
- **`PUT` ou `PATCH`?** `PUT` substitui o recurso inteiro: um campo ausente no corpo deveria ser apagado. Isso pega muitos clientes de surpresa. Para alterações parciais, use `PATCH`.
- **Criar com `PUT`?** Quando o cliente escolhe o ID (`PUT /acordos/{uuid}`), criar com `PUT` é idempotente por natureza. Com IDs gerados pelo servidor, use `POST`, com idempotency key (aula 8.3).

## Status codes

Status codes que um sênior usa com precisão:

| Código | Quando |
| --- | --- |
| 200 OK | Sucesso com corpo |
| 201 Created | Recurso criado; devolva o header `Location` com a URL dele |
| 202 Accepted | Pedido aceito para processamento assíncrono; devolva onde consultar o status |
| 204 No Content | Sucesso sem corpo |
| 304 Not Modified | Cache ainda válido (`If-None-Match`, aula 8.4); sem corpo |
| 400 Bad Request | Requisição malformada ou inválida na forma (JSON inválido, tipo errado, campo obrigatório ausente: o que o Bean Validation rejeita) |
| 401 Unauthorized | Não autenticado (sem token ou token inválido); a resposta deve trazer o header `WWW-Authenticate` |
| 403 Forbidden | Autenticado, mas sem permissão |
| 404 Not Found | O recurso não existe, ou o usuário não pode saber que existe |
| 405 Method Not Allowed | O recurso existe, mas não aceita esse método; devolva `Allow` |
| 406 / 415 | Não sei devolver o formato pedido em `Accept` / não aceito o `Content-Type` enviado |
| 409 Conflict | Conflito com o estado atual (chave duplicada, acordo já quebrado) |
| 410 Gone | O recurso existia e foi removido de forma definitiva (por exemplo, uma versão desligada da API) |
| 412 Precondition Failed | A versão informada em `If-Match` não é mais a atual |
| 422 Unprocessable Content | Formato válido, mas viola uma regra de negócio |
| 428 Precondition Required | O servidor exige `If-Match` e ele não veio (aula 8.4) |
| 429 Too Many Requests | Limite de taxa atingido; devolva `Retry-After` |
| 500 / 503 | Erro interno / temporariamente indisponível |

Uma convenção para não discutir em cada endpoint: erro de **forma** (sintaxe, tipo, campo obrigatório ausente, o que o Bean Validation captura) é 400, que é também o padrão do Spring; violação de **regra de negócio** (valor abaixo do mínimo, acordo já quebrado, que o próprio domínio decide) é 422. Escolha uma e documente.

A fronteira mais importante é entre **4xx e 5xx**: 4xx diz "o problema está na sua requisição; repetir igual não vai adiantar"; 5xx diz "o problema é meu; tentar mais tarde pode funcionar". Clientes e ferramentas de resiliência decidem retries com base nisso, e alertas de operação normalmente olham só os 5xx. Um erro de validação devolvido como 500 dispara alertas falsos; uma falha do banco devolvida como 400 faz o cliente desistir de algo que funcionaria um minuto depois.

**Por que 404 em vez de 403 para recursos de outro usuário?** Um 403 confirma que o recurso existe. Para um devedor que tenta `GET /faturas/123` de outra pessoa, responder 404 não revela nada. Esse é o risco chamado *BOLA* (Broken Object Level Authorization, o primeiro item do OWASP API Security Top 10, aula 19.2): o servidor precisa checar, em cada acesso por ID, se aquele objeto pertence a quem está pedindo.

## Erros

Erros sempre no formato **Problem Details** (`application/problem+json`, RFC 9457, que substituiu a RFC 7807: a documentação e as entrevistas mais antigas ainda usam o nome velho), para que todos os clientes tratem erros da mesma forma:

```json
{
  "type": "https://api.empresa.de/erros/valor-abaixo-do-minimo",
  "title": "Valor abaixo do mínimo",
  "status": 422,
  "detail": "O valor mínimo da parcela para este credor é 25,00 EUR.",
  "instance": "urn:uuid:3f1e5c9a-6d0b-4a7e-9b52-0c1d2e3f4a5b",
  "valorMinimo": "25.00"
}
```

O `type` é o identificador estável do erro, o que o código do cliente usa para decidir o que fazer; o `detail` é para pessoas e pode mudar. O `instance` identifica **esta ocorrência** do problema (um caminho do recurso ou um URI/URN único, que também serve para achar o caso nos logs), e não a coleção. Campos extras (como `valorMinimo`) permitem que o cliente monte a sua própria mensagem sem interpretar texto. Para erro de validação com vários campos, o padrão é uma extensão com a lista de problemas, para o formulário marcar cada campo de uma vez:

```json
{
  "type": "https://api.empresa.de/erros/requisicao-invalida",
  "title": "Requisição inválida",
  "status": 400,
  "errors": [
    { "campo": "parcelas", "motivo": "deve estar entre 1 e 24" },
    { "campo": "dividaId", "motivo": "é obrigatório" }
  ]
}
```

**No Spring**, isso já vem pronto: a classe `ProblemDetail` representa o corpo, e qualquer `@ExceptionHandler` (num `@RestControllerAdvice`) pode devolvê-la; `ResponseEntityExceptionHandler` converte as exceções do próprio Spring MVC, e no Spring Boot a propriedade `spring.mvc.problemdetails.enabled=true` liga esse tratamento. Você só precisa mapear as exceções do seu domínio para `type`, `title` e campos extras (`problemDetail.setProperty("valorMinimo", ...)`). Nunca inclua stack traces, SQL ou nomes de classes internas (aula 6.7).

## Ações de negócio e URLs

Ações de negócio que não se encaixam em CRUD funcionam melhor como sub-recursos ou recursos próprios: `POST /acordos/123/quebra` (registra a quebra, com motivo e data) é mais claro e auditável do que um `PATCH` que muda o campo `status`. Use substantivos no plural, IDs na URL e filtros na query string (`GET /faturas?status=ABERTA&clienteId=42`).

Por que não o `PATCH` no status? Porque uma quebra de acordo não é só mudar um campo: tem motivo, data, quem registrou, e efeitos (reativar a dívida, notificar o credor). Um recurso próprio deixa a intenção explícita, permite validar e autorizar cada ação separadamente ("este operador pode quebrar acordos, mas não cancelar"), e gera um registro natural para auditoria.

Outras convenções que evitam discussões: nomes de campos num único estilo (`camelCase` é o mais comum em JSON), datas em ISO 8601 (`2026-10-14` para datas, `2026-10-14T12:31:00Z` para instantes), dinheiro como texto ou objeto (`{"quantia": "106.62", "moeda": "EUR"}`) e nunca como número de ponto flutuante, e IDs como texto (mesmo que numéricos, para poder trocar por UUID sem quebrar ninguém).

**Exercício:** desenhe (só no papel ou num arquivo OpenAPI) a API de acordos de pagamento: criar, consultar, listar por devedor, registrar pagamento de parcela, quebrar e cancelar. Para cada operação, defina método, URL, códigos de sucesso e de erro, e o corpo de cada erro.

- [ ] Sei escolher o método e o status code certos
- [ ] Padronizo erros com Problem Details (RFC 9457), inclusive `instance` e lista de erros de validação, e sei devolvê-los com `ProblemDetail` no Spring
- [ ] Sei a diferença entre 400 (forma) e 422 (regra de negócio)
- [ ] Modelo ações de negócio como recursos
- [ ] Sei a diferença prática entre 4xx e 5xx para clientes e alertas
- [ ] Sei a diferença entre `PUT` e `PATCH` e o que torna um `PATCH` idempotente

**Versões verificadas em nov/2026:** Spring Boot 4.1 (Spring Framework 7), RFC 9457 (Problem Details)

---

[← Índice](README.md) · [8.2 Paginação, filtros e ordenação →](02-paginacao-filtros-e-ordenacao.md)

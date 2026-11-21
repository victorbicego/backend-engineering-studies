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

"Seguro" quer dizer sem efeito colateral; "idempotente", que repetir a chamada tem o mesmo efeito que chamar uma vez. Essas propriedades importam porque clientes, proxies e bibliotecas fazem retry automático de métodos idempotentes.

Algumas dúvidas comuns:

- **`DELETE` é idempotente, mas a segunda chamada devolve 404?** Sim, e não há contradição: idempotência é sobre o **efeito** no servidor (o recurso continua removido), não sobre a resposta ser igual. Algumas APIs preferem responder 204 também na segunda vez; as duas formas são aceitas, o importante é documentar.
- **Por que o `PATCH` "depende"?** Com *JSON Merge Patch* (RFC 7396, enviar só os campos que mudam: `{"telefone": "..."}`), repetir dá o mesmo resultado. Com operações relativas (`{"op": "incrementar", "campo": "tentativas"}`), não. Prefira o formato merge, e use `null` para apagar um campo.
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
| 400 Bad Request | Requisição malformada (JSON inválido, tipo errado) |
| 401 Unauthorized | Não autenticado (sem token ou token inválido) |
| 403 Forbidden | Autenticado, mas sem permissão |
| 404 Not Found | O recurso não existe, ou o usuário não pode saber que existe |
| 409 Conflict | Conflito com o estado atual (chave duplicada, acordo já quebrado) |
| 412 Precondition Failed | A versão informada em `If-Match` não é mais a atual |
| 422 Unprocessable Content | Formato válido, mas viola uma regra de negócio |
| 429 Too Many Requests | Limite de taxa atingido; devolva `Retry-After` |
| 500 / 503 | Erro interno / temporariamente indisponível |

A fronteira mais importante é entre **4xx e 5xx**: 4xx diz "o problema está na sua requisição; repetir igual não vai adiantar"; 5xx diz "o problema é meu; tentar mais tarde pode funcionar". Clientes e ferramentas de resiliência decidem retries com base nisso, e alertas de operação normalmente olham só os 5xx. Um erro de validação devolvido como 500 dispara alertas falsos; uma falha do banco devolvida como 400 faz o cliente desistir de algo que funcionaria um minuto depois.

**Por que 404 em vez de 403 para recursos de outro usuário?** Um 403 confirma que o recurso existe. Para um devedor que tenta `GET /faturas/123` de outra pessoa, responder 404 não revela nada (tópico 19).

## Erros

Erros sempre no formato **Problem Details** (`application/problem+json`, RFC 9457), para que todos os clientes tratem erros da mesma forma:

```json
{
  "type": "https://api.empresa.de/erros/valor-abaixo-do-minimo",
  "title": "Valor abaixo do mínimo",
  "status": 422,
  "detail": "O valor mínimo da parcela para este credor é 25,00 EUR.",
  "instance": "/acordos",
  "valorMinimo": "25.00"
}
```

O `type` é o identificador estável do erro, o que o código do cliente usa para decidir o que fazer; o `detail` é para pessoas e pode mudar. Campos extras (como `valorMinimo`) permitem que o cliente monte a sua própria mensagem sem interpretar texto. Nunca inclua stack traces, SQL ou nomes de classes internas (aula 6.7).

## Ações de negócio e URLs

Ações de negócio que não se encaixam em CRUD funcionam melhor como sub-recursos ou recursos próprios: `POST /acordos/123/quebra` (registra a quebra, com motivo e data) é mais claro e auditável do que um `PATCH` que muda o campo `status`. Use substantivos no plural, IDs na URL e filtros na query string (`GET /faturas?status=ABERTA&clienteId=42`).

Por que não o `PATCH` no status? Porque uma quebra de acordo não é só mudar um campo: tem motivo, data, quem registrou, e efeitos (reativar a dívida, notificar o credor). Um recurso próprio deixa a intenção explícita, permite validar e autorizar cada ação separadamente ("este operador pode quebrar acordos, mas não cancelar"), e gera um registro natural para auditoria.

Outras convenções que evitam discussões: nomes de campos num único estilo (`camelCase` é o mais comum em JSON), datas em ISO 8601 (`2026-10-14` para datas, `2026-10-14T12:31:00Z` para instantes), dinheiro como texto ou objeto (`{"quantia": "106.62", "moeda": "EUR"}`) e nunca como número de ponto flutuante, e IDs como texto (mesmo que numéricos, para poder trocar por UUID sem quebrar ninguém).

**Exercício:** desenhe (só no papel ou num arquivo OpenAPI) a API de acordos de pagamento: criar, consultar, listar por devedor, registrar pagamento de parcela, quebrar e cancelar. Para cada operação, defina método, URL, códigos de sucesso e de erro, e o corpo de cada erro.

- [ ] Sei escolher o método e o status code certos
- [ ] Padronizo erros com Problem Details
- [ ] Modelo ações de negócio como recursos
- [ ] Sei a diferença prática entre 4xx e 5xx para clientes e alertas
- [ ] Sei a diferença entre `PUT` e `PATCH` e o que torna um `PATCH` idempotente

---

[← Índice](README.md) · [8.2 Paginação, filtros e ordenação →](02-paginacao-filtros-e-ordenacao.md)

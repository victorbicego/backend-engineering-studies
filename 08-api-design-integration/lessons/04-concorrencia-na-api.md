# 8.4 Concorrência na API

Dois operadores abrem o mesmo acordo na tela, cada um altera algo e salva. Sem proteção, a última gravação apaga a primeira: é o lost update (tópico 7), agora entre requisições HTTP. Na API, a solução é o controle de concorrência otimista com **ETag** e requisições condicionais.

Por que não um lock no banco? Porque entre o `GET` (abrir a tela) e o `PUT` (salvar) podem passar minutos, e nenhuma transação ou lock de banco pode ficar aberta esse tempo todo (aula 7.5). A versão do recurso viaja com o cliente e é conferida na gravação.

## O fluxo

1. `GET /acordos/123` devolve o recurso e o header `ETag: "7"` (a versão atual).
2. O cliente envia `PUT /acordos/123` com `If-Match: "7"`.
3. Se a versão atual ainda é 7, a alteração é aplicada e a resposta traz a nova ETag `"8"`.
4. Se outra pessoa alterou antes, a versão já é 8, e o servidor responde **`412 Precondition Failed`**. O cliente busca a versão nova e mostra o conflito ao usuário.

```java
@PutMapping("/acordos/{id}")
ResponseEntity<AcordoDto> atualizar(@PathVariable UUID id,
                                    @RequestHeader(value = "If-Match", required = false) String ifMatch,
                                    @RequestBody AtualizacaoAcordo req) {
    if (ifMatch == null) throw new PrecondicaoObrigatoriaException();   // -> 428 Precondition Required
    long versaoEsperada = versaoDaEtag(ifMatch);                         // -> 400 se o valor não for uma ETag válida
    var acordo = servico.atualizar(id, versaoEsperada, req);             // compara com o @Version da entidade
    return ResponseEntity.ok().eTag("\"" + acordo.versao() + "\"").body(dto(acordo));
}
// Versão diferente -> exceção de concorrência -> 412 no @RestControllerAdvice

static long versaoDaEtag(String ifMatch) {
    var v = ifMatch.strip();
    if (v.length() < 3 || !v.startsWith("\"") || !v.endsWith("\"")) throw new IfMatchInvalidoException();
    try {
        return Long.parseLong(v.substring(1, v.length() - 1));
    } catch (NumberFormatException e) {
        throw new IfMatchInvalidoException();
    }
}
```

O `If-Match` do HTTP também aceita `*` ("qualquer versão existente") e listas (`"7", "8"`), e ETags fracas (`W/"7"`) não servem para ele. Para manter a API simples, esta aceita só uma ETag forte e responde 400 para o resto, e 428 quando o header falta (exigir a precondição é o que impede o cliente "esquecido" de sobrescrever dados às cegas). O Spring também tem `WebRequest.checkNotModified(etag)`, que avalia `If-None-Match`/`If-Match` e já prepara a resposta 304 ou 412.

**Um cuidado na implementação:** confiar só no `@Version` da entidade carregada **não basta**, porque ele protege apenas contra alterações entre a leitura e a gravação **dentro** da transação, e não contra o que mudou desde o `GET` do cliente. A versão que veio do cliente precisa participar da comparação. As formas corretas são:

- **Comparação explícita (a recomendada):** carregue a entidade, compare a versão dela com a do cliente e lance a exceção se forem diferentes; o `@Version` cobre o resto da transação.
- **`UPDATE` condicional:** `@Modifying @Query("... WHERE id = :id AND versao = :versao")` e confira a contagem de linhas afetadas (zero significa 412).
- **`merge` de uma entidade *detached*** montada com a versão do cliente.

O que **não** se deve fazer é gravar a versão do cliente numa entidade *gerenciada* (já carregada na transação): a especificação Jakarta Persistence diz que a aplicação não deve alterar o atributo de versão, e o Hibernate usa a versão que ele mesmo carregou no `WHERE`, então a sua versão seria ignorada.

**O que mostrar ao usuário no conflito?** Depende do caso. Para formulários simples, recarregar e pedir para refazer a alteração. Para casos mais ricos, mostrar o que mudou (a versão atual e a do usuário) e deixar a pessoa decidir. Nunca resolva automaticamente sobrescrevendo, que é exatamente o problema que o ETag evita.

**A ETag precisa ser a versão do banco?** Não. Pode ser qualquer valor que mude quando o recurso muda: a versão, um hash do conteúdo, ou a data de alteração (essa última é mais frágil, por causa da precisão do relógio). A versão é a mais simples e barata. As aspas fazem parte do formato do header; ETags com prefixo `W/` são "fracas" (equivalência semântica, não byte a byte) e não devem ser usadas com `If-Match`.

## Cache

ETags também permitem **cache HTTP**: o cliente envia `If-None-Match: "7"` num `GET` e, se nada mudou, recebe `304 Not Modified` sem corpo, economizando banda e processamento.

O Spring tem um filtro pronto (`ShallowEtagHeaderFilter`) que calcula a ETag como hash da resposta. Ele economiza banda, mas não processamento: o servidor ainda gera a resposta inteira para calcular o hash. Para economizar também o processamento, use a versão do recurso e verifique-a antes de montar a resposta.

## 409 ou 412

A diferença entre 409 e 412: 412 é especificamente "a pré-condição que você enviou (`If-Match`) falhou"; 409 é um conflito de estado mais geral, como tentar quitar um acordo já cancelado.

Na prática, o cliente trata de forma diferente: num 412, ele sabe que precisa buscar a versão nova e tentar de novo (ou mostrar o conflito); num 409, repetir não vai adiantar enquanto o estado não mudar.

**E operações que não precisam de ETag?** Ações que dependem só do estado atual e não sobrescrevem dados do usuário (registrar um pagamento, `POST /acordos/123/quebra`) normalmente não precisam: o próprio domínio valida a transição ("só é possível quebrar um acordo ativo") e responde 409 quando ela não é permitida. O ETag é essencial em atualizações que **substituem** dados editados por uma pessoa.

**Exercício:** implemente ETag e `If-Match` na atualização de acordos usando o `@Version` da entidade. Escreva um teste com duas atualizações concorrentes partindo da mesma versão e verifique que a segunda recebe 412.

- [ ] Sei implementar ETag e `If-Match`
- [ ] Sei usar ETag também para cache com `If-None-Match`
- [ ] Sei diferenciar 409 e 412
- [ ] Sei comparar a versão enviada pelo cliente, e não só a carregada na transação
- [ ] Sei tratar `If-Match` ausente (428) ou inválido (400), em vez de deixar virar 500

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-03 — ETag and `If-Match` on creditor configuration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-03-etag-and-if-match-on-creditor-configuration.md)

**Versões verificadas em nov/2026:** Spring Boot 4.1, Hibernate 7

---

[← 8.3 Idempotência](03-idempotencia.md) · [← Índice](README.md) · [8.5 Contract-first com OpenAPI →](05-contract-first-com-openapi.md)

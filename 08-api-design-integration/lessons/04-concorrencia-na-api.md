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
                                    @RequestHeader("If-Match") String ifMatch,
                                    @RequestBody AtualizacaoAcordo req) {
    long versaoEsperada = Long.parseLong(ifMatch.replace("\"", ""));
    var acordo = servico.atualizar(id, versaoEsperada, req);   // compara com o @Version da entidade
    return ResponseEntity.ok().eTag("\"" + acordo.versao() + "\"").body(dto(acordo));
}
// Versão diferente -> exceção de concorrência -> 412 no @RestControllerAdvice
// Sem If-Match, você pode exigir o header e responder 428 Precondition Required.
```

**Um cuidado na implementação:** comparar a versão recebida com o `@Version` da entidade carregada **não basta** por si só, porque o `@Version` do Hibernate protege só contra alterações entre a leitura e a gravação **dentro** da transação. É preciso comparar explicitamente a versão que veio do cliente com a carregada (e lançar a exceção se forem diferentes), ou colocar a versão do cliente na entidade antes de salvar, para que o `UPDATE ... WHERE versao = ?` use a versão do cliente. As duas formas funcionam; a explícita é mais fácil de entender.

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

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-03 — ETag and `If-Match` on creditor configuration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-03-etag-and-if-match-on-creditor-configuration.md)

---

[← 8.3 Idempotência](03-idempotencia.md) · [← Índice](README.md) · [8.5 Contract-first com OpenAPI →](05-contract-first-com-openapi.md)

# 11.9 Cache HTTP e CDN

O cache mais barato é o que nem chega ao seu servidor. Com os headers certos, navegadores, proxies e CDNs guardam e reutilizam respostas:

| Header | Efeito |
| --- | --- |
| `Cache-Control: public, max-age=300` | Qualquer cache pode guardar por 5 minutos |
| `Cache-Control: private, max-age=60` | Só o navegador do próprio usuário pode guardar |
| `Cache-Control: no-cache` | Pode guardar, mas precisa revalidar com o servidor antes de usar |
| `Cache-Control: no-store` | Nunca guardar (dados sensíveis) |
| `ETag` + `If-None-Match` | Revalidação: o servidor responde `304 Not Modified`, sem corpo, se nada mudou |
| `stale-while-revalidate=30` | Pode servir o valor antigo por até 30 s enquanto busca o novo em segundo plano |
| `s-maxage=600` | Como `max-age`, mas só para caches **compartilhados** (CDN, proxy); o navegador usa o `max-age` |
| `immutable` | O conteúdo nunca muda enquanto fresco: o navegador nem revalida ao recarregar a página (para arquivos com hash no nome) |
| `must-revalidate` | Depois de expirada, a resposta não pode ser servida sem revalidar (nem velha, nem com a origem fora do ar) |
| `stale-if-error=300` | Se a origem falhar, pode servir o valor antigo por até 5 minutos |
| `Last-Modified` + `If-Modified-Since` | Revalidação por data, alternativa mais fraca à ETag |
| `CDN-Cache-Control: max-age=3600` | Cabeçalho (RFC 9213) lido só pela CDN, para separar o TTL dela do TTL do navegador; algumas CDNs usam variantes próprias, como `Surrogate-Control` |

```java
@GetMapping("/tabelas-juros/{credor}")
ResponseEntity<TabelaJuros> tabela(@PathVariable String credor) {
    var tabela = servico.tabela(credor);
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
        .eTag(tabela.versao())
        .body(tabela);
}
// Para recursos com ETag, o ShallowEtagHeaderFilter do Spring pode calcular a ETag pelo corpo
```

Cuidado com o `ShallowEtagHeaderFilter`: ele **ainda executa o handler e serializa o corpo** para calcular o hash; só depois compara com o `If-None-Match` e responde `304`. Ele economiza banda, não CPU nem banco. Para economizar também o trabalho do servidor, calcule a ETag a partir de algo barato (uma coluna de versão, como no exemplo com `tabela.versao()`) e responda `304` antes de buscar os dados completos (`WebRequest.checkNotModified(...)`).

Quando a resposta não traz `Cache-Control`, os caches podem aplicar **cache heurístico**: se há `Last-Modified`, eles guardam a resposta por uma fração do tempo desde a última modificação (a RFC 9111 sugere 10%) sem ninguém ter pedido. Por isso, sempre declare a política explicitamente, mesmo que seja `no-store`.

**CDNs** (CloudFront, Cloudflare, Fastly) servem conteúdo estático e respostas de API públicas a partir de servidores próximos do usuário, reduzindo latência e carga na origem. Defina corretamente o que entra na chave de cache (URL, query, alguns headers) e como invalidar quando necessário.

**`no-cache` não significa "não cachear".** Significa "guarde, mas sempre confirme com o servidor antes de usar", o que, com ETag, economiza banda (o `304` não tem corpo). Para "não guardar nunca", o certo é `no-store`. Essa confusão é uma das causas mais comuns de dados sensíveis cacheados.

**Invalidar numa CDN** costuma ser mais lento e menos previsível que invalidar um cache local, e às vezes é cobrado (a invalidação precisa chegar a centenas de servidores). O tempo varia muito por provedor, de segundos a minutos, então consulte a documentação do seu. Por isso, Para arquivos estáticos (JavaScript, CSS, imagens), a prática é colocar a versão ou um hash no nome do arquivo (`app.3f9a1c.js`) e usar um `max-age` longo com `immutable`: um arquivo novo tem uma URL nova, e nada precisa ser invalidado. Para respostas de API, prefira `max-age` curto com `stale-while-revalidate`.

Dados pessoais e financeiros (o extrato de um devedor, por exemplo) devem usar `private` ou `no-store`. Um erro de configuração que cacheia uma resposta personalizada como `public` numa CDN pode mostrar os dados de uma pessoa para outra: é um incidente de segurança e de proteção de dados.

Um detalhe que causa incidentes: o `Vary`. Se uma resposta muda conforme um header (o idioma em `Accept-Language`, ou o token em `Authorization`), o cache precisa saber disso pelo header `Vary`; senão, guarda a resposta de um usuário e a entrega a outro. Para respostas autenticadas, a regra segura é simples: `private` ou `no-store`, sempre. Muitas CDNs, por padrão, não cacheiam respostas com `Authorization` ou `Set-Cookie`; a própria RFC 9111 (seção 3.5) proíbe um cache compartilhado de reutilizar uma resposta a uma requisição com `Authorization`, a menos que a resposta traga `public`, `s-maxage` ou `must-revalidate`. Ou seja, um `public` descuidado numa resposta autenticada é exatamente o que libera o vazamento. Não dependa do padrão da CDN: deixe a intenção explícita no header.

**Exercício:** configure `Cache-Control` e ETag nos endpoints públicos do projeto integrador (tabelas de juros, informações de credores) e `no-store` nos endpoints com dados de devedores. Use as ferramentas do navegador para verificar respostas `304` e o uso do cache.

- [ ] Sei configurar `Cache-Control` e ETag corretamente
- [ ] Sei o papel de uma CDN e da chave de cache
- [ ] Sei o que nunca deve ser cacheado em caches compartilhados
- [ ] Sei a diferença entre `no-cache` e `no-store`
- [ ] Sei usar nomes de arquivo versionados para evitar invalidação de CDN
- [ ] Conheço `s-maxage`, `immutable`, `stale-if-error` e `CDN-Cache-Control`
- [ ] Sei que o `ShallowEtagHeaderFilter` economiza banda, mas não o trabalho do servidor

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-26 — HTTP caching rules](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-26-http-caching-rules.md)

**Versões verificadas em nov/2026:** Java 25, Spring Framework 7.1, RFC 9111 e RFC 9213

---

[← 11.8 Spring Cache](08-spring-cache.md) · [← Índice](README.md)

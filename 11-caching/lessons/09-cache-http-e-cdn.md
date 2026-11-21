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

**CDNs** (CloudFront, Cloudflare, Fastly) servem conteúdo estático e respostas de API públicas a partir de servidores próximos do usuário, reduzindo latência e carga na origem. Defina corretamente o que entra na chave de cache (URL, query, alguns headers) e como invalidar quando necessário.

**`no-cache` não significa "não cachear".** Significa "guarde, mas sempre confirme com o servidor antes de usar", o que, com ETag, economiza banda (o `304` não tem corpo). Para "não guardar nunca", o certo é `no-store`. Essa confusão é uma das causas mais comuns de dados sensíveis cacheados.

**Invalidar numa CDN** é lento e às vezes cobrado (a invalidação precisa chegar a centenas de servidores). Por isso, para arquivos estáticos (JavaScript, CSS, imagens), a prática é colocar a versão ou um hash no nome do arquivo (`app.3f9a1c.js`) e usar um `max-age` longo: um arquivo novo tem uma URL nova, e nada precisa ser invalidado. Para respostas de API, prefira `max-age` curto com `stale-while-revalidate`.

Dados pessoais e financeiros (o extrato de um devedor, por exemplo) devem usar `private` ou `no-store`. Um erro de configuração que cacheia uma resposta personalizada como `public` numa CDN pode mostrar os dados de uma pessoa para outra: é um incidente de segurança e de proteção de dados.

Um detalhe que causa incidentes: o `Vary`. Se uma resposta muda conforme um header (o idioma em `Accept-Language`, ou o token em `Authorization`), o cache precisa saber disso pelo header `Vary`; senão, guarda a resposta de um usuário e a entrega a outro. Para respostas autenticadas, a regra segura é simples: `private` ou `no-store`, sempre. Muitas CDNs, por padrão, não cacheiam respostas com `Authorization` ou `Set-Cookie`, mas não dependa disso: deixe a intenção explícita no header.

**Exercício:** configure `Cache-Control` e ETag nos endpoints públicos do projeto integrador (tabelas de juros, informações de credores) e `no-store` nos endpoints com dados de devedores. Use as ferramentas do navegador para verificar respostas `304` e o uso do cache.

- [ ] Sei configurar `Cache-Control` e ETag corretamente
- [ ] Sei o papel de uma CDN e da chave de cache
- [ ] Sei o que nunca deve ser cacheado em caches compartilhados
- [ ] Sei a diferença entre `no-cache` e `no-store`
- [ ] Sei usar nomes de arquivo versionados para evitar invalidação de CDN

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-26 — HTTP caching rules](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-26-http-caching-rules.md)

---

[← 11.8 Spring Cache](08-spring-cache.md) · [← Índice](README.md)

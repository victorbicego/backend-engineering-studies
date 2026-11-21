# 19.2 OWASP Top 10 e API Security Top 10

A OWASP mantém listas das falhas mais comuns em aplicações web e em APIs. As que mais aparecem em backends Java:

**Controle de acesso quebrado (BOLA/IDOR)** — a falha número um em APIs. A aplicação verifica se o usuário está **logado**, mas não se o recurso pedido **pertence** a ele:

```java
// Vulnerável: qualquer devedor autenticado vê a fatura de qualquer outro, trocando o ID na URL
@GetMapping("/faturas/{id}")
FaturaDto buscar(@PathVariable Long id) {
    return dto(faturaRepo.findById(id).orElseThrow());
}

// Corrigido: a busca já filtra pelo dono
@GetMapping("/faturas/{id}")
FaturaDto buscar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
    return dto(faturaRepo.findByIdAndDevedorId(id, jwt.getSubject())
        .orElseThrow(NotFoundException::new));          // 404, para não revelar que a fatura existe
}
```

Por que é tão comum? Porque a autenticação é configurada uma vez, num lugar só (aula 6.6), e "parece" proteger tudo, enquanto a verificação do dono precisa ser feita em **cada** endpoint e em **cada** consulta. Basta um endpoint esquecido. IDs sequenciais facilitam a exploração (basta somar 1), mas trocar por UUIDs não resolve: é só mais difícil de adivinhar, não protegido. A proteção é sempre verificar o dono.

**Injeção** — SQL, JPQL, comandos do sistema ou LDAP montados por concatenação com dados do usuário:

```java
// Vulnerável
String sql = "SELECT * FROM devedor WHERE nome = '" + nome + "'";     // nome = "x' OR '1'='1"
// Seguro: sempre parâmetros
jdbc.sql("SELECT * FROM devedor WHERE nome = ?").param(nome).query(Devedor.class).list();
// Atenção: ORDER BY dinâmico não aceita parâmetro; use uma lista de colunas permitidas.
```

**O JPA protege sozinho?** Os métodos derivados (`findByNome`) e as consultas com parâmetros (`:nome`) sim. Consultas JPQL ou SQL nativo montadas com concatenação continuam vulneráveis, exatamente como o JDBC puro. E o mesmo vale para outros "interpretadores": expressões SpEL montadas com entrada do usuário, comandos do sistema operacional, consultas LDAP, e templates.

**Por que a exposição excessiva de dados é uma falha do backend?** Porque qualquer pessoa pode chamar a API diretamente, sem o front-end, e ver a resposta inteira. O que o front-end esconde não está protegido. A API deve devolver só os campos que o cliente pode ver, com DTOs de saída próprios (aula 6.7).

Outras falhas frequentes:

- **Falhas de autenticação:** tokens sem validação completa, sessões que nunca expiram, ausência de proteção contra força bruta.
- **Configuração insegura:** Actuator exposto publicamente, mensagens de erro com stack trace, CORS liberado para qualquer origem, headers de segurança ausentes.
- **SSRF (server-side request forgery):** a aplicação busca uma URL informada pelo usuário ("importar arquivo de um link", "URL do webhook") e acaba acessando serviços internos ou o endpoint de metadados da nuvem, que pode fornecer credenciais. Valide os destinos com uma lista permitida e bloqueie faixas de IP internas.
- **Componentes vulneráveis:** dependências com falhas conhecidas (o Log4Shell, em 2021, foi o exemplo mais grave).
- **Exposição excessiva de dados:** a API devolve a entidade inteira, com campos que o cliente não deveria ver, confiando que o front-end vai esconder.
- **Atribuição em massa:** o cliente envia campos que não deveria poder alterar (`"status": "PAGO"`) e eles são copiados para a entidade. Use DTOs de entrada específicos.
- **Falta de limites:** sem rate limiting, sem limite de tamanho de página ou de upload, permitindo abuso e negação de serviço.

**Como pegar essas falhas antes da produção?** Testes automatizados de autorização (aula 6.6), análise estática (o SonarQube e o Semgrep detectam concatenação em SQL, por exemplo), revisão de código com um checklist de segurança para endpoints novos, e testes de intrusão periódicos por especialistas. Nenhum deles sozinho basta; juntos, cobrem bem os casos comuns.

**Exercício:** revise os endpoints do projeto integrador procurando cada falha da lista. Escreva testes automatizados que tentam explorar BOLA (acessar recursos de outro usuário) e atribuição em massa em todos os endpoints.

- [ ] Sei identificar BOLA/IDOR num code review
- [ ] Sei prevenir injeção, SSRF e atribuição em massa
- [ ] Conheço as principais falhas das listas da OWASP
- [ ] Sei por que trocar IDs sequenciais por UUIDs não resolve BOLA
- [ ] Sei que o JPA só protege contra injeção quando uso parâmetros

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-37 — Tests against broken object level authorization](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-37-tests-against-broken-object-level-authorization.md)

---

[← 19.1 Princípios](01-principios.md) · [← Índice](README.md) · [19.3 OAuth2 e OpenID Connect →](03-oauth2-e-openid-connect.md)

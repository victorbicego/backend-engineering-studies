# 19.2 OWASP Top 10 e API Security Top 10

A OWASP mantém duas listas das falhas mais comuns: o **OWASP Top 10** (aplicações web em geral) e o **OWASP API Security Top 10** (APIs). Elas têm ano de edição, e quem cita os nomes antigos em entrevista denuncia material desatualizado. As edições atuais são **Top 10:2025** e **API Security Top 10:2023** (confira sempre em owasp.org se saiu uma nova).

| OWASP Top 10:2025 | Onde aparece num backend de cobrança |
| --- | --- |
| A01 Broken Access Control | Devedor lendo a fatura de outro (BOLA); operador chamando endpoint de admin. Na edição 2025, o SSRF foi incorporado a esta categoria |
| A02 Security Misconfiguration | Actuator público, stack trace na resposta, CORS aberto, bucket público |
| A03 Software Supply Chain Failures | Dependência ou action comprometida, pipeline sem controle (aula 19.8) |
| A04 Cryptographic Failures | CPF/IBAN sem criptografia, TLS fraco, hash de senha inadequado (aula 19.7) |
| A05 Injection | SQL, JPQL, SpEL ou comando montado por concatenação |
| A06 Insecure Design | Fluxo sem limite por desenho (ex.: simular acordos à vontade); se corrige na modelagem de ameaças (aula 19.9) |
| A07 Authentication Failures | Token mal validado, sessão que não expira, sem proteção contra força bruta (aulas 19.3 e 19.4) |
| A08 Software or Data Integrity Failures | Webhook do provedor de pagamento aceito sem verificar a assinatura; deserialização insegura; artefato sem verificação (aula 18.10) |
| A09 Security Logging and Alerting Failures | Acesso negado repetido que ninguém vê; log sem trilha de quem consultou dados pessoais (aula 19.10) |
| A10 Mishandling of Exceptional Conditions | Erro na checagem de permissão que libera o acesso, exceção engolida, falha parcial que deixa o dado inconsistente |

| OWASP API Security Top 10:2023 | Exemplo |
| --- | --- |
| API1 Broken Object Level Authorization (BOLA) | `GET /faturas/123` de outro devedor |
| API2 Broken Authentication | Token sem validação de assinatura, audiência ou expiração |
| API3 Broken Object Property Level Authorization (BOPLA) | Junta a antiga "exposição excessiva de dados" e a "atribuição em massa": ler ou alterar **campos** que o chamador não deveria |
| API4 Unrestricted Resource Consumption | Sem rate limit, página de tamanho ilimitado, upload sem teto, custo por chamada de SMS/e-mail |
| API5 Broken Function Level Authorization (BFLA) | Operador comum chamando `POST /acordos/{id}/desconto-especial`, que deveria ser só do gerente |
| API6 Unrestricted Access to Sensitive Business Flows | Automatizar simulação e criação de acordos para descobrir o desconto máximo |
| API7 Server Side Request Forgery (SSRF) | "URL do webhook" que o servidor chama sem validar |
| API8 Security Misconfiguration | Igual à A02, no contexto de APIs |
| API9 Improper Inventory Management | `/v1` antiga, esquecida, sem as correções da `/v2`; endpoint de debug em produção |
| API10 Unsafe Consumption of APIs | Confiar na resposta do provedor de pagamento ou de um bureau de crédito como se fosse entrada validada |

Daqui para a frente, as falhas que mais aparecem em revisões de código Java, uma a uma.

**BOLA/IDOR (A01; API1), a falha número um em APIs.** A aplicação verifica se o usuário está **logado**, mas não se o recurso pedido **pertence** a ele:

```java
// Vulnerável: qualquer devedor autenticado vê a fatura de qualquer outro, trocando o ID na URL
@GetMapping("/faturas/{id}")
FaturaDto buscar(@PathVariable Long id) {
    return dto(faturaRepo.findById(id).orElseThrow());
}

// Corrigido: a busca já filtra pelo dono (aqui, o sub do token é o UUID do devedor)
@GetMapping("/faturas/{id}")
FaturaDto buscar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
    var devedorId = UUID.fromString(jwt.getSubject());
    return dto(faturaRepo.findByIdAndDevedorId(id, devedorId)
        .orElseThrow(NotFoundException::new));          // 404, para não revelar que a fatura existe
}
```

Por que é tão comum? Porque a autenticação é configurada uma vez, num lugar só (aula 6.6), e "parece" proteger tudo, enquanto a verificação do dono precisa ser feita em **cada** endpoint e em **cada** consulta. Basta um endpoint esquecido. IDs sequenciais facilitam a exploração (basta somar 1), mas trocar por UUIDs não resolve: é só mais difícil de adivinhar, não protegido. A proteção é sempre verificar o dono.

**BOPLA (API3): exposição excessiva e atribuição em massa.** É o mesmo erro, no nível do **campo**: o usuário pode acessar o objeto, mas não todas as suas propriedades.

- *Exposição excessiva:* a API devolve a entidade inteira (com `scoreInterno`, `observacaoDoOperador`), confiando que o front-end vai esconder. Mas qualquer pessoa pode chamar a API sem o front-end e ver a resposta inteira. Use DTOs de saída próprios (aula 6.7).
- *Atribuição em massa (mass assignment):* o cliente envia campos que não deveria poder alterar (`"status": "PAGO"`) e o framework os copia para a entidade. Use DTOs de entrada específicos, só com o que o chamador pode definir:

```java
// Vulnerável: o JSON é ligado direto à entidade; "status" e "valorDevido" vêm de quem chama
@PatchMapping("/devedores/{id}")
Devedor atualizar(@PathVariable Long id, @RequestBody Devedor corpo) { ... }

// Seguro: o contrato só tem o que o devedor pode mudar; o resto não existe para o binding
record AtualizarContato(String email, String telefone) {}
@PatchMapping("/devedores/{id}/contato")
void atualizar(@PathVariable UUID id, @RequestBody @Valid AtualizarContato corpo) { ... }
```

**BFLA (API5): a função, e não o objeto.** BOLA é "essa fatura não é sua"; BFLA é "essa operação não é para o seu papel". O operador comum que descobre o endpoint de desconto especial do gerente (basta ver o path no front-end ou na documentação do OpenAPI) e o chama diretamente. A proteção é autorizar por papel/escopo em cada operação, de forma explícita, com negação por padrão (aula 6.6):

```java
@PreAuthorize("hasAuthority('SCOPE_acordos:desconto-especial')")   // requer @EnableMethodSecurity
@PostMapping("/acordos/{id}/desconto-especial")
void aplicarDescontoEspecial(@PathVariable UUID id, @RequestBody @Valid DescontoEspecial corpo) { ... }
```

Teste os dois juntos: um token válido de um perfil sem permissão deve receber 403 (BFLA), e um token válido de outro devedor deve receber 404 (BOLA).

**Fluxos de negócio sensíveis (API6, e A06).** Não é um bug de código: o endpoint funciona exatamente como foi desenhado, mas o desenho permite abuso em escala. Num sistema de cobrança, é o devedor (ou um script) que simula milhares de acordos para descobrir a combinação com o maior desconto, ou cria e cancela acordos para travar a cobrança. As defesas são de negócio e de desenho: limites por devedor e por período, regras de elegibilidade, detecção de comportamento anormal, e envolver o produto na modelagem de ameaças (aula 19.9).

**Injeção (A05)** — SQL, JPQL, comandos do sistema ou LDAP montados por concatenação com dados do usuário:

```java
// Vulnerável
String sql = "SELECT * FROM devedor WHERE nome = '" + nome + "'";     // nome = "x' OR '1'='1"
// Seguro: sempre parâmetros
jdbc.sql("SELECT * FROM devedor WHERE nome = ?").param(nome).query(Devedor.class).list();
// Atenção: ORDER BY dinâmico não aceita parâmetro; use uma lista de colunas permitidas.
```

**O JPA protege sozinho?** Os métodos derivados (`findByNome`) e as consultas com parâmetros (`:nome`) sim. Consultas JPQL ou SQL nativo montadas com concatenação continuam vulneráveis, exatamente como o JDBC puro. E o mesmo vale para outros "interpretadores": expressões SpEL montadas com entrada do usuário, comandos do sistema operacional, consultas LDAP, e templates.

**SSRF (API7; incorporado ao A01 na edição 2025).** A aplicação busca uma URL informada pelo usuário ("importar arquivo de um link", "URL do webhook") e acaba acessando serviços internos ou o endpoint de metadados da nuvem, que pode fornecer credenciais. Valide os destinos com uma lista permitida e bloqueie faixas de IP internas.

**Consumo inseguro de APIs (API10) e integridade (A08).** O provedor de pagamento é um terceiro, e o que ele envia é entrada não confiável como qualquer outra: valide o formato e os valores da resposta, defina timeouts, e **verifique a assinatura dos webhooks** (e rejeite reenvios antigos) antes de agir sobre eles; sem isso, qualquer pessoa que descubra a URL pode "confirmar" um pagamento que nunca aconteceu.

**Tratamento de condições excepcionais (A10).** Erros mal tratados viram falha de segurança: uma exceção na checagem de permissão que acaba liberando o acesso, um `catch` que engole a falha e segue em frente, uma mensagem de erro que vaza detalhes internos, uma operação que falha pela metade e deixa dados inconsistentes. A regra é a da aula 19.1: negar por padrão, e distinguir "negado" de "indisponível".

**Configuração, inventário e componentes (A02, A03; API8, API9).** Actuator exposto publicamente, stack trace na resposta, CORS liberado para qualquer origem, headers de segurança ausentes, versões antigas da API esquecidas no ar e dependências com falhas conhecidas (o Log4Shell, em 2021, foi o exemplo mais grave). Manter um inventário de APIs e versões e uma política de desligamento de versões antigas (aula 8.4) faz parte da segurança.

**Limites (API4).** Sem rate limiting, sem limite de tamanho de página ou de upload, a API fica aberta a abuso e negação de serviço, e a um custo de nuvem ou de SMS sem teto (aula 8.9).

**E o que não aparece com esses nomes?** Classes clássicas que também caem em revisões de código Java: **CSRF** (relevante quando há cookie de sessão; com token no header `Authorization`, o risco é menor), **XSS** (escape na saída e `Content-Security-Policy` quando o backend devolve HTML), **CORS** (liberar só as origens necessárias, nunca `*` com credenciais) e **deserialização insegura** (não desserialize dados não confiáveis com a serialização nativa do Java; prefira JSON com tipos explícitos). Na lista 2025, CSRF e CORS aparecem dentro de A01.

**Como pegar essas falhas antes da produção?** Testes automatizados de autorização (aula 6.6), análise estática (o SonarQube e o Semgrep detectam concatenação em SQL, por exemplo), revisão de código com um checklist de segurança para endpoints novos, e testes de intrusão periódicos por especialistas. Nenhum deles sozinho basta; juntos, cobrem bem os casos comuns.

**Exercício:** revise os endpoints do projeto integrador procurando cada falha da lista. Escreva testes automatizados que tentam explorar BOLA (acessar recursos de outro usuário), BFLA (chamar uma operação de gerente com um token de operador) e atribuição em massa (enviar `status` e outros campos que não deveriam ser aceitos) em todos os endpoints.

- [ ] Conheço as duas listas (OWASP Top 10:2025 e API Security Top 10:2023) e sei citar suas edições
- [ ] Sei identificar BOLA/IDOR e BFLA num code review
- [ ] Sei prevenir injeção, SSRF, atribuição em massa e webhook sem assinatura
- [ ] Sei explicar o risco de fluxos de negócio abusados (API6) e o de exceções mal tratadas (A10)
- [ ] Sei por que trocar IDs sequenciais por UUIDs não resolve BOLA
- [ ] Sei que o JPA só protege contra injeção quando uso parâmetros

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-37 — Tests against broken object level authorization](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-37-tests-against-broken-object-level-authorization.md)

**Versões verificadas em nov/2026:** OWASP Top 10:2025, OWASP API Security Top 10:2023, Spring Security 7.0.

---

[← 19.1 Princípios](01-principios.md) · [← Índice](README.md) · [19.3 OAuth2 e OpenID Connect →](03-oauth2-e-openid-connect.md)

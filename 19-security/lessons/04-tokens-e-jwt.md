# 19.4 Tokens e JWT

Um **JWT** tem três partes separadas por pontos, codificadas em base64url: cabeçalho (algoritmo e ID da chave), conteúdo (as **claims**: quem é, para quem foi emitido, quando expira, escopos) e assinatura.

```json
{
  "iss": "https://auth.empresa.de/realms/cobranca",
  "sub": "devedor-42",
  "aud": "api-cobranca",
  "exp": 1759846091,
  "iat": 1759845791,
  "scope": "faturas:read acordos:write"
}
```

O JWT é **assinado, não criptografado**: qualquer pessoa que tenha o token consegue ler o conteúdo (basta decodificar o base64). Por isso, **nunca coloque dados sensíveis num JWT**. A assinatura apenas garante que ele não foi alterado e que foi emitido por quem tem a chave privada.

A validação correta verifica, sempre:

1. A **assinatura**, com a chave pública obtida do endpoint JWKS do emissor (e o algoritmo esperado; nunca aceitar `alg: none`).
2. O **emissor** (`iss`): o token veio do servidor de autorização esperado?
3. A **audiência** (`aud`): o token foi emitido para a **sua** API? Sem essa verificação, um token emitido para outro serviço seria aceito.
4. A **expiração** (`exp`) e, se existir, o `nbf` (não válido antes de).

O resource server do Spring Security faz os itens 1, 2 e 4 automaticamente a partir do `issuer-uri`; a audiência precisa ser configurada:

```yaml
spring.security.oauth2.resourceserver.jwt:
  issuer-uri: https://auth.empresa.de/realms/cobranca
  audiences: api-cobranca
```

JWTs são **autocontidos** e não podem ser revogados facilmente antes de expirar (a API não consulta ninguém para validá-los). Por isso, use **access tokens de vida curta** (5 a 15 minutos) e **refresh tokens** (de vida mais longa, guardados com mais cuidado e revogáveis) para obter novos. Quando a revogação imediata é essencial, use tokens opacos validados por introspecção, ao custo de uma chamada a cada requisição.

**Por que nunca aceitar `alg: none` nem deixar o token escolher o algoritmo?** Um ataque clássico: o atacante altera o cabeçalho para `none` (sem assinatura), ou troca um algoritmo assimétrico por um simétrico usando a chave pública como segredo. Bibliotecas mal configuradas aceitavam. A validação deve fixar o algoritmo esperado, independentemente do que o token diz. O Spring Security, configurado pelo `issuer-uri`, faz isso corretamente.

**E o relógio?** A validação de `exp` depende do relógio do servidor. Com relógios levemente diferentes entre o emissor e a API (aula 10.7), um token recém-emitido pode parecer "ainda não válido". As bibliotecas aceitam uma pequena tolerância (por padrão, 60 segundos no Spring Security); não a aumente muito, porque ela estende a vida de todos os tokens.

Em aplicações web, guardar tokens no `localStorage` do navegador os expõe a qualquer script injetado (XSS). O padrão mais seguro é o **backend for frontend (BFF)**: os tokens ficam no servidor, e o navegador recebe apenas um cookie de sessão `HttpOnly`, `Secure` e `SameSite`.

**Exercício:** gere tokens no Keycloak para duas audiências diferentes e verifique que a API do projeto integrador rejeita o token da audiência errada, um token expirado e um token com a assinatura alterada. Decodifique um token em jwt.io e veja que todo o conteúdo é legível.

- [ ] Sei os quatro itens de validação de um JWT
- [ ] Sei por que JWT não deve carregar dados sensíveis
- [ ] Sei lidar com a revogação de tokens e onde guardá-los no navegador
- [ ] Sei por que o algoritmo de assinatura deve ser fixado pelo servidor

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-38 — Keycloak realm as code with roles and audiences](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-38-keycloak-realm-as-code-with-roles-and-audiences.md)

---

[← 19.3 OAuth2 e OpenID Connect](03-oauth2-e-openid-connect.md) · [← Índice](README.md) · [19.5 Comunicação entre serviços →](05-comunicacao-entre-servicos.md)

# 19.3 OAuth2 e OpenID Connect

**OAuth2** é um protocolo de **autorização**: permite que uma aplicação obtenha um token para acessar recursos, em nome de um usuário ou em nome de si mesma, sem nunca ver a senha do usuário. **OpenID Connect** (OIDC) adiciona **autenticação** por cima: um **ID token** que diz quem é o usuário.

Os participantes: o **servidor de autorização** (Keycloak, Microsoft Entra ID, Auth0, Okta), que autentica e emite tokens; o **cliente** (o app, o front-end, outro serviço), que pede os tokens; e o **resource server** (a sua API), que valida os tokens e serve os dados.

Os fluxos que importam:

**Authorization code com PKCE** — para aplicações com um usuário (web, mobile):

```text
1. O app gera um segredo aleatório (code_verifier) e o seu hash (code_challenge).
2. O app redireciona o usuário ao servidor de autorização, enviando o code_challenge.
3. O usuário faz login lá (com MFA); o app nunca vê a senha.
4. O servidor redireciona de volta ao app com um código de uso único.
5. O app troca o código, junto com o code_verifier original, por tokens.
   O servidor confere que o verifier corresponde ao challenge: um código interceptado não serve para ninguém.
6. O app chama a API com o access token no header: Authorization: Bearer <access_token>
```

**Client credentials** — serviço para serviço, sem usuário: o serviço se autentica com as suas próprias credenciais e recebe um token com os escopos dele.

Fluxos antigos, como **implicit** e **password** (o app recebe a senha do usuário), estão desaconselhados. O Spring Security 7 removeu o suporte ao *password grant*.

## OAuth 2.1 e o RFC 9700: o que mudou

O OAuth 2.0 é de 2012, e a prática segura evoluiu muito desde então. Duas referências resumem o estado atual:

- O **RFC 9700** (*OAuth 2.0 Security Best Current Practice*, janeiro de 2025) é a base normativa de segurança hoje.
- O **OAuth 2.1** consolida o 2.0 com essas boas práticas num documento só. Em novembro de 2026, ele ainda é um *Internet-Draft* no IETF, mas o que ele exige já é o que os servidores de autorização modernos fazem.

| Regra | Por quê |
|---|---|
| PKCE obrigatório no authorization code, para todos os clientes | impede a troca de um código interceptado |
| Implicit e password removidos | tokens na URL do navegador; aplicação recebendo senhas |
| Comparação **exata** do redirect URI registrado | coringas e prefixos permitiam redirecionar o código para um atacante |
| Refresh tokens de clientes públicos rotacionados a cada uso (ou vinculados ao remetente) | um refresh token roubado deixa de valer quando o legítimo é usado de novo, e o reuso é detectado |
| Access token nunca na URL (query string) | URLs vão parar em logs, histórico e cabeçalho `Referer` |

Outros pontos que aparecem em entrevistas e revisões de segurança:

- **`state` e `nonce`:** o `state` protege o redirecionamento contra CSRF (o cliente confere que a resposta corresponde a um pedido que ele fez); o `nonce` vai para dentro do ID token e impede que um ID token antigo seja reaproveitado.
- **Validar o ID token no cliente:** assinatura, `iss` (o emissor esperado), `aud` igual ao `client_id`, `exp` e o `nonce`. Bibliotecas como o Spring Security fazem isso, mas é preciso saber o que está sendo verificado.
- **Descoberta:** o servidor publica a sua configuração em `/.well-known/openid-configuration` (endpoints, chaves, algoritmos suportados), e os clientes se configuram a partir dela.
- **Tokens vinculados ao remetente:** um access token comum (*bearer*) funciona para quem o tiver. Com **DPoP** (RFC 9449) ou **mTLS** (RFC 8705), o token só funciona junto com uma chave que só o cliente legítimo possui, o que torna inútil um token vazado.
- **Autenticação do cliente confidencial:** em vez de um `client_secret` compartilhado, o cliente pode assinar uma asserção com a sua chave privada (`private_key_jwt`).
- **Device flow:** para dispositivos sem navegador (uma TV, uma CLI), o usuário confirma num outro aparelho.
- **FAPI:** no setor financeiro europeu (Open Banking, PSD2), muitas integrações exigem o perfil **FAPI 2.0**, que torna obrigatórias várias dessas práticas (PAR, tokens vinculados ao remetente, `private_key_jwt`).

**Por que o PKCE?** Em aplicações públicas (um app mobile ou uma aplicação no navegador), não há como guardar um segredo do cliente: qualquer um pode extrair o código do app. Sem um segredo, um código de autorização interceptado (por outro app registrado com o mesmo esquema de URL, por exemplo) poderia ser trocado por tokens. O PKCE amarra o código a um segredo gerado na hora, que só o app que iniciou o fluxo conhece. Hoje ele é recomendado para todos os clientes, inclusive os confidenciais.

**Por que o app nunca deve ver a senha?** Porque assim só o servidor de autorização precisa ser confiável e seguro para lidar com senhas, MFA, bloqueio contra força bruta e recuperação de conta. Cada aplicação que recebe senhas é mais um lugar de onde elas podem vazar.

**Escopos** limitam de forma geral o que um token permite (`faturas:read`, `acordos:write`). **Permissões de negócio** finas ("este operador pode ver as dívidas desta carteira de credores"; "este devedor só vê as próprias faturas") ficam na aplicação, com base na identidade e nos atributos do token, e nos dados.

**OAuth2 não é autenticação?** Por si só, não: um access token diz o que o portador pode fazer, não necessariamente quem ele é, e não foi feito para ser lido pelo cliente. É por isso que o OIDC acrescenta o ID token, destinado ao cliente, com a identidade do usuário. Usar o access token como prova de identidade no cliente é um erro comum.

**Exercício:** suba o Keycloak em container, crie um realm com um cliente público (para um front-end, com PKCE), um cliente confidencial (para serviço a serviço) e usuários com papéis diferentes. Faça o fluxo authorization code com PKCE passo a passo com o curl, inspecionando cada redirecionamento e os tokens recebidos.

- [ ] Sei explicar o fluxo authorization code com PKCE passo a passo
- [ ] Sei quando usar client credentials
- [ ] Sei a diferença entre escopos e permissões de negócio
- [ ] Sei por que o PKCE é necessário em aplicações públicas
- [ ] Sei por que o access token não é prova de identidade para o cliente
- [ ] Sei o que o RFC 9700 e o OAuth 2.1 tornaram obrigatório e por quê
- [ ] Sei para que servem `state`, `nonce`, DPoP e `private_key_jwt`

**Versões verificadas em nov/2026:** RFC 9700 (jan/2025), OAuth 2.1 (Internet-Draft), Spring Security 7, Keycloak 26, FAPI 2.0

---

[← 19.2 OWASP Top 10 e API Security Top 10](02-owasp-top-10-e-api-security-top-10.md) · [← Índice](README.md) · [19.4 Tokens e JWT →](04-tokens-e-jwt.md)

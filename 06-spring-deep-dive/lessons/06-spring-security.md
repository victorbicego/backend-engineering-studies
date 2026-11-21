# 6.6 Spring Security

O Spring Security tem fama de difícil porque faz muita coisa sozinho. Entendendo a cadeia de filtros e a diferença entre autenticação e autorização, quase todo o resto vira configuração.

## A cadeia de filtros

Toda requisição passa por uma **cadeia de filtros** antes de chegar ao controller. Cada filtro cuida de uma coisa: CORS, CSRF, extrair e validar o token, guardar a autenticação no `SecurityContext`, verificar autorização, traduzir exceções de segurança em 401 ou 403. A configuração moderna é feita por um bean `SecurityFilterChain`:

```java
@Bean
SecurityFilterChain api(HttpSecurity http) throws Exception {
    return http
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/actuator/health/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/faturas/**").hasAuthority("SCOPE_faturas:read")
            .requestMatchers(HttpMethod.POST, "/acordos/**").hasAuthority("SCOPE_acordos:write")
            .anyRequest().authenticated())
        .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))   // valida JWT pelo issuer configurado
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(csrf -> csrf.disable())          // ok para API stateless com token no header; nunca com cookies de sessão
        .build();
}
// application.yml: spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.empresa.de/realms/cobranca
```

Pontos importantes:

- As regras são avaliadas **na ordem**, e a primeira que casa vence. Coloque as mais específicas primeiro e termine sempre com `anyRequest().authenticated()` (ou `denyAll()`), para que um endpoint novo nasça protegido.
- O `SecurityContext` é guardado por thread (um `ThreadLocal`). Ao passar trabalho para outra thread (`@Async`, um executor próprio), a autenticação não vai junto, a menos que você use os wrappers do Spring Security (`DelegatingSecurityContextExecutor`).
- Você pode ter várias `SecurityFilterChain`, cada uma com um `securityMatcher` (por exemplo, uma para `/api/**` com JWT e outra para a porta do Actuator).

**Como o JWT é validado?** Com o `issuer-uri`, o Spring Security baixa a configuração do servidor de identidade (o Keycloak, por exemplo), incluindo as chaves públicas (JWKS), e valida a assinatura, a expiração e o emissor de cada token localmente, sem chamar o servidor a cada requisição. As chaves são guardadas em cache e renovadas quando o servidor as troca. Valide também a **audiência** (`aud`), para não aceitar tokens emitidos para outro serviço (tópico 19).

**401 ou 403?** 401 significa "não sei quem você é" (sem token, token inválido ou expirado); 403 significa "sei quem você é, mas você não pode fazer isso".

## Autenticação e autorização

**Autenticação** responde "quem é você?"; **autorização** responde "o que você pode fazer?". Escopos do token controlam o acesso grosso ("pode ler faturas"); regras de negócio finas ("este usuário pode ver **esta** fatura?") ficam em **method security**:

```java
@EnableMethodSecurity
@Configuration class SegurancaConfig {}

@Service
class FaturaService {
    @PreAuthorize("@permissoes.podeVerFatura(authentication, #id)")
    public Fatura buscar(Long id) { ... }
}
```

O `@PreAuthorize` funciona via proxy (aula 6.2), então chamadas internas não são verificadas. Outra opção, muitas vezes mais clara, é fazer a verificação explicitamente no caso de uso, ou filtrar já na consulta (`where f.devedorId = :usuarioAtual`), o que também evita revelar que o recurso existe: para um recurso de outro dono, prefira devolver 404 em vez de 403.

Esquecer a verificação por dono do recurso é a vulnerabilidade mais comum em APIs (tópico 19). Teste a segurança com `@WithMockUser` ou com `jwt()` do `spring-security-test`, cobrindo os casos negativos: sem token, token de outro usuário, escopo errado.

```java
@Test
void devedor_nao_ve_fatura_de_outro_devedor() {
    assertThat(mvc.get().uri("/faturas/{id}", faturaDeOutro)
            .with(jwt().jwt(j -> j.subject("devedor-1")).authorities(new SimpleGrantedAuthority("SCOPE_faturas:read"))))
        .hasStatus(HttpStatus.NOT_FOUND);
}
```

## Papéis do Keycloak

Por padrão, o resource server transforma os **escopos** do token (`scope`) em autoridades com prefixo `SCOPE_`. Papéis do Keycloak ficam em outra claim (`realm_access.roles`) e precisam de um `JwtAuthenticationConverter` próprio para virar autoridades. Esse é um dos pontos que mais confundem na primeira integração.

**Exercício:** proteja os endpoints do projeto integrador com um resource server JWT (use o Keycloak em container) e implemente a verificação "o devedor só vê as próprias faturas". Escreva testes para 401, 403 e acesso a fatura de outro devedor.

- [ ] Sei explicar a cadeia de filtros
- [ ] Sei configurar um resource server JWT
- [ ] Sei aplicar autorização por dono do recurso e testá-la
- [ ] Sei a diferença entre 401 e 403, e quando responder 404
- [ ] Sei converter papéis do Keycloak em autoridades

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-33 — API secured with JWT (first version)](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-33-api-secured-with-jwt-first-version.md)

---

[← 6.5 Spring Data JPA e Hibernate](05-spring-data-jpa-e-hibernate.md) · [← Índice](README.md) · [6.7 Camada web →](07-camada-web.md)

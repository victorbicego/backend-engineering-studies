# 31.3 O contexto do tenant

Toda requisição, mensagem e job precisa carregar, de forma confiável, a informação de **qual tenant** está sendo atendido. Três regras:

1. **A origem precisa ser confiável:** o tenant vem do token de autenticação (uma claim colocada pelo servidor de autorização), nunca de um parâmetro ou header que o cliente pode alterar livremente. Se vier do subdomínio (`credor-x.cobranca.de`), confira que o usuário autenticado pertence a ele.
2. **Propagação em todo lugar:** threads, chamadas a outros serviços, mensagens no Kafka (num header), jobs agendados, logs (no MDC, tópico 17) e métricas.
3. **Falhar fechado:** código que precisa de um tenant e não encontra um deve **falhar**, nunca usar um padrão ou "todos".

```java
public record TenantId(String valor) {
    public TenantId { Objects.requireNonNull(valor); }
}

public final class TenantAtual {
    public static final ScopedValue<TenantId> TENANT = ScopedValue.newInstance();   // tópico 3

    public static TenantId obrigatorio() {
        if (!TENANT.isBound()) throw new IllegalStateException("operação sem tenant no contexto");
        return TENANT.get();
    }
}

// Filtro HTTP: registrado depois da autenticação do Spring Security
class FiltroDeTenant extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwt)) { chain.doFilter(req, res); return; }   // rotas públicas
        var claim = jwt.getToken().getClaimAsString("tenant_id");                            // do token assinado
        if (claim == null || claim.isBlank()) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "token sem tenant");             // falha fechada: 403, e não um 500
            return;
        }
        var tenant = new TenantId(claim);
        try (var ignored = MDC.putCloseable("tenant", tenant.valor())) {
            ScopedValue.where(TenantAtual.TENANT, tenant).call(() -> { chain.doFilter(req, res); return null; });
        } catch (ServletException | IOException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
```

Em mensagens, o produtor coloca o tenant num header, e o consumidor reconstrói o contexto antes de processar:

```java
// Produtor
var registro = new ProducerRecord<String, Object>("eventos-pagamento", chave, evento);
registro.headers().add("tenant-id", TenantAtual.obrigatorio().valor().getBytes(StandardCharsets.UTF_8));
kafkaTemplate.send(registro);

// Consumidor: por padrão o header chega como byte[] (o mapeador só converte para String se configurado)
@KafkaListener(topics = "eventos-pagamento")
void on(PagamentoRegistrado evento, @Header("tenant-id") byte[] header) {
    var tenant = new TenantId(new String(header, StandardCharsets.UTF_8));
    ScopedValue.where(TenantAtual.TENANT, tenant).run(() -> processador.processar(evento));
}
```

Atenção: diferente do token HTTP, o header do Kafka **não é autenticado**: qualquer produtor com acesso ao tópico pode escrever o tenant que quiser. Trate o barramento como zona confiável: ACLs por tópico e por produtor (só serviços do sistema escrevem), e, se o risco justificar, assine o evento ou valide no consumidor que o tenant existe e está ativo.

Jobs agendados que trabalham para vários tenants percorrem a lista de tenants e abrem um contexto para cada um, em vez de rodar "sem tenant" sobre todos os dados.

**De onde vem o tenant?** De uma fonte confiável, nunca de um parâmetro que o cliente pode mudar livremente. O mais seguro é uma claim do token, emitida pelo servidor de identidade (aula 19.4). Um header `X-Tenant-Id` aceito sem verificação permite que qualquer usuário autenticado acesse os dados de outro credor só trocando o valor.

**E em código assíncrono?** O contexto guardado em `ThreadLocal` não acompanha o trabalho entregue a outra thread, a um consumidor Kafka ou a um job. Cada mensagem precisa carregar o tenant (num header), e cada job precisa processar um tenant de cada vez, estabelecendo o contexto explicitamente. Scoped values (aula 3.8) deixam essa propagação mais segura em código novo, com limites: são definitivos só no Java 25 (preview do 21 ao 24) e o valor **não é herdado** por `ExecutorService`, `@Async` nem por threads (virtuais ou não) criadas fora de um `StructuredTaskScope`, que ainda é preview no 25. Bibliotecas baseadas em `ThreadLocal` (Spring Security, MDC) também não o enxergam. Ao passar trabalho a outra thread, capture o tenant e reabra o escopo lá dentro:

```java
var tenant = TenantAtual.obrigatorio();
executor.submit(() -> ScopedValue.where(TenantAtual.TENANT, tenant).run(tarefa));
```

**E usuários que atuam em mais de um tenant?** Esta aula assume um tenant por usuário (a claim `tenant_id`). Suporte e operadores da própria empresa precisam de um caminho explícito e auditado para isso, e nunca de um tenant "curinga" no filtro; o filtro acima já rejeita um token sem tenant.

**Exercício:** implemente o contexto de tenant no projeto integrador: o filtro HTTP, a propagação em chamadas entre serviços (um interceptor do `RestClient` que repassa o token) e em mensagens Kafka, e o tenant no MDC. Escreva um teste que prova que um job sem tenant falha.

- [ ] O tenant vem sempre de uma fonte confiável, como o token
- [ ] Propago o tenant em HTTP, mensagens, jobs, logs e métricas
- [ ] Código sem tenant falha fechado
- [ ] Obtenho o tenant de uma fonte confiável e o propago explicitamente em código assíncrono
- [ ] Sei que um header do Kafka não é autenticado e que scoped values não passam para outras threads sozinhos

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-12 — Tenant context propagation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-12-tenant-context-propagation.md)

**Versões verificadas em nov/2026:** Java 25 (`ScopedValue` definitivo; `StructuredTaskScope` em preview), Spring Boot 4.1 (Spring Security 7.1, Spring Kafka 4.1)

---

[← 31.2 Modelos de isolamento de dados](02-modelos-de-isolamento-de-dados.md) · [← Índice](README.md) · [31.4 Isolamento em tabelas compartilhadas →](04-isolamento-em-tabelas-compartilhadas.md)

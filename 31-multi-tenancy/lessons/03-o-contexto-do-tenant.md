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
        var tenant = new TenantId(jwt.getToken().getClaimAsString("tenant_id"));             // do token assinado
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

// Consumidor
@KafkaListener(topics = "eventos-pagamento")
void on(PagamentoRegistrado evento, @Header("tenant-id") String tenant) {
    ScopedValue.where(TenantAtual.TENANT, new TenantId(tenant)).run(() -> processador.processar(evento));
}
```

Jobs agendados que trabalham para vários tenants percorrem a lista de tenants e abrem um contexto para cada um, em vez de rodar "sem tenant" sobre todos os dados.

**De onde vem o tenant?** De uma fonte confiável, nunca de um parâmetro que o cliente pode mudar livremente. O mais seguro é uma claim do token, emitida pelo servidor de identidade (aula 19.4). Um header `X-Tenant-Id` aceito sem verificação permite que qualquer usuário autenticado acesse os dados de outro credor só trocando o valor.

**E em código assíncrono?** O contexto guardado em `ThreadLocal` não acompanha o trabalho entregue a outra thread, a um consumidor Kafka ou a um job. Cada mensagem precisa carregar o tenant (num header), e cada job precisa processar um tenant de cada vez, estabelecendo o contexto explicitamente. Scoped values (aula 3.8) deixam essa propagação mais segura em código novo.

**Exercício:** implemente o contexto de tenant no projeto integrador: o filtro HTTP, a propagação em chamadas entre serviços (um interceptor do `RestClient` que repassa o token) e em mensagens Kafka, e o tenant no MDC. Escreva um teste que prova que um job sem tenant falha.

- [ ] O tenant vem sempre de uma fonte confiável, como o token
- [ ] Propago o tenant em HTTP, mensagens, jobs, logs e métricas
- [ ] Código sem tenant falha fechado
- [ ] Obtenho o tenant de uma fonte confiável e o propago explicitamente em código assíncrono

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-12 — Tenant context propagation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-12-tenant-context-propagation.md)

---

[← 31.2 Modelos de isolamento de dados](02-modelos-de-isolamento-de-dados.md) · [← Índice](README.md) · [31.4 Isolamento em tabelas compartilhadas →](04-isolamento-em-tabelas-compartilhadas.md)

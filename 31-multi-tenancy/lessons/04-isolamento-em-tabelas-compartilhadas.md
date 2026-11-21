# 31.4 Isolamento em tabelas compartilhadas

Com tabelas compartilhadas, o isolamento depende de **toda** consulta filtrar pelo tenant. Esquecer um `WHERE tenant_id = ?` numa única consulta é suficiente para vazar dados. Por isso, use **defesa em profundidade**: filtros automáticos na aplicação **e** uma garantia no próprio banco.

**Camada 1: filtro automático no Hibernate.** Desde o Hibernate 6, a anotação `@TenantId` faz o Hibernate preencher o tenant ao inserir e acrescentar o filtro em todas as consultas JPQL e de critérios:

```java
@Entity
class Divida {
    @Id UUID id;
    @TenantId String tenantId;        // preenchido ao inserir; filtrado em todas as consultas da entidade
    BigDecimal valor;
    // ...
}

@Component
class ResolvedorDeTenant implements CurrentTenantIdentifierResolver<String>, HibernatePropertiesCustomizer {
    @Override public String resolveCurrentTenantIdentifier() { return TenantAtual.obrigatorio().valor(); }
    @Override public boolean validateExistingCurrentSessions() { return true; }
    @Override public void customize(Map<String, Object> propriedades) {
        propriedades.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, this);
    }
}
```

Cuidado: o filtro do Hibernate **não** se aplica a SQL nativo, a consultas com `JdbcClient` nem a ferramentas fora da aplicação. Por isso a segunda camada.

**Camada 2: Row-Level Security (RLS) no PostgreSQL.** O banco aplica uma política a toda consulta na tabela, venha de onde vier:

```sql
ALTER TABLE divida ENABLE ROW LEVEL SECURITY;
ALTER TABLE divida FORCE ROW LEVEL SECURITY;            -- vale também para o dono da tabela

CREATE POLICY isolamento_por_tenant ON divida
    USING (tenant_id = current_setting('app.tenant_id'))
    WITH CHECK (tenant_id = current_setting('app.tenant_id'));   -- impede gravar dados em outro tenant

-- O usuário da aplicação não pode ser superusuário nem ter BYPASSRLS.
-- Sem app.tenant_id definido, current_setting lança erro: a consulta falha fechada.
```

A aplicação define `app.tenant_id` sempre que obtém uma conexão do pool:

```java
class DataSourceComTenant extends DelegatingDataSource {
    DataSourceComTenant(DataSource alvo) { super(alvo); }

    @Override
    public Connection getConnection() throws SQLException {
        Connection conexao = super.getConnection();
        try (var st = conexao.prepareStatement("SELECT set_config('app.tenant_id', ?, false)")) {
            st.setString(1, TenantAtual.obrigatorio().valor());   // sem tenant: exceção, sem conexão
            st.execute();
        } catch (RuntimeException | SQLException e) {
            conexao.close();                                     // devolve ao pool antes de falhar
            throw e;
        }
        return conexao;
    }
}
```

Como cada conexão emprestada do pool passa por esse método, o valor é sempre redefinido antes do uso, e uma conexão nunca carrega o tenant da requisição anterior.

**Camada 3: chaves e índices.** Coloque `tenant_id` como primeira coluna dos índices compostos e nas restrições únicas ("número do contrato é único **por credor**": `UNIQUE (tenant_id, numero_contrato)`). Em tabelas muito grandes, particionar por tenant (ou por hash do tenant, tópico 7) ajuda no desempenho e na manutenção.

**Por que três camadas?** Porque cada uma falha de um jeito diferente. O filtro do Hibernate não protege SQL nativo nem o `JdbcClient`; o RLS do PostgreSQL protege tudo o que passa pelo banco, mas depende de a sessão ter o tenant definido (e o usuário da aplicação não pode ser dono da tabela nem ter `BYPASSRLS`); e os índices com `tenant_id` primeiro garantem que o filtro não deixe as consultas lentas. Juntas, um erro numa camada não vira um vazamento.

**Cuidado com o pool de conexões e o RLS:** o tenant é definido na sessão do banco, e as conexões são reaproveitadas entre requisições. Use `SET LOCAL` (que vale só para a transação) ou garanta que o valor é redefinido a cada uso, senão uma conexão pode carregar o tenant da requisição anterior.

**Exercício:** implemente as três camadas no projeto integrador. Depois escreva de propósito uma consulta nativa sem filtro de tenant e prove, com um teste de integração, que o RLS impede o vazamento. Meça o impacto do RLS no tempo das consultas mais frequentes.

- [ ] Uso filtro automático na aplicação e RLS no banco como defesa em profundidade
- [ ] Sei os limites do filtro do Hibernate
- [ ] Coloco o tenant nas chaves, índices e restrições únicas
- [ ] Sei por que o tenant no RLS deve ser definido por transação com `SET LOCAL`

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-13 — Shared-table isolation with `@TenantId` and row-level security](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-13-shared-table-isolation-with-tenantid-and-row-level-security.md)

---

[← 31.3 O contexto do tenant](03-o-contexto-do-tenant.md) · [← Índice](README.md) · [31.5 Schema ou banco por tenant →](05-schema-ou-banco-por-tenant.md)

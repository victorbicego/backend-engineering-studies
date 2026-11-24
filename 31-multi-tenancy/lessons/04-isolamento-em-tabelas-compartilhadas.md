# 31.4 Isolamento em tabelas compartilhadas

Com tabelas compartilhadas, o isolamento depende de **toda** consulta filtrar pelo tenant. Esquecer um `WHERE tenant_id = ?` numa única consulta é suficiente para vazar dados. Por isso, use **defesa em profundidade**: filtros automáticos na aplicação **e** uma garantia no próprio banco.

**Camada 1: filtro automático no Hibernate.** O Hibernate oferece três estratégias de multi-tenancy: `DISCRIMINATOR` (uma coluna de tenant nas tabelas compartilhadas, a desta aula), `SCHEMA` e `DATABASE` (aula 31.5). Para a primeira, desde o Hibernate 6 a anotação `@TenantId` faz o Hibernate preencher o tenant ao inserir e acrescentar o filtro nas consultas da entidade:

```java
@Entity
class Divida {
    @Id UUID id;
    @TenantId String tenantId;        // preenchido ao inserir (a aplicação não o define); filtrado nas consultas da entidade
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

Cuidado: o filtro do Hibernate **não** se aplica a SQL nativo, a consultas com `JdbcClient` nem a ferramentas fora da aplicação, e o comportamento em operações em massa (HQL `update`/`delete`) deve ser confirmado com um teste na versão que você usa. Por isso a segunda camada.

**Camada 2: Row-Level Security (RLS) no PostgreSQL.** O banco aplica uma política a toda consulta na tabela, venha de onde vier:

```sql
ALTER TABLE divida ENABLE ROW LEVEL SECURITY;
ALTER TABLE divida FORCE ROW LEVEL SECURITY;            -- reforço: vale também para o dono da tabela

CREATE POLICY isolamento_por_tenant ON divida
    USING (tenant_id = (SELECT current_setting('app.tenant_id')))
    WITH CHECK (tenant_id = (SELECT current_setting('app.tenant_id')));   -- impede gravar dados em outro tenant
-- o (SELECT ...) faz o planner avaliar o parâmetro uma vez por consulta, e não uma vez por linha
```

Quem *não* é filtrado pelo RLS: superusuários e papéis com `BYPASSRLS` (sempre) e o dono da tabela (a menos que haja `FORCE`). Por isso o padrão é separar os papéis:

```sql
-- "migracoes" é dono das tabelas e roda o Flyway; "app_cobranca" é o que a aplicação usa
CREATE ROLE app_cobranca LOGIN NOSUPERUSER NOBYPASSRLS;     -- a senha vem do cofre de segredos, não da migração
GRANT SELECT, INSERT, UPDATE, DELETE ON divida TO app_cobranca;
```

Com `FORCE`, até as migrações (dono) passam a ser filtradas pela política: um `UPDATE` de dados numa migração falha ou não altera nada sem `app.tenant_id`. Migrações de dados e tarefas **entre tenants** (um relatório global, a mudança de camada da aula 31.8) devem usar um papel administrativo separado, com `BYPASSRLS`, credencial restrita e uso auditado, e nunca o papel da aplicação.

Quando o tenant não está definido, a política não casa com nenhuma linha, então a consulta falha fechada. Mas o sintoma varia: se `app.tenant_id` **nunca** foi definido na sessão, `current_setting` lança erro; se a sessão já o definiu numa transação anterior, ele volta como texto vazio e a consulta simplesmente devolve zero linhas, sem erro.

A aplicação precisa definir `app.tenant_id` **no início de cada transação**, de forma que o valor valha só até o commit ou o rollback (`set_config(..., true)`, equivalente a `SET LOCAL`, que não aceita parâmetros). O ponto natural é o gerenciador de transações:

```java
class TransactionManagerComTenant extends JpaTransactionManager {
    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) {
        super.doBegin(transaction, definition);       // a conexão já está na transação
        var conexao = DataSourceUtils.getConnection(getDataSource());
        try (var st = conexao.prepareStatement("SELECT set_config('app.tenant_id', ?, true)")) {   // true = só nesta transação
            st.setString(1, TenantAtual.obrigatorio().valor());   // sem tenant: exceção, a transação não começa
            st.execute();
        } catch (SQLException e) {
            throw new IllegalStateException("não foi possível definir o tenant na transação", e);
        } finally {
            DataSourceUtils.releaseConnection(conexao, getDataSource());
        }
    }
}
```

Por que **não** um `set_config(..., false)` num wrapper do `DataSource`, ao pegar a conexão do pool? Esse `false` define o valor para a **sessão**: ele sobrevive à devolução da conexão ao pool, e qualquer caminho que obtenha uma conexão sem passar pelo wrapper (outro pool, o Flyway, `getConnection(usuario, senha)`) herda o tenant anterior. (Com `true` fora de uma transação, o valor se perderia no mesmo instante, porque o autocommit encerra a transação do próprio `set_config`; por isso o ponto certo é o início da transação.) Além disso, o PgBouncer em modo de transação (aula 7.7), recomendado na aula 31.5, pode mandar a próxima transação para outra conexão real, onde o valor não existe. Com o valor definido por transação, o isolamento não depende de a conexão estar "limpa", e o PgBouncer funciona. O custo: toda operação que toca tabelas com RLS precisa estar numa transação (os repositórios Spring Data já são transacionais); fora dela, não há tenant no banco e a consulta falha fechada.

**Armadilhas do RLS** (todas perguntas reais de entrevista):

- **Views** executam com os direitos do dono, e por isso podem ignorar o RLS. A partir do PostgreSQL 15, crie-as com `WITH (security_invoker = true)`. O mesmo vale para funções `SECURITY DEFINER`: evite, ou audite.
- **Restrições únicas e chaves estrangeiras** ignoram o RLS (a verificação de integridade precisa enxergar tudo). Uma `UNIQUE (numero_contrato)` global revela, pelo erro de duplicidade, que outro tenant tem aquele contrato; use `UNIQUE (tenant_id, numero_contrato)`. E uma FK só para `divida(id)` deixa um filho de um tenant apontar para um pai de outro: use FK composta, `FOREIGN KEY (tenant_id, divida_id) REFERENCES divida (tenant_id, id)`.
- **`pg_dump`** desliga o RLS por padrão e falha se o papel não puder ignorá-lo. Faça backups com o papel administrativo; `--enable-row-security` exporta só as linhas visíveis ao papel.
- **Desempenho:** além do `(SELECT current_setting(...))`, os índices precisam começar por `tenant_id`; confira o plano com `EXPLAIN`.
- **Testes:** o usuário padrão do contêiner do Testcontainers é superusuário e ignora o RLS, então um teste que prova o isolamento pode passar sem testar nada (veja o exercício).

**Chaves e índices (desempenho e integridade, não isolamento).** Coloque `tenant_id` como primeira coluna dos índices compostos e nas restrições únicas ("número do contrato é único **por credor**"). Em tabelas muito grandes, particionar por tenant (ou por hash do tenant, tópico 7) ajuda no desempenho e na manutenção.

**Por que duas camadas de isolamento?** Porque cada uma falha de um jeito diferente. O filtro do Hibernate não protege SQL nativo nem o `JdbcClient`; o RLS protege tudo o que passa pelo banco, mas depende de a transação ter o tenant definido e de o papel da aplicação não ser dono da tabela nem ter `BYPASSRLS`. Juntas, e com os testes da aula 31.9, um erro numa camada não vira um vazamento. Os índices com `tenant_id` primeiro cuidam de o filtro não deixar as consultas lentas.

**Cuidado com o pool de conexões e o RLS:** as conexões são reaproveitadas entre requisições. Por isso o tenant é definido por transação, e não por conexão: não há valor para "esquecer" ao devolver a conexão ao pool.

**Exercício:** implemente as duas camadas de isolamento e as chaves compostas no projeto integrador. Depois escreva de propósito uma consulta nativa sem filtro de tenant e prove, com um teste de integração, que o RLS impede o vazamento. No teste, o Flyway roda com o usuário do contêiner (dono das tabelas), mas o `DataSource` da aplicação deve conectar com um papel criado como `app_cobranca` acima (`NOSUPERUSER NOBYPASSRLS`); confirme no próprio teste que `SELECT rolsuper, rolbypassrls FROM pg_roles WHERE rolname = current_user` devolve `false, false`, senão o teste não prova nada. Meça o impacto do RLS no tempo das consultas mais frequentes.

- [ ] Uso filtro automático na aplicação e RLS no banco como defesa em profundidade
- [ ] Sei os limites do filtro do Hibernate
- [ ] Separo o dono das tabelas (migrações), o papel da aplicação (sem `BYPASSRLS`) e o papel administrativo
- [ ] Coloco o tenant nas chaves, índices e restrições únicas, e uso FKs compostas
- [ ] Sei por que o tenant no RLS deve ser definido por transação (`set_config(..., true)` ou `SET LOCAL`) e não por sessão
- [ ] Conheço as armadilhas do RLS (views, FKs e únicas, `pg_dump`, testes com superusuário)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-13 — Shared-table isolation with `@TenantId` and row-level security](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-13-shared-table-isolation-with-tenantid-and-row-level-security.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Hibernate 7.4, Testcontainers 2.0), PostgreSQL 19 (`security_invoker` disponível desde o 15)

---

[← 31.3 O contexto do tenant](03-o-contexto-do-tenant.md) · [← Índice](README.md) · [31.5 Schema ou banco por tenant →](05-schema-ou-banco-por-tenant.md)

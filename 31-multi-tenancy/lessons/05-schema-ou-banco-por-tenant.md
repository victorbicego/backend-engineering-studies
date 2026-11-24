# 31.5 Schema ou banco por tenant

Quando o modelo escolhido (ou parte dele, no híbrido) separa schemas ou bancos, a aplicação precisa **rotear** cada operação para o lugar certo. Duas formas no ecossistema Spring:

- **`AbstractRoutingDataSource`** (tópico 13): escolhe o `DataSource` a cada conexão, com base no tenant atual. É a forma natural para **banco por tenant**, em que cada tenant tem o seu pool.
- **Multi-tenancy do Hibernate** (estratégias `SCHEMA` e `DATABASE`), com um `MultiTenantConnectionProvider` que entrega a conexão certa para cada tenant. É a forma natural para **schema por tenant**: todos os schemas ficam no mesmo banco e usam o mesmo pool, e o provider só aponta a conexão para o schema do tenant.

```java
class DataSourcePorTenant extends AbstractRoutingDataSource {
    @Override
    protected Object determineCurrentLookupKey() {
        // Na inicialização, o Hibernate e o Flyway pedem conexão sem tenant; null cai no DataSource padrão (o compartilhado, com RLS)
        return TenantAtual.TENANT.isBound() ? TenantAtual.TENANT.get().valor() : null;
    }
}

// Para o híbrido: tenants grandes têm DataSource próprio; os demais caem no compartilhado
@Bean
DataSource dataSource(Map<String, DataSource> dedicados, DataSource compartilhado) {
    var roteador = new DataSourcePorTenant();
    roteador.setTargetDataSources(new HashMap<>(dedicados));   // tenantId -> DataSource
    roteador.setDefaultTargetDataSource(compartilhado);        // tenant sem banco próprio usa o compartilhado
    return roteador;                                           // o Spring chama afterPropertiesSet() sozinho
}
```

Sem tenant no contexto, o roteador cai no banco compartilhado, onde o RLS e o `app.tenant_id` por transação (aula 31.4) fazem a operação falhar fechada. O gerenciador de transações da 31.4 vale para o compartilhado, e é inofensivo nos bancos dedicados. Se você também roteia leituras para réplicas, envolva o roteador num `LazyConnectionDataSourceProxy` (aula 13.5).

Para **schema por tenant**, o provider do Hibernate aponta o `search_path` da conexão para o schema do tenant e o restaura ao devolvê-la ao pool (trecho: os outros métodos da interface só delegam ao `DataSource`):

```java
@Override
public Connection getConnection(String tenantId) throws SQLException {
    var conexao = dataSource.getConnection();
    try (var st = conexao.createStatement()) {
        st.execute("SET search_path TO " + nomeDoSchema(tenantId));   // identificador validado, nunca dado externo
    } catch (RuntimeException | SQLException e) {
        conexao.close();
        throw e;
    }
    return conexao;
}

@Override
public void releaseConnection(String tenantId, Connection conexao) throws SQLException {
    try (var st = conexao.createStatement()) {
        st.execute("RESET search_path");          // sem isso, a próxima requisição herda o schema deste tenant
    } finally {
        conexao.close();
    }
}
```

Esse `SET` vale para a sessão, então tem o mesmo problema do RLS com o PgBouncer em modo de transação (aula 7.7): nesse modo, prefira `SET LOCAL search_path` dentro da transação ou um pool por tenant.

Os desafios operacionais são maiores que os de código:

- **Migrações:** cada schema ou banco precisa receber cada migração. Um processo que percorre todos os tenants com o Flyway, registrando sucesso e falha de cada um, e que permite retomar. Durante a execução, tenants diferentes estão em versões diferentes do schema, então o código precisa ser compatível com as duas (expand-contract, tópico 7).
- **Conexões:** o problema é do **banco por tenant**, porque cada banco precisa do seu pool (100 tenants × 10 conexões × 20 pods). Use pools pequenos, PgBouncer, ou crie pools sob demanda e feche os ociosos. Schema por tenant reaproveita o mesmo pool.
- **Criação de tenants** automatizada (aula 31.8): banco ou schema, migrações, usuários, configuração.
- **Observabilidade** por banco.

```java
// Migrações em todos os schemas de tenants, uma por vez, registrando o resultado
for (var tenant : tenants.todos()) {
    try {
        Flyway.configure().dataSource(dataSource).schemas(nomeDoSchema(tenant.id())).load().migrate();
        relatorio.sucesso(tenant);
    } catch (FlywayException e) {
        relatorio.falha(tenant, e);                // não interrompe os demais; reprocessar depois
    }
}

// O nome do schema vira identificador SQL: valide, e use só ids do cadastro interno de tenants
static String nomeDoSchema(String tenantId) {
    if (!tenantId.matches("[a-z0-9_]{1,50}")) throw new IllegalArgumentException("tenant inválido");
    return "tenant_" + tenantId;
}
```

**Por que a contagem de conexões vira o problema principal no banco por tenant?** Porque cada banco precisa do seu pool, e as conexões se multiplicam por tenants e por pods (aula 7.7). Com 100 tenants, 20 pods e pools de 10, seriam 20.000 conexões. As saídas são pools pequenos e criados sob demanda, o PgBouncer, ou agrupar tenants pequenos em bancos compartilhados, deixando os bancos dedicados para poucos.

**Exercício:** implemente o modelo híbrido no projeto integrador: dois tenants com banco dedicado e os demais em tabelas compartilhadas, com roteamento por tenant. Crie um job de migração que aplica uma nova versão do schema em todos os bancos, e simule uma falha num deles.

- [ ] Sei rotear operações para o schema ou banco do tenant, e a diferença de mecânica entre os dois
- [ ] Sei aplicar migrações em muitos tenants com segurança
- [ ] Conheço os custos operacionais de bancos por tenant
- [ ] Sei calcular o efeito de bancos por tenant no número de conexões
- [ ] Valido o nome de schema derivado do tenant antes de usá-lo em SQL

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-14 — Dedicated databases for large tenants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-14-dedicated-databases-for-large-tenants.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Hibernate 7.4, Flyway 12.4), PgBouncer 1.26

---

[← 31.4 Isolamento em tabelas compartilhadas](04-isolamento-em-tabelas-compartilhadas.md) · [← Índice](README.md) · [31.6 O vizinho barulhento →](06-o-vizinho-barulhento.md)

# 31.5 Schema ou banco por tenant

Quando o modelo escolhido (ou parte dele, no híbrido) separa schemas ou bancos, a aplicação precisa **rotear** cada operação para o lugar certo. Duas formas no ecossistema Spring:

- **`AbstractRoutingDataSource`** (tópico 13): escolhe o `DataSource` a cada conexão, com base no tenant atual.
- **Multi-tenancy do Hibernate** por schema ou por banco, com um `MultiTenantConnectionProvider` que entrega a conexão certa para cada tenant.

```java
class DataSourcePorTenant extends AbstractRoutingDataSource {
    @Override
    protected Object determineCurrentLookupKey() {
        return TenantAtual.obrigatorio().valor();
    }
}

// Para o híbrido: tenants grandes têm DataSource próprio; os demais caem no compartilhado
@Bean
DataSource dataSource(Map<String, DataSource> dedicados, DataSource compartilhado) {
    var roteador = new DataSourcePorTenant();
    roteador.setTargetDataSources(new HashMap<>(dedicados));   // tenantId -> DataSource
    roteador.setDefaultTargetDataSource(compartilhado);
    roteador.setLenientFallback(true);                          // tenant sem banco próprio usa o compartilhado
    roteador.afterPropertiesSet();
    return roteador;
}
```

Os desafios operacionais são maiores que os de código:

- **Migrações:** cada schema ou banco precisa receber cada migração. Um processo que percorre todos os tenants com o Flyway, registrando sucesso e falha de cada um, e que permite retomar. Durante a execução, tenants diferentes estão em versões diferentes do schema, então o código precisa ser compatível com as duas (expand-contract, tópico 7).
- **Conexões:** um pool por banco multiplica as conexões (100 tenants × 10 conexões × 20 pods). Use pools pequenos, PgBouncer, ou crie pools sob demanda e feche os ociosos.
- **Criação de tenants** automatizada (aula 31.8): banco ou schema, migrações, usuários, configuração.
- **Observabilidade** por banco.

```java
// Migrações em todos os schemas de tenants, uma por vez, registrando o resultado
for (var tenant : tenants.todos()) {
    try {
        Flyway.configure().dataSource(dataSource).schemas("tenant_" + tenant.id()).load().migrate();
        relatorio.sucesso(tenant);
    } catch (FlywayException e) {
        relatorio.falha(tenant, e);                // não interrompe os demais; reprocessar depois
    }
}
```

**Por que a contagem de conexões vira o problema principal?** Porque cada banco precisa do seu pool, e as conexões se multiplicam por tenants e por pods (aula 7.7). Com 100 tenants, 20 pods e pools de 10, seriam 20.000 conexões. As saídas são pools pequenos e criados sob demanda, o PgBouncer, ou agrupar tenants pequenos em bancos compartilhados, deixando os bancos dedicados para poucos.

**Exercício:** implemente o modelo híbrido no projeto integrador: dois tenants com banco dedicado e os demais em tabelas compartilhadas, com roteamento por tenant. Crie um job de migração que aplica uma nova versão do schema em todos os bancos, e simule uma falha num deles.

- [ ] Sei rotear operações para o schema ou banco do tenant
- [ ] Sei aplicar migrações em muitos tenants com segurança
- [ ] Conheço os custos operacionais de bancos por tenant
- [ ] Sei calcular o efeito de bancos por tenant no número de conexões

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-14 — Dedicated databases for large tenants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-14-dedicated-databases-for-large-tenants.md)

---

[← 31.4 Isolamento em tabelas compartilhadas](04-isolamento-em-tabelas-compartilhadas.md) · [← Índice](README.md) · [31.6 O vizinho barulhento →](06-o-vizinho-barulhento.md)

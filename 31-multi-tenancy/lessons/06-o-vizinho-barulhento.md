# 31.6 O vizinho barulhento

Num sistema compartilhado, um tenant pode consumir recursos demais e degradar o serviço de todos: um credor que importa 2 milhões de dívidas de uma vez, um cliente com uma integração com bug chamando a API em laço, um relatório pesado no horário de pico. Garantir **justiça** (fairness) entre tenants é um requisito de arquitetura.

Técnicas, combinadas conforme o caso:

- **Rate limiting e cotas por tenant** (tópico 12): requisições por segundo, volume de importação por dia, armazenamento. Limites diferentes por plano ou contrato.
- **Filas e workers justos:** em vez de uma única fila, em que a importação gigante de um tenant bloqueia todos os outros, processe os tenants de forma intercalada (round-robin), ou limite quantos workers um tenant pode ocupar ao mesmo tempo.
- **Bulkheads por tenant ou por camada** (tópico 12): pools separados para os tenants grandes.
- **Isolamento físico** para os maiores (o modelo híbrido da aula 31.2).
- **Prioridade para operações interativas** sobre operações em lote.

```java
// Processamento justo: em cada rodada, cada tenant processa no máximo um lote pequeno
void processarImportacoes() {
    List<TenantId> comTrabalho = importacoes.tenantsComPendencias();
    for (TenantId tenant : comTrabalho) {
        ScopedValue.where(TenantAtual.TENANT, tenant).run(() ->
            importacoes.processarProximoLote(500));     // 500 registros e passa para o próximo tenant
    }
}
// Um tenant com 2 milhões de registros não impede que um tenant com 300 seja processado em segundos.

// Rate limit por tenant, com a chave incluindo o tenant (Resilience4j, Redis ou o gateway)
RateLimiter limitador = limitadores.computeIfAbsent(tenant, t ->
    RateLimiter.of("api-" + t.valor(), configuracaoDoPlano(t)));
```

Atenção: o `RateLimiter` do Resilience4j vive **na memória de cada instância**. Com 10 pods, o limite efetivo de um tenant é 10 vezes o configurado. Para um limite global exato, use o gateway ou um contador compartilhado (Redis); o limite local serve como proteção extra por pod.

**No modelo de tabela compartilhada, o ruído mais comum está no banco**, e não na aplicação: um relatório pesado de um tenant que ocupa CPU e I/O, transações longas que seguram bloqueios, uma importação gigante que gera muito trabalho para o autovacuum, e o pool de conexões compartilhado, que um tenant pode esgotar. Fila e rate limit na aplicação não resolvem isso. As defesas:

- **`statement_timeout` e limites por papel**: relatórios e integrações usam um papel de banco próprio (`ALTER ROLE app_relatorios SET statement_timeout = '30s'`), e consultas interativas têm um limite menor.
- **Pool separado (ou réplica de leitura) para relatórios e exportações**, para que um relatório lento não consuma as conexões da API interativa (bulkhead, tópico 12).
- **Cota de conexões por tenant** nesse pool, para que um tenant não ocupe todas.
- **Importações em lotes pequenos**, com pausas, em vez de uma transação gigante.

**Observabilidade por tenant** é o que permite perceber o problema: requisições, erros, latência, volume de dados e custo por tenant. Cuidado com a cardinalidade das métricas (tópico 17): com dezenas de tenants, um label de tenant funciona; com milhares, prefira logs e traces com o tenant, e métricas por tenant só para os maiores ou agregadas por plano.

**Por que filas por tenant?** Numa fila única, mensagens são processadas na ordem de chegada: se um credor importa um milhão de dívidas, os outros esperam horas atrás dele. Com uma fila (ou uma partição lógica) por tenant e um consumidor que alterna entre elas (*round robin* ou com pesos), cada tenant recebe uma fatia justa da capacidade. No Kafka, usar o tenant na chave mantém a ordem por tenant, mas não garante justiça, porque um tenant grande ainda pode dominar uma partição.

**Exercício:** no projeto integrador, simule um tenant importando 1 milhão de dívidas enquanto outros cinco importam poucas centenas. Meça o tempo de espera dos tenants pequenos com uma fila única e depois com o processamento justo. Adicione rate limiting por tenant na API e um painel com as métricas principais por tenant.

- [ ] Sei identificar e conter um vizinho barulhento
- [ ] Sei implementar processamento justo entre tenants
- [ ] Tenho observabilidade por tenant sem explodir a cardinalidade
- [ ] Sei por que uma fila única não é justa entre tenants
- [ ] Sei que o ruído também acontece no banco e as defesas básicas (timeouts, pools separados), e que o rate limit local vale por instância

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-15 — Fairness between tenants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-15-fairness-between-tenants.md)

**Versões verificadas em nov/2026:** Java 25, Resilience4j 2.4

---

[← 31.5 Schema ou banco por tenant](05-schema-ou-banco-por-tenant.md) · [← Índice](README.md) · [31.7 Configuração e personalização por tenant →](07-configuracao-e-personalizacao-por-tenant.md)

# 31.2 Modelos de isolamento de dados

Há três modelos principais, do mais isolado ao mais compartilhado:

| Modelo | Como funciona | Vantagens | Desvantagens |
| --- | --- | --- | --- |
| Banco por tenant (silo) | Cada tenant tem o seu banco (ou cluster) | Isolamento forte; backup, restauração e exclusão por tenant triviais; desempenho independente; atende exigências contratuais rígidas | Caro; muitos bancos para operar e migrar; conexões multiplicadas |
| Schema por tenant | Um banco, um schema (namespace) por tenant | Isolamento razoável; restauração e exclusão por schema | Migrações repetidas em centenas de schemas; limites práticos com milhares de tenants (o catálogo do banco cresce com tabelas × schemas, e `pg_dump`, autovacuum e migrações passam a percorrer tudo isso) |
| Tabela compartilhada (pool) | Todos os dados nas mesmas tabelas, com uma coluna `tenant_id` | Mais barato e simples de operar; escala para milhares de tenants | Isolamento depende de cada consulta filtrar corretamente; vizinho barulhento no banco; restaurar um só tenant é difícil |

Na prática, muitas empresas usam um **modelo híbrido por camadas** (tiers): a maioria dos tenants em tabelas compartilhadas, e os clientes grandes, ou com exigências contratuais e regulatórias de isolamento (um banco, por exemplo), em bancos próprios. O código é o mesmo; muda para onde os dados de cada tenant são roteados. Duas extensões para conhecer: uma **pilha (célula) completa por tenant ou por grupo de tenants** (*cell-based*), que limita o raio de impacto de uma falha e leva o isolamento além do banco, ao custo de operar várias cópias; e, se a tabela compartilhada passar do que uma instância aguenta, o **sharding por `tenant_id`** (por exemplo com a extensão Citus), que mantém os dados de um tenant juntos num mesmo nó.

A escolha depende de: número de tenants (dezenas ou dezenas de milhares?), diferença de tamanho entre eles, exigências contratuais e regulatórias, necessidade de restaurar ou apagar um tenant isoladamente, e custo.

```text
Exemplo de decisão (plataforma de cobrança):
  ~300 credores; 5 deles concentram 60% das dívidas; 2 bancos exigem isolamento físico por contrato.
  Decisão: tabela compartilhada com tenant_id e Row-Level Security para a maioria;
           banco dedicado para os 2 bancos e para credores acima de um volume definido.
  Consequências: roteamento de DataSource por tenant (aula 31.5); migrações aplicadas em N+1 bancos;
                 o mesmo código e os mesmos testes de isolamento para os dois modelos.
```

**Qual escolher?** Raramente um só. O modelo híbrido (tabela compartilhada para a maioria, banco dedicado para os poucos clientes muito grandes ou com exigência contratual de isolamento) costuma equilibrar custo e risco. A decisão depende de quantos tenants existem (dezenas ou milhares), do tamanho deles, das exigências dos contratos e de quanto a operação consegue automatizar: mil bancos sem automação são inviáveis.

**Dá para mudar depois?** É possível, mas caro: mudar o modelo é uma migração de dados de todos os clientes (tópico 22). Por isso vale decidir cedo, registrar num ADR, e preparar o código (o contexto do tenant em todo lugar) para que mover um tenant entre modelos seja uma operação planejada, e não um projeto.

**Exercício:** escreva um ADR (tópico 24) escolhendo o modelo de isolamento para o projeto integrador, considerando 300 credores com tamanhos muito diferentes e dois clientes com exigência contratual de isolamento físico.

- [ ] Conheço os três modelos de isolamento e os seus trade-offs
- [ ] Sei quando usar um modelo híbrido por camadas
- [ ] Sei por que o modelo híbrido é comum e por que decidir cedo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-11 — Tenant isolation model](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-11-tenant-isolation-model.md)

---

[← 31.1 O que é multi-tenancy e por que importa](01-o-que-e-multi-tenancy-e-por-que-importa.md) · [← Índice](README.md) · [31.3 O contexto do tenant →](03-o-contexto-do-tenant.md)

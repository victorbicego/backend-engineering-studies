# 22.3 Strangler Fig

O nome, dado por Martin Fowler, vem da figueira estranguladora, que cresce em volta de uma árvore até substituí-la completamente. A técnica:

1. Coloque um **ponto de interceptação** na frente do sistema antigo: um proxy, um API gateway, ou o próprio front-end.
2. Implemente uma funcionalidade no sistema novo.
3. Desvie as requisições daquela funcionalidade para o sistema novo, **aos poucos**: primeiro uma porcentagem pequena, ou um credor piloto, depois todas.
4. Repita, funcionalidade por funcionalidade.
5. Quando nada mais chega ao sistema antigo, desligue-o.

```text
Antes:       Clientes ─────────────────────────────► Sistema legado

Durante:     Clientes ──► Gateway ──┬── /acordos (10%) ──► Serviço novo de acordos
                                    └── todo o resto  ───► Sistema legado

Depois:      Clientes ──► Gateway ──┬── /acordos ────────► Serviço novo de acordos
                                    ├── /pagamentos ─────► Serviço novo de pagamentos
                                    └── (legado desligado)
```

```yaml
# Spring Cloud Gateway: 10% das requisições de acordos vão para o serviço novo
spring.cloud.gateway.routes:
  - id: acordos-novo
    uri: http://acordos-service
    predicates: [ "Path=/acordos/**", "Weight=acordos, 10" ]
  - id: acordos-legado
    uri: http://sistema-legado
    predicates: [ "Path=/acordos/**", "Weight=acordos, 90" ]
```

Por onde começar: funcionalidades **de borda**, pouco acopladas ao resto (uma consulta, um relatório, um novo canal); ou as que trazem **mais valor** (a parte que mais muda e mais sofre no legado). Evite começar pelo núcleo mais emaranhado. Para operações de escrita, o roteamento por porcentagem precisa de cuidado: dados criados pelo sistema novo precisam ser visíveis no antigo (e vice-versa) durante a transição, o que normalmente exige sincronização de dados (aula 22.6).

Cada passo é **reversível**: basta mudar o roteamento de volta.

**Por que um ponto de interceptação?** Porque ele transforma a migração numa decisão de roteamento, e não numa troca de sistema. Sem ele, cada cliente precisaria ser alterado para chamar o sistema novo, e voltar atrás exigiria alterar todos de novo. Com ele, os clientes nem percebem a mudança.

**Quando o legado não tem uma "borda" clara** (um sistema batch que lê arquivos, telas que acessam o banco direto), o ponto de interceptação pode ser outro: o arquivo de entrada, uma fila, ou a captura de mudanças no banco (CDC, aula 13.7) para que o sistema novo reaja às escritas do antigo.

**Exercício:** no projeto integrador, simule um "sistema legado" (um serviço com um modelo ruim) e extraia dele a consulta de acordos com Strangler Fig: um gateway com roteamento por porcentagem, métricas por rota, e a possibilidade de voltar 100% para o legado com uma mudança de configuração.

- [ ] Sei aplicar Strangler Fig com roteamento gradual
- [ ] Sei escolher por onde começar
- [ ] Sei os cuidados com operações de escrita durante a transição
- [ ] Sei encontrar um ponto de interceptação quando o legado não tem uma API clara

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-12 — Simulated legacy collection system](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-12-simulated-legacy-collection-system.md)
- [P4-13 — Strangler Fig for payment plan queries](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-13-strangler-fig-for-payment-plan-queries.md)

---

[← 22.2 Entender antes de mudar](02-entender-antes-de-mudar.md) · [← Índice](README.md) · [22.4 Anti-corruption layer →](04-anti-corruption-layer.md)

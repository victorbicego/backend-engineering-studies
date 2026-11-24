# 22.3 Strangler Fig

O nome, dado por Martin Fowler, vem da figueira estranguladora, que cresce em volta de uma árvore até substituí-la completamente. A técnica:

1. Coloque um **ponto de interceptação** na frente do sistema antigo: um proxy, um API gateway, ou o próprio front-end.
2. Implemente uma funcionalidade no sistema novo.
3. Desvie as requisições daquela funcionalidade para o sistema novo, **aos poucos**: primeiro um credor piloto (ou, para leituras sem estado, uma porcentagem pequena), depois todas.
4. Repita, funcionalidade por funcionalidade.
5. Quando nada mais chega ao sistema antigo, desligue-o.

```text
Antes:       Clientes ─────────────────────────────► Sistema legado

Durante:     Clientes ──► Gateway ──┬── /acordos (credores piloto) ─► Serviço novo de acordos
                                    └── todo o resto ───────────────► Sistema legado

Depois:      Clientes ──► Gateway ──┬── /acordos ────────► Serviço novo de acordos
                                    ├── /pagamentos ─────► Serviço novo de pagamentos
                                    └── (legado desligado)
```

```yaml
# Spring Cloud Gateway (Spring Cloud 2025.1 ou 2026.0, Boot 4.x): os credores piloto vão para o serviço novo
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: acordos-novo-piloto
              uri: http://acordos-service
              predicates:
                - Path=/acordos/**
                - Header=X-Credor-Id, (c-101|c-205)     # lista de credores piloto, ampliada aos poucos
            - id: acordos-legado
              uri: http://sistema-legado
              predicates:
                - Path=/acordos/**
```

As rotas são avaliadas na ordem: a primeira que casa vence, e o resto cai no legado. Prefira o roteamento **por credor** (ou por tenant): ele é determinístico, então o mesmo credor sempre vê o mesmo sistema. O predicado `Weight` (por exemplo, `Weight=acordos, 10` numa rota e `Weight=acordos, 90` na outra) sorteia **por requisição**, sem afinidade: o mesmo credor poderia ver respostas diferentes de uma chamada para outra. Use-o só para leituras sem estado. Nas linhas do Spring Cloud compatíveis com o Boot 4 (2025.1 para o Boot 4.0 e 2026.0 para o Boot 4.1, segundo as release notes), as rotas do Gateway ficam em `spring.cloud.gateway.server.webflux.*` (starter `spring-cloud-starter-gateway-server-webflux`); o prefixo antigo, `spring.cloud.gateway.routes`, é o da biblioteca anterior, e nesse starter as rotas declaradas nele não são registradas.

Por onde começar: funcionalidades **de borda**, pouco acopladas ao resto (uma consulta, um relatório, um novo canal); ou as que trazem **mais valor** (a parte que mais muda e mais sofre no legado). Evite começar pelo núcleo mais emaranhado. Para operações de escrita, o roteamento por porcentagem precisa de cuidado: dados criados pelo sistema novo precisam ser visíveis no antigo (e vice-versa) durante a transição, o que normalmente exige sincronização de dados (aula 22.6).

Cada passo é **reversível** enquanto os dados estiverem sincronizados nos dois sentidos (aula 22.6): sem a sincronização reversa, mudar o roteamento de volta mostraria um legado sem o que o sistema novo gravou.

**Por que um ponto de interceptação?** Porque ele transforma a migração numa decisão de roteamento, e não numa troca de sistema. Sem ele, cada cliente precisaria ser alterado para chamar o sistema novo, e voltar atrás exigiria alterar todos de novo. Com ele, os clientes nem percebem a mudança.

**Quando o legado não tem uma "borda" clara** (um sistema batch que lê arquivos, telas que acessam o banco direto), o ponto de interceptação pode ser outro: o arquivo de entrada, uma fila, ou a captura de mudanças no banco (CDC, aula 13.7) para que o sistema novo reaja às escritas do antigo. A mesma ideia vale para a interface com o usuário: dá para trocar telas uma a uma, roteando cada caminho de página para o front-end novo ou para o antigo.

**Referências para se aprofundar:** o artigo original de Martin Fowler (*Strangler Fig Application*); *Patterns of Legacy Displacement*, de Ian Cartwright, Rob Horn e James Lewis (*event interception*, para reagir a eventos do legado, e *transitional architecture*, a infraestrutura temporária que só existe durante a transição); e *Monolith to Microservices*, de Sam Newman (Branch by Abstraction, Parallel Run, Decorating Collaborator, Change Data Capture, Database View e Database Wrapping Service).

**Exercício:** no projeto integrador, simule um "sistema legado" (um serviço com um modelo ruim) e extraia dele a consulta de acordos com Strangler Fig: um gateway com roteamento por credor piloto (e, para a consulta, por porcentagem), métricas por rota, e a possibilidade de voltar 100% para o legado com uma mudança de configuração.

- [ ] Sei aplicar Strangler Fig com roteamento gradual (por credor piloto e por porcentagem) e quando cada um serve
- [ ] Sei escolher por onde começar
- [ ] Sei os cuidados com operações de escrita durante a transição
- [ ] Sei encontrar um ponto de interceptação quando o legado não tem uma API clara

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-12 — Simulated legacy collection system](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-12-simulated-legacy-collection-system.md)
- [P4-13 — Strangler Fig for payment plan queries](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-13-strangler-fig-for-payment-plan-queries.md)

**Versões verificadas em nov/2026:** Spring Boot 4.1, Spring Cloud 2026.0 (Gateway 5.1; a linha 2025.1, Gateway 5.0, é a do Boot 4.0)

---

[← 22.2 Entender antes de mudar](02-entender-antes-de-mudar.md) · [← Índice](README.md) · [22.4 Anti-corruption layer →](04-anti-corruption-layer.md)

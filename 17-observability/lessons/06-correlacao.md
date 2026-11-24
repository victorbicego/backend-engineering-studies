# 17.6 Correlação

O poder real da observabilidade aparece quando você consegue **navegar** entre os sinais sem perder o fio:

1. Um **alerta** dispara: o p99 do endpoint de acordos passou de 1 s.
2. No **gráfico de latência**, um **exemplar** (um trace de exemplo anexado a um ponto da métrica) leva direto a uma requisição lenta.
3. O **trace** mostra que o tempo foi gasto na chamada ao provedor de mandatos.
4. O ID do trace leva aos **logs** daquela requisição, em todos os serviços, onde aparece a mensagem de erro do provedor.
5. Os atributos mostram que só um provedor e só um credor estão afetados.

Para isso funcionar, são necessários: o ID do trace em todos os logs (aula 17.2); **exemplars** habilitados nas métricas; e as ferramentas configuradas para se ligarem (no Grafana, as fontes de dados Prometheus, Tempo e Loki apontam umas para as outras pelos identificadores). Atributos comuns, com nomes coerentes nos três sinais, também permitem filtrar tudo pelo mesmo recorte.

## Exemplars, passo a passo

Um exemplar é um ID de trace anexado a uma faixa do histograma. Para eles aparecerem no gráfico, quatro peças precisam estar no lugar:

1. **A aplicação anexa o trace:** com o Micrometer Tracing ativo, o Spring Boot configura sozinho o `SpanContextSupplier` (que fornece o trace atual ao registro do Prometheus). A métrica precisa ser um histograma (aula 17.3).
2. **O endpoint expõe no formato certo:** exemplars só existem no formato **OpenMetrics**. O `/actuator/prometheus` responde nesse formato quando o Prometheus pede (pelo cabeçalho `Accept`), o que ele faz por padrão.
3. **O Prometheus guarda os exemplars:** no Prometheus 2, era preciso iniciar com `--enable-feature=exemplar-storage`; confira a configuração da sua versão (no 3, o armazenamento de exemplars é configurado em `storage.exemplars`).
4. **O Grafana sabe para onde levar:** na fonte de dados Prometheus, configure em *Exemplars* (`exemplarTraceIdDestinations`) o nome do campo do exemplar (`trace_id`) e a fonte de dados Tempo. Os pontos dos exemplars aparecem sobre o gráfico, e um clique abre o trace.

Sem qualquer uma das quatro, o gráfico simplesmente não mostra os pontos, e não há mensagem de erro: confira uma a uma.

**Por que os mesmos nomes de atributos importam tanto?** Se o log chama o campo `credorId`, a métrica usa `credor` e o trace usa `creditor.id`, cada consulta precisa saber três nomes, e filtrar os três sinais pelo mesmo recorte vira trabalho manual. As convenções semânticas do OpenTelemetry definem nomes padrão para atributos comuns (`service.name`, `service.version`, `http.route`, `db.system.name`; este último era `db.system` antes da convenção estável); para os de negócio, defina um padrão na empresa e use-o em todos os serviços.

"O mesmo nome" não significa a mesma grafia em todo lugar, porque cada ferramenta tem as suas regras (o Prometheus não aceita pontos em labels, por exemplo). O que importa é uma tabela de correspondência, documentada e usada por todos:

| Atributo OpenTelemetry | MDC (Micrometer Tracing) | Label no Prometheus | Campo no log JSON (ECS) |
|---|---|---|---|
| `service.name` | (configuração do Boot) | `application` ou `service_name` | `service.name` |
| `service.version` | (configuração do Boot) | `version` | `service.version` |
| ID do trace | `traceId` | (exemplar `trace_id`) | `traceId` |
| `credor.id` (de negócio) | `credor_id` | `credor_id` (só se houver poucos credores) | `credor_id` |

**Sem o ID do trace nos logs?** Ainda é possível correlacionar por horário, serviço e Pod, mas é lento e impreciso quando há milhares de requisições por segundo. O ID do trace é o que transforma "procurar no palheiro" numa consulta exata.

**Exercício:** configure no Grafana a navegação métrica → exemplar → trace → logs para o projeto integrador. Provoque uma lentidão num credor específico e encontre a causa usando apenas essa navegação, cronometrando quanto tempo levou.

- [ ] Consigo ir de um alerta até os logs de uma requisição específica
- [ ] Sei configurar exemplars e a ligação entre as fontes no Grafana
- [ ] Uso nomes de atributos coerentes em logs, métricas e traces, com uma tabela de correspondência

**Versões verificadas em nov/2026:** Spring Boot 4.1, Micrometer 1.16, Prometheus 3, Grafana 12, convenções semânticas do OpenTelemetry (`db.system.name` estável)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-25 — From metric to trace to logs](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-25-from-metric-to-trace-to-logs.md)

---

[← 17.5 Tracing distribuído](05-tracing-distribuido.md) · [← Índice](README.md) · [17.7 SLI, SLO e error budget →](07-sli-slo-e-error-budget.md)

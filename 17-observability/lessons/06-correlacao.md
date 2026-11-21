# 17.6 Correlação

O poder real da observabilidade aparece quando você consegue **navegar** entre os sinais sem perder o fio:

1. Um **alerta** dispara: o p99 do endpoint de acordos passou de 1 s.
2. No **gráfico de latência**, um **exemplar** (um trace de exemplo anexado a um ponto da métrica) leva direto a uma requisição lenta.
3. O **trace** mostra que o tempo foi gasto na chamada ao provedor de mandatos.
4. O `trace_id` leva aos **logs** daquela requisição, em todos os serviços, onde aparece a mensagem de erro do provedor.
5. Os atributos mostram que só um provedor e só um credor estão afetados.

Para isso funcionar, são necessários: o `trace_id` em todos os logs (aula 17.2); **exemplars** habilitados nas métricas (o Micrometer e o Prometheus suportam); e as ferramentas configuradas para se ligarem (no Grafana, as fontes de dados Prometheus, Tempo e Loki apontam umas para as outras pelos identificadores). Atributos comuns e com os mesmos nomes nos três sinais (`service`, `version`, `credor_id`) também permitem filtrar tudo pelo mesmo recorte.

**Por que os mesmos nomes de atributos importam tanto?** Se o log chama o campo `credorId`, a métrica usa `credor` e o trace usa `creditor.id`, cada consulta precisa saber três nomes, e filtrar os três sinais pelo mesmo recorte vira trabalho manual. As convenções semânticas do OpenTelemetry definem nomes padrão para atributos comuns (`service.name`, `http.route`, `db.system`); para os de negócio, defina um padrão na empresa e use-o em todos os serviços.

**Sem trace_id nos logs?** Ainda é possível correlacionar por horário, serviço e Pod, mas é lento e impreciso quando há milhares de requisições por segundo. O `trace_id` é o que transforma "procurar no palheiro" numa consulta exata.

**Exercício:** configure no Grafana a navegação métrica → exemplar → trace → logs para o projeto integrador. Provoque uma lentidão num credor específico e encontre a causa usando apenas essa navegação, cronometrando quanto tempo levou.

- [ ] Consigo ir de um alerta até os logs de uma requisição específica
- [ ] Sei configurar exemplars e a ligação entre as fontes no Grafana
- [ ] Uso os mesmos nomes de atributos em logs, métricas e traces

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-25 — From metric to trace to logs](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-25-from-metric-to-trace-to-logs.md)

---

[← 17.5 Tracing distribuído](05-tracing-distribuido.md) · [← Índice](README.md) · [17.7 SLI, SLO e error budget →](07-sli-slo-e-error-budget.md)

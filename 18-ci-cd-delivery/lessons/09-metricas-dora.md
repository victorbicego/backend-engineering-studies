# 18.9 Métricas DORA

O programa de pesquisa DORA (DevOps Research and Assessment) estudou milhares de times e identificou métricas que distinguem os de alto desempenho:

| Métrica | O que mede | Tipo |
| --- | --- | --- |
| Frequência de deploy | Com que frequência o time coloca código em produção | Velocidade |
| Lead time de mudança | Tempo do commit até a produção | Velocidade |
| Taxa de falha de mudança | Porcentagem de deploys que causam incidente, rollback ou correção urgente | Estabilidade |
| Tempo de recuperação | Quanto tempo leva para restaurar o serviço após uma falha | Estabilidade |

A descoberta mais importante da pesquisa: velocidade e estabilidade **não competem**. Os melhores times fazem deploys pequenos e frequentes e, justamente por isso, falham menos e se recuperam mais rápido: cada mudança é pequena, fácil de entender, de testar e de reverter.

**Como medir na prática?** Frequência de deploy e lead time saem do histórico do pipeline (quando cada commit chegou à produção). Taxa de falha e tempo de recuperação exigem registrar incidentes e ligá-los aos deploys que os causaram, o que os postmortems (aula 17.9) já fazem. Comece simples, mesmo que manual e aproximado: a tendência ao longo dos meses importa mais que a precisão.

As pesquisas mais recentes do DORA também destacam fatores que não aparecem nessas métricas, como a cultura do time, a qualidade da documentação e o foco no usuário. As quatro métricas são indicadores, não o objetivo.

Como usar as métricas: para encontrar os **gargalos do time** (o lead time é alto porque os pull requests esperam três dias por revisão? porque o deploy é manual e semanal?) e acompanhar a melhoria ao longo do tempo. **Nunca** para comparar times diferentes ou avaliar pessoas: métricas usadas como meta individual deixam de medir o que deveriam (a Lei de Goodhart).

**Exercício:** calcule as quatro métricas do seu time nos últimos três meses, mesmo que de forma aproximada (histórico do Git, do pipeline e dos incidentes). Identifique o maior gargalo e escreva uma proposta de melhoria com uma meta para o próximo trimestre.

- [ ] Sei as quatro métricas DORA
- [ ] Sei medir as métricas do meu time e usá-las para encontrar gargalos
- [ ] Sei por que não usar as métricas para avaliar pessoas
- [ ] Sei de onde tirar os dados para cada métrica

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-35 — DORA metrics for the project](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-35-dora-metrics-for-the-project.md)

---

[← 18.8 Ambientes](08-ambientes.md) · [← Índice](README.md) · [18.10 Segurança da cadeia de suprimentos →](10-seguranca-da-cadeia-de-suprimentos.md)

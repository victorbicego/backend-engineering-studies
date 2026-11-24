# 18.9 Métricas DORA

O programa de pesquisa DORA (DevOps Research and Assessment) estudou milhares de times e identificou métricas que distinguem os de alto desempenho. Hoje (segundo o guia em dora.dev) são **cinco** métricas, em dois grupos, vazão e instabilidade:

| Métrica | O que mede | Grupo |
| --- | --- | --- |
| Frequência de deploy | Com que frequência o time coloca código em produção | Vazão |
| Lead time de mudança | Tempo do commit até a produção | Vazão |
| Tempo de recuperação de deploy com falha (*failed deployment recovery time*) | Quanto tempo leva para se recuperar de um deploy que falhou e exigiu intervenção imediata | Vazão |
| Taxa de falha de mudança | Porcentagem de deploys que exigem intervenção imediata (rollback ou correção urgente) | Instabilidade |
| Taxa de retrabalho de deploy (*deployment rework rate*) | Porcentagem de deploys não planejados, feitos como consequência de um incidente em produção | Instabilidade |

Uma história rápida, porque cai em entrevista e em material antigo: a pesquisa começou com **quatro** métricas (as "four keys"), em que a quarta era o "tempo de recuperação" (MTTR), medido para qualquer falha do serviço. O DORA depois passou a medir só a recuperação de **deploys que falham** (o que dá menos ruído e conecta a métrica ao processo de entrega), e o relatório de 2024 incluiu a taxa de retrabalho como quinta métrica. O relatório de 2025 também abandonou as faixas "elite, alta, média e baixa" em favor de **arquétipos de equipe**, que combinam as métricas de entrega com o bem-estar do time. Ao citar números, diga de qual ano de pesquisa eles vêm.

**Não confunda as duas siglas.** DORA, aqui, é a pesquisa sobre desempenho de entrega de software. **DORA** também é o *Digital Operational Resilience Act*, o regulamento da União Europeia (UE 2022/2554, aplicável desde 17/01/2025) sobre resiliência operacional digital de entidades financeiras, que exige gestão de risco de TI, notificação de incidentes graves e controle de fornecedores de tecnologia. Em entrevistas de fintech na Europa, vale perguntar de qual DORA se está falando.

A descoberta mais importante da pesquisa: velocidade e estabilidade **não competem**. Os melhores times fazem deploys pequenos e frequentes e, justamente por isso, falham menos e se recuperam mais rápido: cada mudança é pequena, fácil de entender, de testar e de reverter.

**Como medir na prática?** Frequência de deploy e lead time saem do histórico do pipeline (quando cada commit chegou à produção). Taxa de falha, retrabalho e tempo de recuperação exigem registrar incidentes e ligá-los aos deploys que os causaram, o que os postmortems (aula 17.9) já fazem. Existem ferramentas que calculam tudo isso a partir do Git, do pipeline e do registro de incidentes (Four Keys, do próprio DORA, os painéis do GitHub e do GitLab, Sleuth e outras). Comece simples, mesmo que manual e aproximado: a tendência ao longo dos meses importa mais que a precisão.

As pesquisas mais recentes do DORA também destacam fatores que não aparecem nessas métricas, como a cultura do time, a qualidade da documentação e o foco no usuário. As cinco métricas são indicadores, não o objetivo.

Como usar as métricas: para encontrar os **gargalos do time** (o lead time é alto porque os pull requests esperam três dias por revisão? porque o deploy é manual e semanal?) e acompanhar a melhoria ao longo do tempo. **Nunca** para comparar times diferentes ou avaliar pessoas: métricas usadas como meta individual deixam de medir o que deveriam (a Lei de Goodhart).

**Exercício:** calcule as cinco métricas do seu time nos últimos três meses, mesmo que de forma aproximada (histórico do Git, do pipeline e dos incidentes). Identifique o maior gargalo e escreva uma proposta de melhoria com uma meta para o próximo trimestre.

- [ ] Sei as cinco métricas DORA, como elas evoluíram e a diferença entre o DORA da pesquisa e o DORA regulatório
- [ ] Sei medir as métricas do meu time e usá-las para encontrar gargalos
- [ ] Sei por que não usar as métricas para avaliar pessoas
- [ ] Sei de onde tirar os dados para cada métrica

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-35 — DORA metrics for the project](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-35-dora-metrics-for-the-project.md)

**Versões verificadas em nov/2026:** modelo de cinco métricas do guia do DORA (dora.dev); relatório DORA 2025; Regulamento (UE) 2022/2554 (DORA regulatório).

---

[← 18.8 Ambientes](08-ambientes.md) · [← Índice](README.md) · [18.10 Segurança da cadeia de suprimentos →](10-seguranca-da-cadeia-de-suprimentos.md)

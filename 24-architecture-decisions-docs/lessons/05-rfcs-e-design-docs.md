# 24.5 RFCs e design docs

Para mudanças maiores, que afetam vários times ou levam semanas, escreva um **design doc** ou uma **RFC** antes de implementar, e colete feedback (tópico 26 detalha a escrita). Estrutura comum:

1. Contexto e problema (com números).
2. Objetivos e não objetivos.
3. Proposta, com diagramas.
4. Alternativas consideradas e por que foram descartadas.
5. Riscos, perguntas em aberto e como serão respondidas.
6. Plano de rollout e de rollback; métricas de sucesso.
7. Impacto em outros times, na operação, em custos e em segurança.

O processo importa tanto quanto o documento:

- O autor define **revisores** (incluindo os times afetados e alguém com visão de arquitetura) e um **prazo** para comentários.
- As discussões acontecem **por escrito**, no próprio documento.
- O autor responde a cada comentário: concordando, explicando ou mudando o documento.
- Existe uma pessoa ou um fórum que **decide** quando não há consenso.
- A decisão final vira um **ADR**, e o documento é marcado como aceito, rejeitado ou substituído.

Sem prazo e sem alguém que decida, RFCs ficam abertas por meses e a discussão se repete. Um quadro com as RFCs abertas, os seus prazos e os seus status ajuda a organização a acompanhar.

**Por que escrever antes de implementar?** Porque mudar uma ideia num documento custa uma conversa; mudar depois de semanas de código custa semanas. E escrever obriga a pensar: muitas propostas que pareciam claras na cabeça mostram lacunas quando precisam ser explicadas por escrito, com alternativas e riscos. Um bom sinal é quando o próprio autor muda a proposta enquanto escreve.

**Não é burocracia demais?** Para mudanças pequenas, sim, e por isso a RFC é para mudanças que afetam vários times ou levam semanas. O tamanho do documento acompanha o tamanho da mudança: duas páginas costumam bastar.

**Exercício:** escreva uma RFC para uma mudança relevante do seu time (ou do projeto integrador, como a introdução de sagas), defina revisores e um prazo de uma semana, conduza a revisão por escrito e registre a decisão final num ADR.

- [ ] Sei a estrutura de um design doc
- [ ] Sei conduzir uma RFC até a decisão, com prazo e responsável
- [ ] Sei quando uma mudança justifica uma RFC e quando não

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-23 — RFC for multi-tenancy](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-23-rfc-for-multi-tenancy.md)

---

[← 24.4 Documentação viva](04-documentacao-viva.md) · [← Índice](README.md) · [24.6 Avaliação de arquitetura →](06-avaliacao-de-arquitetura.md)

# 24.5 RFCs e design docs

Para mudanças maiores, que afetam vários times ou levam semanas, escreva um **design doc** ou uma **RFC** antes de implementar, e colete feedback. Esta aula trata do **processo** (quem revisa, quem decide, como termina); a **escrita** do documento é o assunto das aulas 26.4 e 26.5, e o template completo está na 26.4. Em resumo, os dois documentos cobrem:

1. Resumo, contexto e problema (com números).
2. Objetivos e não objetivos.
3. Proposta, com diagramas.
4. Alternativas consideradas e por que foram descartadas.
5. Riscos, perguntas em aberto e como serão respondidas.
6. Plano de rollout e de rollback; métricas de sucesso.
7. Impacto em outros times, na operação, em custos e em segurança.

**ADR, design doc e RFC não são sinônimos.** Um design doc é a proposta detalhada, escrita para os revisores do próprio time; uma RFC é um design doc aberto para comentários de outros times e da organização, com prazo e decisor; o ADR registra, depois, só a decisão tomada.

| | ADR | Design doc | RFC |
| --- | --- | --- | --- |
| Escopo | Uma decisão | Uma mudança ou projeto de um time | Mudança que atravessa times ou a organização |
| Audiência | Quem mantém o sistema no futuro | Revisores do time e vizinhos diretos | Todos os times afetados |
| Quando é escrito | Durante ou logo depois da decisão | Antes de implementar | Antes de decidir, com prazo para comentários |
| Ciclo de vida | Imutável; só muda o status | Vivo até a implementação; depois vira histórico | Aberto → aceito, rejeitado ou substituído |
| Tamanho típico | 1 a 2 páginas | 2 a 6 páginas | 2 a 6 páginas |

O processo importa tanto quanto o documento:

- O autor define **revisores** (incluindo os times afetados e alguém com visão de arquitetura) e um **prazo** para comentários.
- As discussões acontecem **por escrito**, no próprio documento.
- O autor responde a cada comentário: concordando, explicando ou mudando o documento.
- Existe uma pessoa ou um fórum que **decide** quando não há consenso: o *approver* do modelo DACI (aula 25.4), nomeado no topo do documento.
- Silêncio não é aprovação, mas pode ser um **consenso tácito com prazo**: "sem objeções até quinta, a proposta segue". O prazo explícito transforma o silêncio numa decisão consciente.
- A decisão final vira um **ADR**, e o documento é marcado como aceito, rejeitado ou substituído.

Sem prazo e sem alguém que decida, RFCs ficam abertas por meses e a discussão se repete. Um quadro com as RFCs abertas, os seus prazos e os seus status ajuda a organização a acompanhar.

**Por que escrever antes de implementar?** Porque mudar uma ideia num documento custa uma conversa; mudar depois de semanas de código custa semanas. E escrever obriga a pensar: muitas propostas que pareciam claras na cabeça mostram lacunas quando precisam ser explicadas por escrito, com alternativas e riscos. Um bom sinal é quando o próprio autor muda a proposta enquanto escreve.

**Não é burocracia demais?** Para mudanças pequenas, sim, e por isso a RFC é para mudanças que afetam vários times ou levam semanas. O tamanho do documento acompanha o tamanho da mudança: duas páginas costumam bastar. Uma RFC também é cara demais quando a decisão é reversível e barata (aula 24.1), quando só um time é afetado (um design doc basta), ou quando já existe um golden path (aula 24.8) que resolve o caso. Uma alternativa mais leve, descrita na aula 24.8, é o *advice process*: quem vai executar decide, depois de pedir conselho às pessoas afetadas e entendidas.

**Exercício:** pegue cinco mudanças recentes (ou previstas) do seu time e classifique cada uma como "só pull request", ADR, design doc ou RFC, justificando pela tabela acima. Depois escolha a maior delas (ou a introdução de sagas, no projeto integrador), conduza-a como RFC com revisores e prazo de uma semana, e registre a decisão final num ADR. Aqui o foco é o processo (quem decide, prazo, status); o treino de escrita e de resposta a comentários está na aula 26.5.

- [ ] Sei a estrutura de um design doc
- [ ] Sei a diferença entre ADR, design doc e RFC
- [ ] Sei conduzir uma RFC até a decisão, com prazo e responsável
- [ ] Sei quando uma mudança justifica uma RFC e quando não

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-23 — RFC for multi-tenancy](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-23-rfc-for-multi-tenancy.md)

---

[← 24.4 Documentação viva](04-documentacao-viva.md) · [← Índice](README.md) · [24.6 Avaliação de arquitetura →](06-avaliacao-de-arquitetura.md)

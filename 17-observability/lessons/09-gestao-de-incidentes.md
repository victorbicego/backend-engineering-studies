# 17.9 Gestão de incidentes

Durante um incidente, organização vale mais que heroísmo individual:

- Um **incident commander** coordena: decide prioridades, distribui tarefas, chama mais pessoas. Não precisa ser quem conserta, e muitas vezes é melhor que não seja.
- Alguém cuida da **comunicação**: atualizações para stakeholders e para o atendimento em intervalos regulares (por exemplo, a cada 30 minutos), mesmo que seja "ainda investigando".
- O objetivo número um é **mitigar**, não encontrar a causa raiz: rollback do último deploy, desligar uma feature flag, escalar, desviar tráfego, ativar um fallback. A investigação profunda vem depois que os usuários pararam de sofrer.
- Registre a **linha do tempo** enquanto acontece (num canal dedicado), com horários: vai ser essencial no postmortem.

**Quão grave é?** Combine níveis de **severidade** antes do primeiro incidente, para que ninguém precise discutir na hora quem acordar. Um exemplo:

| Nível | Critério | Resposta |
|---|---|---|
| SEV1 | jornada crítica fora para muitos usuários (ninguém consegue pagar), dados expostos ou corrompidos | chamar o on-call na hora, a qualquer hora; incident commander; comunicação a cada 30 min; postmortem obrigatório |
| SEV2 | jornada crítica degradada ou fora para parte dos usuários (um provedor, um credor) | on-call na hora em horário comercial, ou se piorar; postmortem obrigatório |
| SEV3 | problema com contorno, sem impacto relevante para usuários | próximo dia útil; postmortem opcional |
| SEV4 | incômodo interno | backlog normal |

**On-call sustentável.** O plantão é uma rotação (uma semana por pessoa, com passagem de turno documentada: o que está aberto, o que está estranho), com regras para não esgotar ninguém: compensação pelo plantão, folga depois de uma noite acordado, e o número de chamadas fora do horário acompanhado como uma métrica do time. Muitos alertas noturnos são uma dívida a pagar, não uma característica do sistema (aula 17.8). Dois números ajudam a acompanhar a evolução: o **MTTD** (tempo médio até detectar) e o **MTTR** (tempo médio até restaurar o serviço); o postmortem do exemplo tem um MTTD de 6 minutos e um MTTR de 47.

**Comunicação para fora.** Para incidentes que os usuários percebem, uma **página de status** pública (ou para os credores) evita uma enxurrada de chamados e mostra transparência. E alguns incidentes têm prazo legal: um vazamento de dados pessoais precisa ser notificado à autoridade de proteção de dados em até **72 horas** (GDPR, aula 19.10), e empresas do setor financeiro na UE têm prazos próprios para incidentes graves de TIC (DORA), assim como setores cobertos pela NIS2. O runbook de incidentes precisa dizer quem decide e quem notifica.

**Por que mitigar antes de entender?** Porque cada minuto de investigação com o sistema quebrado é um minuto de usuários afetados (e de error budget consumido). Se o problema começou logo depois de um deploy, o rollback quase sempre é a primeira ação, mesmo sem ter certeza de que o deploy é a causa: ele é rápido, de baixo risco, e elimina uma hipótese. A causa raiz continua sendo investigada, com calma, depois.

Depois, um **postmortem sem culpados**:

```markdown
# Postmortem: pagamentos SEPA falhando — 2026-10-07

## Resumo
Das 14h05 às 14h52, 38% dos pagamentos SEPA falharam (cerca de 2.100 pagamentos; 47 minutos).
## Impacto
Devedores viram erro no portal; 12% tentaram de novo e conseguiram após a correção. SLO de pagamentos (99,9% em 30 dias): cerca de 41% do budget mensal consumido (38% de falhas por 47 minutos equivalem a ~18 minutos de falha total, contra 43 minutos permitidos).
## Linha do tempo
14h02 deploy da versão 3f9a2c1 · 14h05 primeiros erros · 14h11 alerta de burn rate · 14h19 correlação com o deploy · 14h24 rollback iniciado · 14h52 taxa de erro normalizada
## Causas contribuintes
- Mudança no formato do campo de referência do mandato, incompatível com o provedor
- Teste de contrato com o provedor não cobria esse campo
- O canary avaliava só a latência, não a taxa de erro por provedor
## O que funcionou / o que atrapalhou
+ Alerta de burn rate disparou em 6 minutos  - O rollback levou 28 minutos por causa da fila de deploys
## Ações
- [ ] Incluir o campo no teste de contrato (Ana, até 14/10)
- [ ] Canary analisar taxa de erro por provedor (João, até 21/10)
- [ ] Rollback com prioridade na fila de deploys (time de plataforma, até 28/10)
```

"Sem culpados" não significa sem responsabilidade: significa focar em **por que o sistema permitiu o erro** (faltou um teste, uma verificação, um alerta), e não em quem errou. Assim as pessoas relatam problemas e erros abertamente, e o sistema melhora de verdade.

**Causas contribuintes, não causa raiz.** Repare que o exemplo lista várias causas, e não uma só. Incidentes em sistemas complexos quase nunca têm uma única causa: o bug passou porque faltava um teste, o teste faltava porque o contrato não cobria o campo, o canary não pegou porque olhava só a latência. Cada uma é um lugar onde o sistema poderia ter impedido o problema, e cada ação do postmortem fecha uma delas. As ações precisam ter dono e prazo, e ser acompanhadas até o fim; um postmortem com ações que ninguém faz é só um documento.

**Exercício:** conduza uma simulação de incidente com colegas (ou sozinho, no projeto integrador): alguém injeta uma falha, outra pessoa atua como incident commander, e ao final escrevam o postmortem completo seguindo o modelo acima.

- [ ] Sei os papéis numa resposta a incidente
- [ ] Sei priorizar mitigação antes de causa raiz
- [ ] Sei escrever um postmortem sem culpados
- [ ] Sei por que um incidente tem várias causas contribuintes, e não uma causa raiz
- [ ] Sei definir níveis de severidade, organizar um on-call sustentável e acompanhar MTTD e MTTR
- [ ] Sei quando um incidente exige notificação regulatória (GDPR, DORA)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-27 — Simulated incident and postmortem](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-27-simulated-incident-and-postmortem.md)

---

[← 17.8 Alertas](08-alertas.md) · [← Índice](README.md) · [17.10 Profiling contínuo →](10-profiling-continuo.md)

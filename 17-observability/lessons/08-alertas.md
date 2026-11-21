# 17.8 Alertas

Um bom alerta segue três regras:

1. **Alerta sobre sintomas, não sobre causas.** Os usuários sentem erros e lentidão, não CPU a 80%. CPU alta sem impacto no usuário não deve acordar ninguém; pode ser um aviso para o horário comercial, ou nem isso.
2. **É acionável:** quem recebe sabe o que fazer. Todo alerta tem um **runbook** ligado: o que verificar primeiro, possíveis causas, como mitigar, quem chamar.
3. **É urgente na medida certa:** alertas que acordam alguém de madrugada são só para o que não pode esperar.

Alertas de **burn rate** medem a **velocidade** com que o error budget está sendo consumido, em vez de um limite fixo de erro. Uma configuração comum, para um SLO de 30 dias, usa duas janelas para cada severidade:

| Severidade | Burn rate | Significa | Janelas |
| --- | --- | --- | --- |
| Urgente (acordar alguém) | 14,4 | O budget mensal inteiro acabaria em cerca de 2 dias | Última 1 hora **e** últimos 5 minutos |
| Urgente | 6 | Acabaria em cerca de 5 dias | Últimas 6 horas **e** últimos 30 minutos |
| Aviso (horário comercial) | 1 | Consumo no ritmo exato do budget | Últimos 3 dias **e** últimas 6 horas |

**Por que não um alerta simples, como "taxa de erros acima de 1%"?** Porque ele não diz se aquilo importa: 1% de erros por 2 minutos consome uma parte pequena do budget mensal; 1% por 3 dias consome todo o budget de um SLO de 99%. O alerta simples dispara demais para problemas curtos (acordando pessoas por nada) e de menos para problemas pequenos e persistentes. O burn rate mede o que interessa: no ritmo atual, quando o SLO seria violado?

A janela longa garante que o problema é significativo; a curta garante que ele **ainda está acontecendo** (o alerta para de disparar logo depois que o problema é resolvido). Ferramentas como o Sloth ou o Pyrra geram essas regras a partir da definição do SLO.

Revise os alertas regularmente: um alerta que dispara e é ignorado deve ser corrigido ou removido. **Fadiga de alertas** (receber tantos alertas que eles viram ruído) faz o time perder o alerta que importa.

**E os alertas de causa, como o disco enchendo?** Alguns problemas de causa precisam de alerta, porque vão virar sintomas graves e há tempo de agir antes: um disco ou um certificado prestes a expirar, um slot de replicação acumulando WAL (aula 13.7), um DLT crescendo (aula 9.7). A regra é que eles sejam **preditivos e acionáveis**, e normalmente de prioridade de horário comercial.

**Exercício:** gere com o Sloth (ou escreva à mão) as regras de burn rate para os SLOs do exercício anterior, com runbook para cada uma. Simule uma degradação de 5% de erros e outra de 0,5%, e observe quais alertas disparam e quando.

- [ ] Sei a diferença entre alertar sintomas e causas
- [ ] Sei configurar alertas de burn rate com duas janelas
- [ ] Todo alerta meu tem um runbook
- [ ] Sei por que um limite fixo de erro gera alertas demais e de menos
- [ ] Mantenho alertas de causa só quando são preditivos e acionáveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-26 — SLOs, error budgets and burn-rate alerts](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-26-slos-error-budgets-and-burn-rate-alerts.md)

---

[← 17.7 SLI, SLO e error budget](07-sli-slo-e-error-budget.md) · [← Índice](README.md) · [17.9 Gestão de incidentes →](09-gestao-de-incidentes.md)

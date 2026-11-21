# 17.7 SLI, SLO e error budget

- **SLI** (indicador de nível de serviço): uma medida da experiência do usuário, normalmente a proporção de eventos bons. Exemplo: "proporção das requisições de pagamento que terminam com sucesso em menos de 500 ms".
- **SLO** (objetivo): a meta para o SLI num período. Exemplo: "99,9% em 30 dias corridos".
- **Error budget** (orçamento de erros): o quanto se pode falhar sem violar o SLO.

| SLO (30 dias) | Indisponibilidade permitida |
| --- | --- |
| 99% | cerca de 7 horas e 12 minutos |
| 99,5% | cerca de 3 horas e 36 minutos |
| 99,9% | cerca de 43 minutos |
| 99,95% | cerca de 22 minutos |
| 99,99% | cerca de 4 minutos |

O error budget transforma a eterna discussão "velocidade ou estabilidade?" numa decisão com dados: se o budget está sobrando, o time pode arriscar mais (deploys frequentes, experimentos); se acabou ou está acabando, a prioridade passa a ser estabilidade (correções, melhorias de resiliência, deploys mais cautelosos).

**SLO não é SLA.** O SLA é um contrato com um cliente, com consequências (multas, créditos) se for descumprido. O SLO é uma meta interna, normalmente mais rigorosa que o SLA, para que o time perceba e reaja antes de descumprir o contrato. Muitos serviços internos têm SLOs sem nenhum SLA.

**Por que não 100%?** Cada "nove" a mais custa muito mais que o anterior (redundância, processos, cuidado em cada mudança), e os usuários não percebem a diferença entre 99,99% e 100%, porque a rede, o celular e o provedor de internet deles falham mais que isso. Além disso, 100% significa zero budget, e qualquer mudança passa a ser um risco inaceitável.

Boas práticas: meça os SLIs o mais perto possível do usuário (no load balancer ou no gateway, não só dentro do serviço, que não vê as requisições que nem chegaram); escolha **poucos** SLOs, para as jornadas que mais importam (pagar, consultar a dívida, criar um acordo); combine-os com o negócio; e não persiga 100%, que é caro demais e impede qualquer mudança. Um SLO um pouco melhor que o necessário para os usuários é o ideal.

```promql
# SLI: proporção de requisições de pagamento rápidas e sem erro, nos últimos 30 dias
sum(rate(http_server_requests_seconds_bucket{uri="/pagamentos", status!~"5..", le="0.5"}[30d]))
/
sum(rate(http_server_requests_seconds_count{uri="/pagamentos"}[30d]))
```

**Exercício:** defina, com justificativa, SLIs e SLOs para três jornadas do projeto integrador. Calcule o error budget de cada um, crie um painel mostrando o budget restante, e escreva qual seria a política do time quando ele acabar.

- [ ] Sei definir um SLI do ponto de vista do usuário
- [ ] Sei calcular o error budget de um SLO
- [ ] Sei usar o error budget para priorizar
- [ ] Sei a diferença entre SLO e SLA

---

[← 17.6 Correlação](06-correlacao.md) · [← Índice](README.md) · [17.8 Alertas →](08-alertas.md)

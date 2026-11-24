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

Boas práticas: meça os SLIs o mais perto possível do usuário (no load balancer ou no gateway, não só dentro do serviço, que não vê as requisições que nem chegaram); escolha **poucos** SLOs, para as jornadas que mais importam (pagar, consultar a dívida, criar um acordo); e combine-os com o negócio. Um SLO um pouco melhor que o necessário para os usuários é o ideal.

**Jornada ou serviço?** O usuário não vê serviços, vê jornadas: "pagar a parcela" passa pelo gateway, pelo serviço de acordos e pelo provedor de pagamento. O SLO principal deve ser o da **jornada**; os SLOs por serviço servem para cada time saber a sua parte. E a conta das dependências é implacável: se a jornada depende em série de três serviços com 99,9% cada, a disponibilidade composta fica em torno de 99,9% × 99,9% × 99,9% ≈ 99,7%. Um serviço não pode prometer mais do que as dependências obrigatórias dele permitem, a não ser que as torne opcionais (fallback, aula 12.7). Para fluxos **assíncronos**, o SLI típico é de frescor ou de tempo de ponta a ponta ("95% dos pagamentos aparecem no saldo em menos de 2 minutos"), medido com o horário do evento.

Para o PromQL, não calcule o SLI com `rate(...[30d])` direto: com 30 dias de dados brutos, a consulta é muito cara, e o painel e o alerta ficam lentos. O padrão é uma **regra de gravação** (*recording rule*) que calcula a proporção em janelas curtas, e uma média dela na janela longa:

```yaml
# Regra de gravação no Prometheus: proporção de eventos bons a cada 5 minutos
groups:
  - name: slo-pagamentos
    rules:
      - record: sli:pagamentos_bons:ratio_rate5m
        expr: |
          sum(rate(http_server_requests_seconds_bucket{uri="/pagamentos", status!~"5..", le="0.5"}[5m]))
          /
          sum(rate(http_server_requests_seconds_count{uri="/pagamentos"}[5m]))
```

```promql
# SLI nos últimos 30 dias, a partir da regra gravada
avg_over_time(sli:pagamentos_bons:ratio_rate5m[30d])
```

Dois detalhes desta definição: as respostas 4xx contam como **boas** (são erros de quem chamou, não do serviço; é uma escolha comum, mas precisa ser explícita), e a faixa `le="0.5"` só existe se o histograma estiver publicado (aula 17.3). A média das proporções é uma aproximação (cada janela de 5 minutos pesa igual, com muito ou pouco tráfego); ferramentas como o **Sloth** e o **Pyrra** geram essas regras, e os alertas de *burn rate* da aula 17.8, a partir de uma definição simples do SLO.

**Exercício:** defina, com justificativa, SLIs e SLOs para três jornadas do projeto integrador. Calcule o error budget de cada um, crie um painel mostrando o budget restante, e escreva qual seria a política do time quando ele acabar.

- [ ] Sei definir um SLI do ponto de vista do usuário
- [ ] Sei calcular o error budget de um SLO
- [ ] Sei usar o error budget para priorizar
- [ ] Sei a diferença entre SLO e SLA
- [ ] Sei por que o SLO principal é o da jornada e como as dependências limitam a disponibilidade
- [ ] Sei calcular o SLI com regras de gravação em vez de `rate` em 30 dias

**Versões verificadas em nov/2026:** Prometheus 3, Sloth, Pyrra

---

[← 17.6 Correlação](06-correlacao.md) · [← Índice](README.md) · [17.8 Alertas →](08-alertas.md)

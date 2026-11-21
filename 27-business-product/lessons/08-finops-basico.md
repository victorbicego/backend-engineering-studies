# 27.8 FinOps básico

**FinOps** é a prática de tornar os custos de nuvem visíveis e de responsabilidade de quem os gera, unindo engenharia, finanças e produto. O básico:

1. **Visibilidade:** tags em todos os recursos (time, serviço, ambiente), e relatórios de custo por time e por serviço.
2. **Responsabilidade:** cada time conhece e acompanha o próprio custo, como acompanha latência e erros.
3. **Alertas e orçamentos:** AWS Budgets ou equivalentes, com alertas para crescimentos inesperados.
4. **Revisões periódicas** (mensais) do custo e das oportunidades de economia.

Otimizações frequentes, da mais fácil à mais trabalhosa:

| Otimização | Economia típica |
| --- | --- |
| Apagar recursos esquecidos (ambientes de teste, volumes e snapshots órfãos, IPs não usados) | Imediata e sem risco |
| Desligar ambientes de desenvolvimento fora do horário | Até cerca de 65% do custo desses ambientes |
| Ajustar o tamanho de instâncias e containers ao uso real (rightsizing) | Frequentemente de 20% a 40% |
| Políticas de retenção de logs e de dados; reduzir logs de baixo valor | Depende do volume; logs costumam ser um custo grande |
| Savings Plans ou reservas para a carga estável | Grande, em troca de compromisso de 1 a 3 anos |
| Spot para jobs em lote e workers tolerantes a interrupção | Até cerca de 90% nesses workloads |
| Reduzir transferência de dados entre zonas e o uso do NAT Gateway (VPC endpoints) | Depende da arquitetura; às vezes surpreendente |

Um engenheiro que conhece o custo do próprio serviço e propõe economias concretas ganha muita credibilidade com a gestão.

**Cortar custo sempre vale a pena?** Não. Uma economia que aumenta o risco (remover a réplica Multi-AZ do banco de pagamentos, reduzir a retenção de backups abaixo do exigido) ou que consome semanas do time para economizar pouco não compensa. Compare a economia anual com o esforço e com o risco, como qualquer outra prioridade (aula 27.4). As melhores oportunidades costumam ser as sem risco: recursos esquecidos e instâncias superdimensionadas.

**Exercício:** levante o custo mensal dos serviços do seu time por categoria (computação, banco, logs, transferência), identifique as três maiores oportunidades de economia da tabela, estime o valor de cada uma, e implemente a mais simples.

- [ ] Sei o que é FinOps e as otimizações mais comuns
- [ ] Sei quanto custam os serviços do meu time
- [ ] Avalio economias de custo considerando esforço e risco

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-08 — Cost per service and one optimisation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-08-cost-per-service-and-one-optimisation.md)

---

[← 27.7 Discovery e experimentação](07-discovery-e-experimentacao.md) · [← Índice](README.md) · [27.9 Contexto regulatório →](09-contexto-regulatorio.md)

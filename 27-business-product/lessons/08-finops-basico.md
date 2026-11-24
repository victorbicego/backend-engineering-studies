# 27.8 FinOps básico

**FinOps** é a prática de tornar os custos de nuvem visíveis e de responsabilidade de quem os gera, unindo engenharia, finanças e produto. A FinOps Foundation descreve a jornada em três fases que se repetem: **Inform** (enxergar e alocar o custo), **Optimize** (reduzir desperdício e negociar melhores tarifas) e **Operate** (tornar isso rotina, com metas e responsáveis). O básico:

1. **Visibilidade:** tags em todos os recursos (time, serviço, ambiente), e relatórios de custo por time e por serviço. Há dois modelos de alocação: *showback* (mostra ao time quanto ele gasta, sem cobrar) e *chargeback* (o custo entra de fato no orçamento do time). Comece pelo showback. Em Kubernetes, a alocação por namespace usa o que cada workload **reserva** (requests), não só o que usa (aula 14.4).
2. **Responsabilidade:** cada time conhece e acompanha o próprio custo, como acompanha latência e erros.
3. **Alertas e orçamentos:** AWS Budgets ou equivalentes, com alertas para crescimentos inesperados.
4. **Revisões periódicas** (mensais) do custo e das oportunidades de economia.
5. **Custo unitário (unit economics):** custo total dividido por uma unidade de negócio, como "custo de infraestrutura por pagamento processado" ou "por caso trabalhado". É o número que a aula 27.3 pede e o que permite dizer se a infraestrutura cresce mais rápido que o negócio.

Otimizações frequentes, da mais fácil à mais trabalhosa (os percentuais são **típicos ou heurísticos**, exceto onde a AWS os publica; meça no seu ambiente):

| Otimização | Economia típica |
| --- | --- |
| Apagar recursos esquecidos (ambientes de teste, volumes e snapshots órfãos, Elastic IPs e outros IPv4 públicos que ninguém usa mais) | Imediata e sem risco |
| Desligar ambientes de desenvolvimento fora do horário | Até cerca de 65% do custo desses ambientes (heurística: desligar noites e fins de semana) |
| Ajustar o tamanho de instâncias e containers ao uso real (rightsizing) | Frequentemente de 20% a 40% (heurística) |
| Políticas de retenção de logs e de dados; reduzir logs de baixo valor; ciclo de vida do S3 (mover dados antigos para classes mais baratas e expirar o que não é mais necessário) | Depende do volume; logs costumam ser um custo grande |
| Observabilidade: controlar a cardinalidade das métricas (labels com valores ilimitados, como ID de caso, multiplicam séries) e a amostragem de traces | Frequentemente grande em ferramentas que cobram por série ou por volume |
| Instâncias Graviton (ARM): a JVM roda bem em ARM, e a AWS publica melhor preço/desempenho que x86 | Varia por carga; teste antes de migrar tudo |
| Savings Plans ou reservas para a carga estável | Grande, em troca de compromisso de 1 a 3 anos (percentuais máximos publicados pela AWS variam por tipo de plano) |
| Spot para jobs em lote e workers tolerantes a interrupção | Até cerca de 90% nesses workloads (número da própria AWS) |
| Reduzir transferência de dados entre zonas e o uso do NAT Gateway (VPC endpoints) | Depende da arquitetura; às vezes surpreendente |

Sobre IPs: desde fevereiro de 2024 a AWS cobra **todo** endereço IPv4 público (cerca de 0,005 USD por hora cada, em uso ou não; confirme na página de preços de VPC). Por isso, além de apagar IPs soltos, a otimização relevante hoje é **reduzir a quantidade de IPv4 públicos** (por exemplo, colocar serviços atrás de um load balancer em vez de dar IP público a cada instância).

Um engenheiro que conhece o custo do próprio serviço e propõe economias concretas ganha muita credibilidade com a gestão.

**Cortar custo sempre vale a pena?** Não. Uma economia que aumenta o risco (remover a réplica Multi-AZ do banco de pagamentos, reduzir a retenção de backups abaixo do exigido) ou que consome semanas do time para economizar pouco não compensa. Compare a economia anual com o esforço e com o risco, como qualquer outra prioridade (aula 27.4). As melhores oportunidades costumam ser as sem risco: recursos esquecidos e instâncias superdimensionadas.

**Exercício:** levante o custo mensal dos serviços do seu time por categoria (computação, banco, logs, transferência), identifique as três maiores oportunidades de economia da tabela, estime o valor de cada uma, e implemente a mais simples.

- [ ] Sei o que é FinOps e as otimizações mais comuns
- [ ] Sei a diferença entre showback e chargeback e o que é custo unitário
- [ ] Sei quanto custam os serviços do meu time
- [ ] Avalio economias de custo considerando esforço e risco

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-08 — Cost per service and one optimisation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-08-cost-per-service-and-one-optimisation.md)

**Versões verificadas em nov/2026:** cobrança de IPv4 público na AWS (0,005 USD/h por endereço, desde 01/02/2024); FinOps Framework 2025 da FinOps Foundation

---

[← 27.7 Discovery e experimentação](07-discovery-e-experimentacao.md) · [← Índice](README.md) · [27.9 Contexto regulatório →](09-contexto-regulatorio.md)

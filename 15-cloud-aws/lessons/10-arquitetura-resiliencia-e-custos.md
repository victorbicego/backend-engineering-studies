# 15.10 Arquitetura, resiliência e custos

O **Well-Architected Framework** organiza as boas práticas em seis pilares, e a prova cobra muito esse raciocínio:

| Pilar | Pergunta central |
| --- | --- |
| Excelência operacional | Como operamos e melhoramos o sistema (IaC, observabilidade, runbooks)? |
| Segurança | Como protegemos dados e sistemas (IAM, criptografia, detecção)? |
| Confiabilidade | Como o sistema resiste a falhas e se recupera (Multi-AZ, backups, escala)? |
| Eficiência de performance | Usamos os recursos certos para a carga? |
| Otimização de custos | Pagamos só pelo que gera valor? |
| Sustentabilidade | Minimizamos o impacto ambiental do consumo de recursos? |

**Recuperação de desastres** é definida por dois números: o **RPO** (quantos dados podemos perder, medido em tempo: "no máximo 5 minutos de transações") e o **RTO** (quanto tempo podemos ficar fora: "no máximo 1 hora"). As estratégias, da mais barata à mais rápida:

| Estratégia | Como funciona | RTO típico | Custo |
| --- | --- | --- | --- |
| Backup e restore | Backups copiados para outra região; tudo é recriado na hora do desastre | Horas | Baixo |
| Pilot light | Dados replicados e infraestrutura mínima pronta na outra região | Dezenas de minutos | Médio |
| Warm standby | Uma versão reduzida do sistema rodando na outra região, pronta para escalar | Minutos | Alto |
| Multi-site ativo-ativo | As duas regiões atendem tráfego o tempo todo | Quase zero | Muito alto |

**Quem define o RPO e o RTO?** O negócio, a partir do custo da indisponibilidade e da perda de dados, e não a engenharia. O papel da engenharia é mostrar o custo de cada nível: "RTO de 1 hora custa X por mês; RTO de 5 minutos custa 4X". Para um sistema de cobrança, algumas horas fora podem ser toleráveis; perder pagamentos registrados normalmente não é, então o RPO tende a ser bem mais rigoroso que o RTO.

**Um plano de DR que nunca foi testado não existe.** Ensaie a recuperação regularmente (um game day, aula 12.9): restaurar o banco em outra região, subir os serviços, apontar o DNS. É comum descobrir dependências esquecidas (uma imagem que só existe no registry da região principal, um segredo que não foi replicado, um serviço fixo numa região).

**Custos:** os modelos de preço de computação são **on-demand** (flexível e mais caro), **Savings Plans** e instâncias reservadas (compromisso de 1 ou 3 anos com grande desconto, para a carga estável) e **Spot** (capacidade ociosa com até cerca de 90% de desconto, mas que pode ser retomada com 2 minutos de aviso; ótimo para jobs em lote e workers tolerantes a interrupção).

Vilões frequentes da conta: **NAT Gateway** (cobrança por hora e por GB processado; VPC endpoints ajudam), **transferência de dados** entre AZs e para a internet, recursos esquecidos (ambientes de teste, volumes e snapshots órfãos), logs em excesso no CloudWatch e instâncias superdimensionadas. Use **tags** por time e serviço, **AWS Budgets** com alertas, o **Cost Explorer** e o **Compute Optimizer**.

**Custo é responsabilidade do time que constrói.** Arquitetura e custo estão ligados: um serviço que faz uma chamada entre AZs por requisição, que guarda logs de debug por um ano ou que reserva o dobro de memória que usa paga por isso todos os meses. Acompanhe o custo por serviço como uma métrica do time (essa prática é chamada de FinOps), e trate um aumento inesperado como um bug.

**Exercício:** para o projeto integrador, defina RPO e RTO razoáveis, escolha a estratégia de recuperação de desastres e desenhe a arquitetura. Estime o custo mensal com o AWS Pricing Calculator para a operação normal e para a estratégia de DR, e proponha três otimizações de custo.

- [ ] Sei os seis pilares do Well-Architected
- [ ] Sei escolher a estratégia de DR a partir de RPO e RTO
- [ ] Sei os modelos de preço e os principais vilões de custo
- [ ] Sei que RPO e RTO são decisões de negócio, e que um plano de DR precisa ser testado

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-14 — Disaster recovery plan and cost estimate](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-14-disaster-recovery-plan-and-cost-estimate.md)

---

[← 15.9 Operação e segurança](09-operacao-e-seguranca.md) · [← Índice](README.md)

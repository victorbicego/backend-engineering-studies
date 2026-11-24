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

| Estratégia | Como funciona | RTO típico | Custo | Serviços da AWS que a viabilizam |
| --- | --- | --- | --- | --- |
| Backup e restore | Backups copiados para outra região; tudo é recriado na hora do desastre | Horas | Baixo | AWS Backup (cópia entre regiões e contas), snapshots do RDS copiados, replicação do S3 (CRR), replicação do ECR, IaC (tópico 16) para recriar |
| Pilot light | Dados replicados e infraestrutura mínima pronta na outra região | Dezenas de minutos | Médio | Aurora Global Database ou réplica de leitura entre regiões, CRR do S3, AWS Elastic Disaster Recovery (para servidores EC2) |
| Warm standby | Uma versão reduzida do sistema rodando na outra região, pronta para escalar | Minutos | Alto | Aurora Global Database com o serviço rodando com poucas tasks, Route 53 com health checks de failover, Route 53 Application Recovery Controller |
| Multi-site ativo-ativo | As duas regiões atendem tráfego o tempo todo | Quase zero | Muito alto | DynamoDB Global Tables, Aurora DSQL multi-região, Route 53 por latência ou peso |

Para dar ordem de grandeza ao RPO (segundo a AWS, verificado em nov/2026): a replicação do **Aurora Global Database** tem latência típica abaixo de 1 segundo entre regiões, e o failover do banco leva tipicamente menos de 1 minuto; o resto do RTO é a sua aplicação, o DNS e a sua equipe. Já o backup e restore tem RPO igual ao intervalo entre cópias (por exemplo, 24 horas). Replicação entre regiões é, em geral, **assíncrona**: um RPO perto de zero custa dinheiro e é uma decisão de negócio, como no parágrafo a seguir.

**Estabilidade estática.** Num desastre, os planos de controle (as APIs que criam instâncias, alteram DNS ou mudam permissões) são os primeiros a ficar sobrecarregados ou indisponíveis, justamente quando todo mundo tenta usá-los. Por isso, o failover **não pode depender de criar recursos novos na hora**: deixe a capacidade da região secundária **pré-provisionada** (o motivo de existir o warm standby), e use mecanismos do plano de dados, como os health checks e as respostas de DNS do Route 53 e as chaves de roteamento do Application Recovery Controller, que a AWS projeta para continuar funcionando mesmo quando o plano de controle está degradado. Esse mesmo princípio vale dentro de uma região: com duas AZs, cada uma já deve ter capacidade para a carga toda (aula 15.1), em vez de depender de o autoscaling criar instâncias durante a falha.

**Quem define o RPO e o RTO?** O negócio, a partir do custo da indisponibilidade e da perda de dados, e não a engenharia. O papel da engenharia é mostrar o custo de cada nível: "RTO de 1 hora custa X por mês; RTO de 5 minutos custa 4X". Para um sistema de cobrança, algumas horas fora podem ser toleráveis; perder pagamentos registrados normalmente não é, então o RPO tende a ser bem mais rigoroso que o RTO.

**Um plano de DR que nunca foi testado não existe.** Ensaie a recuperação regularmente (um game day, aula 12.9): restaurar o banco em outra região, subir os serviços, apontar o DNS. É comum descobrir dependências esquecidas (uma imagem que só existe no registry da região principal, um segredo que não foi replicado, um serviço fixo numa região).

**Custos:** os modelos de preço de computação são **on-demand** (flexível e mais caro), **Savings Plans** e instâncias reservadas (compromisso de 1 ou 3 anos com grande desconto, para a carga estável) e **Spot** (capacidade ociosa com até cerca de 90% de desconto, mas que pode ser retomada com 2 minutos de aviso; ótimo para jobs em lote e workers tolerantes a interrupção). Entre os compromissos há uma diferença importante:

| Alavanca | O que cobre | Observação |
| --- | --- | --- |
| Compute Savings Plans | EC2 (qualquer família, tamanho, região), **Fargate e Lambda** | Mais flexível; desconto de até cerca de 66% (página da AWS, nov/2026) |
| EC2 Instance Savings Plans e instâncias reservadas | Uma família de instância numa região (e RIs para o RDS, ElastiCache etc.) | Desconto maior, mas preso à família; o RDS usa instâncias reservadas próprias |
| Graviton (ARM) | EC2, Fargate, Lambda e RDS (o ganho de preço varia por serviço) | A AWS fala em até 20% de preço menor e até 40% de melhor preço-desempenho; em Java, costuma exigir só imagem multi-arquitetura, mas meça |
| Spot e Fargate Spot | Cargas tolerantes a interrupção | Desconto grande; não use para o serviço que não pode parar |
| Dimensionamento (Compute Optimizer) | Instâncias e tasks superdimensionadas | Costuma ser o ganho mais fácil |

Vilões frequentes da conta: **NAT Gateway** (cobrança por hora e por GB processado; VPC endpoints ajudam, aula 15.3), **transferência de dados** entre AZs (US$ 0,01 por GB em cada direção) e para a internet, **endereços IPv4 públicos** (US$ 0,005 por hora cada, desde 2024; afetam load balancers, NAT e IPs elásticos), recursos esquecidos (ambientes de teste, volumes e snapshots órfãos), logs em excesso no CloudWatch e instâncias superdimensionadas. Use **tags** por time e serviço, **AWS Budgets** com alertas, o **Cost Explorer** e o **Compute Optimizer**.

**Conta de exemplo** (preços de us-east, nov/2026, só para ordem de grandeza): um serviço que troca 2 TB por mês entre AZs paga 2.000 GB × US$ 0,02 = **US$ 40**; um ALB com 3 endereços IPv4 públicos custa 3 × 730 h × US$ 0,005 ≈ **US$ 11** só de IPs; um NAT Gateway por onde passam 1 TB por mês custa cerca de US$ 33 de hora mais US$ 45 de processamento (1.000 GB × US$ 0,045) = **US$ 78**. E uma carga de US$ 1.000 por mês em instâncias x86 equivalentes custaria perto de US$ 800 em Graviton, se o desconto de até 20% valer para o seu caso. Nenhum desses itens é grande sozinho; juntos, são a diferença entre uma conta prevista e uma surpresa.

**Custo é responsabilidade do time que constrói.** Arquitetura e custo estão ligados: um serviço que faz uma chamada entre AZs por requisição, que guarda logs de debug por um ano ou que reserva o dobro de memória que usa paga por isso todos os meses. Acompanhe o custo por serviço como uma métrica do time (essa prática é chamada de FinOps), e trate um aumento inesperado como um bug.

**Exercício:** para o projeto integrador, defina RPO e RTO razoáveis, escolha a estratégia de recuperação de desastres, mapeie cada componente (banco, documentos, imagens, DNS) ao serviço da AWS que o protege, e desenhe a arquitetura, apontando o que garante a estabilidade estática do failover. Estime o custo mensal com o AWS Pricing Calculator para a operação normal e para a estratégia de DR, e proponha três otimizações de custo (por exemplo, Compute Savings Plans, Graviton e VPC endpoints).

- [ ] Sei os seis pilares do Well-Architected
- [ ] Sei escolher a estratégia de DR a partir de RPO e RTO e mapeá-la a serviços da AWS
- [ ] Sei o que é estabilidade estática e por que o failover não pode depender do plano de controle
- [ ] Sei os modelos de preço (inclusive a diferença entre Compute Savings Plans e instâncias reservadas) e os principais vilões de custo
- [ ] Sei que RPO e RTO são decisões de negócio, e que um plano de DR precisa ser testado

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-14 — Disaster recovery plan and cost estimate](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-14-disaster-recovery-plan-and-cost-estimate.md)

**Versões verificadas em nov/2026:** Aurora Global Database (replicação típica abaixo de 1 s, failover do banco abaixo de 1 min, segundo a AWS); Compute Savings Plans (até cerca de 66% de desconto); Graviton (até 20% de preço menor); transferência entre AZs a US$ 0,01/GB por direção; IPv4 público a US$ 0,005/h; preços de us-east.

---

[← 15.9 Operação e segurança](09-operacao-e-seguranca.md) · [← Índice](README.md)

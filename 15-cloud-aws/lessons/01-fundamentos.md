# 15.1 Fundamentos

A AWS está dividida em **regiões** geográficas (Frankfurt, `eu-central-1`, é a mais usada por empresas alemãs, inclusive por questões de proteção de dados). Cada região tem várias **zonas de disponibilidade** (AZs): um ou mais datacenters fisicamente separados, com energia, refrigeração e rede independentes, ligados entre si por rede de baixa latência (poucos milissegundos). Uma enchente ou falta de energia afeta uma AZ, não a região.

Na prática: **alta disponibilidade significa rodar em pelo menos duas AZs** (instâncias, containers e réplicas do banco espalhados). **Recuperação de desastres** contra a perda de uma região inteira exige uma segunda região (aula 15.10), o que é bem mais caro e complexo.

**Por que duas AZs, e não uma máquina mais robusta?** Porque falhas que afetam uma AZ inteira (energia, rede, um erro de configuração) são um dos cenários de projeto previstos pelo pilar de Confiabilidade do Well-Architected (aula 15.10), e nenhuma máquina sobrevive a elas. Com duas AZs, o sistema continua funcionando com metade da capacidade, desde que cada AZ tenha folga para absorver a carga da outra. Incidentes públicos maiores, como o de us-east-1 em out/2025, mostram que também falham planos de controle e serviços de que muita coisa depende (DNS interno, criação de recursos, autenticação): por isso o plano de recuperação não pode depender de "subir coisa nova" durante o desastre (estabilidade estática, aula 15.10).

Lembre também que transferência de dados entre AZs é cobrada: na página de preços do EC2 (verificado em nov/2026), **US$ 0,01 por GB em cada direção**, ou seja, US$ 0,02 por GB que sai de uma AZ e entra noutra. Um serviço que replica 10 TB por mês entre AZs paga cerca de US$ 200 só por isso. Replicação e chamadas entre serviços em AZs diferentes aparecem na conta (aula 15.10).

**Por que Frankfurt?** A proximidade dá latência baixa para usuários na Alemanha, e manter os dados na União Europeia ajuda no GDPR (aula 13.10), mas **região na UE não é, sozinha, conformidade**. Você ainda precisa de um contrato de processamento (DPA) com a AWS, de base legal para o tratamento, e de cuidado com transferências para fora da UE (cláusulas contratuais padrão ou o EU-US Data Privacy Framework). Além disso, uma empresa sediada nos EUA pode, em tese, ser obrigada por lei do seu país (como o CLOUD Act) a entregar dados que controla, mesmo que estejam em Frankfurt. Para cargas financeiras e do setor público, que querem reduzir esse risco, a AWS lançou a **AWS European Sovereign Cloud** (disponibilidade geral em jan/2026; primeira região em Brandemburgo, Alemanha): uma partição independente das regiões comuns, operada dentro da UE. Ela tem catálogo de serviços e preços próprios, então vale a pena quando o requisito regulatório ou contratual exige soberania; para a maioria dos sistemas, Frankfurt com criptografia (KMS com chaves suas) e bons controles de acesso é suficiente. Decida com o time jurídico e o DPO. Nem todos os serviços e tipos de instância estão disponíveis em todas as regiões, e os preços variam entre elas.

O **modelo de responsabilidade compartilhada** divide quem cuida do quê:

| A AWS cuida da segurança DA nuvem | Você cuida da segurança NA nuvem |
| --- | --- |
| Datacenters, hardware, rede física | Dados e quem pode acessá-los (IAM) |
| Virtualização | Configuração de rede (security groups, subnets públicas ou privadas) |
| Infraestrutura dos serviços gerenciados | Criptografia, atualização do sistema operacional e das aplicações que você instala |

Quanto mais gerenciado o serviço (Lambda, DynamoDB), menos responsabilidade fica com você; num EC2, você cuida até das atualizações do sistema operacional.

Um erro comum é achar que "está na AWS, então está seguro". A maioria dos incidentes de segurança na nuvem vem do lado do cliente: buckets públicos por engano, chaves de acesso vazadas no Git, security groups abertos para a internet, permissões amplas demais. A AWS não protege você de uma configuração errada sua.

Empresas organizam a nuvem em **várias contas** com AWS Organizations (por exemplo, uma por ambiente e por time), separando o raio de impacto de erros, as permissões e os custos. Políticas centrais (SCPs) impõem regras a todas as contas, como "ninguém pode criar recursos fora de Frankfurt".

**Exercício:** crie uma conta pessoal da AWS com MFA no usuário root, um alerta de orçamento (AWS Budgets) de poucos euros, e um usuário de acesso diário sem permissões de administrador total. Escolha Frankfurt e explore quantas AZs a região tem. Contas criadas a partir de 15/07/2025 não têm mais os 12 meses de free tier clássico: recebem créditos (até US$ 200) e um plano gratuito de até 6 meses, e mesmo assim recursos como NAT Gateway e load balancer consomem créditos rapidamente; apague tudo ao terminar os experimentos.

- [ ] Sei a diferença entre região e zona de disponibilidade
- [ ] Sei o que é minha responsabilidade no modelo compartilhado
- [ ] Sei por que empresas usam várias contas
- [ ] Sei que a maioria dos incidentes na nuvem vem de configuração errada do lado do cliente
- [ ] Sei que região na UE não basta para o GDPR e quando a opção soberana (European Sovereign Cloud) vale a pena
- [ ] Sei que transferência entre AZs é cobrada

**Versões verificadas em nov/2026:** transferência entre AZs a US$ 0,01/GB por direção (preço do EC2 nesta data); AWS European Sovereign Cloud (GA em jan/2026, região de Brandemburgo); contas novas com créditos de até US$ 200 em vez de 12 meses de free tier (desde jul/2025).

---

[← Índice](README.md) · [15.2 IAM →](02-iam.md)

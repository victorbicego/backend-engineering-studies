# 15.1 Fundamentos

A AWS está dividida em **regiões** geográficas (Frankfurt, `eu-central-1`, é a mais usada por empresas alemãs, inclusive por questões de proteção de dados). Cada região tem várias **zonas de disponibilidade** (AZs): um ou mais datacenters fisicamente separados, com energia, refrigeração e rede independentes, ligados entre si por rede de baixa latência (poucos milissegundos). Uma enchente ou falta de energia afeta uma AZ, não a região.

Na prática: **alta disponibilidade significa rodar em pelo menos duas AZs** (instâncias, containers e réplicas do banco espalhados). **Recuperação de desastres** contra a perda de uma região inteira exige uma segunda região (aula 15.10), o que é bem mais caro e complexo.

**Por que duas AZs, e não uma máquina mais robusta?** Porque falhas que afetam uma AZ inteira (energia, rede, um erro de configuração da própria AWS) acontecem algumas vezes por ano, e nenhuma máquina sobrevive a elas. Com duas AZs, o sistema continua funcionando com metade da capacidade, desde que cada AZ tenha folga para absorver a carga da outra. Lembre também que transferência de dados entre AZs é cobrada (aula 15.10): replicação e chamadas entre serviços em AZs diferentes aparecem na conta.

**Por que Frankfurt?** Manter os dados na União Europeia simplifica o cumprimento do GDPR (aula 13.10), e a proximidade dá latência baixa para usuários na Alemanha. Nem todos os serviços e tipos de instância estão disponíveis em todas as regiões, e os preços variam entre elas.

O **modelo de responsabilidade compartilhada** divide quem cuida do quê:

| A AWS cuida da segurança DA nuvem | Você cuida da segurança NA nuvem |
| --- | --- |
| Datacenters, hardware, rede física | Dados e quem pode acessá-los (IAM) |
| Virtualização | Configuração de rede (security groups, subnets públicas ou privadas) |
| Infraestrutura dos serviços gerenciados | Criptografia, atualização do sistema operacional e das aplicações que você instala |

Quanto mais gerenciado o serviço (Lambda, DynamoDB), menos responsabilidade fica com você; num EC2, você cuida até das atualizações do sistema operacional.

Um erro comum é achar que "está na AWS, então está seguro". A maioria dos incidentes de segurança na nuvem vem do lado do cliente: buckets públicos por engano, chaves de acesso vazadas no Git, security groups abertos para a internet, permissões amplas demais. A AWS não protege você de uma configuração errada sua.

Empresas organizam a nuvem em **várias contas** com AWS Organizations (por exemplo, uma por ambiente e por time), separando o raio de impacto de erros, as permissões e os custos. Políticas centrais (SCPs) impõem regras a todas as contas, como "ninguém pode criar recursos fora de Frankfurt".

**Exercício:** crie uma conta pessoal da AWS com MFA no usuário root, um alerta de orçamento (AWS Budgets) de poucos euros, e um usuário de acesso diário sem permissões de administrador total. Escolha Frankfurt e explore quantas AZs a região tem.

- [ ] Sei a diferença entre região e zona de disponibilidade
- [ ] Sei o que é minha responsabilidade no modelo compartilhado
- [ ] Sei por que empresas usam várias contas
- [ ] Sei que a maioria dos incidentes na nuvem vem de configuração errada do lado do cliente

---

[← Índice](README.md) · [15.2 IAM →](02-iam.md)

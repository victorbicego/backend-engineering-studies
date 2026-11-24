# 15.3 Redes (VPC)

Uma **VPC** é a sua rede privada isolada dentro da AWS, com uma faixa de IPs (por exemplo, `10.0.0.0/16`). Ela é dividida em **subnets**, cada uma numa única AZ.

```text
VPC 10.0.0.0/16 (eu-central-1)
├── AZ a
│   ├── Subnet pública  10.0.0.0/24   -> Load balancer, NAT Gateway
│   ├── Subnet privada  10.0.16.0/20  -> Aplicação (ECS/EKS; subnet grande, 4.091 IPs utilizáveis)
│   └── Subnet de dados 10.0.10.0/24  -> RDS (sem rota para a internet)
└── AZ b
    ├── Subnet pública  10.0.1.0/24   -> Load balancer, NAT Gateway
    ├── Subnet privada  10.0.32.0/20  -> Aplicação
    └── Subnet de dados 10.0.11.0/24  -> RDS (réplica ou standby Multi-AZ)
```

Uma subnet é **pública** se a sua tabela de rotas envia o tráfego da internet para um **Internet Gateway**; é **privada** se não. Aplicações ficam em subnets **privadas**, sem acesso direto da internet. Nas públicas ficam apenas os load balancers e o **NAT Gateway**, que permite aos recursos privados iniciarem conexões para a internet (baixar dependências, chamar APIs externas) sem poderem ser acessados por ela. Os bancos ficam numa **camada própria de subnets de dados**, cuja tabela de rotas nem tem saída para a internet; assim, mesmo uma aplicação comprometida não faz o banco "ligar para fora". Ligue os **VPC Flow Logs** (registro de quem falou com quem na rede) para investigar incidentes.

**Security groups** são firewalls por recurso (por interface de rede), **com estado**: se uma conexão de saída é permitida, a resposta volta automaticamente. Só têm regras de permissão. E podem referenciar **outros security groups**, o que é muito mais robusto do que usar IPs:

```text
sg-alb:   entrada 443 de 0.0.0.0/0
sg-app:   entrada 8080 apenas de sg-alb
sg-banco: entrada 5432 apenas de sg-app
```

**Por que referenciar security groups, e não IPs?** IPs mudam o tempo todo na nuvem (containers recriados, escala automática, failover do banco). Uma regra "o banco aceita conexões de quem tem o `sg-app`" continua correta não importa quantas instâncias existam nem quais IPs elas tenham, e documenta a intenção.

**NACLs** são regras por subnet, **sem estado** (é preciso liberar ida e volta), com permissão e negação; usadas raramente, como camada extra.

**VPC endpoints** permitem acessar serviços da AWS sem passar pela internet nem pelo NAT Gateway, e são de **dois tipos com custos muito diferentes**:

- **Endpoint de gateway** (só **S3 e DynamoDB**): é uma entrada na tabela de rotas, **gratuito**, sem cobrança por hora nem por GB.
- **Endpoint de interface** (PrivateLink: SQS, Secrets Manager, ECR, CloudWatch Logs, KMS e muitos outros): cria uma interface de rede **em cada AZ** e é **pago por hora, por AZ, e por GB processado**. Na página de preços do PrivateLink (verificado em nov/2026, valores de us-east; confira Frankfurt) são US$ 0,01 por hora por AZ e US$ 0,01 por GB.

Conta de equilíbrio com esses valores: um endpoint de interface em 2 AZs custa cerca de US$ 14,60 por mês fixos (2 × 730 h × US$ 0,01), mais US$ 0,01/GB; o NAT Gateway cobra US$ 0,045/GB processado (valor de us-east; a hora do NAT, cerca de US$ 33 por mês, você paga de qualquer jeito se ele existir). A economia por GB é de US$ 0,035, então o endpoint só compensa financeiramente a partir de algumas centenas de GB por mês (14,60 ÷ 0,035 ≈ 420 GB). Para pouco tráfego, o endpoint de interface pode custar **mais** que o NAT; ainda assim, ele pode valer pela segurança (o tráfego nem sai da rede da AWS) ou por permitir uma VPC sem NAT. Para conectar VPCs entre si ou à rede da empresa: VPC peering, Transit Gateway e VPN ou Direct Connect.

**Por que o NAT Gateway é caro?** Ele cobra por hora e por GB processado, e todo o tráfego das subnets privadas para fora passa por ele: downloads de imagens de container, chamadas ao S3, ao SQS, a APIs externas. Um serviço que grava muitos dados no S3 sem um VPC endpoint paga o NAT por cada GB; o endpoint de gateway para S3 e DynamoDB elimina essa parte, de graça. Dois itens de custo mais recentes: o **NAT Gateway regional**, um único NAT que se estende automaticamente às AZs com carga (em vez de você manter um por AZ), cobrado por hora em cada AZ em que está ativo mais os GB processados; e a cobrança por **IPv4 público**, desde fev/2024: US$ 0,005 por hora por endereço (cerca de US$ 3,65 por mês), em uso ou não, que atinge load balancers (um por AZ), NAT Gateways e IPs elásticos.

**Planeje a faixa de IPs com folga.** No EKS, cada Pod recebe um IP da VPC por padrão; subnets pequenas (`/24`, com 251 IPs utilizáveis) se esgotam rapidamente com centenas de Pods, por isso o diagrama usa `/20` para a aplicação. E faixas que se sobrepõem às de outras VPCs ou à rede da empresa impedem conectá-las depois.

**Exercício:** desenhe e crie (pelo console, só para aprender; no tópico 16 você fará com Terraform) uma VPC com subnets públicas, privadas (aplicação) e de dados em duas AZs, um NAT Gateway, security groups em cadeia como acima, e um VPC endpoint para o S3. Verifique que uma instância na subnet privada acessa a internet, mas não é acessível a partir dela.

- [ ] Sei desenhar uma VPC com subnets públicas, privadas e de dados em duas AZs
- [ ] Sei a diferença entre security group e NACL
- [ ] Sei encadear security groups e quando usar VPC endpoints
- [ ] Sei a diferença entre endpoint de gateway (grátis) e de interface (pago) e faço a conta de equilíbrio com o NAT
- [ ] Sei por que referenciar security groups em vez de IPs
- [ ] Planejo faixas de IP com folga e sem sobreposição

**Versões verificadas em nov/2026:** preços de us-east (NAT Gateway US$ 0,045/h e US$ 0,045/GB; endpoint de interface US$ 0,01/h por AZ e US$ 0,01/GB; IPv4 público US$ 0,005/h); NAT Gateway regional disponível. Confira os valores de eu-central-1 na página de preços.

---

[← 15.2 IAM](02-iam.md) · [← Índice](README.md) · [15.4 Computação →](04-computacao.md)

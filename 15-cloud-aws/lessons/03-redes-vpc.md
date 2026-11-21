# 15.3 Redes (VPC)

Uma **VPC** é a sua rede privada isolada dentro da AWS, com uma faixa de IPs (por exemplo, `10.0.0.0/16`). Ela é dividida em **subnets**, cada uma numa única AZ.

```text
VPC 10.0.0.0/16 (eu-central-1)
├── AZ a
│   ├── Subnet pública  10.0.0.0/24   -> Load balancer, NAT Gateway
│   └── Subnet privada  10.0.10.0/24  -> Aplicação (ECS/EKS), RDS
└── AZ b
    ├── Subnet pública  10.0.1.0/24   -> Load balancer, NAT Gateway
    └── Subnet privada  10.0.11.0/24  -> Aplicação, RDS (réplica Multi-AZ)
```

Uma subnet é **pública** se a sua tabela de rotas envia o tráfego da internet para um **Internet Gateway**; é **privada** se não. Aplicações e bancos ficam em subnets **privadas**, sem acesso direto da internet. Nas públicas ficam apenas os load balancers e o **NAT Gateway**, que permite aos recursos privados iniciarem conexões para a internet (baixar dependências, chamar APIs externas) sem poderem ser acessados por ela.

**Security groups** são firewalls por recurso (por interface de rede), **com estado**: se uma conexão de saída é permitida, a resposta volta automaticamente. Só têm regras de permissão. E podem referenciar **outros security groups**, o que é muito mais robusto do que usar IPs:

```text
sg-alb:   entrada 443 de 0.0.0.0/0
sg-app:   entrada 8080 apenas de sg-alb
sg-banco: entrada 5432 apenas de sg-app
```

**Por que referenciar security groups, e não IPs?** IPs mudam o tempo todo na nuvem (containers recriados, escala automática, failover do banco). Uma regra "o banco aceita conexões de quem tem o `sg-app`" continua correta não importa quantas instâncias existam nem quais IPs elas tenham, e documenta a intenção.

**NACLs** são regras por subnet, **sem estado** (é preciso liberar ida e volta), com permissão e negação; usadas raramente, como camada extra.

**VPC endpoints** permitem acessar serviços da AWS (S3, DynamoDB, SQS, Secrets Manager) sem passar pela internet nem pelo NAT Gateway: mais seguro e, muitas vezes, bem mais barato. Para conectar VPCs entre si ou à rede da empresa: VPC peering, Transit Gateway e VPN ou Direct Connect.

**Por que o NAT Gateway é caro?** Ele cobra por hora e por GB processado, e todo o tráfego das subnets privadas para fora passa por ele: downloads de imagens de container, chamadas ao S3, ao SQS, a APIs externas. Um serviço que grava muitos dados no S3 sem um VPC endpoint paga o NAT por cada GB. O endpoint de gateway para S3 e DynamoDB é gratuito.

**Planeje a faixa de IPs com folga.** No EKS, cada Pod recebe um IP da VPC por padrão; subnets pequenas (`/24`, com 251 IPs utilizáveis) se esgotam rapidamente com centenas de Pods. E faixas que se sobrepõem às de outras VPCs ou à rede da empresa impedem conectá-las depois.

**Exercício:** desenhe e crie (pelo console, só para aprender; no tópico 16 você fará com Terraform) uma VPC com subnets públicas e privadas em duas AZs, um NAT Gateway, security groups em cadeia como acima, e um VPC endpoint para o S3. Verifique que uma instância na subnet privada acessa a internet, mas não é acessível a partir dela.

- [ ] Sei desenhar uma VPC com subnets públicas e privadas em duas AZs
- [ ] Sei a diferença entre security group e NACL
- [ ] Sei encadear security groups e quando usar VPC endpoints
- [ ] Sei por que referenciar security groups em vez de IPs
- [ ] Planejo faixas de IP com folga e sem sobreposição

---

[← 15.2 IAM](02-iam.md) · [← Índice](README.md) · [15.4 Computação →](04-computacao.md)

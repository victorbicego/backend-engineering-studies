# 15.9 Operação e segurança

| Serviço | Para quê |
| --- | --- |
| CloudWatch | Métricas e logs dos serviços AWS, alarmes, dashboards; Logs Insights para consultar logs |
| CloudTrail | Registro de **todas** as chamadas de API na conta: quem fez o quê, quando e de onde. Essencial para auditoria e investigação |
| KMS | Gerenciamento de chaves de criptografia; a criptografia em repouso de quase todos os serviços usa o KMS, com controle de quem pode usar cada chave |
| Secrets Manager | Segredos com **rotação automática** (por exemplo, a senha do RDS) |
| Systems Manager Parameter Store | Configurações e segredos simples, mais barato, sem rotação automática nativa |
| WAF | Firewall de aplicação: bloqueia ataques comuns (injeção, bots, abuso) na frente do CloudFront, ALB ou API Gateway |
| GuardDuty | Detecção de ameaças analisando logs e tráfego (credenciais sendo usadas de lugares estranhos, mineração de criptomoeda) |
| Security Hub e Config | Verificação contínua de boas práticas e conformidade das configurações |

```java
// Lendo um segredo do Secrets Manager com Spring Cloud AWS
// application.yml: spring.config.import: aws-secretsmanager:/cobranca/prod/banco
// As chaves do segredo (username, password) viram propriedades da aplicação.
```

Na prática, muitas empresas enviam métricas e logs da aplicação para ferramentas próprias (Prometheus, Grafana, Datadog), e usam o CloudWatch para métricas da infraestrutura AWS. O CloudTrail, o GuardDuty e o Security Hub normalmente são configurados pelo time de segurança ou de plataforma para todas as contas.

**Por que rotação automática importa?** Uma senha que nunca muda acumula risco: ela está em mais lugares a cada ano (máquinas de desenvolvedores, scripts, ex-funcionários). A rotação limita a validade de um vazamento. Para a aplicação aguentar a troca sem queda, ela precisa buscar o segredo de novo quando a autenticação falhar (ou periodicamente), e não só na inicialização. Melhor ainda: autenticação no RDS pela role da aplicação (IAM database authentication), sem senha nenhuma.

**Logs no CloudWatch custam caro** em volume alto, por GB ingerido. Logs de debug em produção e logs duplicados são uma causa comum de contas inesperadas; defina retenção e nível de log com cuidado (tópico 17).

**Exercício:** guarde a senha do banco do projeto integrador no Secrets Manager com rotação automática, e faça a aplicação lê-la sem nenhum segredo em código ou variável de ambiente. Depois encontre no CloudTrail o registro da última leitura desse segredo.

- [ ] Sei para que servem CloudTrail, KMS e Secrets Manager
- [ ] Sei a diferença entre Secrets Manager e Parameter Store
- [ ] Conheço os serviços de segurança e detecção da AWS
- [ ] Sei fazer a aplicação suportar a rotação de segredos sem queda

---

[← 15.8 Borda e entrada de tráfego](08-borda-e-entrada-de-trafego.md) · [← Índice](README.md) · [15.10 Arquitetura, resiliência e custos →](10-arquitetura-resiliencia-e-custos.md)

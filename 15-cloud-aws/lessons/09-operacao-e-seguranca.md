# 15.9 Operação e segurança

| Serviço | Para quê |
| --- | --- |
| CloudWatch | Métricas e logs dos serviços AWS, alarmes, dashboards; Logs Insights para consultar logs |
| CloudTrail | Registro das chamadas de API na conta: quem fez o quê, quando e de onde. Por padrão registra só os **eventos de gerenciamento** (criar, alterar e apagar recursos, ler um segredo), com histórico de 90 dias; os **eventos de dados** (S3 `GetObject`, invocações do Lambda, itens do DynamoDB) ficam desligados e custam à parte. Essencial para auditoria e investigação |
| KMS | Gerenciamento de chaves de criptografia; a criptografia em repouso de quase todos os serviços usa o KMS, com controle de quem pode usar cada chave |
| Secrets Manager | Segredos com **rotação automática** (por exemplo, a senha do RDS); cobra por segredo por mês (US$ 0,40, mais US$ 0,05 a cada 10 mil chamadas de API, verificado em nov/2026) |
| Systems Manager Parameter Store | Configurações e segredos simples, mais barato (parâmetros padrão não têm custo por parâmetro), sem rotação automática nativa |
| WAF | Firewall de aplicação: bloqueia ataques comuns (injeção, bots, abuso) na frente do CloudFront, ALB ou API Gateway |
| GuardDuty | Detecção de ameaças analisando logs e tráfego (credenciais sendo usadas de lugares estranhos, mineração de criptomoeda) |
| Security Hub e Config | Verificação contínua de boas práticas e conformidade das configurações |
| Inspector | Varredura de vulnerabilidades em imagens do ECR, instâncias EC2 e funções Lambda |
| Macie | Descoberta de dados pessoais em buckets S3 (útil para o inventário do GDPR, aula 13.10) |
| X-Ray e AWS Distro for OpenTelemetry (ADOT) | Tracing distribuído; o ADOT é a distribuição AWS do OpenTelemetry (aula 17) |
| AWS Backup | Backups centralizados e políticas de retenção entre serviços, contas e regiões |
| Control Tower | Criação e governança de contas de uma organização com guarda-corpos prontos |

```java
// Lendo um segredo do Secrets Manager com Spring Cloud AWS
// application.yml: spring.config.import: aws-secretsmanager:/cobranca/prod/banco
// As chaves do segredo (username, password) viram propriedades da aplicação.
```

Atenção: o `spring.config.import` lê o segredo **uma única vez, na partida**. Depois de uma rotação, o pool de conexões continua com a senha antiga e vai falhar assim que as conexões abertas forem reciclando.

Na prática, muitas empresas enviam métricas e logs da aplicação para ferramentas próprias (Prometheus, Grafana, Datadog), e usam o CloudWatch para métricas da infraestrutura AWS. O CloudTrail, o GuardDuty e o Security Hub normalmente são configurados pelo time de segurança ou de plataforma para todas as contas.

**CloudTrail e os documentos dos devedores.** Para auditar quem leu cada documento (GDPR, aula 13.10), habilite **data events** de S3 para o bucket de documentos (aula 15.5), em uma *trail* que grava num bucket de logs separado. Com a AWS CLI, por exemplo:

```bash
aws cloudtrail put-event-selectors --trail-name auditoria \
  --advanced-event-selectors '[{"Name":"Documentos de devedores","FieldSelectors":[
    {"Field":"eventCategory","Equals":["Data"]},
    {"Field":"resources.type","Equals":["AWS::S3::Object"]},
    {"Field":"resources.ARN","StartsWith":["arn:aws:s3:::cobranca-documentos/"]}]}]'
```

Restrinja ao bucket (ou prefixo) necessário: data events de todos os buckets geram um volume e um custo enormes.

**Por que rotação automática importa?** Uma senha que nunca muda acumula risco: ela está em mais lugares a cada ano (máquinas de desenvolvedores, scripts, ex-funcionários). A rotação limita a validade de um vazamento. Há duas estratégias para rotacionar a senha de um banco:

- **Usuário único:** a função de rotação troca a senha do mesmo usuário. É simples, mas existe uma janela curta em que a aplicação ainda tem a senha antiga e passa a falhar.
- **Usuários alternados:** o segredo aponta para dois usuários do banco que se revezam; a rotação altera a senha do que *não* está em uso e só então passa o segredo para ele. Não há janela de falha, ao custo de mais configuração (dois usuários com as mesmas permissões).

Para a aplicação aguentar a troca sem queda, ela precisa buscar o segredo de novo (periodicamente ou quando a autenticação falhar) e entregá-lo ao pool: o HikariCP permite alterar usuário e senha em tempo de execução pelo `HikariConfigMXBean` (vale para as novas conexões; chame `softEvictConnections()` para reciclar as existentes); o **AWS Advanced JDBC Wrapper** (aula 15.6) tem um plugin do Secrets Manager que faz isso; ou use um componente que recarregue as propriedades (`@RefreshScope`). Teste rotacionando o segredo sob carga.

**E autenticação IAM no RDS (IAM database authentication), sem senha?** É uma boa opção, mas não é "sem complexidade". A aplicação gera um **token de 15 minutos** com as credenciais da role, e o banco o valida só **ao abrir a conexão** (uma conexão já aberta continua valendo). Por isso você precisa gerar um token novo a cada nova conexão (um `DataSource` customizado ou o JDBC Wrapper), manter o `maxLifetime` do pool coerente, e contar com limites de novas conexões por segundo e com memória extra no banco (a documentação cita de 300 a 1.000 MiB). Prefira o Secrets Manager quando o banco tem muitas conexões novas por segundo ou quando o driver não suporta bem o token.

**Logs no CloudWatch custam caro** em volume alto, por GB ingerido. Logs de debug em produção e logs duplicados são uma causa comum de contas inesperadas; defina retenção e nível de log com cuidado (tópico 17).

**Exercício:** guarde a senha do banco do projeto integrador no Secrets Manager com rotação automática (estratégia de usuários alternados), e faça a aplicação lê-la sem nenhum segredo em código ou variável de ambiente e sem cair durante uma rotação forçada sob carga. Depois encontre no CloudTrail o registro da última leitura desse segredo (um evento de gerenciamento) e habilite data events para o bucket de documentos para ver as leituras de objetos.

- [ ] Sei para que servem CloudTrail, KMS e Secrets Manager
- [ ] Sei o que o CloudTrail registra por padrão e como habilitar data events para auditar acesso a documentos
- [ ] Sei a diferença entre Secrets Manager e Parameter Store
- [ ] Conheço os serviços de segurança e detecção da AWS
- [ ] Sei as duas estratégias de rotação de segredos e como fazer a aplicação (pool de conexões) suportar a rotação sem queda
- [ ] Sei os trade-offs da autenticação IAM no RDS (token de 15 minutos, um token por conexão)

**Versões verificadas em nov/2026:** Secrets Manager a US$ 0,40 por segredo por mês e US$ 0,05 por 10 mil chamadas; token IAM do RDS com validade de 15 minutos; Spring Cloud AWS 4.x; HikariCP (`HikariConfigMXBean`).

---

[← 15.8 Borda e entrada de tráfego](08-borda-e-entrada-de-trafego.md) · [← Índice](README.md) · [15.10 Arquitetura, resiliência e custos →](10-arquitetura-resiliencia-e-custos.md)

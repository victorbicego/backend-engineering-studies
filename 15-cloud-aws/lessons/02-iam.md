# 15.2 IAM

Tudo na AWS passa pelo IAM: cada chamada de API é autenticada e autorizada. Conceitos:

- **Usuários:** identidades permanentes, cada vez menos usadas; pessoas devem entrar por login federado (IAM Identity Center, com o provedor de identidade da empresa).
- **Roles:** identidades **assumidas temporariamente** por pessoas ou serviços, com credenciais que expiram sozinhas. É assim que uma aplicação no ECS, no EKS ou no Lambda acessa outros serviços.
- **Policies:** documentos JSON que dizem quais **ações** são permitidas ou negadas em quais **recursos**, e sob quais **condições**.

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "LerEGravarDocumentosDeDevedores",
      "Effect": "Allow",
      "Action": ["s3:GetObject", "s3:PutObject"],
      "Resource": "arn:aws:s3:::cobranca-documentos/devedores/*"
    },
    {
      "Sid": "ConsumirFilaDeNotificacoes",
      "Effect": "Allow",
      "Action": ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"],
      "Resource": "arn:aws:sqs:eu-central-1:123456789012:cobranca-notificacoes"
    }
  ]
}
```

Se o bucket usar criptografia SSE-KMS (aula 15.5), a policy acima não basta: a role também precisa de `kms:Decrypt` e `kms:GenerateDataKey` na chave (e a policy da chave precisa permitir a role). Sem isso, o erro de `AccessDenied` aparece no S3, mas a causa é o KMS.

Regras de avaliação: tudo começa **negado**; é preciso um `Allow` explícito para liberar; um **`Deny` explícito sempre vence** qualquer `Allow`. Há policies de **identidade** (anexadas a uma role ou usuário: "o que esta identidade pode fazer") e de **recurso** (anexadas a um bucket, fila ou chave: "quem pode acessar este recurso"), que permitem também acesso entre contas.

Toda role tem, além das policies de permissão, uma **trust policy** (policy de confiança): ela diz **quem pode assumir** a role. É um recurso à parte e é o erro de configuração mais comum (a role tem todas as permissões certas, mas a aplicação recebe `AccessDenied` ao assumi-la, porque a trust policy não confia nela). Exemplo para uma task do ECS, já com a proteção contra o "confused deputy" (impede que outro serviço ou conta use o serviço ECS para assumir a sua role):

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Principal": { "Service": "ecs-tasks.amazonaws.com" },
    "Action": "sts:AssumeRole",
    "Condition": {
      "StringEquals": { "aws:SourceAccount": "123456789012" },
      "ArnLike": { "aws:SourceArn": "arn:aws:ecs:eu-central-1:123456789012:*" }
    }
  }]
}
```

É a trust policy que faz funcionar também o EKS Pod Identity (princípio `pods.eks.amazonaws.com`) e o login sem chaves do GitHub Actions (princípio federado do provedor OIDC, com condição no `sub` do token, para restringir a um repositório e a uma branch).

**Como o IAM decide.** Na mesma conta, basta um `Allow` na policy de identidade **ou** na policy de recurso (e nenhum `Deny`). Entre contas, é preciso `Allow` **dos dois lados**: na identidade da conta que chama e na policy de recurso da conta dona do recurso (ou a role ser assumida dentro da conta dona). Além disso, camadas de limite só **restringem**, nunca concedem: **permissions boundary** (teto de permissões de uma role ou usuário), **SCPs** (teto para as contas de uma organização) e **RCPs** (resource control policies, de 2024: teto para os **recursos** da organização, como "buckets só aceitam acesso de dentro da organização"). A chave de condição `aws:PrincipalOrgID` permite escrever "qualquer conta da minha organização" numa policy de recurso, em vez de listar contas.

**Por que o `Deny` vence?** Para que regras de proteção não possam ser contornadas: uma SCP da organização com `Deny` para "apagar logs do CloudTrail" vale mesmo que alguém anexe uma policy de administrador a uma role. Na prática, use `Allow` para dar permissões e `Deny` para guarda-corpos que nunca devem ser ultrapassados.

**Por que roles e credenciais temporárias?** Credenciais que expiram em minutos ou horas limitam o estrago de um vazamento: uma chave de role copiada de um log para de funcionar sozinha. Chaves de acesso de usuários, ao contrário, funcionam até alguém lembrar de revogá-las, e é comum descobrir chaves de anos atrás ainda ativas.

**No ECS há duas roles diferentes**, e confundi-las é clássico em prova e em produção:

- **Task execution role:** usada pelo **agente do ECS/Fargate**, antes e fora da sua aplicação, para puxar a imagem do ECR, escrever logs no CloudWatch e buscar segredos que serão injetados como variáveis de ambiente.
- **Task role:** a **identidade da sua aplicação** em execução; é com ela que o código Java chama S3, SQS ou DynamoDB. É nela que vai a policy de menor privilégio.

```json
{
  "family": "cobranca-api",
  "executionRoleArn": "arn:aws:iam::123456789012:role/cobranca-api-execution",
  "taskRoleArn": "arn:aws:iam::123456789012:role/cobranca-api-task"
}
```

Se a aplicação recebe `AccessDenied` ao chamar o S3, o ajuste é na task role; se a task nem sobe ("cannot pull image" ou "cannot retrieve secret"), é na execution role.

No EKS, cada Pod pode assumir uma role própria, associada à ServiceAccount do Kubernetes; o SDK da AWS no Java encontra as credenciais automaticamente. Há dois mecanismos:

| | EKS Pod Identity | IRSA (IAM Roles for Service Accounts) |
| --- | --- | --- |
| Como funciona | Associação role ↔ ServiceAccount feita na API do EKS; um agente (DaemonSet) entrega as credenciais | Provedor OIDC do cluster registrado no IAM; a role confia no token da ServiceAccount |
| Trust policy | Igual para todos os clusters (`pods.eks.amazonaws.com`) | Específica por cluster (inclui o provedor OIDC) |
| Limitação | Só nós EC2 Linux; **não funciona no Fargate** | Funciona também no Fargate |
| Quando usar | Padrão recomendado para clusters novos em nós EC2 | Fargate, ou clusters que já usam IRSA |

(Segundo a documentação do EKS, verificada em nov/2026.) Nos dois casos, as roles são entregues como credenciais temporárias e o SDK as renova sozinho. **Nunca** use chaves de acesso de longa duração (access key e secret) em aplicações: elas vazam em repositórios, logs e imagens, e não expiram.

O **princípio do menor privilégio** na prática: comece com permissões mínimas e específicas por recurso; use o **IAM Access Analyzer** para gerar policies a partir do uso real e para encontrar acessos públicos ou entre contas não intencionais.

**E o `"Resource": "*"` com `"Action": "s3:*"` que "funciona"?** Ele dá ao serviço o poder de ler e apagar **todos** os buckets da conta. Se a aplicação for comprometida (uma injeção, uma dependência maliciosa), o atacante herda esse poder. Permissões específicas por ação e por recurso limitam o raio de impacto, exatamente como o bulkhead limita o de uma falha (aula 12.5).

**Exercício:** escreva a policy de menor privilégio para um serviço que lê e grava num prefixo de um bucket S3, consome uma fila SQS e lê um segredo do Secrets Manager, e escreva a trust policy da role (para uma task do ECS). Teste a policy com o simulador de policies do IAM, incluindo tentativas que devem ser negadas.

- [ ] Sei a diferença entre usuários, roles e policies
- [ ] Sei como o IAM avalia Allow e Deny, inclusive entre contas, e o que fazem boundary, SCP e RCP
- [ ] Sei escrever uma policy de menor privilégio e a trust policy da role
- [ ] Sei a diferença entre task role e task execution role do ECS
- [ ] Sei dar permissões a um Pod sem chaves de acesso e escolher entre Pod Identity e IRSA
- [ ] Sei por que credenciais temporárias limitam o estrago de um vazamento
- [ ] Sei usar `Deny` como guarda-corpo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-11 — AWS account and guard rails](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-11-aws-account-and-guard-rails.md)

**Versões verificadas em nov/2026:** EKS Pod Identity (nós EC2 Linux; sem suporte no Fargate, segundo a documentação do EKS), RCPs (resource control policies, disponíveis desde 2024), IAM Identity Center.

---

[← 15.1 Fundamentos](01-fundamentos.md) · [← Índice](README.md) · [15.3 Redes (VPC) →](03-redes-vpc.md)

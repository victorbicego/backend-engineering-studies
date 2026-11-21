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

Regras de avaliação: tudo começa **negado**; é preciso um `Allow` explícito para liberar; um **`Deny` explícito sempre vence** qualquer `Allow`. Há policies de **identidade** (anexadas a uma role ou usuário: "o que esta identidade pode fazer") e de **recurso** (anexadas a um bucket, fila ou chave: "quem pode acessar este recurso"), que permitem também acesso entre contas.

**Por que o `Deny` vence?** Para que regras de proteção não possam ser contornadas: uma SCP da organização com `Deny` para "apagar logs do CloudTrail" vale mesmo que alguém anexe uma policy de administrador a uma role. Na prática, use `Allow` para dar permissões e `Deny` para guarda-corpos que nunca devem ser ultrapassados.

**Por que roles e credenciais temporárias?** Credenciais que expiram em minutos ou horas limitam o estrago de um vazamento: uma chave de role copiada de um log para de funcionar sozinha. Chaves de acesso de usuários, ao contrário, funcionam até alguém lembrar de revogá-las, e é comum descobrir chaves de anos atrás ainda ativas.

No EKS, cada Pod pode assumir uma role própria (**IRSA** ou **EKS Pod Identity**), associada à ServiceAccount do Kubernetes; o SDK da AWS no Java encontra as credenciais automaticamente. **Nunca** use chaves de acesso de longa duração (access key e secret) em aplicações: elas vazam em repositórios, logs e imagens, e não expiram.

O **princípio do menor privilégio** na prática: comece com permissões mínimas e específicas por recurso; use o **IAM Access Analyzer** para gerar policies a partir do uso real e para encontrar acessos públicos ou entre contas não intencionais.

**E o `"Resource": "*"` com `"Action": "s3:*"` que "funciona"?** Ele dá ao serviço o poder de ler e apagar **todos** os buckets da conta. Se a aplicação for comprometida (uma injeção, uma dependência maliciosa), o atacante herda esse poder. Permissões específicas por ação e por recurso limitam o raio de impacto, exatamente como o bulkhead limita o de uma falha (aula 12.5).

**Exercício:** escreva a policy de menor privilégio para um serviço que lê e grava num prefixo de um bucket S3, consome uma fila SQS e lê um segredo do Secrets Manager. Teste-a com o simulador de policies do IAM, incluindo tentativas que devem ser negadas.

- [ ] Sei a diferença entre usuários, roles e policies
- [ ] Sei como o IAM avalia Allow e Deny
- [ ] Sei escrever uma policy de menor privilégio
- [ ] Sei dar permissões a um Pod sem chaves de acesso
- [ ] Sei por que credenciais temporárias limitam o estrago de um vazamento
- [ ] Sei usar `Deny` como guarda-corpo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-11 — AWS account and guard rails](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-11-aws-account-and-guard-rails.md)

---

[← 15.1 Fundamentos](01-fundamentos.md) · [← Índice](README.md) · [15.3 Redes (VPC) →](03-redes-vpc.md)

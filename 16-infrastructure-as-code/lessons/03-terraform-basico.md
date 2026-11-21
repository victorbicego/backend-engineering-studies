# 16.3 Terraform básico

```hcl
terraform {
  required_version = ">= 1.10"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
}

provider "aws" {
  region = "eu-central-1"
  default_tags { tags = { projeto = "cobranca", gerenciado_por = "terraform" } }
}

variable "ambiente" {
  type        = string
  description = "dev, staging ou prod"
  validation {
    condition     = contains(["dev", "staging", "prod"], var.ambiente)
    error_message = "Ambiente inválido."
  }
}

locals {
  prefixo = "cobranca-${var.ambiente}"
}

resource "aws_sqs_queue" "notificacoes_dlq" {
  name = "${local.prefixo}-notificacoes-dlq"
}

resource "aws_sqs_queue" "notificacoes" {
  name                       = "${local.prefixo}-notificacoes"
  visibility_timeout_seconds = 60
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.notificacoes_dlq.arn   # a referência cria a dependência
    maxReceiveCount     = 5
  })
}

data "aws_caller_identity" "atual" {}        # data source: lê algo que já existe

output "fila_url" {
  value = aws_sqs_queue.notificacoes.url
}
```

Os conceitos:

- **Providers:** plugins que sabem conversar com cada plataforma (AWS, Kubernetes, GitHub). Fixe as versões.
- **Resources:** o que criar e gerenciar.
- **Data sources:** leem informações que já existem (a conta atual, uma VPC criada por outro time, a imagem mais recente).
- **Variables, locals e outputs:** entradas, valores calculados e saídas.

O ciclo de trabalho: `terraform init` (baixa providers e configura o estado), `terraform plan` (mostra exatamente o que vai criar, alterar ou destruir, sem fazer nada) e `terraform apply` (executa o plano). O Terraform monta um **grafo de dependências** a partir das referências entre recursos e cria tudo na ordem certa, em paralelo quando possível.

**Por que revisar o plano, e não só o código?** O mesmo código pode gerar planos diferentes, dependendo do estado real: um recurso que alguém mudou à mão, uma nova versão do provider que muda um valor padrão. O plano mostra o efeito concreto, naquele momento, sobre aquela conta. Em produção, salve o plano (`terraform plan -out=plano`) e aplique exatamente aquele arquivo, para que o `apply` não execute algo diferente do que foi revisado.

No plano, os símbolos indicam a ação: `+` criar, `~` alterar no lugar, `-` destruir, e `-/+` **destruir e recriar** (algumas mudanças, como o nome de um recurso, exigem recriação, o que num banco significa perder os dados).

**Por que algumas mudanças exigem recriação?** Porque a API do provedor não permite alterar aquele atributo num recurso existente (o nome de uma fila, a engine de um banco, a AZ de um volume). O Terraform, então, só consegue chegar ao estado desejado apagando e criando de novo. Para recursos com dados, isso é perda de dados; por isso, além de ler o plano, proteja-os (aula 16.8). O `create_before_destroy` no `lifecycle` inverte a ordem (cria o novo antes de apagar o antigo), útil para recursos sem dados que não podem ficar ausentes.

**Exercício:** escreva o código acima, rode `plan` e `apply`, mude o `visibility_timeout_seconds` e veja o plano de alteração, mude o nome da fila e veja o plano de recriação. Por fim, rode `terraform destroy`.

- [ ] Sei escrever resources, data sources, variables, locals e outputs
- [ ] Sei o que fazem `init`, `plan` e `apply`
- [ ] Sei ler um plano e identificar recriações
- [ ] Aplico em produção exatamente o plano que foi revisado

---

[← 16.2 Declarativo versus imperativo](02-declarativo-versus-imperativo.md) · [← Índice](README.md) · [16.4 Estado →](04-estado.md)

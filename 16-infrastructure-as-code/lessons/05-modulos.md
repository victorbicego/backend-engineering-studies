# 16.5 Módulos

Módulos agrupam recursos relacionados atrás de uma interface clara (variáveis de entrada e outputs), como funções em código. Exemplo: um módulo `servico-ecs` que cria o serviço, a task definition, o target group no load balancer, a role do IAM com as permissões necessárias, o log group e os alarmes básicos, recebendo apenas o nome, a imagem, o tamanho e as variáveis de ambiente.

```hcl
# modules/fila-com-dlq/main.tf
variable "nome" {
  type        = string
  description = "Nome da fila principal; a DLQ recebe o sufixo -dlq"
}
variable "max_tentativas" {
  type        = number
  default     = 5
  description = "Quantas vezes uma mensagem é entregue antes de ir para a DLQ"
  validation {
    condition     = var.max_tentativas >= 1 && var.max_tentativas <= 10
    error_message = "max_tentativas deve estar entre 1 e 10."
  }
}
resource "aws_sqs_queue" "dlq" { name = "${var.nome}-dlq" }
resource "aws_sqs_queue" "fila" {
  name           = var.nome
  redrive_policy = jsonencode({ deadLetterTargetArn = aws_sqs_queue.dlq.arn, maxReceiveCount = var.max_tentativas })
}
output "url" { value = aws_sqs_queue.fila.url }
output "arn" { value = aws_sqs_queue.fila.arn }

# uso, em qualquer ambiente
module "notificacoes" {
  source = "../../modules/fila-com-dlq"
  nome   = "cobranca-prod-notificacoes"
}
module "cartas" {
  source         = "../../modules/fila-com-dlq"
  nome           = "cobranca-prod-cartas"
  max_tentativas = 3
}
```

O segundo módulo do exercício, `bucket-seguro`, segue a mesma ideia: uma boa prática por módulo (esqueleto; acrescente a regra de lifecycle):

```hcl
# modules/bucket-seguro/main.tf
variable "nome" {
  type        = string
  description = "Nome do bucket"
}
resource "aws_s3_bucket" "this" { bucket = var.nome }
resource "aws_s3_bucket_versioning" "this" {
  bucket = aws_s3_bucket.this.id
  versioning_configuration { status = "Enabled" }
}
resource "aws_s3_bucket_server_side_encryption_configuration" "this" {
  bucket = aws_s3_bucket.this.id
  rule {
    apply_server_side_encryption_by_default { sse_algorithm = "aws:kms" }
  }
}
resource "aws_s3_bucket_public_access_block" "this" {
  bucket                  = aws_s3_bucket.this.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}
output "arn" { value = aws_s3_bucket.this.arn }
```

**Por que módulos?** Pelo mesmo motivo de funções: evitar repetição e, principalmente, **padronizar boas práticas**. Se toda fila da empresa é criada pelo módulo `fila-com-dlq`, nenhuma fila nasce sem DLQ, e uma melhoria no módulo (adicionar um alarme de DLQ não vazia) chega a todas as filas na próxima atualização de versão.

Boas práticas:

- Módulos **pequenos e focados**, que encapsulam uma boa prática (toda fila tem DLQ; todo bucket tem criptografia e bloqueio de acesso público).
- Entradas com **tipos, descrições e validações**; padrões sensatos.
- **Versões fixas** ao usar módulos de outro repositório ou do registry (`source = "git::...?ref=v1.4.0"`; no registry, `version = "~> 1.4"`).
- **Teste os módulos** (veja abaixo).
- Evite módulos "genéricos demais", com dezenas de parâmetros opcionais para cobrir todos os casos: ficam mais difíceis de entender do que os próprios recursos.

**Como testar um módulo?** Com `terraform test` (Terraform 1.6+), que roda arquivos `*.tftest.hcl`. Com `mock_provider` (1.7+) e `command = plan`, o teste não precisa de credenciais nem cria nada na AWS:

```hcl
# modules/fila-com-dlq/tests/fila.tftest.hcl
mock_provider "aws" {}

run "dlq_recebe_o_sufixo" {
  command = plan
  variables { nome = "teste" }
  assert {
    condition     = aws_sqs_queue.dlq.name == "teste-dlq"
    error_message = "A DLQ deve se chamar <nome>-dlq."
  }
}

run "rejeita_tentativas_demais" {
  command = plan
  variables {
    nome           = "teste"
    max_tentativas = 11
  }
  expect_failures = [var.max_tentativas]
}
```

Para testes que criam a infraestrutura de verdade numa conta de testes, use `command = apply` ou uma biblioteca como o Terratest (Go).

**E quando um módulo muda de forma incompatível?** Como com uma biblioteca, publique uma versão nova (`v2.0.0`), e cada ambiente atualiza quando puder, revisando o plano. Atenção especial a mudanças que alteram endereços de recursos dentro do módulo: sem blocos `moved` (aula 16.4) no próprio módulo, a atualização gera planos de destruir e recriar.

**Exercício:** extraia do código dos exercícios anteriores os módulos `fila-com-dlq` e `bucket-seguro` (criptografia, versionamento, bloqueio público, lifecycle), com `description` e `validation` nas variáveis. Escreva um `terraform test` para cada um. Use-os para criar as filas e os buckets do projeto integrador.

- [ ] Sei criar um módulo com interface clara e validações
- [ ] Sei testar um módulo com `terraform test`
- [ ] Sei versionar e reutilizar módulos
- [ ] Sei usar `moved` dentro de módulos para evitar recriações em atualizações

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-16 — Terraform modules](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-16-terraform-modules.md)

**Versões verificadas em nov/2026:** Terraform 1.17 (`terraform test` desde a 1.6, `mock_provider` desde a 1.7), AWS provider 6.x

---

[← 16.4 Estado](04-estado.md) · [← Índice](README.md) · [16.6 Ambientes →](06-ambientes.md)

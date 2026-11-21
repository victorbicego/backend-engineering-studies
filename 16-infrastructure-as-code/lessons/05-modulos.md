# 16.5 Módulos

Módulos agrupam recursos relacionados atrás de uma interface clara (variáveis de entrada e outputs), como funções em código. Exemplo: um módulo `servico-ecs` que cria o serviço, a task definition, o target group no load balancer, a role do IAM com as permissões necessárias, o log group e os alarmes básicos, recebendo apenas o nome, a imagem, o tamanho e as variáveis de ambiente.

```hcl
# modules/fila-com-dlq/main.tf
variable "nome" { type = string }
variable "max_tentativas" {
  type    = number
  default = 5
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

**Por que módulos?** Pelo mesmo motivo de funções: evitar repetição e, principalmente, **padronizar boas práticas**. Se toda fila da empresa é criada pelo módulo `fila-com-dlq`, nenhuma fila nasce sem DLQ, e uma melhoria no módulo (adicionar um alarme de DLQ não vazia) chega a todas as filas na próxima atualização de versão.

Boas práticas:

- Módulos **pequenos e focados**, que encapsulam uma boa prática (toda fila tem DLQ; todo bucket tem criptografia e bloqueio de acesso público).
- Entradas com **tipos, descrições e validações**; padrões sensatos.
- **Versões fixas** ao usar módulos de outro repositório ou do registry público (`source = "git::...?ref=v1.4.0"`).
- Evite módulos "genéricos demais", com dezenas de parâmetros opcionais para cobrir todos os casos: ficam mais difíceis de entender do que os próprios recursos.

**E quando um módulo muda de forma incompatível?** Como com uma biblioteca, publique uma versão nova (`v2.0.0`), e cada ambiente atualiza quando puder, revisando o plano. Atenção especial a mudanças que alteram endereços de recursos dentro do módulo: sem blocos `moved` (aula 16.4) no próprio módulo, a atualização gera planos de destruir e recriar.

**Exercício:** extraia do código dos exercícios anteriores os módulos `fila-com-dlq` e `bucket-seguro` (criptografia, versionamento, bloqueio público, lifecycle). Use-os para criar as filas e os buckets do projeto integrador.

- [ ] Sei criar um módulo com interface clara e validações
- [ ] Sei versionar e reutilizar módulos
- [ ] Sei usar `moved` dentro de módulos para evitar recriações em atualizações

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-16 — Terraform modules](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-16-terraform-modules.md)

---

[← 16.4 Estado](04-estado.md) · [← Índice](README.md) · [16.6 Ambientes →](06-ambientes.md)

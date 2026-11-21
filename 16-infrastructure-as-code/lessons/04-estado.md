# 16.4 Estado

O **state** é o arquivo em que o Terraform registra o que criou e o ID real de cada recurso ("o recurso `aws_sqs_queue.notificacoes` é a fila com esta URL"). É ele que permite comparar o desejado com o real e saber o que já existe. Sem o state, o Terraform tentaria criar tudo de novo.

**Por que o Terraform não consulta a nuvem para descobrir o que existe?** Ele consulta (o `plan` atualiza os atributos dos recursos conhecidos), mas precisa saber **quais** recursos são dele: numa conta com milhares de recursos criados por outros times, outras ferramentas e pessoas, o state é o mapeamento entre "o recurso no código" e "o objeto real". Sem ele, não haveria como saber que a fila X é a mesma que o bloco `aws_sqs_queue.notificacoes` descreve.

O state contém dados sensíveis (às vezes até senhas) e precisa ser compartilhado por todo o time e pelo pipeline. Por isso ele fica num **backend remoto**, com criptografia, versionamento (para recuperar um state corrompido) e **locking** (para impedir que duas pessoas ou dois pipelines rodem `apply` ao mesmo tempo e corrompam o estado):

```hcl
terraform {
  backend "s3" {
    bucket       = "empresa-terraform-state"
    key          = "cobranca/prod/terraform.tfstate"
    region       = "eu-central-1"
    encrypt      = true
    use_lockfile = true   # lock nativo no S3 (versões recentes); antes usava-se uma tabela DynamoDB
  }
}
```

Comandos e blocos para manutenção (nunca edite o arquivo de state à mão):

```hcl
# Trazer para o Terraform um recurso criado à mão (sem recriá-lo)
import {
  to = aws_s3_bucket.documentos
  id = "cobranca-documentos"
}

# Renomear um recurso no código sem destruir e recriar o recurso real
moved {
  from = aws_sqs_queue.fila
  to   = aws_sqs_queue.notificacoes
}

# Deixar de gerenciar um recurso sem apagá-lo
removed {
  from = aws_s3_bucket.legado
  lifecycle { destroy = false }
}
```

Como o state guarda segredos, restrinja quem pode ler o bucket e prefira não gerar segredos com o Terraform quando houver alternativa (aula 16.7).

**E se o state for perdido ou corrompido?** Com versionamento no bucket, volta-se uma versão. Sem isso, os recursos continuam existindo, mas o Terraform "esquece" deles; seria preciso importar um por um. É por isso que o versionamento do bucket de state não é opcional.

**E se o lock ficar preso** (um pipeline morreu no meio do `apply`)? O `terraform force-unlock` libera, mas só depois de confirmar que ninguém está realmente rodando nada; liberar um lock em uso é exatamente a corrupção que ele evita.

**Exercício:** migre o state local do exercício anterior para um backend S3 com locking. Crie à mão um bucket pelo console e importe-o com um bloco `import`. Renomeie um recurso com `moved` e confirme que o plano não destrói nada.

- [ ] Sei configurar state remoto com locking
- [ ] Sei importar, mover e deixar de gerenciar recursos sem recriá-los
- [ ] Sei por que o state é sensível
- [ ] Sei por que o versionamento do bucket de state é obrigatório
- [ ] Sei quando é seguro usar `force-unlock`

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-15 — Terraform skeleton with remote state](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-15-terraform-skeleton-with-remote-state.md)

---

[← 16.3 Terraform básico](03-terraform-basico.md) · [← Índice](README.md) · [16.5 Módulos →](05-modulos.md)

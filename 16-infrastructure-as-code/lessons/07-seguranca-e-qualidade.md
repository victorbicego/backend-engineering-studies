# 16.7 Segurança e qualidade

**Segredos:** nunca em arquivos `.tf` ou `.tfvars` versionados. As alternativas:

- Deixar a AWS gerar e gerenciar o segredo (o RDS pode gerar a senha mestra no Secrets Manager com `manage_master_user_password = true`), sem que ela passe pelo Terraform.
- Gerar com o Terraform (`random_password`) e gravar no Secrets Manager, sabendo que o valor fica no state.
- Ler segredos existentes com data sources.
- Marcar variáveis e outputs sensíveis com `sensitive = true` (eles não aparecem nos logs do plano, mas continuam no state).

**Por que verificar no código, e não só na nuvem?** Encontrar um bucket público num pull request custa um comentário; encontrá-lo em produção pode custar um vazamento. As mesmas regras podem ser verificadas nas duas pontas (no CI e com o Security Hub e o Config, aula 15.9), mas a verificação no código impede que o problema chegue a existir.

Para achados que não se aplicam (um bucket que precisa ser público para servir arquivos de um site), as ferramentas permitem uma exceção explícita no código, com justificativa. Isso é melhor do que desligar a regra para todos.

**Qualidade e segurança no CI:**

| Ferramenta | O que verifica |
| --- | --- |
| `terraform fmt -check` | Formatação padrão |
| `terraform validate` | Sintaxe e referências |
| `tflint` | Erros comuns e boas práticas por provider (tipos de instância inválidos, por exemplo) |
| `checkov` ou `trivy config` | Problemas de segurança: bucket público, criptografia desligada, security group aberto para a internet, logs desativados |
| Policy as code (OPA, Sentinel) | Regras da empresa: "todo recurso precisa da tag `time`", "nada fora de Frankfurt" |

```hcl
# Um achado típico do checkov, e a correção
resource "aws_security_group_rule" "banco" {
  type        = "ingress"
  from_port   = 5432
  to_port     = 5432
  protocol    = "tcp"
  # cidr_blocks = ["0.0.0.0/0"]                       # banco aberto para a internet: nunca
  source_security_group_id = aws_security_group.app.id  # apenas a aplicação
  security_group_id        = aws_security_group.banco.id
}
```

**Exercício:** rode `tflint`, `checkov` e `terraform validate` no código do projeto integrador e corrija todos os achados. Configure o RDS para gerar a senha no Secrets Manager e confirme que ela não aparece no state.

- [ ] Sei manter segredos fora do código Terraform
- [ ] Rodo verificações de qualidade e de segurança da infraestrutura no CI
- [ ] Registro exceções às regras de segurança no código, com justificativa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-18 — IaC quality and security checks](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-18-iac-quality-and-security-checks.md)

---

[← 16.6 Ambientes](06-ambientes.md) · [← Índice](README.md) · [16.8 IaC no CI/CD →](08-iac-no-ci-cd.md)

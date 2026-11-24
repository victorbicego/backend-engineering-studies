# 16.7 Segurança e qualidade

**Segredos:** nunca em arquivos `.tf` ou `.tfvars` versionados. As alternativas, da melhor para a menos boa:

- **Valores efêmeros e argumentos write-only** (Terraform 1.10+ e 1.11+): o segredo existe só durante a execução e **não vai para o state nem para o plano**. Um recurso efêmero (por exemplo, `ephemeral "random_password"` ou a leitura efêmera de um segredo do Secrets Manager) alimenta um argumento `*_wo` do recurso, como o `password_wo` (com `password_wo_version` para forçar a troca) do `aws_db_instance`. A limitação: o recurso precisa oferecer o argumento `_wo`; confira na documentação do provider.
- Deixar a AWS gerar e gerenciar o segredo (o RDS pode gerar a senha mestra no Secrets Manager com `manage_master_user_password = true`), sem que ela passe pelo Terraform.
- Gerar com o Terraform (`random_password`, o recurso comum, não o efêmero) e gravar no Secrets Manager, sabendo que o valor fica no state.
- Ler segredos existentes com data sources (o valor também fica no state; a versão efêmera evita isso).
- Marcar variáveis e outputs sensíveis com `sensitive = true` (eles não aparecem nos logs do plano, mas continuam no state).

**Por que verificar no código, e não só na nuvem?** Encontrar um bucket público num pull request custa um comentário; encontrá-lo em produção pode custar um vazamento. As mesmas regras podem ser verificadas nas duas pontas (no CI e com o Security Hub e o Config, aula 15.9), mas a verificação no código impede que o problema chegue a existir.

Para achados que não se aplicam (um bucket que precisa ser público para servir arquivos de um site), as ferramentas permitem uma exceção explícita no código, com justificativa. Isso é melhor do que desligar a regra para todos.

**Qualidade e segurança no CI:**

| Ferramenta | O que verifica |
| --- | --- |
| `terraform fmt -check` | Formatação padrão |
| `terraform validate` | Sintaxe e referências |
| `tflint` | Erros comuns e boas práticas por provider (tipos de instância inválidos, por exemplo) |
| `checkov` ou `trivy config` | Problemas de segurança: bucket público, criptografia desligada, security group aberto para a internet, logs desativados. O `tfsec`, que aparece em muitas entrevistas, foi incorporado ao Trivy: use o `trivy config` |
| Policy as code (OPA/Conftest, Sentinel) | Regras da empresa: "todo recurso precisa da tag `time`", "nada fora de Frankfurt". O Sentinel só existe no HCP Terraform/Enterprise (pago); a alternativa livre é OPA com Conftest |

O `checkov` e o `trivy` também conseguem analisar o **plano em JSON** (`terraform show -json plano > plano.json`), não só o código: assim enxergam os valores já calculados (variáveis e módulos resolvidos).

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

- [ ] Sei manter segredos fora do código Terraform e do state (RDS gerenciado, valores efêmeros e argumentos write-only)
- [ ] Rodo verificações de qualidade e de segurança da infraestrutura no CI
- [ ] Registro exceções às regras de segurança no código, com justificativa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-18 — IaC quality and security checks](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-18-iac-quality-and-security-checks.md)

**Versões verificadas em nov/2026:** Terraform 1.17 (valores efêmeros desde a 1.10, argumentos write-only desde a 1.11), AWS provider 6.x (`password_wo` no `aws_db_instance`), `tfsec` incorporado ao Trivy

---

[← 16.6 Ambientes](06-ambientes.md) · [← Índice](README.md) · [16.8 IaC no CI/CD →](08-iac-no-ci-cd.md)

# 16.8 IaC no CI/CD

O fluxo recomendado, chamado às vezes de "GitOps para Terraform":

1. Um pull request com a mudança de infraestrutura.
2. O CI roda `fmt`, `validate`, os linters e o `plan`, e **publica o plano como comentário** no pull request, para que os revisores vejam exatamente o que vai mudar.
3. A revisão olha o **plano**, não só o código. Atenção especial a `-/+` (destruir e recriar) e a `-` (destruir).
4. Depois do merge, o `apply` roda automaticamente com o plano aprovado (ou após uma aprovação manual, para produção).
5. Ninguém roda `apply` em produção a partir do próprio computador; as credenciais de escrita ficam só no pipeline.

Ferramentas como **Atlantis**, **Spacelift**, **Terraform Cloud** ou workflows do GitHub Actions implementam esse fluxo.

**Por que só o pipeline tem credenciais de escrita?** Porque assim toda mudança passa pela revisão do pull request e fica registrada no histórico, e porque credenciais de administrador em notebooks são um risco de segurança (um notebook roubado ou comprometido). O pipeline deve assumir uma role (aula 15.2) com credenciais temporárias (no GitHub Actions, via OIDC, sem chaves guardadas no repositório).

Proteja recursos críticos contra destruição acidental:

```hcl
resource "aws_db_instance" "principal" {
  # ...
  deletion_protection = true            # proteção da própria AWS
  lifecycle {
    prevent_destroy = true              # o Terraform recusa qualquer plano que destrua este recurso
    ignore_changes  = [password]        # não reverter mudanças feitas pela rotação automática
  }
}
```

Rode um `plan` periódico (por exemplo, toda noite) em cada ambiente para detectar **drift**: diferenças entre o código e a realidade, causadas por mudanças manuais ou por outros processos. Drift detectado precisa ser resolvido, trazendo a mudança para o código ou desfazendo-a.

**E o `ignore_changes` do exemplo?** Ele diz ao Terraform para não reverter mudanças naquele atributo, porque outro processo é dono dele (a rotação automática da senha, ou o autoscaling que muda o número de instâncias). Use com moderação: cada atributo ignorado é uma parte do recurso que o código deixou de descrever.

**Exercício:** monte no GitHub Actions o fluxo completo para o projeto integrador: plan comentado no pull request, verificações de qualidade e segurança, apply após o merge com aprovação manual para produção, e um plan noturno que avisa quando há drift.

- [ ] Sei montar o fluxo de plan no PR e apply após o merge
- [ ] Protejo recursos críticos contra destruição
- [ ] Detecto drift periodicamente
- [ ] Sei usar `ignore_changes` para atributos controlados por outro processo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-19 — IaC pipeline with plan in PRs and drift detection](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-19-iac-pipeline-with-plan-in-prs-and-drift-detection.md)

---

[← 16.7 Segurança e qualidade](07-seguranca-e-qualidade.md) · [← Índice](README.md) · [16.9 Alternativas e GitOps →](09-alternativas-e-gitops.md)

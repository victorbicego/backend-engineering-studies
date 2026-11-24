# 16.8 IaC no CI/CD

O fluxo recomendado, chamado às vezes de "GitOps para Terraform":

1. Um pull request com a mudança de infraestrutura.
2. O CI roda `fmt`, `validate`, os linters e o `plan`, e **publica o plano como comentário** no pull request, para que os revisores vejam exatamente o que vai mudar.
3. A revisão olha o **plano**, não só o código. Atenção especial a `-/+` (destruir e recriar) e a `-` (destruir).
4. Depois do merge, o `apply` roda automaticamente com o plano aprovado (ou após uma aprovação manual, para produção).
5. Ninguém roda `apply` em produção a partir do próprio computador; as credenciais de escrita ficam só no pipeline.

Ferramentas como **Atlantis**, **Spacelift**, **HCP Terraform** (o antigo Terraform Cloud, renomeado em 2024; a HashiCorp pertence à IBM desde 2025) ou workflows do GitHub Actions implementam esse fluxo. Um esqueleto no GitHub Actions:

```yaml
on:
  pull_request: { paths: ["infra/**"] }
  push:         { branches: [main], paths: ["infra/**"] }
  schedule:     [{ cron: "0 3 * * *" }]                # plan noturno para detectar drift

permissions:
  id-token: write                                       # OIDC: credenciais temporárias, sem chaves no repositório
  contents: read

jobs:
  plan:
    if: github.event_name != 'push'
    runs-on: ubuntu-latest
    defaults: { run: { working-directory: infra/envs/prod/cobranca } }
    steps:
      - uses: actions/checkout@v7
      - uses: hashicorp/setup-terraform@v4
      - uses: aws-actions/configure-aws-credentials@v6
        with: { role-to-assume: "${{ vars.ROLE_PLAN }}", aws-region: eu-central-1 }   # role só de leitura
      - run: terraform init && terraform fmt -check && terraform validate
      - run: terraform plan -lock-timeout=5m
        if: github.event_name == 'pull_request'
      - run: terraform plan -detailed-exitcode -lock-timeout=5m   # código 2 = há diferenças: o job falha e avisa
        if: github.event_name == 'schedule'

  apply:
    if: github.event_name == 'push'
    runs-on: ubuntu-latest
    environment: production                             # exige aprovação manual, configurada no ambiente do GitHub
    concurrency: { group: terraform-prod, cancel-in-progress: false }   # um apply por vez
    defaults: { run: { working-directory: infra/envs/prod/cobranca } }
    steps:
      - uses: actions/checkout@v7
      - uses: hashicorp/setup-terraform@v4
      - uses: aws-actions/configure-aws-credentials@v6
        with: { role-to-assume: "${{ vars.ROLE_APPLY }}", aws-region: eu-central-1 }  # role de escrita, só neste job
      - run: terraform init && terraform apply -auto-approve -lock-timeout=5m
```

Dois cuidados. O `plan -detailed-exitcode` devolve 0 (nada a fazer), 1 (erro) ou 2 (há mudanças), e é o que permite ao job noturno avisar de drift sem aplicar nada. E o comentário do plano no pull request pode **vazar valores sensíveis**: confira o que a ferramenta publica antes de ligar essa opção. No esqueleto acima, o `apply` calcula o plano de novo depois do merge, então ele pode diferir do revisado no PR se outra mudança entrou antes; é por isso que a aprovação do `environment` existe, e as ferramentas dedicadas (Atlantis, HCP Terraform) aplicam o plano exato aprovado.

**Por que só o pipeline tem credenciais de escrita?** Porque assim toda mudança passa pela revisão do pull request e fica registrada no histórico, e porque credenciais de administrador em notebooks são um risco de segurança (um notebook roubado ou comprometido). O pipeline deve assumir uma role (aula 15.2) com credenciais temporárias (no GitHub Actions, via OIDC, sem chaves guardadas no repositório).

Proteja recursos críticos contra destruição acidental:

```hcl
resource "aws_db_instance" "principal" {
  # ...
  manage_master_user_password = true    # a senha fica no Secrets Manager, fora do código e do state (aula 16.7)
  deletion_protection         = true    # proteção da própria AWS: o banco não pode ser apagado sem desligá-la antes
  lifecycle {
    prevent_destroy = true              # o Terraform recusa qualquer plano que destrua este recurso
  }
}

resource "aws_ecs_service" "cobranca" {
  # ...
  desired_count = 2
  lifecycle {
    ignore_changes = [desired_count]    # o autoscaling é o dono deste valor; o Terraform não o reverte
  }
}
```

**O `prevent_destroy` é suficiente?** Não: ele vive no código, então, se alguém **apagar o bloco do recurso**, o `lifecycle` some junto e o Terraform destrói sem recusar. A proteção de verdade vem em camadas: `deletion_protection` (na AWS), backups com retenção, e uma política de IAM do pipeline sem `rds:DeleteDBInstance` para produção.

Rode um `plan` periódico (por exemplo, toda noite) em cada ambiente para detectar **drift**: diferenças entre o código e a realidade, causadas por mudanças manuais ou por outros processos. Drift detectado precisa ser resolvido, trazendo a mudança para o código ou desfazendo-a. Se a mudança manual deve ser aceita, `terraform plan -refresh-only` (aula 16.4) atualiza o state sem tocar na infraestrutura.

**E o `ignore_changes` do exemplo?** Ele diz ao Terraform para não reverter mudanças naquele atributo, porque outro processo é dono dele (o autoscaling que muda o número de tarefas; ou uma senha que alguém rotaciona fora do Terraform, num banco que não usa `manage_master_user_password`). Use com moderação: cada atributo ignorado é uma parte do recurso que o código deixou de descrever.

**Exercício:** monte no GitHub Actions o fluxo completo para o projeto integrador, partindo do esqueleto acima: plan no pull request (e, se a ferramenta permitir, comentado, sem expor valores sensíveis), verificações de qualidade e segurança, apply após o merge com aprovação manual para produção, e um plan noturno com `-detailed-exitcode` que avisa quando há drift.

- [ ] Sei montar o fluxo de plan no PR e apply após o merge
- [ ] Protejo recursos críticos contra destruição, sabendo que `prevent_destroy` sozinho não basta
- [ ] Detecto drift periodicamente com `plan -detailed-exitcode`
- [ ] Sei usar `ignore_changes` para atributos controlados por outro processo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-19 — IaC pipeline with plan in PRs and drift detection](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-19-iac-pipeline-with-plan-in-prs-and-drift-detection.md)

**Versões verificadas em nov/2026:** Terraform 1.17, HCP Terraform (antigo Terraform Cloud), actions/checkout v7, hashicorp/setup-terraform v4, aws-actions/configure-aws-credentials v6

---

[← 16.7 Segurança e qualidade](07-seguranca-e-qualidade.md) · [← Índice](README.md) · [16.9 Alternativas e GitOps →](09-alternativas-e-gitops.md)

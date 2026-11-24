# 16.9 Alternativas e GitOps

- **AWS CDK:** infraestrutura escrita em Java (ou TypeScript, Python), com construções de alto nível que já aplicam boas práticas (um `ApplicationLoadBalancedFargateService` cria dezenas de recursos com uma dúzia de linhas). Gera CloudFormation. Bom para times de desenvolvedores que preferem uma linguagem de programação, com testes unitários e reaproveitamento; preso à AWS.
- **Pulumi:** ideia parecida com o CDK, mas multi-nuvem e com estado próprio, semelhante ao do Terraform. É a escolha para quem quer linguagem de programação em várias nuvens: o **CDK for Terraform (CDKTF)**, que fazia isso gerando código Terraform, foi descontinuado pela HashiCorp (repositório arquivado em dez/2025), e vale evitá-lo em projetos novos.
- **OpenTofu:** fork open source do Terraform, criado após a mudança de licença do Terraform em 2023 (veja a tabela abaixo).
- **Crossplane:** gerencia recursos de nuvem como objetos do Kubernetes.

**Terraform ou OpenTofu?** Em agosto de 2023 a HashiCorp trocou a licença do Terraform, de MPL (open source) para a **BUSL 1.1** (*source-available*). A comunidade criou o OpenTofu a partir do Terraform 1.5.x, sob MPL-2.0, hoje na Linux Foundation e no CNCF (nível sandbox desde abril de 2025). Depois disso os dois divergiram. A HashiCorp foi adquirida pela IBM em 2025.

| Critério | Terraform | OpenTofu |
| --- | --- | --- |
| Licença | BUSL 1.1: a restrição é de uso **competitivo** (oferecer um produto concorrente); uma empresa que usa Terraform para a própria infraestrutura não é afetada | MPL-2.0, open source |
| Governança | HashiCorp (IBM) | Linux Foundation / CNCF, comitê técnico |
| Recursos exclusivos | Valores efêmeros e argumentos write-only (aula 16.7), integração com o HCP Terraform | Criptografia do state (desde a 1.7), `for_each` em providers |
| Ecossistema | Maior; registry da HashiCorp | Registry próprio; compatível com a maior parte dos providers e módulos |
| Ferramentas (Atlantis, Spacelift, Terragrunt, checkov...) | Suporte completo | Suporte amplo; confira a ferramenta específica |

Resposta pronta para entrevista: "Para a maioria das empresas a licença não impede usar Terraform, então a decisão é prática: o que o time e as ferramentas já usam, e se algum recurso exclusivo (state criptografado no OpenTofu; valores efêmeros no Terraform) pesa. Como o código é parecido, migrar é viável, mas os projetos estão divergindo, então não é uma troca garantida no futuro." Antes de migrar, rode o `plan` e leia as diferenças, como sempre.

```java
// AWS CDK em Java: um serviço Fargate atrás de um ALB, com boas práticas embutidas
var servico = ApplicationLoadBalancedFargateService.Builder.create(this, "Cobranca")
    .cluster(cluster)
    .cpu(512).memoryLimitMiB(1024).desiredCount(2)
    .taskImageOptions(ApplicationLoadBalancedTaskImageOptions.builder()
        .image(ContainerImage.fromRegistry("ghcr.io/empresa/cobranca:3f9a2c1"))
        .containerPort(8080).build())
    .build();
```

**GitOps** (Argo CD, Flux) aplica a mesma ideia ao que roda **dentro** do Kubernetes: o repositório Git é a fonte da verdade dos manifests, e um agente no cluster aplica continuamente o que está no Git e corrige qualquer diferença (inclusive mudanças manuais com `kubectl`). Deploy vira um commit; rollback vira um revert. Duas ressalvas: no Argo CD, essa correção automática (`selfHeal`) é opcional, e quando está ligada ela reverte também o ajuste manual que alguém fez durante um incidente (por exemplo, escalar réplicas à mão); e o agente só "puxa", então o pipeline ainda precisa **escrever** no repositório de manifests (a nova tag da imagem).

**E os segredos?** Não se comita um `Secret` do Kubernetes em texto claro (o base64 não é criptografia). As saídas usuais: **Sealed Secrets** ou **SOPS** (o segredo vai criptografado para o Git e só o cluster ou quem tem a chave consegue abri-lo) e o **External Secrets Operator** (o Git guarda só a referência, e o valor vem do Secrets Manager ou do Vault). Mais detalhes na aula 19.6.

**Por que "puxar" (o agente no cluster lê o Git) em vez de "empurrar" (o pipeline roda `kubectl apply`)?** Com o modelo de puxar, o pipeline não precisa de credenciais de acesso ao cluster, o agente corrige continuamente qualquer drift (não só quando alguém roda o pipeline), e o estado do cluster é sempre exatamente o do Git. O preço é mais um componente para operar e uma forma diferente de pensar o deploy: a imagem nova vira um commit que muda a tag no repositório de manifests (tópico 18).

Muitas empresas combinam as duas coisas: **Terraform** para a infraestrutura de nuvem (rede, bancos, filas, o próprio cluster) e **GitOps** para as aplicações dentro do cluster.

**Exercício:** recrie a fila com DLQ e o bucket seguro do projeto integrador com o AWS CDK em Java, com um teste unitário que verifica que o bucket tem criptografia. Compare a experiência com a do Terraform. Depois instale o Argo CD num cluster local e faça o deploy de um serviço a partir de um repositório Git.

- [ ] Sei quando CDK ou Pulumi podem ser melhores que Terraform
- [ ] Sei o que é OpenTofu
- [ ] Sei como GitOps se combina com Terraform
- [ ] Sei as vantagens do modelo de puxar do GitOps
- [ ] Sei como tratar segredos em GitOps e o que o `selfHeal` faz com mudanças manuais

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-20 — GitOps with Argo CD](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-20-gitops-with-argo-cd.md)

**Versões verificadas em nov/2026:** Terraform 1.17, OpenTofu (criptografia do state desde a 1.7), CDKTF descontinuado (repositório arquivado em dez/2025)

---

[← 16.8 IaC no CI/CD](08-iac-no-ci-cd.md) · [← Índice](README.md)

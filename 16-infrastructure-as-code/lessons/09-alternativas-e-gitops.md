# 16.9 Alternativas e GitOps

- **AWS CDK:** infraestrutura escrita em Java (ou TypeScript, Python), com construções de alto nível que já aplicam boas práticas (um `ApplicationLoadBalancedFargateService` cria dezenas de recursos com uma dúzia de linhas). Gera CloudFormation. Bom para times de desenvolvedores que preferem uma linguagem de programação, com testes unitários e reaproveitamento; preso à AWS.
- **Pulumi:** ideia parecida com o CDK, mas multi-nuvem e com estado próprio, semelhante ao do Terraform.
- **OpenTofu:** fork open source do Terraform, criado após a mudança de licença do Terraform em 2023, mantido pela Linux Foundation e compatível com a maior parte do código existente.
- **Crossplane:** gerencia recursos de nuvem como objetos do Kubernetes.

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

**GitOps** (Argo CD, Flux) aplica a mesma ideia ao que roda **dentro** do Kubernetes: o repositório Git é a fonte da verdade dos manifests, e um agente no cluster aplica continuamente o que está no Git e corrige qualquer diferença (inclusive mudanças manuais com `kubectl`). Deploy vira um commit; rollback vira um revert.

**Por que "puxar" (o agente no cluster lê o Git) em vez de "empurrar" (o pipeline roda `kubectl apply`)?** Com o modelo de puxar, o pipeline não precisa de credenciais de acesso ao cluster, o agente corrige continuamente qualquer drift (não só quando alguém roda o pipeline), e o estado do cluster é sempre exatamente o do Git. O preço é mais um componente para operar e uma forma diferente de pensar o deploy: a imagem nova vira um commit que muda a tag no repositório de manifests (tópico 18).

Muitas empresas combinam as duas coisas: **Terraform** para a infraestrutura de nuvem (rede, bancos, filas, o próprio cluster) e **GitOps** para as aplicações dentro do cluster.

**Exercício:** recrie a fila com DLQ e o bucket seguro do projeto integrador com o AWS CDK em Java, com um teste unitário que verifica que o bucket tem criptografia. Compare a experiência com a do Terraform. Depois instale o Argo CD num cluster local e faça o deploy de um serviço a partir de um repositório Git.

- [ ] Sei quando CDK ou Pulumi podem ser melhores que Terraform
- [ ] Sei o que é OpenTofu
- [ ] Sei como GitOps se combina com Terraform
- [ ] Sei as vantagens do modelo de puxar do GitOps

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-20 — GitOps with Argo CD](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-20-gitops-with-argo-cd.md)

---

[← 16.8 IaC no CI/CD](08-iac-no-ci-cd.md) · [← Índice](README.md)

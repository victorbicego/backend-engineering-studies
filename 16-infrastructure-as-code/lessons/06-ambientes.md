# 16.6 Ambientes

Duas abordagens principais, que servem a propósitos diferentes:

|  | Workspaces | Diretórios (e contas) por ambiente |
| --- | --- | --- |
| Como funciona | O mesmo código, com um state por workspace | Um diretório por ambiente, cada um chamando os mesmos módulos com valores próprios |
| Vantagem | Pouca duplicação | Explícito: o que está em cada ambiente é visível no código; diferenças são fáceis de ver; cada ambiente pode ter backend e credenciais próprios |
| Risco | O mesmo backend e as mesmas credenciais valem para todos os workspaces (dev e prod no mesmo bucket e na mesma conta), e é fácil aplicar no workspace errado | Alguma repetição entre os diretórios |
| Use para | Várias cópias da **mesma** infraestrutura, como um ambiente de preview por pull request | Ambientes de verdade: dev, staging e produção |

A própria documentação da HashiCorp desaconselha os workspaces de CLI para separar ambientes que precisam de credenciais ou de controle de acesso diferentes. Por isso, a regra prática é: workspace para cópias descartáveis, pasta (e conta) para dev, staging e produção.

```text
infra/
  modules/
    rede/  banco/  servico-ecs/  fila-com-dlq/
  envs/
    dev/
      rede/      main.tf  (backend: dev/rede)
      banco/     main.tf  (backend: dev/banco)
      cobranca/  main.tf
    prod/
      rede/      main.tf  (backend: prod/rede)
      banco/     main.tf
      cobranca/  main.tf
```

A estrutura acima também **separa os states por componente** (rede, banco, aplicação). Vantagens: cada `plan` fica rápido; um erro no código da aplicação não tem como afetar a rede ou o banco; e permissões diferentes podem ser dadas a cada parte. Um componente lê dados de outro por **data sources** (por exemplo, buscar a VPC por tags) ou por `terraform_remote_state`. Prefira os data sources, ou outputs publicados num lugar combinado (como o SSM Parameter Store): o `terraform_remote_state` dá ao componente leitor acesso ao state **inteiro** do outro (incluindo valores sensíveis) e acopla os dois.

O bloco `backend` não aceita variáveis, por isso cada pasta repete um `main.tf` com o seu backend. Duas saídas: passar os valores na linha de comando (`terraform init -backend-config=...`) ou usar o Terragrunt, abaixo.

**Como garantir que os ambientes fiquem parecidos?** Usando os mesmos módulos em todos, com as diferenças limitadas a valores (tamanho das instâncias, número de réplicas). Se staging e produção divergem em estrutura (produção tem um recurso que staging não tem), "funcionou em staging" volta a não significar nada (aula 16.1).

**Contas separadas por ambiente** (aula 15.1) completam o isolamento: o pipeline de dev tem credenciais só para a conta de dev e não consegue, nem por engano, alterar produção.

Ferramentas como **Terragrunt** reduzem a repetição entre ambientes e automatizam a configuração dos backends.

**Exercício:** organize o código do projeto integrador com diretórios por ambiente e states separados para rede, banco e aplicação. Crie o ambiente dev e, a partir dele, o staging, mudando apenas os valores.

- [ ] Sei organizar o código para vários ambientes e quando usar workspaces ou pastas
- [ ] Sei dividir o state por componente e ler dados entre eles, sabendo o risco do `terraform_remote_state`
- [ ] Mantenho as diferenças entre ambientes limitadas a valores

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-17 — AWS environment in Terraform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-17-aws-environment-in-terraform.md)

**Versões verificadas em nov/2026:** Terraform 1.17

---

[← 16.5 Módulos](05-modulos.md) · [← Índice](README.md) · [16.7 Segurança e qualidade →](07-seguranca-e-qualidade.md)

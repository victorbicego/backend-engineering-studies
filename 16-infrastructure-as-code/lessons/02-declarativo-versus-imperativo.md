# 16.2 Declarativo versus imperativo

Um script **imperativo** diz **como** fazer, passo a passo: "crie um bucket; se der erro porque já existe, ignore; depois ative o versionamento". Ele precisa tratar todos os casos possíveis (já existe? existe com outra configuração? foi apagado pela metade?), e rodá-lo duas vezes pode dar resultados diferentes.

Uma ferramenta **declarativa** recebe **o que** deve existir: "deve haver um bucket com este nome, com versionamento e criptografia". Ela compara o estado desejado com o estado real e calcula sozinha as ações necessárias: criar, alterar, recriar ou nada. Rodar duas vezes não faz nada na segunda: a operação é **idempotente**.

É a mesma ideia do Kubernetes (aula 14.3): descrever o estado desejado e deixar a ferramenta reconciliar. A diferença é que o Terraform reconcilia só quando você roda `apply`, e não continuamente; se alguém mudar algo à mão depois, a diferença (o *drift*) só aparece no próximo `plan` (aula 16.8).

**O declarativo esconde a ordem e os efeitos?** Esconde a ordem, que a ferramenta calcula; mas mostra os efeitos antes de aplicá-los, no plano (aula 16.3). Essa é uma grande vantagem sobre scripts: você revisa exatamente o que vai mudar antes de mudar.

| Ferramenta | Linguagem | Características |
| --- | --- | --- |
| Terraform / OpenTofu | HCL (declarativa) | Multi-nuvem e muitos outros provedores (Kubernetes, GitHub, Datadog); o mais usado. O OpenTofu é um fork do Terraform com outra licença e governança (aula 16.9) |
| CloudFormation | YAML ou JSON | Nativo da AWS, sem estado para gerenciar; menos flexível |
| AWS CDK | Java, TypeScript, Python... | Código de programação que gera CloudFormation; abstrações de alto nível |
| Pulumi | Java, TypeScript, Go, Python... | Parecido com o CDK, mas multi-nuvem e com estado próprio |

**Qual escolher?** Na prática, o fator mais importante costuma ser o que a empresa já usa, porque módulos, pipelines e conhecimento compartilhado valem mais que diferenças entre ferramentas. Terraform (ou OpenTofu) é o padrão de mercado e a escolha segura quando há mais de uma nuvem ou muitos provedores além da AWS; CDK e Pulumi atraem times que preferem Java ou TypeScript a uma linguagem de configuração (aula 16.9).

**Exercício:** escreva um script em Bash com a AWS CLI que cria um bucket com versionamento, e faça-o funcionar corretamente quando rodado duas vezes, e quando o bucket já existe com configuração diferente. Depois faça o mesmo com 10 linhas de Terraform e compare.

- [ ] Sei a diferença entre as abordagens declarativa e imperativa
- [ ] Conheço as principais ferramentas e quando cada uma faz sentido
- [ ] Sei que o Terraform só reconcilia no `apply`, e por isso o drift existe

---

[← 16.1 Por que infraestrutura como código](01-por-que-infraestrutura-como-codigo.md) · [← Índice](README.md) · [16.3 Terraform básico →](03-terraform-basico.md)

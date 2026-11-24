# 19.6 Gestão de segredos

Segredos (senhas de banco, chaves de API de parceiros, certificados, chaves de assinatura) nunca devem estar no código, no repositório, na imagem do container, em variáveis de ambiente definidas no Dockerfile, ou em logs.

As opções, da mais simples à mais robusta:

- **Secrets do Kubernetes:** apenas codificados em base64 por padrão; habilite a criptografia no etcd e restrinja o acesso por RBAC. No EKS, as versões recentes já aplicam *envelope encryption* com o KMS a todos os dados da API do Kubernetes por padrão (com uma chave da AWS; você pode usar uma chave sua, gerenciada no KMS, para controlar o acesso e a auditoria). Mesmo assim, quem tem permissão de ler Secrets no RBAC lê os valores: a criptografia protege o disco, não o acesso.
- **AWS Secrets Manager ou Parameter Store**, lidos pela aplicação (com Spring Cloud AWS) ou sincronizados para o Kubernetes pelo **External Secrets Operator**.
- **HashiCorp Vault:** além de guardar segredos, gera **credenciais dinâmicas**: cada instância da aplicação recebe uma senha de banco própria, criada na hora e com validade curta. Se ela vazar, expira sozinha, e cada acesso fica rastreável. Atenção à licença: desde 2023 o Vault usa a **BUSL 1.1** (*source-available*), a mesma mudança do Terraform (aula 16.9). O **OpenBao**, fork mantido na Linux Foundation, é a alternativa open source com a mesma API.

**E no GitOps?** Se tudo o que roda no cluster vem do Git (aula 16.9), os segredos não podem estar lá em texto claro. As três abordagens comuns:

| Ferramenta | Como funciona | Onde fica o segredo de verdade |
|---|---|---|
| **External Secrets Operator** | o Git guarda só a **referência** ("o segredo `db-senha` do Secrets Manager"); o operador busca o valor e cria o Secret | no gerenciador de segredos (o mais recomendado) |
| **Sealed Secrets** | o Git guarda o segredo cifrado com a chave pública do controlador do cluster; só ele decifra | no Git, cifrado para aquele cluster |
| **SOPS** | arquivos YAML com os valores cifrados (com KMS, por exemplo), decifrados pela ferramenta de deploy | no Git, cifrado com uma chave do KMS |

**Segredos no build.** Um `ARG TOKEN` ou `ENV TOKEN` no Dockerfile fica gravado nas camadas da imagem. Para um segredo que só o build precisa (o token de um repositório Maven privado, por exemplo), use o *secret mount* do BuildKit, que entrega o arquivo só durante aquele `RUN` e não o grava em camada nenhuma:

```dockerfile
RUN --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml \
    ./mvnw -B package -DskipTests
```

```bash
docker build --secret id=maven_settings,src=$HOME/.m2/settings.xml .
```

**Rotação:** segredos devem ser trocados periodicamente e imediatamente após qualquer suspeita de vazamento. Projete a aplicação para recarregar segredos sem precisar de deploy (ou com um simples restart), e para suportar duas versões válidas durante a troca.

**Por que não em variáveis de ambiente?** Elas são práticas e muito usadas, mas aparecem em `docker inspect`, em `/proc` do processo, em dumps de diagnóstico, em logs de inicialização de algumas bibliotecas, e são herdadas por processos filhos. Para segredos muito sensíveis, prefira arquivos montados com permissão restrita ou a leitura direta do gerenciador. Variáveis definidas no **Dockerfile** são piores ainda: ficam gravadas na imagem, visíveis para qualquer um que a baixe (aula 14.1).

**O melhor segredo é nenhum segredo.** Sempre que possível, troque segredos estáticos por identidade: uma role da AWS para o Pod (aula 15.2), autenticação no banco pela role (aula 15.9), OIDC do pipeline com a nuvem (aula 18.10). Não há nada para vazar, rotacionar ou guardar.

Se um segredo vazar para o Git, **apagar o commit não basta**: o histórico, clones, forks e caches podem tê-lo copiado. Considere-o comprometido: **troque o segredo** imediatamente, verifique se foi usado indevidamente, e só depois limpe o histórico. Ferramentas como **gitleaks** (num hook antes do commit e no CI) e o **secret scanning** do GitHub detectam segredos antes ou logo depois do push.

**Exercício:** mova todos os segredos do projeto integrador para o Secrets Manager (ou Vault), entregues ao Kubernetes pelo External Secrets Operator. Configure o gitleaks como hook de pre-commit e tente commitar uma chave falsa de teste.

- [ ] Sei onde guardar segredos e como entregá-los à aplicação
- [ ] Sei o que são credenciais dinâmicas e por que rotacionar
- [ ] Sei o que fazer quando um segredo vaza
- [ ] Prefiro identidade (roles, OIDC) a segredos estáticos sempre que possível
- [ ] Sei como guardar segredos num fluxo GitOps (External Secrets, Sealed Secrets, SOPS)
- [ ] Sei passar um segredo para o build sem gravá-lo na imagem

**Versões verificadas em nov/2026:** External Secrets Operator 0.x/1.x, HashiCorp Vault (BUSL 1.1), OpenBao 2, Docker BuildKit (secret mounts), EKS (envelope encryption padrão)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-40 — Secrets management](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-40-secrets-management.md)

---

[← 19.5 Comunicação entre serviços](05-comunicacao-entre-servicos.md) · [← Índice](README.md) · [19.7 Criptografia →](07-criptografia.md)

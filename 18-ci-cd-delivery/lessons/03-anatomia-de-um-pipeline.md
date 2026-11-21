# 18.3 Anatomia de um pipeline

```yaml
# .github/workflows/ci.yml
name: ci
on: [push, pull_request]
permissions: { contents: read, packages: write }   # mínimo necessário para o token
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '21', cache: maven }
      - run: ./mvnw -B verify          # compila, testes unitários e de integração
      - run: ./mvnw -B spring-boot:build-image -Dspring-boot.build-image.imageName=ghcr.io/empresa/cobranca:${{ github.sha }}
      - if: github.ref == 'refs/heads/main'
        uses: docker/login-action@v3
        with: { registry: ghcr.io, username: '${{ github.actor }}', password: '${{ secrets.GITHUB_TOKEN }}' }
      - if: github.ref == 'refs/heads/main'
        run: docker push ghcr.io/empresa/cobranca:${{ github.sha }}
```

As etapas típicas de um pipeline completo:

```text
Commit → Build e testes unitários → Análise estática e segurança → Testes de integração e contrato
       → Imagem (tag = hash do commit) → Scan da imagem → Publicação no registry
       → Deploy em staging → Testes de fumaça → Deploy em produção (canary) → Verificação automática
```

O princípio mais importante: **construa o artefato uma única vez** (a imagem com a tag do commit) e **promova o mesmo artefato** por todos os ambientes, mudando apenas a configuração. Se cada ambiente faz o seu próprio build, o que foi testado em staging não é exatamente o que vai para produção (dependências podem ter mudado, o build pode ter variado).

**E a configuração diferente por ambiente?** Vem de fora da imagem, na hora do deploy: variáveis de ambiente, ConfigMaps, segredos do gerenciador (aula 6.8). A mesma imagem com o hash `3f9a2c1` roda em staging apontando para o banco de staging, e em produção apontando para o de produção. Imagens com a configuração de um ambiente "embutida" quebram esse princípio e precisariam de um build por ambiente.

**Por que a tag é o hash do commit?** Porque ela liga, sem ambiguidade, o que está rodando ao código que o gerou. "Qual código está em produção?" passa a ser respondido olhando a tag da imagem; "volta para a versão anterior" passa a ser fazer o deploy de outra tag. Tags como `latest` ou `v2` podem apontar para imagens diferentes ao longo do tempo (aula 14.2).

Outras boas práticas: o pipeline é código, versionado junto com a aplicação; segredos ficam no gerenciador de segredos do CI, nunca no YAML; o token do pipeline tem as permissões mínimas; e as etapas mais rápidas rodam primeiro, para o feedback de falhas comuns chegar logo.

**Exercício:** monte o pipeline completo para o projeto integrador no GitHub Actions, até a publicação da imagem com a tag do commit. Faça o deploy em staging e em produção usarem exatamente a mesma imagem, com configurações diferentes.

- [ ] Sei montar as etapas de um pipeline
- [ ] Promovo o mesmo artefato entre ambientes
- [ ] Trato o pipeline como código, com segredos e permissões seguros
- [ ] Sei por que a configuração por ambiente fica fora da imagem

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-29 — CI/CD pipeline for all services](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-29-ci-cd-pipeline-for-all-services.md)

---

[← 18.2 Estratégias de branch](02-estrategias-de-branch.md) · [← Índice](README.md) · [18.4 Qualidade no pipeline →](04-qualidade-no-pipeline.md)

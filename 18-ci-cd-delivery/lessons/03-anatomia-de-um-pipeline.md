# 18.3 Anatomia de um pipeline

```yaml
# .github/workflows/ci.yml
name: ci
on:
  push: { branches: [main] }   # PRs rodam só pelo evento pull_request, sem execução dupla
  pull_request:
permissions: {}                 # nada por padrão; cada job pede só o que precisa
concurrency:                    # um novo push cancela a execução anterior da mesma branch
  group: ci-${{ github.ref }}
  cancel-in-progress: ${{ github.ref != 'refs/heads/main' }}   # em main, nunca cancela
jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    permissions: { contents: read }
    steps:
      - uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1
      - uses: actions/setup-java@d1374f8ac74474200d16ef8ecee22c7ae7a51880 # v6.3.0
        with: { distribution: temurin, java-version: '25', cache: maven }
      - run: ./mvnw -B verify          # compila, testes unitários e de integração

  publish:
    needs: build
    if: github.event_name == 'push' && github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    timeout-minutes: 20
    permissions: { contents: read, packages: write }   # escrita no registry só neste job
    env:
      IMAGEM: ghcr.io/empresa/cobranca:${{ github.sha }}
    steps:
      - uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1
      - uses: actions/setup-java@d1374f8ac74474200d16ef8ecee22c7ae7a51880 # v6.3.0
        with: { distribution: temurin, java-version: '25', cache: maven }
      - run: ./mvnw -B -DskipTests spring-boot:build-image -Dspring-boot.build-image.imageName=$IMAGEM
      - uses: docker/login-action@8aa5831fb8d48d8f76594c7ddde61ae58019f550 # v4.8.0
        with: { registry: ghcr.io, username: '${{ github.actor }}', password: '${{ secrets.GITHUB_TOKEN }}' }
      - id: push                       # expõe o digest da imagem para assinatura e deploy (aula 18.10)
        run: |
          docker push "$IMAGEM"
          echo "digest=$(docker inspect --format '{{index .RepoDigests 0}}' "$IMAGEM" | cut -d@ -f2)" >> "$GITHUB_OUTPUT"
```

Alguns detalhes desse exemplo importam:

- **Actions fixadas por hash**, com a versão no comentário: o motivo está na aula 18.10; o Renovate e o Dependabot atualizam hash e comentário juntos.
- **Permissões por job:** só o job `publish` ganha `packages: write`; o `build`, que também roda em pull requests, só lê o repositório.
- **`on` sem duplicidade:** com `[push, pull_request]`, um PR aberto de uma branch do mesmo repositório executaria o pipeline duas vezes.
- **`concurrency` e `timeout-minutes`:** não gastam runner com execuções já superadas e evitam que um job travado fique rodando por horas (o padrão é 6 horas).
- **Tag com o hash completo:** `github.sha` tem 40 caracteres; abaixo, "`3f9a2c1`" é só a forma abreviada (`git rev-parse --short`), mais fácil de ler em conversa.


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

**Versões verificadas em nov/2026:** Java 25, actions/checkout 7.0, actions/setup-java 6.3, docker/login-action 4.8.

---

[← 18.2 Estratégias de branch](02-estrategias-de-branch.md) · [← Índice](README.md) · [18.4 Qualidade no pipeline →](04-qualidade-no-pipeline.md)

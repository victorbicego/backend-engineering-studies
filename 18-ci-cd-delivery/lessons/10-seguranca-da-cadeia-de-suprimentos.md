# 18.10 Segurança da cadeia de suprimentos

Ataques recentes de grande impacto miraram o **processo de build e as dependências**, não o código da aplicação: bibliotecas populares comprometidas, ferramentas de build alteradas, actions do CI substituídas por versões maliciosas. As proteções:

- **SBOM** (software bill of materials): a lista de todos os componentes e versões de um artefato, gerada no build. Não confunda **formato** (CycloneDX e SPDX são os dois principais) com **ferramenta** que gera o arquivo (Syft, Trivy, `cyclonedx-maven-plugin`). Quando surge uma vulnerabilidade nova, você descobre em minutos quais serviços são afetados. No Spring Boot, o SBOM CycloneDX gerado no build pode ser exposto pelo endpoint `/actuator/sbom` (desde o Boot 3.3).
- **Assinatura de imagens** com Sigstore **Cosign**, e verificação da assinatura antes do deploy (por uma política de admissão no cluster, como Kyverno ou o policy-controller do Sigstore), garantindo que só imagens produzidas pelo seu pipeline rodam.
- **Proveniência e SLSA:** o framework SLSA (versão 1.0, trilha *Build*, níveis L1 a L3) define garantias sobre como e onde um artefato foi construído; atestados de proveniência registram isso. As *artifact attestations* do GitHub (`actions/attest`) geram proveniência assinada e verificável; segundo a documentação do GitHub, sozinhas dão o nível Build L2, e o L3 exige construir num workflow reutilizável.
- **Versões fixadas por hash:** actions do CI e imagens base referenciadas por hash (`actions/checkout@<sha>`), não por tags que podem ser movidas.
- **Permissões mínimas** para os tokens do pipeline (declaradas por job) e credenciais de curta duração: OIDC do GitHub com a AWS, em vez de chaves fixas. Na role da AWS, restrinja a confiança pelas condições do token (`sub` com repositório e branch ou environment, e `aud`); uma role que confia em "qualquer repositório do GitHub" não protege nada.
- **Builds reproduzíveis:** o mesmo código gera o mesmo artefato, o que permite verificar que nada foi injetado. No Maven, o primeiro passo é fixar a propriedade `project.build.outputTimestamp`, para que os arquivos gerados não carreguem a data do build.

**Por que atacar o build, e não a aplicação?** Porque o build tem acesso a tudo: ao código, aos segredos do pipeline, às credenciais de publicação, e o que ele produz é instalado em produção com confiança total. Comprometer uma única dependência popular ou uma action usada por milhares de repositórios atinge todos de uma vez. Para o atacante, é o ponto de maior alavancagem.

**Por que fixar por hash, se a tag tem número de versão?** Porque tags no Git e em registries podem ser movidas: quem controla o repositório da action (ou quem o invadiu) pode apontar a tag `v4` para um código novo e malicioso, e todos os pipelines que usam `@v4` passam a executá-lo. Um hash identifica exatamente um conteúdo e não pode ser alterado. Ferramentas como o Renovate atualizam os hashes automaticamente quando sai uma versão nova, mantendo a conveniência.

Isso não é teoria. Em março de 2025, a action `tj-actions/changed-files` (CVE-2025-30066) teve tags reapontadas para um código que expunha segredos dos pipelines nos logs. Em 19/03/2026, foi a vez da `trivy-action` (aula 18.4), com 76 das 77 tags reapontadas para um código que roubava segredos, depois de um acesso com credenciais comprometidas. Em ambos os casos, quem fixou por hash não executou o código malicioso.

Um exemplo coerente de ponta a ponta, continuando o job `publish` da aula 18.3 (o passo `id: push` de lá expõe o digest da imagem; as actions aparecem fixadas por hash, como na 18.3):

```yaml
  publish:
    permissions:
      contents: read
      packages: write
      id-token: write        # identidade OIDC do job, usada pelo Cosign e pelas attestations
      attestations: write
      artifact-metadata: write
    steps:
      # ... checkout, build-image, login e push, como na aula 18.3 (passo "id: push")
      - uses: anchore/sbom-action@dfcb83b97731532d72be422cbc51ee64adb6fd56 # v0.24.4
        with:
          image: ghcr.io/empresa/cobranca@${{ steps.push.outputs.digest }}
          format: cyclonedx-json
          output-file: sbom.cdx.json
      - uses: sigstore/cosign-installer@756fe2d284c7292c4e9b62c8a28f1e5629c59532 # v4.1.3
      - name: Assinar a imagem (keyless, com a identidade OIDC do pipeline)
        run: cosign sign --yes "ghcr.io/empresa/cobranca@${{ steps.push.outputs.digest }}"
      - uses: actions/attest@1e69f48acb82d1966a394da916b4c1698aa569d6 # v4.2.2
        with:
          subject-name: ghcr.io/empresa/cobranca
          subject-digest: ${{ steps.push.outputs.digest }}
          push-to-registry: true   # proveniência SLSA assinada, guardada junto da imagem
```

E a **verificação**, que é a razão de assinar. Num passo do pipeline de deploy, ou como política de admissão no cluster (Kyverno, policy-controller), só roda a imagem cuja assinatura vem do *seu* workflow na branch `main`:

```bash
cosign verify "ghcr.io/empresa/cobranca@${DIGEST}" \
  --certificate-identity "https://github.com/empresa/cobranca/.github/workflows/ci.yml@refs/heads/main" \
  --certificate-oidc-issuer "https://token.actions.githubusercontent.com"
```

O deploy deve usar sempre o **digest** (`@sha256:...`), nunca uma tag: o digest é o que foi assinado e verificado.

**Exercício:** adicione ao pipeline do projeto integrador a geração do SBOM, a assinatura da imagem com Cosign e a fixação das actions por hash. Configure o acesso à AWS pelo OIDC do GitHub, sem chaves de acesso guardadas.

- [ ] Sei gerar um SBOM no build, distinguir formato de ferramenta e usá-lo numa nova vulnerabilidade
- [ ] Sei por que assinar imagens, como verificar a assinatura e por que fixar versões por hash
- [ ] Sei o que são SLSA e artifact attestations
- [ ] Uso credenciais de curta duração no pipeline
- [ ] Sei por que o build é o ponto de maior alavancagem para um atacante

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-36 — Supply chain security](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-36-supply-chain-security.md)

**Versões verificadas em nov/2026:** SLSA v1.0, Sigstore Cosign 3.1, cosign-installer 4.1, actions/attest 4.2, anchore/sbom-action 0.24, Spring Boot 4.1 (`/actuator/sbom`).

---

[← 18.9 Métricas DORA](09-metricas-dora.md) · [← Índice](README.md)

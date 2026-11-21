# 18.10 Segurança da cadeia de suprimentos

Ataques recentes de grande impacto miraram o **processo de build e as dependências**, não o código da aplicação: bibliotecas populares comprometidas, ferramentas de build alteradas, actions do CI substituídas por versões maliciosas. As proteções:

- **SBOM** (software bill of materials): a lista de todos os componentes e versões de um artefato, gerada no build (CycloneDX, Syft). Quando surge uma vulnerabilidade nova, você descobre em minutos quais serviços são afetados.
- **Assinatura de imagens** com Sigstore **Cosign**, e verificação da assinatura antes do deploy (por uma política no cluster), garantindo que só imagens produzidas pelo seu pipeline rodam.
- **Proveniência e SLSA:** o framework SLSA define níveis de garantia sobre como e onde um artefato foi construído; atestados de proveniência registram isso.
- **Versões fixadas por hash:** actions do CI e imagens base referenciadas por hash (`actions/checkout@<sha>`), não por tags que podem ser movidas.
- **Permissões mínimas** para os tokens do pipeline e credenciais de curta duração (OIDC do GitHub com a AWS, em vez de chaves fixas).
- **Builds reproduzíveis:** o mesmo código gera o mesmo artefato, o que permite verificar que nada foi injetado.

**Por que atacar o build, e não a aplicação?** Porque o build tem acesso a tudo: ao código, aos segredos do pipeline, às credenciais de publicação, e o que ele produz é instalado em produção com confiança total. Comprometer uma única dependência popular ou uma action usada por milhares de repositórios atinge todos de uma vez. Para o atacante, é o ponto de maior alavancagem.

**Por que fixar por hash, se a tag tem número de versão?** Porque tags no Git e em registries podem ser movidas: quem controla o repositório da action (ou quem o invadiu) pode apontar a tag `v4` para um código novo e malicioso, e todos os pipelines que usam `@v4` passam a executá-lo. Um hash identifica exatamente um conteúdo e não pode ser alterado. Ferramentas como o Renovate atualizam os hashes automaticamente quando sai uma versão nova, mantendo a conveniência.

```yaml
- name: Gerar SBOM
  run: syft ghcr.io/empresa/cobranca:${{ github.sha }} -o cyclonedx-json > sbom.json
- name: Assinar a imagem (keyless, com a identidade OIDC do pipeline)
  run: cosign sign --yes ghcr.io/empresa/cobranca@${{ steps.push.outputs.digest }}
```

**Exercício:** adicione ao pipeline do projeto integrador a geração do SBOM, a assinatura da imagem com Cosign e a fixação das actions por hash. Configure o acesso à AWS pelo OIDC do GitHub, sem chaves de acesso guardadas.

- [ ] Sei gerar um SBOM no build e usá-lo numa nova vulnerabilidade
- [ ] Sei por que assinar imagens e fixar versões por hash
- [ ] Uso credenciais de curta duração no pipeline
- [ ] Sei por que o build é o ponto de maior alavancagem para um atacante

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-36 — Supply chain security](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-36-supply-chain-security.md)

---

[← 18.9 Métricas DORA](09-metricas-dora.md) · [← Índice](README.md)

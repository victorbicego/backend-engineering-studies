# 18.4 Qualidade no pipeline

Automatize tudo o que pode ser verificado por máquina, para que a revisão humana se concentre em design e regras de negócio:

| Verificação | Ferramentas | Observação |
| --- | --- | --- |
| Formatação | Spotless, google-java-format | Aplicada automaticamente; nunca mais discutir estilo em code review |
| Bugs comuns e más práticas | Error Prone, SpotBugs, SonarQube | Error Prone roda no próprio compilador e é rápido |
| Qualidade do código novo | SonarQube (quality gate) | Exija qualidade no código **novo** ou alterado, sem bloquear tudo por causa do código antigo |
| Vulnerabilidades em dependências | Dependabot, Renovate, OWASP Dependency-Check, Trivy | Quebrar o build em vulnerabilidades críticas com correção disponível |
| Atualização de dependências | Dependabot, Renovate | Pull requests automáticos, pequenos e frequentes |
| Contratos e arquitetura | Pact, ArchUnit, Spring Modulith | Tópico 5 |
| Segredos no código | gitleaks, secret scanning do GitHub | Antes do merge, de preferência num hook antes do commit |
| Cobertura | JaCoCo | Como **informação** para encontrar código não testado, não como meta rígida |

```xml
<!-- Spotless: verifica no CI, corrige localmente com mvn spotless:apply -->
<plugin>
  <groupId>com.diffplug.spotless</groupId>
  <artifactId>spotless-maven-plugin</artifactId>
  <configuration><java><googleJavaFormat/></java></configuration>
  <executions><execution><goals><goal>check</goal></goals></execution></executions>
</plugin>
```

Um cuidado: cada verificação a mais deixa o pipeline mais lento e pode gerar alarmes falsos. Configure as regras para o que realmente importa ao time, e revise regras que geram muito ruído.

**Por que exigir qualidade só no código novo?** Porque um projeto antigo pode ter milhares de avisos, e uma regra que bloqueia tudo por causa deles ou é desligada, ou paralisa o time. Exigir que o código novo e alterado esteja limpo faz a qualidade melhorar aos poucos, exatamente nas partes que estão mudando, que são as que mais importam (é a mesma ideia do freeze do ArchUnit, aula 5.8).

**Atualizações automáticas de dependências só funcionam com uma boa suíte de testes.** Com testes confiáveis, a maioria dos pull requests do Renovate vira um merge de um clique; sem eles, os pull requests se acumulam, as versões ficam anos atrás, e a atualização vira um projeto (aula 6.9).

**Exercício:** adicione ao pipeline do projeto integrador Spotless, Error Prone, verificação de vulnerabilidades em dependências com Trivy e gitleaks. Configure o Renovate para abrir pull requests de atualização agrupados por semana.

- [ ] Automatizo formatação e análise estática
- [ ] Configuro quality gates para código novo
- [ ] Automatizo atualização de dependências e verificação de vulnerabilidades
- [ ] Sei por que atualizações automáticas de dependências dependem de uma boa suíte de testes

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-30 — Quality and security checks in the pipeline](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-30-quality-and-security-checks-in-the-pipeline.md)

---

[← 18.3 Anatomia de um pipeline](03-anatomia-de-um-pipeline.md) · [← Índice](README.md) · [18.5 Deploy versus release e feature flags →](05-deploy-versus-release-e-feature-flags.md)

# 18.4 Qualidade no pipeline

Automatize tudo o que pode ser verificado por máquina, para que a revisão humana se concentre em design e regras de negócio:

| Verificação | Ferramentas | Observação |
| --- | --- | --- |
| Formatação | Spotless, google-java-format | Aplicada automaticamente; nunca mais discutir estilo em code review |
| Bugs comuns e más práticas | Error Prone, SpotBugs, SonarQube | Error Prone roda no próprio compilador e é rápido |
| Qualidade do código novo | SonarQube (quality gate) | Exija qualidade no código **novo** ou alterado, sem bloquear tudo por causa do código antigo |
| Falhas de segurança no código próprio (SAST) | CodeQL, Semgrep | Procura padrões perigosos (injeção, deserialização insegura) no código-fonte; combine com o SonarQube, não substitua |
| Vulnerabilidades em dependências | Dependabot, Renovate, OWASP Dependency-Check, Trivy | Quebrar o build em vulnerabilidades críticas com correção disponível. O Dependency-Check precisa de uma chave da API da NVD; sem ela, a atualização da base fica muito lenta |
| Qualidade dos testes | PIT (mutation testing) | Mostra se os testes realmente detectam bugs (aula 5.7); rode só nas classes alteradas ou à noite, porque é lento |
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

**Cuidado com a própria ferramenta de segurança: ela também é código de terceiros.** Em 19/03/2026 o Trivy (scanner da Aqua Security) foi comprometido: o atacante reapontou 76 das 77 tags da `trivy-action` (e as 7 da `setup-trivy`) para código malicioso, e todo pipeline que usava a action por tag executou, na execução seguinte, um programa que roubava os segredos do CI (segundo o Microsoft Security Blog). Foi o exemplo real de por que se fixa a action pelo **hash do commit**, não pela tag (aula 18.10). Vale para qualquer ferramenta desta tabela, especialmente as que rodam com acesso aos segredos do pipeline.

**Por que exigir qualidade só no código novo?** Porque um projeto antigo pode ter milhares de avisos, e uma regra que bloqueia tudo por causa deles ou é desligada, ou paralisa o time. Exigir que o código novo e alterado esteja limpo faz a qualidade melhorar aos poucos, exatamente nas partes que estão mudando, que são as que mais importam (é a mesma ideia do freeze do ArchUnit, aula 5.8).

**Atualizações automáticas de dependências só funcionam com uma boa suíte de testes.** Com testes confiáveis, a maioria dos pull requests do Renovate vira um merge de um clique; sem eles, os pull requests se acumulam, as versões ficam anos atrás, e a atualização vira um projeto (aula 6.9).

**Exercício:** adicione ao pipeline do projeto integrador Spotless, Error Prone, verificação de vulnerabilidades em dependências com Trivy (a action fixada por hash do commit) e gitleaks. Configure o Renovate para abrir pull requests de atualização agrupados por semana.

- [ ] Automatizo formatação e análise estática
- [ ] Configuro quality gates para código novo
- [ ] Automatizo atualização de dependências e verificação de vulnerabilidades
- [ ] Sei complementar a análise com SAST e mutation testing, e por que fixar por hash as actions das ferramentas de segurança
- [ ] Sei por que atualizações automáticas de dependências dependem de uma boa suíte de testes

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-30 — Quality and security checks in the pipeline](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-30-quality-and-security-checks-in-the-pipeline.md)

**Versões verificadas em nov/2026:** Trivy 0.76, trivy-action 0.36 (versões anteriores a 0.35.0 estão listadas como afetadas pelo CVE-2026-33634), Spotless Maven plugin 3.12.

---

[← 18.3 Anatomia de um pipeline](03-anatomia-de-um-pipeline.md) · [← Índice](README.md) · [18.5 Deploy versus release e feature flags →](05-deploy-versus-release-e-feature-flags.md)

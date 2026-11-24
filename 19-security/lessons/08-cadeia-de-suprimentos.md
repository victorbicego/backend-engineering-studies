# 19.8 Cadeia de suprimentos

A maior parte do código que roda num serviço Java vem de dependências (frequentemente mais de 90%). Cada uma é um ponto possível de vulnerabilidade ou de ataque. O risco é tão grande que, no OWASP Top 10:2025, ele ganhou categoria própria: **A03 Software Supply Chain Failures** (aula 19.2).

Esta aula trata de **avaliar e priorizar** esse risco. **Como o pipeline faz** as verificações (SCA, SBOM, assinatura de imagens, proveniência) está nas aulas 18.4 e 18.10; aqui vai o resumo, para dar contexto. As proteções:

- **Análise de composição (SCA):** Dependabot, Renovate, OWASP Dependency-Check, Trivy ou Snyk comparam as suas dependências (inclusive as transitivas) com bases de vulnerabilidades conhecidas. Quebre o build em vulnerabilidades críticas que tenham correção disponível.
- **Atualização frequente:** atualizar pouco e sempre (com pull requests automáticos e uma boa suíte de testes) é muito mais fácil e seguro do que atualizar tudo de uma vez quando surge uma emergência como o Log4Shell.
- **SBOM:** com a lista de componentes de cada artefato (aula 18.10), responder "estamos afetados por esta vulnerabilidade nova?" leva minutos em vez de dias.
- **Escolha criteriosa de dependências:** antes de adicionar uma biblioteca, veja se ela é mantida, quem mantém, quantas dependências traz junto, e se o problema não se resolve com o que já existe. Cuidado com nomes parecidos com bibliotecas populares (typosquatting).
- **Repositório interno:** um proxy (Nexus, Artifactory, CodeArtifact) que cacheia e pode bloquear pacotes.
- **Dependency confusion:** se a empresa publica bibliotecas internas (`com.empresa:cobranca-commons`) num repositório privado, e o build também consulta o Maven Central, um atacante pode publicar no Central um pacote com o mesmo nome e uma versão maior. Defenda-se com um único repositório de entrada (o proxy acima) que resolve os grupos internos **só** do repositório privado, e reservando o seu `groupId` no Central (que exige provar a posse do domínio).
- **Convergência de versões:** o `maven-enforcer-plugin` com a regra `dependencyConvergence` falha o build quando duas dependências trazem versões diferentes da mesma biblioteca transitiva, o que evita surpresas (e versões vulneráveis "escondidas" atrás de uma mais nova).

Nem toda vulnerabilidade reportada é explorável no seu contexto: uma falha num recurso da biblioteca que você não usa tem prioridade menor. Avalie, documente a decisão, e corrija dentro de prazos definidos por severidade.

## Priorizar além do CVSS

Um scanner num projeto real reporta dezenas de vulnerabilidades, e o CVSS sozinho (a nota de 0 a 10) diz quão grave a falha **seria**, não quão provável é ela ser explorada. Três fontes ajudam a priorizar:

| Fonte | O que diz | Como usar |
|---|---|---|
| **CISA KEV** (*Known Exploited Vulnerabilities*) | a vulnerabilidade **já está sendo explorada** por atacantes reais | entrou no KEV: corrija primeiro, independentemente da nota |
| **EPSS** (*Exploit Prediction Scoring System*) | a probabilidade de a vulnerabilidade ser explorada nos próximos 30 dias | ordene as que não estão no KEV pelo EPSS, combinado com o CVSS |
| **VEX** (*Vulnerability Exploitability eXchange*) | uma declaração, do fornecedor ou sua, de que o produto **não é afetado** (e por quê) | registre as análises "não explorável" num formato que as ferramentas leem, para o scanner parar de reportar a mesma falha |

O Trivy e outras ferramentas já mostram o EPSS e aceitam arquivos VEX.

**Como avaliar se é explorável?** Pergunte: o código vulnerável é usado pela aplicação (a classe ou o recurso afetado é chamado)? O dado que dispara a falha pode vir de um atacante (entrada externa, ou só configuração interna)? Que proteções já existem na frente (WAF, autenticação, rede)? Ferramentas mais novas fazem parte dessa análise automaticamente (análise de alcançabilidade). Registre a decisão, com data e responsável (de preferência num documento VEX), para que ela seja revista se o uso mudar.

**Dependências transitivas são a maior parte do problema.** O seu `pom.xml` lista dezenas de dependências, mas o projeto carrega centenas. Use `mvn dependency:tree` para descobrir quem trouxe a biblioteca vulnerável, e prefira atualizar a dependência direta a forçar a versão da transitiva (que pode quebrar a compatibilidade).

**Exercício:** rode o Trivy no projeto integrador e analise cada vulnerabilidade encontrada: está no KEV? qual o EPSS? é explorável no seu uso? qual a correção? Registre as não exploráveis num arquivo VEX e confirme que o Trivy passa a ignorá-las. Por fim, ligue a regra `dependencyConvergence` do `maven-enforcer-plugin` e resolva o que ela apontar.

- [ ] Meu pipeline verifica vulnerabilidades em dependências
- [ ] Sei avaliar se uma vulnerabilidade é explorável no meu contexto
- [ ] Sei usar um SBOM para responder a uma nova vulnerabilidade
- [ ] Sei investigar de onde vem uma dependência transitiva vulnerável
- [ ] Sei priorizar vulnerabilidades com KEV e EPSS, além do CVSS, e registrar análises com VEX
- [ ] Sei o que é dependency confusion e como o repositório interno a evita

**Versões verificadas em nov/2026:** OWASP Top 10:2025 (A03), Trivy 0.6x, EPSS v4, CISA KEV, Maven Enforcer Plugin 3

---

[← 19.7 Criptografia](07-criptografia.md) · [← Índice](README.md) · [19.9 Threat modeling →](09-threat-modeling.md)

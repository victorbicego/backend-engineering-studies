# 19.8 Cadeia de suprimentos

A maior parte do código que roda num serviço Java vem de dependências (frequentemente mais de 90%). Cada uma é um ponto possível de vulnerabilidade ou de ataque. As proteções:

- **Análise de composição (SCA):** Dependabot, Renovate, OWASP Dependency-Check, Trivy ou Snyk comparam as suas dependências (inclusive as transitivas) com bases de vulnerabilidades conhecidas. Quebre o build em vulnerabilidades críticas que tenham correção disponível.
- **Atualização frequente:** atualizar pouco e sempre (com pull requests automáticos e uma boa suíte de testes) é muito mais fácil e seguro do que atualizar tudo de uma vez quando surge uma emergência como o Log4Shell.
- **SBOM:** com a lista de componentes de cada artefato (tópico 18), responder "estamos afetados por esta vulnerabilidade nova?" leva minutos em vez de dias.
- **Escolha criteriosa de dependências:** antes de adicionar uma biblioteca, veja se ela é mantida, quem mantém, quantas dependências traz junto, e se o problema não se resolve com o que já existe. Cuidado com nomes parecidos com bibliotecas populares (typosquatting).
- **Repositório interno:** um proxy (Nexus, Artifactory, CodeArtifact) que cacheia e pode bloquear pacotes.

Nem toda vulnerabilidade reportada é explorável no seu contexto: uma falha num recurso da biblioteca que você não usa tem prioridade menor. Avalie, documente a decisão, e corrija dentro de prazos definidos por severidade.

**Como avaliar se é explorável?** Pergunte: o código vulnerável é usado pela aplicação (a classe ou o recurso afetado é chamado)? O dado que dispara a falha pode vir de um atacante (entrada externa, ou só configuração interna)? Que proteções já existem na frente (WAF, autenticação, rede)? Ferramentas mais novas fazem parte dessa análise automaticamente (análise de alcançabilidade). Registre a decisão, com data e responsável, para que ela seja revista se o uso mudar.

**Dependências transitivas são a maior parte do problema.** O seu `pom.xml` lista dezenas de dependências, mas o projeto carrega centenas. Use `mvn dependency:tree` para descobrir quem trouxe a biblioteca vulnerável, e prefira atualizar a dependência direta a forçar a versão da transitiva (que pode quebrar a compatibilidade).

**Exercício:** rode o Trivy no projeto integrador e analise cada vulnerabilidade encontrada: é explorável no seu uso? qual a correção? Configure o pipeline para quebrar em vulnerabilidades críticas com correção disponível, e o Renovate para manter as dependências atualizadas.

- [ ] Meu pipeline verifica vulnerabilidades em dependências
- [ ] Sei avaliar se uma vulnerabilidade é explorável no meu contexto
- [ ] Sei usar um SBOM para responder a uma nova vulnerabilidade
- [ ] Sei investigar de onde vem uma dependência transitiva vulnerável

---

[← 19.7 Criptografia](07-criptografia.md) · [← Índice](README.md) · [19.9 Threat modeling →](09-threat-modeling.md)

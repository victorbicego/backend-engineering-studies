# 18.8 Ambientes

Cada ambiente a mais custa dinheiro, manutenção, tempo de espera no pipeline e, muitas vezes, uma falsa sensação de segurança. Muitas empresas funcionam bem com:

1. **Desenvolvimento local** completo, com Testcontainers e o suporte a Docker Compose do Spring Boot.
2. **Staging**, parecido com produção.
3. **Produção**, com canary e feature flags.

**Ambientes efêmeros** por pull request, criados e destruídos automaticamente (com namespaces no Kubernetes e IaC), permitem testar uma mudança isolada e mostrá-la ao product manager antes do merge, sem disputar um ambiente compartilhado.

**Por que não mais ambientes (dev, QA, homologação, pré-produção)?** Cada um vira uma fila: a mudança espera a vez em cada ambiente, os ambientes divergem entre si e da produção, e ninguém sabe ao certo o que está em cada um. O tempo do commit à produção (aula 18.9) cresce, e as mudanças passam a sair em lotes maiores, o que aumenta o risco. Menos ambientes, com mais automação e validação em produção controlada, costumam dar mais segurança, não menos.

O que torna o staging realmente útil: a mesma infraestrutura de produção, criada pelo mesmo código de IaC (tópico 16); dados realistas, mas **anonimizados ou sintéticos** (nunca dados pessoais reais de produção; dado apenas mascarado ou pseudonimizado ainda é dado pessoal pelo GDPR, aula 19.10); as mesmas versões de banco, Kafka e dependências; e testes de fumaça automáticos após cada deploy.

Mesmo assim, staging nunca é igual a produção: o volume, a variedade dos dados e o comportamento real dos usuários e dos parceiros são diferentes. Por isso, a validação final acontece em produção, de forma controlada: canary, feature flags, testes de fumaça pós-deploy e boa observabilidade.

**Ambientes em empresas reguladas.** Em fintech e em outros setores regulados (na Europa, por exemplo, DORA, o regulamento de resiliência operacional digital, além de PCI DSS e ISO 27001, e as regras do supervisor financeiro de cada país), costuma haver exigência de separação de funções (quem escreve o código não aprova sozinho o deploy em produção), aprovação de quatro olhos e trilha de auditoria de toda mudança. Isso pode justificar um ambiente ou um gate a mais. A solução madura não é negar o requisito, e sim **automatizar a evidência**: o pull request aprovado, o pipeline e o registro do deploy já são a trilha de auditoria, e um *environment* de produção com aprovação obrigatória faz o papel do segundo par de olhos sem uma fila manual. "Menos ambientes" é um ponto de partida, não um dogma: cada ambiente ou gate precisa ter um motivo explícito.

**Exercício:** crie no projeto integrador ambientes efêmeros por pull request (um namespace por PR, com o banco em container e dados de teste), destruídos automaticamente quando o PR é fechado.

- [ ] Sei definir quantos ambientes são necessários
- [ ] Sei quando ambientes efêmeros valem a pena
- [ ] Sei o que torna staging útil e suas limitações
- [ ] Sei por que ambientes demais aumentam o risco em vez de reduzir
- [ ] Sei como atender exigências de auditoria e separação de funções automatizando a evidência

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-34 — Ephemeral environments per pull request](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-34-ephemeral-environments-per-pull-request.md)

---

[← 18.7 Rollback e compatibilidade](07-rollback-e-compatibilidade.md) · [← Índice](README.md) · [18.9 Métricas DORA →](09-metricas-dora.md)

# Fase 3 — Infraestrutura e operação

Esta fase cobre tudo o que acontece entre o merge e o serviço rodando saudável em produção.

## 14. Containers e Kubernetes

O objetivo é colocar serviços Java no Kubernetes de forma estável e diagnosticar sozinho quando algo dá errado no cluster.

**Conceitos, na ordem de estudo**

1. **Containers por dentro:** o que é um container (namespaces e cgroups), imagem vs container, camadas e cache de build.
2. **Imagens Java boas:** multi-stage build, layered jars do Spring Boot, Buildpacks ou Jib, imagens base enxutas (distroless, Alpine e seus cuidados), rodar como usuário não-root, escanear vulnerabilidades.
3. **Objetos básicos do Kubernetes:** Pod, ReplicaSet, Deployment, Service (ClusterIP, NodePort, LoadBalancer), Ingress e Gateway API, ConfigMap, Secret, Namespace.
4. **Recursos:** requests vs limits de CPU e memória, QoS classes, por que limite de CPU causa throttling, a relação entre limite de memória e heap da JVM.
5. **Saúde:** liveness, readiness e startup probes; o que cada uma deve checar (liveness não deve depender do banco); endpoints do Actuator.
6. **Ciclo de vida:** rolling update, `maxSurge`/`maxUnavailable`, graceful shutdown (SIGTERM, `preStop`, drenagem de conexões), PodDisruptionBudget.
7. **Escala:** HorizontalPodAutoscaler por CPU e por métricas customizadas, KEDA para escalar por fila em nível conceitual.
8. **Outros workloads:** StatefulSet, Job, CronJob, DaemonSet.
9. **Empacotamento:** Helm (charts, values, templates) e Kustomize.
10. **Depuração:** `kubectl describe`, `logs`, `events`, `exec`, `port-forward`; estados como CrashLoopBackOff, ImagePullBackOff, OOMKilled, Pending.
11. **Segurança no cluster:** securityContext (sem root, sistema de arquivos somente leitura), Pod Security Standards, RBAC de menor privilégio, NetworkPolicy e políticas de admissão.

**Erros comuns**

- Liveness probe que chama o banco: o banco cai e o Kubernetes reinicia todos os pods sem motivo.
- Sem readiness probe: tráfego chega antes do warm-up da aplicação.
- `-Xmx` igual ao limite de memória do container.
- Deploys que derrubam requisições porque a aplicação não trata o SIGTERM.

**Exercícios**

- *Básico:* escreva um Dockerfile multi-stage para um serviço Spring Boot; reduza a imagem ao mínimo e compare tamanho e tempo de build com a versão ingênua.
- *Intermediário:* suba um cluster local com kind e faça o deploy de 3 serviços + PostgreSQL com Helm, cada serviço com probes, requests, limits e ConfigMap.
- *Intermediário:* provoque e resolva cada estado de erro: OOMKilled (limite pequeno), CrashLoopBackOff (configuração faltando), ImagePullBackOff (tag errada), Pending (request maior que o nó).
- *Avançado:* faça um rolling update sob carga contínua (k6) e prove zero requisições perdidas, ajustando graceful shutdown, `preStop` e readiness.
- *Avançado:* configure HPA por uma métrica customizada (requisições por segundo via Prometheus Adapter) e observe a escala sob carga.

**Perguntas de entrevista**

- Qual a diferença entre liveness e readiness probe? O que cada uma deve checar?
- Como você configura memória para uma aplicação Java num container?
- Um pod está em CrashLoopBackOff. Quais são seus passos?
- Como garantir deploys sem perder requisições?

**Recursos:** curso gratuito LFS158 da Linux Foundation, documentação oficial do Kubernetes (seção Concepts), *Kubernetes in Action* (Marko Lukša), *Kubernetes Patterns* (Ibryam e Huß).

**Entregável:** pasta `k8s/` no projeto integrador com os charts Helm e um README de troubleshooting com cada estado de erro e como resolver.

## 15. Cloud (AWS)

O objetivo é desenhar e operar sistemas na AWS escolhendo os serviços certos, com segurança, alta disponibilidade e custo sob controle. A prova Solutions Architect – Associate fecha este tópico (confirme a versão vigente do exame em aws.amazon.com/certification antes de se inscrever).

**Conceitos, na ordem de estudo**

1. **Fundamentos:** regiões, zonas de disponibilidade, modelo de responsabilidade compartilhada, conta e organização.
2. **IAM:** usuários, roles, policies (identidade e recurso), princípio do menor privilégio, roles para serviços (IRSA no EKS), avaliação de permissões. É o tópico que mais cai na prova e que mais causa incidentes.
3. **Redes (VPC):** subnets públicas e privadas, route tables, Internet Gateway, NAT Gateway, security groups vs NACLs, VPC endpoints, peering e Transit Gateway em nível conceitual.
4. **Computação:** EC2 (tipos, Auto Scaling Groups), ECS com Fargate, EKS, Lambda (cold start, limites, quando usar). Como escolher entre eles.
5. **Armazenamento:** S3 (classes, lifecycle, versionamento, consistência), EBS, EFS.
6. **Bancos gerenciados:** RDS e Aurora (Multi-AZ vs read replicas, backups, failover), DynamoDB (capacidade, GSIs, streams), ElastiCache.
7. **Integração:** SQS (standard vs FIFO, visibility timeout, DLQ), SNS (fan-out), EventBridge, Step Functions.
8. **Borda e entrega:** Route 53, CloudFront, ALB vs NLB, API Gateway.
9. **Operação e segurança:** CloudWatch, CloudTrail, KMS, Secrets Manager, WAF.
10. **Arquitetura e custos:** Well-Architected Framework (6 pilares), estratégias de disaster recovery (backup, pilot light, warm standby, multi-site), RPO e RTO, modelos de preço (on-demand, savings plans, spot).

**Erros comuns**

- Policies com `"Action": "*"` e `"Resource": "*"`.
- Banco em subnet pública.
- NAT Gateway e transferência de dados entre zonas gerando custos inesperados.
- Confundir Multi-AZ (disponibilidade) com read replica (escala de leitura).

**Exercícios**

- *Básico:* crie uma conta com alertas de custo (AWS Budgets) e MFA (contas novas, desde julho de 2025, recebem créditos de até US$ 200 por até 6 meses em vez do free tier de 12 meses; NAT Gateway, ALB e RDS Multi-AZ geram custo mesmo assim, então destrua os recursos ao fim de cada sessão); faça o deploy de uma aplicação simples em ECS Fargate atrás de um ALB.
- *Intermediário:* monte uma VPC com subnets públicas e privadas em 2 zonas; aplicação em subnets privadas, RDS Multi-AZ, acesso à internet via NAT; teste um failover do RDS e meça a indisponibilidade.
- *Intermediário:* implemente o envio de notificações do projeto integrador com SNS → SQS → Lambda, com DLQ e retries.
- *Avançado:* escreva policies IAM de menor privilégio para cada serviço do projeto e valide com o IAM Access Analyzer.
- *Avançado:* desenhe a arquitetura de disaster recovery do projeto para RPO de 5 minutos e RTO de 1 hora e estime o custo mensal no AWS Pricing Calculator.

**Perguntas de entrevista**

- Como você desenharia um serviço web altamente disponível na AWS?
- SQS ou Kafka (MSK)? Quando cada um?
- Qual a diferença entre security group e NACL?
- Como você reduziria em 30% a conta da AWS de um time?

**Recursos:** AWS Skill Builder (trilha gratuita da Solutions Architect – Associate), whitepapers do Well-Architected Framework, AWS Builders' Library, simulados da Tutorials Dojo (pagos e baratos, muito usados para a prova).

**Entregável:** o projeto integrador rodando na AWS, um diagrama da arquitetura e a certificação Solutions Architect – Associate.

## 16. Infraestrutura como código

O objetivo é que toda a infraestrutura seja reproduzível, revisada em pull request e alterada com segurança, sem cliques no console.

**Conceitos, na ordem de estudo**

1. **Por que IaC:** reprodutibilidade, revisão, histórico, ambientes idênticos, recuperação de desastres.
2. **Declarativo vs imperativo:** Terraform e CloudFormation vs scripts; o conceito de estado desejado.
3. **Terraform básico:** providers, resources, data sources, variables, outputs, locals, o ciclo `init` → `plan` → `apply`.
4. **Estado:** o que é o state file, state remoto (S3) com locking (DynamoDB ou lock nativo do S3), por que nunca editar o estado à mão, `import`, `moved` e `state mv`.
5. **Módulos:** composição, inputs e outputs bem definidos, versionamento, módulos públicos vs próprios.
6. **Ambientes:** workspaces vs diretórios separados, como evitar duplicação entre dev, staging e produção.
7. **Segurança e qualidade:** segredos fora do código, `tflint`, `checkov` ou `tfsec`, policy as code em nível conceitual.
8. **IaC no CI/CD:** `plan` comentado no pull request, `apply` só após aprovação, detecção de drift.
9. **Alternativas e GitOps:** AWS CDK, Pulumi (IaC em linguagens de programação, inclusive Java), Argo CD e Flux para o Kubernetes.

**Erros comuns**

- State local no notebook de alguém.
- Fazer mudanças pelo console e criar drift silencioso.
- Um único estado gigante para tudo, em que qualquer `plan` demora e qualquer erro afeta tudo.
- `terraform apply` sem ler o `plan`, especialmente com recursos marcados para destruição.

**Exercícios**

- *Básico:* crie com Terraform um bucket S3 com versionamento e criptografia e uma fila SQS com DLQ; use state remoto.
- *Intermediário:* recrie toda a infraestrutura AWS do tópico 15 em Terraform, organizada em módulos (rede, banco, aplicação); destrua e recrie tudo com um comando.
- *Intermediário:* faça uma mudança manual no console e detecte o drift com `terraform plan`; depois importe para o Terraform um recurso criado à mão.
- *Avançado:* monte um pipeline que roda `plan` em cada pull request, comenta o resultado, roda `checkov` e só aplica após aprovação no merge.
- *Avançado:* refatore um módulo movendo recursos de lugar com blocos `moved`, sem destruir e recriar nada.

**Perguntas de entrevista**

- Como você organiza o Terraform para vários ambientes?
- O que acontece se duas pessoas rodarem `apply` ao mesmo tempo?
- Alguém mudou um recurso direto no console. Como você descobre e resolve?
- Terraform ou CDK? Quando cada um?

**Recursos:** tutoriais oficiais do HashiCorp Developer (gratuitos), *Terraform: Up & Running* (Yevgeniy Brikman, 3ª edição), documentação do provider AWS.

**Entregável:** pasta `infra/` no projeto integrador com os módulos Terraform, o pipeline de `plan`/`apply` e um README explicando a estrutura.

## 17. Observabilidade

O objetivo é saber se o sistema está saudável do ponto de vista do usuário e, quando não está, encontrar a causa em minutos e não em horas.

**Conceitos, na ordem de estudo**

1. **Monitoramento vs observabilidade:** checar problemas conhecidos vs conseguir responder perguntas novas sobre o sistema.
2. **Logs estruturados:** JSON, níveis, campos de contexto (MDC), correlation ID e trace ID, o que nunca logar (dados pessoais, segredos), custo de volume.
3. **Métricas:** tipos (counter, gauge, histogram, summary), cardinalidade e por que ela explode custos, Micrometer, Prometheus e PromQL básico.
4. **Métodos de análise:** RED para serviços (rate, errors, duration) e USE para recursos (utilization, saturation, errors), os quatro golden signals do Google.
5. **Tracing distribuído:** spans, propagação de contexto (W3C Trace Context), amostragem, OpenTelemetry (SDK, agente Java, Collector), Jaeger ou Grafana Tempo.
6. **Correlação:** ir de um alerta para a métrica, para o trace e para os logs da mesma requisição (exemplars).
7. **SLI, SLO e error budget:** escolher indicadores do ponto de vista do usuário, definir metas, usar o error budget para decidir entre velocidade e estabilidade.
8. **Alertas:** alertar sobre sintomas e não causas, alertas de burn rate, evitar fadiga de alertas, runbooks ligados a cada alerta.
9. **Incidentes:** papéis (incident commander), comunicação, postmortem sem culpados, ações de acompanhamento.
10. **Profiling contínuo:** Pyroscope ou JFR contínuo em nível conceitual.

**Erros comuns**

- Logs como texto livre, impossíveis de pesquisar.
- Métricas com ID de usuário ou de requisição como label (cardinalidade infinita).
- Alertar sobre CPU alta em vez de latência ou erro para o usuário.
- Olhar média de latência em vez de percentis.

**Exercícios**

- *Básico:* configure logs JSON com trace ID num serviço Spring e monte uma stack local com Grafana, Prometheus, Loki e Tempo (o projeto `grafana/docker-otel-lgtm` faz isso com um container).
- *Intermediário:* instrumente os 3 serviços do projeto integrador com o agente OpenTelemetry e encontre num trace a chamada mais lenta de um fluxo de pagamento que passa pelo Kafka.
- *Intermediário:* monte um dashboard RED por serviço e um dashboard USE para a JVM (heap, GC, threads, pool de conexões).
- *Avançado:* defina 3 SLOs para o serviço de pagamentos, implemente alertas de burn rate em múltiplas janelas e simule uma degradação para ver os alertas disparando.
- *Avançado:* injete uma falha (query lenta ou dependência fora), investigue usando só a stack de observabilidade e escreva o postmortem completo.

**Perguntas de entrevista**

- Como você define o SLO de um serviço?
- Usuários reclamam de lentidão, mas os dashboards estão verdes. O que pode estar acontecendo?
- Qual a diferença entre logs, métricas e traces, e quando usar cada um?
- Como você reduz a fadiga de alertas de um time?

**Recursos:** livro *Site Reliability Engineering* e *The Site Reliability Workbook* do Google (gratuitos online, capítulos de SLO e alertas), *Observability Engineering* (Majors, Fong-Jones, Miranda), documentação do OpenTelemetry Java.

**Entregável:** pasta `17-observability/` com a stack local, dashboards exportados, regras de alerta, SLOs documentados e o postmortem.

## 18. CI/CD e estratégias de entrega

O objetivo é entregar mudanças pequenas, várias vezes por dia se preciso, com risco baixo e rollback rápido.

**Conceitos, na ordem de estudo**

1. **Integração contínua:** build e testes em cada push, feedback em menos de 10 minutos, build quebrado como prioridade do time.
2. **Estratégias de branch:** trunk-based development vs GitFlow, branches de vida curta, por que branches longas geram integrações dolorosas.
3. **Pipeline:** etapas (compilar, testar, analisar, empacotar, publicar, implantar), cache de dependências, paralelismo, artefatos imutáveis (build uma vez, implantar em vários ambientes).
4. **Qualidade no pipeline:** análise estática (SonarQube, Error Prone, SpotBugs), cobertura com bom senso, verificação de dependências, testes de contrato.
5. **Deploy vs release:** separar a entrega do código da ativação para o usuário; feature flags (tipos, ciclo de vida, limpeza de flags antigas).
6. **Estratégias de deploy:** recreate, rolling, blue-green, canary, shadow traffic; quando cada uma faz sentido.
7. **Rollback e roll forward:** rollback automático por métricas, compatibilidade de banco entre versões (por que migrações precisam ser retrocompatíveis).
8. **Ambientes:** quantos ambientes são realmente necessários, ambientes efêmeros por pull request.
9. **Métricas DORA:** as 5 métricas do relatório DORA (desde 2024): frequência de deploy, lead time de mudanças, taxa de falha de mudanças, tempo de recuperação de deploy com falha (antes "MTTR") e taxa de retrabalho de deploys (*deployment rework rate*); como medir e melhorar. (DORA aqui é o programa de pesquisa, não o regulamento europeu do tópico 32.)
10. **Supply chain:** assinatura de imagens, SBOM, builds reproduzíveis em nível conceitual.

**Erros comuns**

- Pipeline de 40 minutos que todos tentam evitar rodar.
- Gerar um artefato diferente para cada ambiente.
- Feature flags que nunca são removidas e viram dívida técnica.
- Migração de banco que quebra a versão anterior da aplicação, impedindo rollback.

**Exercícios**

- *Básico:* monte um pipeline no GitHub Actions para o projeto integrador: build, testes unitários e de integração com Testcontainers, cache do Maven ou Gradle.
- *Intermediário:* adicione análise estática, verificação de dependências, build e publicação de imagem com tag pelo hash do commit e deploy automático no cluster de staging.
- *Intermediário:* implemente feature flags (OpenFeature com um provedor simples, ou Unleash) e libere uma funcionalidade para 10% dos usuários, depois 50% e depois 100%.
- *Avançado:* configure deploy canary com Argo Rollouts ou Flagger que promove ou reverte automaticamente com base na taxa de erro no Prometheus; quebre a versão nova de propósito e veja o rollback.
- *Avançado:* meça as 5 métricas DORA do seu time real (mesmo que aproximadamente) e escreva uma proposta de melhoria com a métrica mais fraca.

**Perguntas de entrevista**

- Como você faria deploys sem downtime de uma aplicação com banco de dados?
- Qual a diferença entre deploy e release?
- Blue-green ou canary: como você escolhe?
- O pipeline do time demora 45 minutos. O que você faz?

**Recursos:** *Accelerate* (Forsgren, Humble, Kim) — a pesquisa por trás das métricas DORA; *Continuous Delivery* (Humble e Farley); documentação do GitHub Actions e do Argo Rollouts; artigos de Martin Fowler sobre feature toggles.

**Entregável:** o pipeline completo do projeto integrador em `.github/workflows/` e um README explicando cada etapa e a estratégia de deploy.

## 19. Segurança

O objetivo é projetar sistemas seguros desde o início e identificar riscos em revisões de design e de código, especialmente com dados pessoais e financeiros.

**Conceitos, na ordem de estudo**

1. **Princípios:** menor privilégio, defesa em profundidade, falhar fechado, superfície de ataque mínima, não confiar em nada que vem do cliente.
2. **OWASP Top 10 e API Security Top 10:** injeção, controle de acesso quebrado (especialmente BOLA/IDOR em APIs), falhas de autenticação, configuração insegura, SSRF, componentes vulneráveis.
3. **Autenticação e autorização:** OAuth2 (authorization code com PKCE, client credentials), OpenID Connect, escopos vs permissões de negócio, RBAC vs ABAC.
4. **Tokens:** JWT (estrutura, assinatura, validação de `iss`, `aud`, `exp`), por que JWT não deve carregar segredos, revogação, tokens opacos vs JWT.
5. **Comunicação entre serviços:** client credentials, mTLS, service mesh em nível conceitual.
6. **Segredos:** nunca no código ou na imagem, Vault, AWS Secrets Manager, rotação, varredura de segredos no Git.
7. **Criptografia:** em trânsito (TLS) e em repouso, hashing de senhas (bcrypt, Argon2), criptografia de campos sensíveis, gestão de chaves (KMS).
8. **Cadeia de suprimentos:** dependências vulneráveis, SCA (Dependabot, Trivy, OWASP Dependency-Check), SBOM.
9. **Threat modeling:** STRIDE, diagramas de fluxo de dados, priorização de riscos.
10. **Privacidade e regulação:** GDPR (base legal, minimização, direito ao esquecimento, logs com dados pessoais), auditoria e trilhas de acesso.

**Erros comuns**

- Verificar só se o usuário está autenticado, e não se o recurso pertence a ele (IDOR: `GET /faturas/123` de outro cliente).
- Aceitar JWT sem validar assinatura ou audiência.
- Logar CPF, IBAN, e-mails ou tokens.
- Segredos em variáveis de ambiente visíveis em logs ou em `application.yml` versionado.

**Exercícios**

- *Básico:* resolva os 20 primeiros desafios do OWASP Juice Shop e anote, para cada um, como o Spring preveniria.
- *Intermediário:* suba o Keycloak, configure login com OIDC (authorization code + PKCE) numa aplicação e proteja a API com Spring Security resource server, com permissões por escopo e por dono do recurso.
- *Intermediário:* escreva testes automatizados que tentam acessar faturas de outro cliente em todos os endpoints do projeto integrador.
- *Avançado:* faça o threat model STRIDE do fluxo de pagamento do projeto integrador, com diagrama de fluxo de dados e lista priorizada de riscos e mitigações.
- *Avançado:* adicione ao pipeline varredura de segredos (gitleaks), de dependências (Trivy) e de imagem, quebrando o build em vulnerabilidades críticas; mova os segredos para o Secrets Manager.

**Perguntas de entrevista**

- Explique o fluxo authorization code com PKCE.
- Como você protegeria uma API contra acesso a recursos de outros usuários?
- Onde e como você guarda segredos de um serviço no Kubernetes?
- Quais cuidados de GDPR um serviço que guarda dados de devedores precisa ter?

**Recursos:** OWASP Top 10 e OWASP Cheat Sheet Series (gratuitos), *OAuth 2 in Action* (Richer e Sanso), documentação do Spring Security, *Threat Modeling: Designing for Security* (Adam Shostack).

**Entregável:** pasta `19-security/` com o threat model, os testes de controle de acesso e a configuração de Keycloak do projeto integrador.

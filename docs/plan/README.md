# Plano de carreira: de Software Engineer a Sênior, Staff e Arquiteto

## Como usar este plano

São 6 fases, 32 tópicos e **322 aulas** (273 nas fases 1 a 5 e 49 na fase 6), uma por arquivo, em `NN-tópico/lessons/` (cada tópico tem um `lessons/README.md` com o índice das aulas). As fases 1 a 5 formam o núcleo do plano: as fases 1 e 2 te levam a sênior; as fases 3 e 4 abrem caminho para staff e arquiteto; a fase 5 é o que faz a promoção acontecer de fato. A fase 6 reúne aprofundamentos que diferenciam você no mercado (algoritmos para entrevistas, IA, multi-tenancy e sistemas financeiros), cada um estudado no seu momento ideal.

O cronograma original previa cerca de 13 meses para as fases 1 a 5, com 5 a 7 horas de estudo por semana. A seção [Cronograma e checklist](#cronograma-e-checklist) mostra as contas com o número real de aulas; elas não fecham com essa estimativa, e a decisão sobre o que fazer com isso (estender o prazo, reduzir escopo ou marcar exercícios como opcionais) está em aberto.

**Material complementar (áudio):** alguns tópicos têm ao lado das aulas um roteiro de podcast (`*-roteiro-podcast.md`, hoje só no tópico 1, para as aulas 1.1 e 1.2) para ouvir ou gerar em áudio. Ele repete o conteúdo da aula em formato de conversa, **não é uma aula** e não entra na contagem de 322.

### O que muda em cada nível

| Nível | Escopo | O que se espera de você | Pergunta típica de entrevista |
| --- | --- | --- | --- |
| Pleno | Uma tarefa ou feature | Entregar código correto com pouca ajuda | "Implemente este endpoint" |
| Sênior | Um serviço ou um time | Desenhar soluções, antecipar problemas de produção, revisar e orientar outros | "Como você desenharia este serviço e o que pode dar errado?" |
| Staff | Vários times ou um domínio inteiro | Resolver problemas que nenhum time resolve sozinho, definir direção técnica, escrever RFCs | "Conte de uma decisão técnica que mudou a direção de vários times" |
| Arquiteto | A empresa ou uma área de negócio | Alinhar tecnologia com o negócio, padronizar, gerenciar trade-offs de longo prazo | "Como você migraria este monólito sem parar o negócio?" |

A diferença entre os níveis não é saber mais frameworks, e sim **escopo e julgamento**: entender trade-offs, prever falhas e explicar decisões.

### Como estudar cada tópico

Cada tópico das fases 1 a 5 tem quatro partes neste documento: **o que aprender**, **exercícios**, **onde é usado** e **sinal de domínio**. O sinal de domínio é o seu critério para avançar: se você consegue fazer o que ele descreve, siga para o próximo tópico. Os tópicos 29 a 32 (fase 6) têm formato próprio, com conceitos, erros comuns e entregável (veja a fase 6).

1. Estude a teoria do tópico (as aulas em `NN-tópico/lessons/`, mais artigo, vídeo ou capítulo de livro).
2. Faça os exercícios no seu repositório de estudos, na pasta do tópico.
3. Escreva um README curto: o que é, quando usar, quando não usar.
4. Procure onde o tópico aparece no seu trabalho atual e aplique ou sugira algo em até uma semana.
5. Incorpore o tópico ao projeto integrador (seção no fim do documento).

**Onde fica o código.** Cada tópico tem uma pasta `NN-nome-do-tópico/` (por exemplo `01-modern-java/`), e o pacote Java é `dev.backendstudies.<tópico>`. O README raiz marca o tipo de cada tópico: módulo Maven neste repositório (hoje só `01-modern-java` e `29-algorithms`; os demais tópicos de código ganham o módulo quando forem estudados), código no projeto integrador (o repositório `debt-collection-platform`, com notas e experimentos pequenos na pasta do tópico) ou só notas. Quando um entregável abaixo cita uma pasta, ela é a pasta do tópico.

O detalhamento de cada tópico, com conceitos em ordem, erros comuns, exercícios por nível, perguntas de entrevista e recursos, está nos arquivos por fase:

- [Fase 1 — Fundamentos de engenharia sênior](fase-1-fundamentos.md)
- [Fase 2 — Sistemas distribuídos](fase-2-sistemas-distribuidos.md)
- [Fase 3 — Infraestrutura e operação](fase-3-infra-e-operacao.md)
- [Fase 4 — Arquitetura](fase-4-arquitetura.md)
- [Fase 5 — Habilidades de Staff e a promoção](fase-5-staff-e-promocao.md)
- [Fase 6 — Aprofundamentos e mercado](fase-6-aprofundamentos-e-mercado.md)

## Fase 1 — Fundamentos de engenharia sênior (meses 1 a 4)

O objetivo é dominar a fundo as ferramentas que você já usa. Um sênior não só usa Java e Spring: ele sabe o que acontece por baixo e por que algo ficou lento ou quebrou.

### 1. Java moderno

- **O que aprender:** records, sealed classes, pattern matching (switch e instanceof), text blocks, `var`, Streams avançado (collectors customizados, `flatMap`, `teeing`), `Optional` bem usado, sequenced collections, versões e LTS (o que mudou do 17 ao 25), generics na prática (PECS, type erasure). Módulos (JPMS) não têm aula própria.
- **Foco:** saber quando cada recurso melhora o design. Por exemplo, sealed classes + pattern matching para modelar estados de domínio sem `if/else` espalhado.
- **Exercícios:**
  - Modele os estados de um processo de cobrança (aberto, em negociação, pago, cancelado) com sealed interfaces e records, tratando cada estado com switch exaustivo.
  - Reescreva uma classe antiga do seu código usando records e pattern matching e compare as versões.
  - Crie um collector customizado que agrupa e soma valores em uma única passada.
- **Onde é usado:** DTOs, eventos de domínio, máquinas de estado, código de regras de negócio.
- **Sinal de domínio:** você explica por que sealed classes tornam o código mais seguro que uma hierarquia aberta.

### 2. JVM por dentro e performance

- **O que aprender:** modelo de memória (heap, stack, metaspace), garbage collectors (G1, ZGC, Parallel) e quando usar cada um, JIT e warm-up, class loading, flags importantes (`-Xmx`, `-XX:MaxRAMPercentage`), JVM em containers.
- **Foco:** diagnosticar problemas reais: memory leak, pausas longas de GC, CPU alta, threads travadas.
- **Exercícios:**
  - Crie um memory leak proposital (cache sem limite), gere um heap dump e encontre a causa com Eclipse MAT ou VisualVM.
  - Rode a mesma aplicação com G1 e ZGC sob carga e compare pausas e throughput com GC logs.
  - Use Java Flight Recorder + JDK Mission Control para achar um método lento.
  - Escreva microbenchmarks com JMH e entenda por que benchmarks ingênuos mentem.
- **Onde é usado:** incidentes de produção, tuning de serviços, dimensionamento de pods no Kubernetes.
- **Sinal de domínio:** dado um serviço lento ou com OutOfMemoryError, você sabe quais ferramentas usar e em que ordem.

### 3. Concorrência

- **O que aprender:** Java Memory Model (happens-before, `volatile`), `synchronized` vs `Lock`, `ExecutorService`, `CompletableFuture`, coleções concorrentes, atomics, virtual threads, structured concurrency (ainda em **preview** no Java 25: exige `--enable-preview`) e scoped values, deadlocks e race conditions.
- **Foco:** saber quando virtual threads ajudam (I/O) e quando não (CPU, código com `synchronized` que prende a thread).
- **Exercícios:**
  - Implemente um rate limiter thread-safe e teste com centenas de threads.
  - Reproduza uma race condition, depois corrija de três formas: `synchronized`, `AtomicLong` e `Lock`.
  - Chame 3 APIs em paralelo com `CompletableFuture` e depois com virtual threads + structured concurrency (`StructuredTaskScope`, preview: ative com `--enable-preview`); compare legibilidade e tratamento de erros.
  - Provoque um deadlock e diagnostique com thread dump (`jstack`).
- **Onde é usado:** processamento em lote, integrações paralelas, jobs, servidores de alta carga.
- **Sinal de domínio:** você consegue explicar por que um código "às vezes" dá resultado errado.

### 4. Design de código e padrões

- **O que aprender:** SOLID, padrões GoF mais usados (Strategy, Factory, Builder, Decorator, Adapter, Observer, Template Method), composição vs herança, coesão e acoplamento, refatoração, code smells.
- **Foco:** reconhecer quando um padrão resolve um problema real e quando é complexidade desnecessária.
- **Exercícios:**
  - Refatore um serviço grande ("God class") do seu código em classes menores, com testes protegendo o comportamento.
  - Implemente regras de cálculo (juros, multas, descontos) com Strategy e compare com uma versão cheia de `if`.
  - Faça o kata "Gilded Rose" de refatoração.
- **Onde é usado:** todo code review; é o que mais aparece no dia a dia de um sênior.
- **Sinal de domínio:** nos code reviews, você sugere mudanças de design com argumento, não só correções de estilo.

### 5. Testes e qualidade

- **O que aprender:** pirâmide de testes, testes unitários bem escritos (JUnit 6, AssertJ, Mockito sem exagero), Testcontainers, testes de contrato (Spring Cloud Contract ou Pact), mutation testing (PIT), testes de arquitetura (ArchUnit), TDD.
- **Foco:** testes que dão confiança para refatorar, não testes que só aumentam cobertura.
- **Exercícios:**
  - Substitua um banco H2 dos testes por Testcontainers com o banco real.
  - Rode PIT num módulo e veja quantos testes "passam sem testar nada".
  - Escreva regras ArchUnit que impedem o domínio de depender da infraestrutura.
  - Desenvolva uma feature pequena 100% em TDD.
- **Onde é usado:** pipelines de CI, migrações grandes, refatorações seguras.
- **Sinal de domínio:** você consegue definir a estratégia de testes de um serviço novo e justificar.

### 6. Spring a fundo

- **O que aprender:** IoC e ciclo de vida dos beans, proxies e AOP (por que `@Transactional` não funciona em chamada interna), auto-configuration do Spring Boot, propagação e isolamento de transações, Spring Security (filtros, OAuth2 resource server), Spring Data JPA e o problema N+1, Actuator, novidades do Spring Boot 3 e 4, GraalVM native image (conceitual).
- **Foco:** entender a "mágica": o que o Spring faz na inicialização e por que algo se comporta de forma inesperada.
- **Exercícios:**
  - Crie seu próprio starter de Spring Boot com auto-configuration condicional.
  - Demonstre em testes os casos em que `@Transactional` é ignorado e corrija cada um.
  - Encontre e corrija um problema N+1 usando logs de SQL e `@EntityGraph` ou fetch join.
  - Proteja uma API com OAuth2/JWT usando Spring Security resource server.
- **Onde é usado:** praticamente todo serviço Java em empresas na Alemanha.
- **Sinal de domínio:** você depura um problema do Spring lendo o código-fonte do framework.

### 7. Bancos de dados relacionais a fundo

- **O que aprender:** índices (B-tree, compostos, cobertura), como ler `EXPLAIN ANALYZE`, níveis de isolamento e anomalias, locks otimistas e pessimistas, MVCC no PostgreSQL, connection pool (HikariCP), migrações sem downtime (Flyway/Liquibase, padrão expand-contract), particionamento.
- **Foco:** performance de queries e consistência em concorrência. É a origem de boa parte dos incidentes de produção.
- **Exercícios:**
  - Gere uma tabela com 10 milhões de linhas e otimize 5 queries lentas usando `EXPLAIN ANALYZE`.
  - Simule dois usuários atualizando o mesmo registro e resolva com `@Version` (lock otimista) e com `SELECT FOR UPDATE`.
  - Renomeie uma coluna em produção sem downtime usando expand-contract.
  - Reproduza as anomalias de isolamento que o PostgreSQL permite (non-repeatable read, phantom, lost update, write skew) e mostre que dirty read não acontece, nem com `READ UNCOMMITTED` (no PostgreSQL ele se comporta como `READ COMMITTED`).
- **Onde é usado:** qualquer sistema financeiro ou transacional, como cobranças e pagamentos.
- **Sinal de domínio:** você olha um plano de execução e sabe qual índice falta.

## Fase 2 — Sistemas distribuídos (meses 4 a 7)

Esta é a fase que mais separa pleno de sênior. Quase todo sistema moderno é distribuído, e quase todo problema difícil vem de rede, concorrência entre serviços e falhas parciais.

### 8. Design de APIs e integração

- **O que aprender:** REST bem feito (recursos, status codes, paginação, filtros), versionamento, idempotência (idempotency keys), OpenAPI e design contract-first, gRPC e quando preferir a REST, GraphQL em nível conceitual, webhooks, compatibilidade retroativa.
- **Foco:** APIs que outros times conseguem usar sem te perguntar nada e que evoluem sem quebrar clientes.
- **Exercícios:**
  - Desenhe a API de um serviço de pagamentos com OpenAPI antes de escrever código (contract-first).
  - Implemente idempotency keys num endpoint de criação de pagamento e prove com teste que um retry não cobra duas vezes.
  - Implemente o mesmo serviço em REST e gRPC e compare latência e tamanho de payload.
  - Faça uma mudança incompatível em uma API e planeje a migração dos clientes (versão nova, depreciação, prazo).
- **Onde é usado:** integrações entre times, APIs públicas, parceiros externos, sistemas de pagamento.
- **Sinal de domínio:** você revisa o design de API de outro time e aponta problemas de evolução e idempotência.

### 9. Mensageria e arquitetura orientada a eventos

- **O que aprender:** filas vs streams (RabbitMQ vs Kafka), Kafka a fundo (partições, consumer groups, offsets, ordenação, retenção), semânticas at-most-once, at-least-once e exactly-once, padrão Outbox, consumidores idempotentes, dead letter queues, Saga (orquestração vs coreografia), event sourcing e CQRS.
- **Foco:** garantir que eventos não se percam nem sejam processados em duplicidade, e manter consistência entre serviços sem transação distribuída.
- **Exercícios:**
  - Rode Kafka com Docker e crie produtor e consumidor com Spring Kafka; teste o que acontece ao derrubar o consumidor no meio do processamento.
  - Implemente o padrão Outbox: salvar no banco e publicar o evento de forma confiável.
  - Faça um consumidor idempotente usando uma tabela de eventos processados.
  - Implemente uma Saga de três passos (criar pedido, reservar, cobrar) com compensação quando um passo falha.
  - Configure retry com backoff e dead letter topic.
- **Onde é usado:** integração entre microsserviços, processamento assíncrono, notificações, auditoria, pipelines de dados.
- **Sinal de domínio:** você explica onde uma mensagem pode ser perdida ou duplicada em um fluxo e como impedir.

### 10. Fundamentos de sistemas distribuídos

- **O que aprender:** falácias da computação distribuída, teorema CAP e PACELC, modelos de consistência (forte, eventual, read-your-writes), replicação (líder-seguidor, multi-líder, sem líder), quorum, relógios e ordenação (por que não confiar em timestamps), consenso (Raft) em nível conceitual, eleição de líder, locks distribuídos e seus perigos.
- **Foco:** raciocinar sobre o que acontece quando a rede falha ou um nó fica lento, que é o caso normal e não a exceção.
- **Exercícios:**
  - Leia o livro *Designing Data-Intensive Applications* (Martin Kleppmann), capítulos sobre replicação, sharding, transações, os problemas de sistemas distribuídos e consistência e consenso (capítulos 5 a 9 da 1ª edição; 6 a 10 da 2ª edição, O'Reilly, 2026), e resuma cada um no seu repositório. É o livro mais importante deste plano.
  - Implemente um lock distribuído com Redis e depois descubra em que cenários ele falha.
  - Use Toxiproxy para simular latência e perda de rede entre dois serviços e observe o comportamento.
  - Para quem quer ir fundo: faça os labs de Raft do MIT 6.5840.
- **Onde é usado:** decisões de arquitetura, bancos distribuídos, entrevistas de system design.
- **Sinal de domínio:** você explica para outra pessoa por que "só usar um lock distribuído" raramente resolve o problema.

### 11. Cache

- **O que aprender:** estratégias (cache-aside, read-through, write-through, write-behind), invalidação, TTL, cache stampede e como evitar, cache local (Caffeine) vs distribuído (Redis), Redis a fundo (estruturas de dados, persistência, cluster), CDN.
- **Foco:** saber quando cache resolve e quando cria um problema de consistência pior que o de performance.
- **Exercícios:**
  - Adicione cache em duas camadas (Caffeine + Redis) a um serviço e meça o ganho.
  - Simule um cache stampede (muitas requisições quando a chave expira) e resolva com lock ou expiração antecipada.
  - Use estruturas do Redis para casos reais: sorted set para ranking, contadores para rate limiting.
- **Onde é usado:** APIs de leitura intensa, sessões, rate limiting, configurações.
- **Sinal de domínio:** você define a estratégia de invalidação antes de adicionar o cache, não depois do primeiro bug.

### 12. Resiliência

- **O que aprender:** timeouts (o padrão mais ignorado), retries com backoff exponencial e jitter, circuit breaker, bulkhead, rate limiting e load shedding, fallback, degradação graciosa, Resilience4j, chaos engineering.
- **Foco:** impedir que a falha de uma dependência derrube o sistema inteiro (falhas em cascata).
- **Exercícios:**
  - Crie um serviço que chama uma dependência lenta e mostre como, sem timeout, ele esgota todas as threads.
  - Adicione Resilience4j (timeout, retry, circuit breaker, bulkhead) e repita o teste.
  - Mostre como retries sem jitter causam um "retry storm".
  - Faça um experimento de chaos: derrube um serviço aleatório e documente o que aconteceu.
- **Onde é usado:** qualquer serviço que chama outro serviço ou API externa.
- **Sinal de domínio:** para cada chamada externa do seu serviço, você sabe dizer o timeout, a política de retry e o que acontece se ela falhar.

### 13. Dados em escala

- **O que aprender:** quando sair do banco relacional, tipos de NoSQL (documento: MongoDB; chave-valor: DynamoDB; colunar: Cassandra; busca: Elasticsearch/OpenSearch), particionamento e sharding, hot partitions, read replicas, CQRS com modelos de leitura separados, Change Data Capture (Debezium), OLTP vs OLAP.
- **Foco:** escolher o banco pelo padrão de acesso e não pela moda; entender o custo de cada escolha.
- **Exercícios:**
  - Modele o mesmo domínio no PostgreSQL e no DynamoDB (single-table design) e compare.
  - Use Debezium para enviar mudanças do PostgreSQL para o Kafka e montar um modelo de leitura no Elasticsearch.
  - Desenhe uma estratégia de sharding para uma tabela de 1 bilhão de linhas e identifique riscos de hot partition.
- **Onde é usado:** sistemas de alto volume, busca, relatórios, analytics.
- **Sinal de domínio:** você justifica a escolha de um banco com base nos padrões de leitura e escrita.

## Fase 3 — Infraestrutura e operação (meses 7 a 10)

Um sênior é responsável pelo serviço até ele rodar bem em produção, não só até o merge. Esta fase cobre como o código chega à produção e como você sabe que ele está saudável lá.

### 14. Containers e Kubernetes

- **O que aprender:** Docker a fundo (camadas, multi-stage build, imagens pequenas e seguras, distroless), Kubernetes (Pods, Deployments, Services, Ingress, ConfigMaps, Secrets), probes (liveness, readiness, startup), requests e limits de CPU e memória, autoscaling (HPA), rolling updates, Helm.
- **Foco:** rodar um serviço Java de forma estável no Kubernetes: memória da JVM no container, probes corretas, desligamento gracioso.
- **Exercícios:**
  - Reduza a imagem Docker de um serviço Spring Boot ao menor tamanho possível (multi-stage, layered jars, imagem base enxuta).
  - Faça o deploy de 3 serviços num cluster local (kind ou minikube) com Helm.
  - Configure probes erradas de propósito e observe os restarts em loop; depois corrija.
  - Configure HPA e gere carga para ver o autoscaling funcionando.
- **Onde é usado:** Kubernetes é a plataforma de containers mais comum em empresas de tecnologia, inclusive em Berlim (veja as pesquisas anuais da CNCF para os números).
- **Sinal de domínio:** você diagnostica um pod em CrashLoopBackOff ou OOMKilled sem ajuda.

### 15. Cloud (AWS)

- **O que aprender:** IAM (o tópico mais importante e mais negligenciado), VPC e redes (subnets, security groups, NAT), computação (EC2, ECS, EKS, Lambda), armazenamento (S3, EBS), bancos gerenciados (RDS, Aurora, DynamoDB), mensageria (SQS, SNS, EventBridge), custos e o Well-Architected Framework.
- **Foco:** escolher o serviço certo, desenhar para alta disponibilidade (multi-AZ) e entender custos.
- **Exercícios:**
  - Coloque o projeto integrador na AWS com banco RDS em subnet privada, dentro de um orçamento (AWS Budgets). Contas criadas desde julho de 2025 recebem créditos (até US$ 200, por até 6 meses) no lugar do free tier clássico de 12 meses, e NAT Gateway, ALB e RDS Multi-AZ geram custo mesmo assim; destrua os recursos ao fim.
  - Configure IAM com privilégio mínimo para cada serviço.
  - Implemente um fluxo assíncrono com SQS + Lambda.
  - Estime o custo mensal da arquitetura com o AWS Pricing Calculator.
- **Onde é usado:** a AWS é muito presente nas vagas de backend na Alemanha; Azure é forte em empresas tradicionais e GCP aparece menos (confira nas vagas que te interessam).
- **Sinal de domínio:** passar na prova AWS Solutions Architect – Associate (confirme a versão vigente do exame em aws.amazon.com/certification antes de se inscrever).

### 16. Infraestrutura como código

- **O que aprender:** Terraform (providers, state, módulos, workspaces), state remoto e locking, plan/apply em CI, GitOps (Argo CD) em nível conceitual.
- **Foco:** infraestrutura reproduzível e revisada em pull request, igual ao código.
- **Exercícios:**
  - Recrie com Terraform toda a infraestrutura AWS do tópico anterior.
  - Destrua e recrie tudo com um comando para provar que é reproduzível.
  - Organize o código em módulos reutilizáveis (rede, banco, serviço).
- **Onde é usado:** times de plataforma e qualquer time que é dono da própria infraestrutura.
- **Sinal de domínio:** você revisa um `terraform plan` e entende o impacto de cada mudança.

### 17. Observabilidade

- **O que aprender:** os três pilares (logs estruturados, métricas, traces distribuídos), OpenTelemetry, Micrometer + Prometheus + Grafana, métodos RED e USE, SLIs, SLOs e error budgets, alertas que não geram ruído, correlação por trace ID.
- **Foco:** descobrir rápido o que está errado em produção e alertar sobre sintomas para o usuário, não sobre causas internas.
- **Exercícios:**
  - Instrumente 3 serviços com OpenTelemetry e veja um trace atravessando todos no Jaeger ou Grafana Tempo.
  - Crie um dashboard RED (taxa, erros, duração) no Grafana.
  - Defina SLOs para um serviço (por exemplo, 99,9% das requisições abaixo de 300 ms) e configure alertas de burn rate.
  - Escreva um postmortem fictício de um incidente usando seus dashboards.
- **Onde é usado:** plantão (on-call), resposta a incidentes, decisões de capacidade.
- **Sinal de domínio:** durante um incidente, você é quem encontra a causa.

### 18. CI/CD e estratégias de entrega

- **O que aprender:** pipelines (GitHub Actions ou GitLab CI), build reproduzível, análise estática (SonarQube), trunk-based development, feature flags, deploys blue-green e canary, rollback, as 5 métricas DORA.
- **Foco:** entregar pequeno, frequente e com segurança; separar deploy de release.
- **Exercícios:**
  - Monte um pipeline completo para o projeto integrador: build, testes, análise, imagem, deploy.
  - Implemente uma feature atrás de feature flag e libere para 10% dos usuários.
  - Simule um deploy canary com rollback automático quando a taxa de erro sobe.
- **Onde é usado:** todo time de produto; métricas DORA são cada vez mais usadas para avaliar times. (DORA aqui é o programa de pesquisa *DevOps Research and Assessment*; não confundir com o regulamento europeu DORA, de resiliência operacional digital, do tópico 32.)
- **Sinal de domínio:** você propõe melhorias no processo de entrega do time com dados (tempo de deploy, taxa de falha).

### 19. Segurança

- **O que aprender:** OWASP Top 10 e OWASP API Security Top 10, OAuth2 e OpenID Connect a fundo (fluxos, tokens, escopos), JWT e seus erros comuns, gestão de segredos (Vault, AWS Secrets Manager), criptografia em trânsito e em repouso, segurança de dependências (SCA, SBOM), threat modeling (STRIDE), LGPD e GDPR para devs.
- **Foco:** segurança desde o design, especialmente com dados pessoais e financeiros. Na Alemanha, GDPR é tema obrigatório.
- **Exercícios:**
  - Explore e corrija vulnerabilidades no OWASP Juice Shop.
  - Implemente login com OpenID Connect usando Keycloak e Spring Security.
  - Faça um threat model (STRIDE) do projeto integrador.
  - Adicione verificação de dependências vulneráveis (OWASP Dependency-Check ou Trivy) no pipeline.
- **Onde é usado:** sistemas com dados pessoais e financeiros, auditorias, compliance.
- **Sinal de domínio:** você identifica riscos de segurança em revisões de design antes que virem bugs.

## Fase 4 — Arquitetura (meses 10 a 13)

Aqui você junta tudo das fases anteriores para tomar decisões em nível de sistema. Arquitetura não é escolher a tecnologia da moda: é escolher conscientemente quais problemas você aceita ter.

### 20. Estilos arquiteturais e trade-offs

- **O que aprender:** monólito, monólito modular, microsserviços, arquitetura orientada a eventos, serverless, arquitetura hexagonal (ports and adapters), Clean Architecture, atributos de qualidade (escalabilidade, disponibilidade, manutenibilidade, custo) e como eles competem entre si.
- **Foco:** saber quando microsserviços são um erro. A maioria dos times se beneficiaria mais de um monólito modular bem feito.
- **Exercícios:**
  - Construa um monólito modular com Spring Modulith (como experimento em `20-architecture-styles/`, no domínio de cobrança), com módulos que só se comunicam por eventos e interfaces públicas.
  - Pegue um serviço seu (por exemplo, um dos 3 serviços da Fase 2) e reorganize em arquitetura hexagonal, com o domínio sem dependência do Spring.
  - Escreva uma comparação de uma página: monólito modular vs microsserviços para um caso real da sua empresa.
- **Onde é usado:** toda decisão de criar, dividir ou juntar serviços.
- **Sinal de domínio:** você argumenta contra uma arquitetura popular quando ela não serve ao problema.

### 21. Domain-Driven Design

- **O que aprender:** DDD estratégico (bounded contexts, linguagem ubíqua, context mapping, subdomínios core, supporting e generic) e tático (entidades, value objects, agregados e suas fronteiras de consistência, eventos de domínio, repositórios), Event Storming.
- **Foco:** a parte estratégica. É ela que define onde cortar serviços e times; a parte tática é o detalhe.
- **Exercícios:**
  - Faça um Event Storming (sozinho ou com colegas no Miro) de um processo real do seu domínio, como o ciclo de uma cobrança.
  - Desenhe o context map do sistema da sua empresa: quais contextos existem e como se relacionam.
  - Modele um agregado com suas invariantes e testes que garantem que ele nunca fica inválido.
- **Onde é usado:** divisão de microsserviços, organização de times, sistemas com regras de negócio complexas.
- **Sinal de domínio:** você explica por que dois serviços deveriam ser um só (ou o contrário) usando bounded contexts.

### 22. Modernização de sistemas legados

- **O que aprender:** padrão Strangler Fig, anti-corruption layer, branch by abstraction, migração de dados (CDC, backfill, reconciliação; dupla escrita só como última opção, pelo risco de divergência), decomposição de monólitos, medição de dívida técnica.
- **Foco:** mudar sistemas grandes sem parar o negócio. É um dos trabalhos mais comuns de staff engineers e arquitetos.
- **Exercícios:**
  - Extraia um módulo de um monólito para um serviço separado usando Strangler Fig, com roteamento gradual de tráfego.
  - Implemente uma anti-corruption layer na integração com um sistema legado.
  - Planeje no papel a migração de um banco com CDC (ou, se necessário, dupla escrita), backfill, verificação de paridade e corte final.
- **Onde é usado:** quase toda empresa com mais de 10 anos tem sistemas assim, e na Alemanha isso é muito comum.
- **Sinal de domínio:** você propõe um plano de migração em etapas, cada uma reversível.

### 23. System design

- **O que aprender:** método para entrevistas e para projetos reais (requisitos funcionais e não funcionais, estimativas de capacidade, API, modelo de dados, arquitetura de alto nível, aprofundamento, gargalos), estimativas "de guardanapo" (QPS, armazenamento, banda), load balancers, sharding, filas, cache, CDN, consistência.
- **Foco:** praticar em voz alta. Saber a teoria não basta; é preciso conduzir uma conversa de 45 minutos com clareza.
- **Exercícios:** desenhe, com diagrama e documento curto, cada um destes sistemas:
  - Encurtador de URL
  - Rate limiter distribuído
  - Armazenamento chave-valor simples
  - Sistema de notificações (e-mail, SMS, push)
  - Sistema de pagamentos com idempotência e conciliação
  - Feed de notícias
  - Chat em tempo real
  - Agendador de jobs distribuído
  - Sistema de cobrança com régua de contato (lembretes, escalonamento, acordos)
  - Sistema de reservas (hotéis ou ingressos) com alta concorrência no mesmo item
  - Faça pelo menos 5 mock interviews com colegas ou em plataformas de mock interview como Hello Interview ou Exponent.
- **Onde é usado:** entrevistas para sênior e staff (é a etapa que mais pesa) e no início de todo projeto grande.
- **Sinal de domínio:** você conduz um design de 45 minutos, faz as perguntas certas e defende os trade-offs.

### 24. Decisões e documentação de arquitetura

- **O que aprender:** Architecture Decision Records (ADRs), modelo C4 para diagramas, design docs e RFCs, fitness functions (testes automáticos de regras de arquitetura), avaliação de arquitetura (ATAM simplificado), gestão de dívida técnica.
- **Foco:** registrar o porquê das decisões, não só o quê, para que o time entenda daqui a dois anos.
- **Exercícios:**
  - Escreva ADRs para as 5 decisões mais importantes do projeto integrador.
  - Desenhe os diagramas C4 (contexto, containers, componentes) do sistema em que você trabalha.
  - Proponha ao seu time começar a usar ADRs, se ainda não usam.
- **Onde é usado:** em todo time maduro; é uma das atividades principais de arquitetos.
- **Sinal de domínio:** outros devs usam os seus documentos para entender o sistema sem te perguntar.

## Fase 5 — Habilidades de Staff e a promoção (em paralelo, do mês 1 ao fim)

Esta fase não é técnica, mas é a que decide se o conhecimento vira cargo e salário. Não espere terminar as outras fases: comece já, com um item por mês.

### 25. Liderança técnica e influência

- **O que aprender:** liderar sem autoridade formal, conduzir discussões técnicas até uma decisão, code reviews que ensinam, mentoria, delegação, gestão de conflito técnico, os arquétipos de staff (tech lead, arquiteto, solver, right hand).
- **Foco:** multiplicar o resultado do time, não só o seu. Um staff é avaliado pelo impacto que causa nos outros.
- **Exercícios:**
  - Assuma a liderança técnica de uma feature ou projeto no seu time, do design à entrega.
  - Mentore um dev mais júnior por 3 meses, com encontros regulares.
  - Organize uma apresentação interna (tech talk) sobre um tópico deste plano.
  - Leia *The Staff Engineer's Path* (Tanya Reilly) e *Staff Engineer* (Will Larson).
- **Onde é usado:** toda avaliação de promoção para sênior ou acima.
- **Sinal de domínio:** colegas de outros times te procuram para opinar em decisões técnicas.

### 26. Escrita técnica

- **O que aprender:** design docs e RFCs, documentos que levam a uma decisão, escrever para públicos diferentes (devs, gestores, negócio), postmortems sem culpados, comunicação assíncrona.
- **Foco:** em empresas grandes, as decisões acontecem em documentos. Quem escreve bem influencia a direção técnica.
- **Exercícios:**
  - Escreva um design doc para uma mudança real no seu time e conduza a revisão.
  - Reescreva um documento confuso da sua empresa em metade do tamanho.
  - Publique 3 artigos técnicos (blog pessoal, dev.to ou Medium) sobre o que aprendeu neste plano.
- **Onde é usado:** RFCs, propostas de arquitetura, postmortems, comunicação com a liderança.
- **Sinal de domínio:** um documento seu muda a decisão de outras pessoas.

### 27. Visão de negócio e produto

- **O que aprender:** como a sua empresa ganha dinheiro, métricas de produto e de negócio, custo de engenharia (custo de cloud, custo de oportunidade), priorização, como traduzir dívida técnica em risco de negócio.
- **Foco:** propor trabalho técnico com argumentos que a gestão entende: dinheiro, risco, prazo.
- **Exercícios:**
  - Descubra as 3 métricas de negócio mais importantes do seu produto e como o seu código afeta cada uma.
  - Calcule o custo mensal de infraestrutura de um serviço seu e proponha uma otimização.
  - Transforme um item de dívida técnica em uma proposta com custo, risco e benefício.
- **Onde é usado:** priorização de roadmap, conversas com product managers e diretores.
- **Sinal de domínio:** suas propostas técnicas são aprovadas porque a gestão entende o valor delas.

### 28. Como conseguir a promoção (ou o novo cargo)

- **O que aprender:** a matriz de carreira da sua empresa (peça ao seu gestor se não conhecer), como montar um brag document, como pedir promoção, preparação para entrevistas sênior e staff (system design, comportamental com método STAR, coding), negociação salarial na Alemanha.
- **Foco:** tornar o seu impacto visível. Promoção raramente acontece só por fazer um bom trabalho em silêncio.
- **Exercícios:**
  - Comece hoje um brag document: registre toda semana o que entregou e o impacto.
  - Marque uma conversa com seu gestor: "O que me falta para chegar a sênior ou staff aqui?" Peça exemplos concretos e revise a cada trimestre.
  - Prepare 8 histórias STAR: conflito, falha, liderança, decisão difícil, incidente, mentoria, influência, entrega sob pressão.
  - Pesquise faixas salariais em Berlim no levels.fyi, Glassdoor e no relatório anual de salários da Stack Overflow.
  - Faça pelo menos uma entrevista por ano em outras empresas, mesmo sem querer sair, para medir seu valor de mercado.
- **Onde é usado:** no ciclo de avaliação anual e em qualquer processo seletivo.
- **Sinal de domínio:** você sabe exatamente o que falta para o próximo nível e tem evidências de que já atua nele.

## Fase 6 — Aprofundamentos e mercado (cada tópico no seu momento)

Quatro tópicos que diferenciam você para vagas sênior, tech lead e arquiteto, especialmente em empresas internacionais e no setor financeiro. Não precisam esperar o fim das outras fases: algoritmos entram nos meses antes de aplicar para vagas; a parte de uso de IA (aulas 30.1 a 30.4) pode começar já; multi-tenancy e sistemas financeiros fazem mais sentido depois de pré-requisitos específicos (veja abaixo). O mercado-alvo principal do plano é Berlim; Zurique (setor financeiro, QR-bill suíça, FINMA) aparece como mercado secundário e opcional nos tópicos 29 e 32.

### 29. Algoritmos e estruturas de dados

- **O que aprender:** complexidade (Big-O) e as coleções do Java; os padrões que resolvem a maioria dos problemas de entrevista (dois ponteiros, janela deslizante, hashing, pilhas, busca binária, ordenação, backtracking, árvores, heaps, grafos, programação dinâmica, gulosos, tries); projetar estruturas como um cache LRU; um método em sete passos para resolver e explicar em voz alta.
- **Foco:** reconhecer o padrão de um problema novo em poucos minutos e explicar o raciocínio, não decorar soluções.
- **Quando:** nos 4 a 6 meses antes de aplicar para vagas, com 2 a 3 das suas 5 a 7 horas semanais (o tópico traz um cronograma de 20 semanas).
- **Onde é usado:** nas rodadas de código de quase todos os processos seletivos para sênior, especialmente em empresas internacionais e de produto, em Berlim e também em Zurique.

### 30. IA para engenheiros backend

- **O que aprender:** como os LLMs funcionam (tokens, contexto, alucinação); escrever boas instruções; configurar assistentes e agentes de código para o projeto; chamar modelos a partir do Spring com saída estruturada; tool calling; RAG com pgvector; avaliação sistemática (evals); padrões de workflows e agentes; escolha de abordagem, modelo e fornecedor; custo, latência e operação; prompt injection, GDPR e EU AI Act.
- **Foco:** usar IA com critérios de engenharia: validação, segurança, medição de qualidade e controle de custo, não apenas demonstrações.
- **Quando:** a parte de uso de assistentes (aulas 30.1 a 30.4) desde já; a parte de construção (30.5 a 30.13) depois da Fase 3. A construção depende dos tópicos 6, 7 (pgvector), 12, 17 e 19.
- **Onde é usado:** no dia a dia de qualquer time, e cada vez mais em vagas sênior que pedem integração de IA em sistemas de negócio.

### 31. Multi-tenancy

- **O que aprender:** modelos de isolamento (banco, schema ou tabela por tenant, e o híbrido); contexto do tenant em requisições, mensagens e jobs; Row-Level Security no PostgreSQL e `@TenantId` no Hibernate; vizinho barulhento e processamento justo; configuração por tenant sem `if` no código; onboarding e offboarding automatizados; testes de isolamento.
- **Foco:** nunca vazar dados entre clientes, com defesa em profundidade e testes automatizados.
- **Quando:** depois da Fase 3, porque a aula de segurança (tópico 19) é pré-requisito. Depende dos tópicos 6, 7, 11, 12 e 19; as aulas também fazem referência a 3, 9, 13, 15 e 17.
- **Onde é usado:** em toda empresa de software como serviço e em plataformas internas com vários clientes, como os credores numa empresa de cobrança.

### 32. Sistemas financeiros e pagamentos

- **O que aprender:** dinheiro no código sem perder centavos; contabilidade de partidas dobradas e ledgers imutáveis; o ciclo de vida de um pagamento; SEPA, SEPA Instant, débito direto, cartões e a QR-bill suíça; mensagens ISO 20022; conciliação bancária; juros, dias úteis e calendários; auditoria, quatro olhos, DORA e regulação.
- **Foco:** o conhecimento de domínio que bancos, seguradoras e fintechs mais valorizam, aplicado com os padrões de consistência dos tópicos 8 a 10.
- **Quando:** depois do tópico 21 (DDD, Fase 4) e antes de aplicar para bancos, seguradoras e fintechs. Depende dos tópicos 7, 8, 9 e 21; as aulas também fazem referência a 1, 5, 10, 12, 13, 17, 19, 24 e 26.
- **Onde é usado:** em todo o setor financeiro (em Zurique, por exemplo, uma parte grande das vagas Java está nesse setor; a Suíça é um alvo opcional do plano) e no próprio domínio de cobrança.

## Projeto integrador

Um único sistema que cresce junto com o plano e vira o seu portfólio: uma **plataforma de cobrança e pagamentos** simplificada. O domínio é rico em regras, concorrência, dinheiro e integrações, ou seja, tem todos os problemas difíceis que os tópicos acima ensinam a resolver.

| Fase | O que adicionar ao projeto | Tópicos aplicados |
| --- | --- | --- |
| 1 | Serviço de faturas em Spring Boot 4 com Java 25, estados modelados com sealed classes, PostgreSQL com índices e lock otimista, testes com Testcontainers e ArchUnit | 1 a 7 |
| 2 | Separar em 3 serviços (faturas, pagamentos, notificações), APIs com idempotency keys, Kafka com Outbox, Saga de pagamento com compensação, cache com Redis, Resilience4j em todas as chamadas | 8 a 13 |
| 3 | Deploy em Kubernetes com Helm, infraestrutura AWS em Terraform, OpenTelemetry com dashboards e SLOs, pipeline CI/CD com canary, login com Keycloak/OIDC | 14 a 19 |
| 4 | Reorganizar um dos serviços em arquitetura hexagonal, context map e ADRs no repositório, diagramas C4, um módulo legado migrado com Strangler Fig. O monólito modular do tópico 20 é um experimento comparativo (`20-architecture-styles/`): ele não substitui os 3 serviços da Fase 2, e a decisão de manter serviços ou consolidar fica registrada num ADR | 20 a 24 |
| 5 | README de nível profissional, design docs públicos, artigos técnicos sobre as decisões do projeto | 25 a 28 |
| 6 | Plataforma multi-tenant com credores como tenants, núcleo financeiro com ledger, conciliação e repasses, módulo de IA para operadores com avaliação e controle de custo, e as soluções de algoritmos com testes (`29-algorithms/`) | 29 a 32 |

No fim, você terá um repositório que demonstra na prática quase tudo o que uma entrevista de sênior ou staff pergunta, e histórias concretas para contar em cada etapa.

**Regra de ouro:** cada funcionalidade nova entra com teste, observabilidade e um ADR quando houver uma decisão relevante. É isso que faz o projeto parecer trabalho de sênior, e não um tutorial.

## Cronograma e checklist

O cronograma original: com 5 a 7 horas por semana, as fases 1 a 5 levam cerca de 13 meses (56 semanas). Uma semana típica: duas sessões de teoria de 1 hora durante a semana, uma sessão de prática de 3 horas no fim de semana e 30 minutos para a Fase 5.

### As contas

| Fase | Meses | Semanas | Aulas | Horas disponíveis (5–7 h/semana) | Horas por aula, incluindo exercícios |
| --- | --- | --- | --- | --- | --- |
| 1 | 1 a 4 | ~17 | 67 | 85–119 | 1,3–1,8 |
| 2 | 4 a 7 | ~13 | 57 | 65–91 | 1,1–1,6 |
| 3 | 7 a 10 | ~13 | 60 | 65–91 | 1,1–1,5 |
| 4 | 10 a 13 | ~13 | 46 | 65–91 | 1,4–2,0 |
| Fases 1 a 4 | 13 | ~56 | 230 | 280–392 | 1,2–1,7 |
| 5 (em paralelo) | 1 a 13 | ~56 | 43 | ~28 (30 min por semana) | ~0,65 |
| 6 (sem bloco fixo) | — | — | 49 | — | — |
| **Total** | | | **322** | | |

Para ter uma ordem de grandeza: as 273 aulas das fases 1 a 5 somam cerca de 176 mil palavras (código incluído), ou seja, algo como 15 a 20 horas de leitura. O resto do orçamento de horas vai para os exercícios, que são vários por tópico (em três níveis) e alguns longos: tabela de 10 milhões de linhas, JMH, cluster local no Kubernetes, Terraform, a prova AWS Solutions Architect – Associate no fim da Fase 3, o livro *Designing Data-Intensive Applications*, as mock interviews e os artigos técnicos. O plano ainda não tem estimativa de horas por exercício.

**Desajuste a decidir:** as horas disponíveis e o volume de aulas e exercícios das fases 1 a 5 não fecham com folga em 13 meses (por exemplo, a Fase 3 tem 60 aulas, a prova de certificação e vários exercícios de infraestrutura em ~13 semanas). Com a Fase 6 o próprio plano estima 19 a 21 meses. As alternativas em aberto são: manter os 13 meses e marcar os exercícios avançados como opcionais; manter o escopo e estender o prazo; ou reduzir o escopo (por exemplo, adiar tópicos). Até a decisão, os marcos abaixo seguem o cronograma original e devem ser lidos como metas, não como previsão.

As fases técnicas se sobrepõem um pouco nas bordas; a Fase 5 corre em paralelo do começo ao fim.

A Fase 6 (49 aulas) não tem um bloco fixo de meses: o tópico 29 entra nos 4 a 6 meses antes de você aplicar para vagas, as aulas 30.1 a 30.4 podem começar no primeiro mês, o restante do 30 e o tópico 31 encaixam depois da Fase 3, e o 32 depois do tópico 21 (Fase 4). Somados, eles acrescentam cerca de 6 a 8 meses ao núcleo de 13, em parte em paralelo.

### Marcos

- [ ] Mês 1: brag document iniciado e conversa com o gestor sobre o que falta para o próximo nível
- [ ] Mês 4: Fase 1 concluída; serviço de faturas do projeto integrador publicado no GitHub
- [ ] Mês 7: Fase 2 concluída; *Designing Data-Intensive Applications* lido; 3 serviços com Kafka e Saga funcionando
- [ ] Mês 8: primeiro design doc escrito e revisado no trabalho
- [ ] Mês 10: Fase 3 concluída; prova AWS Solutions Architect – Associate feita
- [ ] Mês 12: 10 system designs praticados e 5 mock interviews feitas
- [ ] Mês 13: Fase 4 concluída; ADRs e diagramas C4 no projeto; conversa de promoção com o gestor, com o brag document em mãos

# Fase 1 — Fundamentos de engenharia sênior

Cada tópico traz os conceitos na ordem em que devem ser estudados (cada conceito corresponde a uma aula `N.M` em `NN-tópico/lessons/`, salvo onde indicado), os erros mais comuns, exercícios em três níveis, perguntas de entrevista e o entregável para o seu repositório (a pasta do tópico, `NN-nome-do-tópico/`; veja "Onde fica o código" no [README do plano](README.md)).

## 1. Java moderno

O objetivo é escrever Java de 2026, não Java 8 com sintaxe nova: usar os recursos recentes para modelar o domínio com mais segurança e menos código.

**Conceitos, na ordem de estudo**

1. **Records:** classes de dados imutáveis; construtor compacto para validação; quando não usar (entidades JPA, objetos com identidade mutável).
2. **Sealed classes e interfaces:** hierarquias fechadas; o compilador conhece todos os subtipos.
3. **Pattern matching:** `instanceof` com binding, `switch` com patterns, record patterns (desestruturação), guards com `when`, switch exaustivo sem `default`.
4. **Data-oriented programming:** a combinação dos três itens acima para modelar dados como tipos algébricos, separando dados de comportamento.
5. **Streams avançado:** `Collectors.groupingBy` com downstream, `teeing`, `flatMap`, `mapMulti`, gatherers (Java 24+), quando um loop simples é melhor.
6. **Optional:** usar só como retorno, nunca como campo ou parâmetro; `map`/`flatMap`/`orElseThrow`.
7. **Outros recursos:** text blocks, `var` (onde ajuda e onde atrapalha), sequenced collections, novas APIs de `String` e `HttpClient`.
8. **Versões e LTS:** o que mudou em 17, 21 e 25; como planejar upgrades.
9. **Generics:** invariância, wildcards e a regra PECS, métodos genéricos, type erasure e type tokens.

**Erros comuns**

- Usar records como entidades JPA (o JPA precisa de construtor vazio e mutabilidade).
- Colocar `default` num switch sobre sealed type e perder a checagem de exaustividade.
- Streams longos e ilegíveis onde um `for` seria mais claro.
- `Optional.get()` sem checagem, ou `Optional` em campos.

**Exercícios**

- *Básico:* converta 5 DTOs do seu projeto para records com validação no construtor compacto.
- *Intermediário:* modele `Pagamento` como sealed interface com `Pix`, `Cartao`, `Boleto` e `TransferenciaSepa`; calcule taxas com switch exaustivo. Depois adicione um novo tipo e veja o compilador apontar todos os lugares a ajustar.
- *Avançado:* implemente um interpretador de expressões (`Soma`, `Multiplicacao`, `Numero`, `Variavel`) só com records, sealed interfaces e record patterns aninhados, incluindo simplificação (`x * 1 → x`).

**Perguntas de entrevista**

- Qual a diferença entre um record e uma classe com Lombok `@Value`?
- Por que sealed classes tornam o código mais seguro em evolução?
- Quando você não usaria Streams?
- O que muda ao migrar de Java 17 para 21 num serviço em produção?

**Recursos:** dev.java (seções de records, sealed classes e pattern matching), episódios do JEP Café, artigo "Data Oriented Programming in Java" de Brian Goetz.

**Entregável:** pasta `01-modern-java/` (módulo Maven) com o interpretador de expressões, testes e um README comparando a versão orientada a dados com uma versão orientada a objetos clássica.

## 2. JVM por dentro e performance

O objetivo é diagnosticar sozinho por que um serviço está lento, consumindo memória demais ou reiniciando, usando dados em vez de palpites.

**Conceitos, na ordem de estudo**

1. **Áreas de memória:** heap (young e old generation), stack por thread, metaspace, memória nativa e direct buffers. Por que o processo usa mais memória que o `-Xmx`.
2. **Garbage collection:** alcançabilidade e GC roots, coleta geracional, G1 (padrão), ZGC (pausas abaixo de 1 ms), Parallel (throughput), como ler GC logs (`-Xlog:gc*`).
3. **JIT:** interpretação, compiladores C1 e C2, compilação em camadas, inlining, escape analysis e por que o código fica mais rápido depois do warm-up.
4. **JVM em containers:** `-XX:MaxRAMPercentage`, como a JVM detecta limites de CPU e memória, o que acontece num OOMKilled.
5. **Ferramentas de diagnóstico:** `jcmd`, `jstat`, `jstack`, heap dumps, Java Flight Recorder, JDK Mission Control, async-profiler e flame graphs.
6. **Metodologia:** medir antes de otimizar, separar latência de throughput, olhar percentis (p50, p99) e não média.
7. **Benchmarks:** JMH, armadilhas (dead code elimination, warm-up, constant folding).
8. **Inicialização rápida:** Class Data Sharing, CRaC e GraalVM native image em nível conceitual.

**Erros comuns**

- Aumentar o `-Xmx` para "resolver" um memory leak.
- Definir `-Xmx` igual ao limite do container, sem espaço para memória nativa.
- Otimizar código sem profiler, baseado em intuição.
- Medir performance com `System.currentTimeMillis()` em loop.

**Exercícios**

- *Básico:* rode uma aplicação Spring com GC logs ligados, gere carga com k6 ou Gatling e interprete o log: frequência das coletas, tempo de pausa, tamanho das gerações.
- *Intermediário:* crie um leak com um `Map` estático que só cresce; tire heap dumps em dois momentos e encontre o objeto culpado no Eclipse MAT pelo dominator tree.
- *Intermediário:* grave 2 minutos de JFR sob carga e encontre o método mais caro no flame graph.
- *Avançado:* compare G1, ZGC e Parallel no mesmo serviço sob a mesma carga; monte uma tabela com p99 de latência, throughput e uso de memória, e escreva qual escolheria e por quê.
- *Avançado:* escreva com JMH dois benchmarks (concatenação de strings e `ArrayList` vs `LinkedList`), primeiro errado e depois certo, e explique a diferença.

**Perguntas de entrevista**

- Um serviço começou a responder lento depois de algumas horas no ar. Como você investiga?
- Qual a diferença entre G1 e ZGC e quando escolher cada um?
- Por que um pod Java é morto por OOMKilled se o heap não está cheio?
- O que é warm-up e como ele afeta deploys?

**Recursos:** livro *Optimizing Java* (Evans, Gough, Newland), documentação do JDK Mission Control, palestras de Aleksey Shipilëv sobre JMH, blog do async-profiler.

**Entregável:** pasta `02-jvm-internals-performance/` com o serviço com leak, os scripts de carga, prints do MAT e do flame graph e um README com o passo a passo da investigação, no formato de um runbook.

## 3. Concorrência

O objetivo é escrever código concorrente correto e saber explicar por que ele é correto, não apenas que "funcionou nos testes".

**Conceitos, na ordem de estudo**

1. **Problemas básicos:** race condition, visibilidade, atomicidade, reordenação de instruções.
2. **Java Memory Model:** happens-before, `volatile`, por que double-checked locking quebra sem `volatile`, publicação segura de objetos, imutabilidade como estratégia.
3. **Sincronização:** `synchronized`, `ReentrantLock`, `ReadWriteLock`, `StampedLock`, condições, quando cada um faz sentido.
4. **Atomics e coleções concorrentes:** `AtomicLong`, `LongAdder`, CAS, `ConcurrentHashMap` (e `compute`/`merge` atômicos), `CopyOnWriteArrayList`, `BlockingQueue`.
5. **Executors:** pools de threads, dimensionamento (CPU-bound vs I/O-bound), filas e políticas de rejeição, desligamento correto.
6. **CompletableFuture:** composição (`thenCompose`, `thenCombine`, `allOf`), tratamento de erros, qual executor roda cada etapa.
7. **Virtual threads:** como funcionam (carrier threads, montagem e desmontagem), quando ajudam, pinning, por que não usar pool de virtual threads, `ThreadLocal` vs scoped values.
8. **Structured concurrency:** `StructuredTaskScope` (preview no Java 25 e ainda em preview no JDK 27: exige `--enable-preview` e a API mudou entre versões), cancelamento e propagação de erros entre subtarefas; scoped values.
9. **Problemas de vivacidade:** deadlock, livelock, starvation e como diagnosticar com thread dumps.
10. **Testando código concorrente:** testes de estresse com largada simultânea, Awaitility, código determinístico para testes, jcstress e Lincheck.

**Erros comuns**

- Usar `HashMap` compartilhado entre threads ou checar e depois agir (`if (!map.containsKey) map.put`) sem atomicidade.
- Pool de threads sem limite de fila, que esconde sobrecarga até estourar a memória.
- Bloquear a thread comum do `ForkJoinPool` dentro de `CompletableFuture` sem executor próprio.
- Achar que virtual threads deixam código CPU-bound mais rápido.

**Exercícios**

- *Básico:* crie um contador incrementado por 100 threads; mostre o resultado errado e corrija com `synchronized`, `AtomicLong` e `LongAdder`, medindo a performance de cada um.
- *Intermediário:* implemente um cache com `ConcurrentHashMap.computeIfAbsent` que garanta que cada valor caro é calculado uma única vez, mesmo com chamadas simultâneas.
- *Intermediário:* implemente um rate limiter token bucket thread-safe e teste com carga concorrente.
- *Avançado:* faça um serviço que chama 3 APIs lentas: versão sequencial, com `CompletableFuture` e com virtual threads + `StructuredTaskScope` (preview: compile e execute com `--enable-preview`; não use em produção); inclua timeout e cancelamento quando uma falha. Compare código, latência e comportamento em erro.
- *Avançado:* provoque pinning de virtual threads com `synchronized` e I/O, detecte com JFR e corrija.

**Perguntas de entrevista**

- O que garante a palavra `volatile` e o que ela não garante?
- Como você dimensiona um pool de threads?
- Quando virtual threads não ajudam?
- Como você encontraria um deadlock em produção?

**Recursos:** livro *Java Concurrency in Practice* (Brian Goetz) — antigo, mas os capítulos 1 a 8 continuam essenciais; JEPs 444 (virtual threads) e de structured concurrency (ainda em preview; acompanhe o JEP vigente); palestras de Ron Pressler.

**Entregável:** pasta `03-concurrency/` com o rate limiter, o cache e o agregador de APIs, testes de carga concorrente e um README com a tabela de comparação.

## 4. Design de código e padrões

O objetivo é escrever código fácil de mudar e saber argumentar, num code review, por que um design é melhor que outro.

**Conceitos, na ordem de estudo**

1. **Coesão e acoplamento:** os dois conceitos que explicam quase todos os outros princípios.
2. **SOLID:** cada princípio com um exemplo do problema que ele resolve, não só a definição. Atenção especial a Single Responsibility e Dependency Inversion.
3. **Composição vs herança:** por que herança de implementação costuma gerar acoplamento frágil.
4. **Padrões GoF mais úteis:** Strategy, Factory Method, Builder, Decorator, Adapter, Observer, Template Method, Chain of Responsibility. Para cada um: o problema, a estrutura e quando é exagero.
5. **Code smells:** métodos longos, classes grandes, feature envy, primitive obsession, shotgun surgery, long parameter list.
6. **Refatoração:** técnicas do catálogo de Fowler (extract method, move method, replace conditional with polymorphism, introduce parameter object) feitas em passos pequenos e seguros.
7. **Princípios práticos:** DRY bem entendido (duplicação de conhecimento, não de código), YAGNI, KISS, Tell Don't Ask, Lei de Demeter.
8. **Tratamento de erros:** exceções de negócio vs técnicas, checked vs unchecked, resultados explícitos com sealed types.
9. **Nulabilidade e contratos:** convenção de nulos, anotações JSpecify, verificação com NullAway, validação nas fronteiras.

**Erros comuns**

- Aplicar padrões por antecipação ("um dia vamos precisar").
- Interfaces com uma única implementação sem motivo real.
- Abstrair cedo demais por causa de duas linhas parecidas.
- Refatorar sem testes protegendo o comportamento.

**Exercícios**

- *Básico:* faça o kata Gilded Rose em Java: escreva testes de caracterização primeiro e depois refatore.
- *Intermediário:* implemente o cálculo de encargos de uma dívida (juros, multa, desconto por pagamento antecipado, regras diferentes por tipo de cliente) primeiro com `if/else` e depois com Strategy + Factory; adicione uma nova regra nas duas versões e compare o esforço.
- *Intermediário:* pegue a maior classe de serviço do seu projeto atual, liste os smells que encontrar e planeje a refatoração em passos (sem precisar executar).
- *Avançado:* implemente um pipeline de validação de pagamentos com Chain of Responsibility e Decorator para logging e métricas, sem modificar as regras existentes ao adicionar novas (Open/Closed na prática).

**Perguntas de entrevista**

- Dê um exemplo real em que você aplicou um padrão e outro em que um padrão atrapalhou.
- Como você convence o time a refatorar um código que "funciona"?
- Qual a diferença entre Strategy e Template Method?
- Como você decide entre lançar exceção e retornar um resultado de erro?

**Recursos:** *Refactoring* (Martin Fowler, 2ª edição), *Head First Design Patterns*, site refactoring.guru (gratuito), *A Philosophy of Software Design* (John Ousterhout).

**Entregável:** pasta `04-code-design-patterns/` com o Gilded Rose refatorado (com histórico de commits mostrando os passos) e o cálculo de encargos nas duas versões, com um README comparando.

## 5. Testes e qualidade

O objetivo é ter testes que permitem mudar o código com confiança e saber definir a estratégia de testes de um serviço inteiro.

**Conceitos, na ordem de estudo**

1. **Para que servem testes:** confiança para mudar, documentação viva, feedback rápido. Cobertura alta não garante nada disso.
2. **Pirâmide e alternativas:** unitários, integração, ponta a ponta; o "troféu de testes"; o custo e a velocidade de cada camada.
3. **Bons testes unitários:** testar comportamento e não implementação, padrão Arrange-Act-Assert, nomes descritivos, AssertJ, testes parametrizados no JUnit 6 (Jupiter 6; o `pom.xml` do repositório é a fonte da verdade para a versão).
4. **Test doubles:** mock, stub, fake e spy; quando mockar (fronteiras externas) e quando não (seu próprio domínio); o problema dos testes que só verificam chamadas de mock.
5. **Testes de integração:** Testcontainers (PostgreSQL, Kafka, Redis), `@SpringBootTest` vs test slices (`@DataJpaTest`, `@WebMvcTest`), tempo de execução da suíte.
6. **Testes de contrato:** consumer-driven contracts com Pact ou Spring Cloud Contract para integração entre serviços.
7. **Mutation testing:** PIT para medir se os testes realmente detectam bugs.
8. **Testes de arquitetura:** ArchUnit para garantir regras de dependência entre camadas e módulos.
9. **Outros tipos:** property-based testing (jqwik; confira a compatibilidade da versão do jqwik com o JUnit Platform 6 usado no projeto antes de adotá-lo), testes de carga (k6, Gatling), testes de tempo com `Clock` injetado.
10. **TDD:** o ciclo vermelho-verde-refatorar e quando ele ajuda mais (regras de negócio complexas).
11. **APIs, clientes HTTP e mensageria:** MockMvcTester, WireMock para simular falhas de parceiros, consumidores Kafka com Testcontainers e Awaitility.

**Erros comuns**

- Mockar tudo e acabar testando a implementação, de modo que qualquer refatoração quebra os testes.
- Usar H2 nos testes e PostgreSQL em produção.
- Testes que dependem de ordem ou de horário (`LocalDate.now()` no código).
- Suíte de integração lenta que ninguém roda localmente.

**Exercícios**

- *Básico:* reescreva 10 testes do seu projeto que verificam chamadas de mock para que verifiquem resultado e comportamento.
- *Intermediário:* troque o H2 por Testcontainers num serviço e configure o container para ser reutilizado entre testes, medindo o tempo da suíte antes e depois.
- *Intermediário:* rode PIT num módulo de regras de negócio, analise os mutantes sobreviventes e escreva os testes que faltam.
- *Avançado:* implemente testes de contrato entre dois serviços do projeto integrador (consumidor de faturas e provedor de pagamentos) e mostre o build quebrando quando o provedor muda o contrato.
- *Avançado:* use jqwik para testar propriedades do cálculo de encargos (por exemplo: o valor final nunca é negativo; pagar antecipado nunca custa mais que pagar no prazo).

**Perguntas de entrevista**

- Como você define a estratégia de testes de um microsserviço novo?
- Quando um mock é uma má ideia?
- Sua suíte de testes demora 40 minutos. O que você faz?
- Cobertura de 90% significa que o código está bem testado?

**Recursos:** *Unit Testing: Principles, Practices, and Patterns* (Vladimir Khorikov) — o melhor livro do tema; documentação do Testcontainers; *Test Driven Development: By Example* (Kent Beck).

**Entregável:** pasta `05-testing-quality/` com exemplos de cada tipo de teste e um documento curto de "estratégia de testes" para o projeto integrador.

## 6. Spring a fundo

O objetivo é entender o que o Spring faz por baixo, para que nenhum comportamento do framework te surpreenda em produção.

**Conceitos, na ordem de estudo**

1. **IoC container:** `ApplicationContext`, definição e ciclo de vida dos beans, escopos, `BeanPostProcessor`, injeção por construtor e por que ela é preferível.
2. **Proxies e AOP:** proxies JDK vs CGLIB, como `@Transactional`, `@Cacheable` e `@Async` funcionam, por que chamadas internas (`this.metodo()`) ignoram as anotações.
3. **Auto-configuration:** `@Conditional*`, como o Spring Boot decide o que configurar, `--debug` e o relatório de condições, como criar um starter próprio.
4. **Transações:** propagação (`REQUIRED`, `REQUIRES_NEW`, `NESTED`), isolamento, rollback em checked exceptions, `readOnly`, transações e eventos (`@TransactionalEventListener`).
5. **Spring Data JPA:** ciclo de vida das entidades (persistence context), dirty checking, lazy loading e `LazyInitializationException`, problema N+1, `@EntityGraph`, projeções, batch inserts.
6. **Spring Security:** cadeia de filtros, autenticação vs autorização, resource server com JWT, method security, CORS e CSRF.
7. **Web:** ciclo de uma requisição no Spring MVC, tratamento global de erros (`@ControllerAdvice`, Problem Details RFC 9457), validação, WebFlux em nível conceitual e quando (não) usar.
8. **Operação:** Actuator, Micrometer, graceful shutdown, configuração externalizada e profiles.
9. **Novidades (duas aulas: 6.9 Spring Boot 3 e 6.10 Spring Boot 4 e Spring Framework 7):** Spring Boot 3.x e 4 (versionamento de API nativo, JSpecify, Jackson 3, resiliência no core), `RestClient`, suporte a virtual threads, Spring Modulith, native image com GraalVM.

**Erros comuns**

- `@Transactional` em método privado ou chamado de dentro da mesma classe.
- Open Session in View ligado (padrão do Spring Boot), escondendo queries N+1 na camada web.
- `FetchType.EAGER` para "resolver" `LazyInitializationException`.
- Chamadas HTTP externas dentro de uma transação de banco, segurando conexões.

**Exercícios**

- *Básico:* ative o relatório de auto-configuration de um projeto seu e explique por que 5 beans foram criados.
- *Intermediário:* escreva testes que demonstram 4 casos em que `@Transactional` não funciona (método privado, chamada interna, exceção checked, exceção capturada) e corrija cada um.
- *Intermediário:* ative o log de SQL num endpoint de listagem, encontre o N+1, corrija com fetch join ou `@EntityGraph` e meça a diferença no número de queries.
- *Avançado:* crie um starter `auditoria-spring-boot-starter` que registra automaticamente quem alterou cada entidade, com auto-configuration condicional e propriedades configuráveis.
- *Avançado:* desligue o Open Session in View no projeto integrador e corrija tudo o que quebrar.

**Perguntas de entrevista**

- Como funciona o `@Transactional` por dentro?
- Qual a diferença entre `REQUIRED` e `REQUIRES_NEW` e quando usar o segundo?
- Como você resolveria um problema N+1?
- O que acontece desde a chegada de uma requisição HTTP até o seu controller?

**Recursos:** documentação oficial do Spring Framework (seções Core e Data Access), cursos da Spring Academy, palestras de Josh Long e de Thorben Janssen sobre Hibernate, livro *High-Performance Java Persistence* (Vlad Mihalcea).

**Entregável:** pasta `06-spring-deep-dive/` com o starter de auditoria publicado como dependência e os testes que demonstram as armadilhas de `@Transactional`.

## 7. Bancos de dados relacionais a fundo

O objetivo é fazer queries rápidas e garantir dados corretos sob concorrência, sem depender do ORM para pensar por você.

**Conceitos, na ordem de estudo**

1. **Como o banco guarda dados:** páginas, heap, WAL; por que acesso sequencial e aleatório têm custos tão diferentes.
2. **Índices:** B-tree, índices compostos e a ordem das colunas, índices de cobertura, parciais e por expressão, GIN/GiST para JSON e texto, o custo dos índices na escrita.
3. **Plano de execução:** `EXPLAIN ANALYZE`, seq scan vs index scan vs bitmap scan, nested loop vs hash join vs merge join, estatísticas e `ANALYZE`.
4. **Transações e isolamento:** ACID na prática, níveis de isolamento, anomalias (dirty read, non-repeatable read, phantom, lost update, write skew), MVCC no PostgreSQL.
5. **Locks:** lock otimista (`@Version`), pessimista (`SELECT ... FOR UPDATE`, `SKIP LOCKED` para filas), deadlocks no banco, advisory locks.
6. **Modelagem:** normalização e quando desnormalizar, chaves naturais vs surrogate, UUID vs sequência (e UUIDv7), tipos certos para dinheiro (`numeric`, nunca `float`).
7. **Conexões:** pool (HikariCP), dimensionamento, conexões presas por transações longas.
8. **Migrações sem downtime:** Flyway ou Liquibase, padrão expand-contract, criar índices com `CONCURRENTLY`, backfill em lotes.
9. **Escala:** particionamento de tabelas, read replicas e lag de replicação, VACUUM e bloat.
10. **Backup e recuperação:** backup lógico e físico, point-in-time recovery, por que réplica não é backup, testes de restauração.

**Erros comuns**

- Criar índice em toda coluna "por garantia".
- Guardar dinheiro em `double`/`float`.
- Transações longas que seguram locks e conexões.
- Migração que trava uma tabela grande em produção (`ALTER TABLE` com rewrite, índice sem `CONCURRENTLY`).

**Exercícios**

- *Básico:* gere uma tabela de faturas com 10 milhões de linhas (`generate_series`), escreva 5 queries típicas e otimize cada uma com `EXPLAIN ANALYZE`, registrando tempo antes e depois.
- *Intermediário:* reproduza um lost update com dois clientes atualizando o saldo de uma conta; corrija com lock otimista e com lock pessimista e compare o comportamento sob alta concorrência.
- *Intermediário:* implemente uma fila de jobs no PostgreSQL com `FOR UPDATE SKIP LOCKED` e vários workers concorrentes.
- *Avançado:* reproduza write skew no isolamento `REPEATABLE READ` (ex.: dois plantonistas saindo do plantão ao mesmo tempo) e corrija com `SERIALIZABLE` ou com uma restrição explícita.
- *Avançado:* faça uma migração expand-contract completa (renomear coluna com dados) numa tabela grande, com a aplicação rodando e recebendo escrita durante todo o processo.

**Perguntas de entrevista**

- Uma query ficou lenta de repente. Como você investiga?
- Por que a ordem das colunas num índice composto importa?
- Explique lock otimista e pessimista e quando usar cada um.
- Como você adiciona uma coluna obrigatória numa tabela de 500 milhões de linhas sem downtime?

**Recursos:** site *Use The Index, Luke* (gratuito, de Markus Winand), documentação do PostgreSQL (capítulos de MVCC e de índices), *High-Performance Java Persistence* (Vlad Mihalcea), blog e vídeos de Hussein Nasser.

**Entregável:** pasta `07-relational-databases/` (o código de aplicação vai para o projeto integrador) com os scripts de geração de dados, as queries antes e depois, a fila com `SKIP LOCKED` e um README com as lições de cada otimização.

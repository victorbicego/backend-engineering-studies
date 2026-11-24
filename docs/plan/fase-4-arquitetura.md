# Fase 4 — Arquitetura

Aqui o foco sai do código e vai para decisões de sistema: onde cortar, o que aceitar como custo e como explicar a escolha.

## 20. Estilos arquiteturais e trade-offs

O objetivo é escolher a arquitetura pelo problema, pelo time e pela organização, e conseguir explicar o que se ganha e o que se perde em cada opção.

**Conceitos, na ordem de estudo**

1. **O que é arquitetura:** as decisões caras de mudar; atributos de qualidade (características arquiteturais) como escalabilidade, disponibilidade, manutenibilidade, testabilidade, custo, segurança.
2. **Trade-offs:** não existe melhor arquitetura, só a menos ruim para o contexto; como os atributos competem entre si.
3. **Arquitetura em camadas:** a mais comum, seus limites (acoplamento ao banco, "camadas anêmicas").
4. **Hexagonal, Onion e Clean Architecture:** domínio no centro, ports e adapters, inversão de dependência; quando vale e quando é cerimônia demais.
5. **Monólito modular:** módulos com fronteiras fortes dentro de um único deploy, comunicação por interfaces e eventos, Spring Modulith; por que costuma ser o melhor ponto de partida.
6. **Microsserviços:** benefícios reais (deploy e escala independentes, autonomia de times) e custos (rede, consistência, operação, testes); pré-requisitos organizacionais.
7. **Arquitetura orientada a eventos:** broker vs mediator, acoplamento temporal, consistência eventual.
8. **Serverless:** quando encaixa (cargas irregulares, glue code) e quando não (latência previsível, processos longos).
9. **Lei de Conway:** a arquitetura reflete a estrutura de comunicação da organização; o "inverse Conway maneuver".
10. **Granularidade de serviços:** forças que pedem separar (volatilidade, escala, segurança) e que pedem juntar (transações, dados compartilhados, fluxo de trabalho).

**Erros comuns**

- Microsserviços com um time pequeno, gerando um "monólito distribuído".
- Serviços que compartilham o mesmo banco de dados.
- Escolher arquitetura por currículo ou moda, sem atributos de qualidade definidos.
- Clean Architecture com 7 camadas para um CRUD simples.

**Exercícios**

- *Básico:* para o sistema em que você trabalha, liste os 5 atributos de qualidade mais importantes em ordem e justifique com o negócio.
- *Intermediário:* construa um monólito modular no domínio de cobrança com Spring Modulith, como experimento em `20-architecture-styles/` (os 3 serviços da Fase 2 continuam existindo); escreva testes que verificam que os módulos só se comunicam pelas APIs públicas e eventos, e gere a documentação dos módulos.
- *Intermediário:* reorganize um dos serviços do projeto integrador em arquitetura hexagonal, com o domínio sem nenhuma dependência do Spring ou do JPA, e verifique com ArchUnit.
- *Avançado:* escreva uma análise de duas páginas: para o mesmo sistema, compare monólito modular, microsserviços e serverless em cada atributo de qualidade, com recomendação final e condições que mudariam a decisão.
- *Avançado:* identifique no seu trabalho um ponto onde a arquitetura reflete (ou contradiz) a estrutura dos times e escreva a sua análise.

**Perguntas de entrevista**

- Quando você não usaria microsserviços?
- O que é um monólito distribuído e como evitá-lo?
- Como você decide a granularidade de um serviço?
- Explique arquitetura hexagonal e o problema que ela resolve.

**Recursos:** *Fundamentals of Software Architecture* (Richards e Ford, 2ª edição) — a melhor introdução; *Software Architecture: The Hard Parts* (Ford, Richards, Sadalage, Dehghani); *Building Microservices* (Sam Newman, 2ª edição); *Monolith to Microservices* (Sam Newman); documentação do Spring Modulith.

**Entregável:** pasta `20-architecture-styles/` com o monólito modular do experimento e a análise comparativa de arquiteturas no README; a decisão final sobre o projeto integrador (manter os serviços ou consolidar) fica registrada num ADR.

## 21. Domain-Driven Design

O objetivo é usar o conhecimento do negócio para decidir onde cortar sistemas e times, e modelar regras complexas de forma que o código fale a língua do negócio.

**Conceitos, na ordem de estudo**

1. **Por que DDD:** a complexidade real está no domínio e não na tecnologia; DDD vale para domínios complexos, não para CRUD.
2. **Linguagem ubíqua:** termos iguais no código, nas conversas e nos documentos; o mesmo termo pode significar coisas diferentes em contextos diferentes (ex.: "cliente" para cobrança e para marketing).
3. **Subdomínios:** core (o diferencial do negócio, onde investir), supporting e generic (comprar ou usar pronto).
4. **Bounded contexts:** fronteiras onde um modelo é válido; relação com serviços, módulos e times.
5. **Context mapping:** padrões de relação (partnership, customer-supplier, conformist, anti-corruption layer, open host service, published language, shared kernel) e o que cada um diz sobre poder e dependência entre times.
6. **Event Storming:** big picture para descobrir o domínio, process level e design level; como conduzir uma sessão.
7. **DDD tático:** entidades, value objects (prefira-os), agregados como fronteira de consistência (regras de tamanho e de referência por ID), eventos de domínio, repositórios, serviços de domínio.
8. **Invariantes:** regras que nunca podem ser violadas e por isso ficam dentro do agregado.
9. **Domínio rico vs anêmico:** comportamento junto dos dados, quando um modelo anêmico é aceitável.
10. **DDD e microsserviços:** um bounded context pode virar um ou alguns serviços, mas o inverso (vários contextos num serviço) costuma dar problema.

**Erros comuns**

- Começar pelo DDD tático (entidades, repositórios) sem fazer o estratégico.
- Agregados enormes que travam o banco em concorrência.
- Um modelo único de "Cliente" compartilhado por toda a empresa.
- Entidades anêmicas com toda a regra em services de 2.000 linhas.

**Exercícios**

- *Básico:* monte um glossário de linguagem ubíqua do seu domínio de trabalho, com 20 termos; marque os que têm significados diferentes em áreas diferentes.
- *Intermediário:* faça um Event Storming big picture (sozinho no Miro ou com colegas) do ciclo completo de uma cobrança, do registro da dívida ao encerramento, e identifique os bounded contexts que aparecem.
- *Intermediário:* desenhe o context map do sistema da sua empresa com os padrões de relação entre contextos e indique onde há problemas (contextos acoplados demais, ausência de ACL).
- *Avançado:* modele o agregado `AcordoDePagamento` (parcelas, valores, vencimentos, quebra de acordo) com value objects para dinheiro e datas, invariantes protegidas e eventos de domínio; escreva testes que tentam violar cada invariante.
- *Avançado:* reorganize os módulos do projeto integrador segundo os bounded contexts descobertos e documente o context map.

**Perguntas de entrevista**

- O que é um bounded context e como ele se relaciona com microsserviços?
- Como você define o tamanho de um agregado?
- Quando DDD não vale a pena?
- Como você integraria seu domínio com um sistema legado que tem um modelo ruim?

**Recursos:** *Learning Domain-Driven Design* (Vlad Khononov) — a introdução mais prática; *Implementing Domain-Driven Design* (Vaughn Vernon); *Domain-Driven Design* (Eric Evans, o livro azul); *Introducing EventStorming* (Alberto Brandolini); repositório ddd-crew no GitHub (modelos gratuitos de context map e canvas).

**Entregável:** pasta `21-domain-driven-design/` com o Event Storming (imagem ou export), o context map, o glossário e o agregado com testes.

## 22. Modernização de sistemas legados

O objetivo é mudar sistemas grandes e críticos em etapas pequenas e reversíveis, sem parar o negócio e sem o "grande rewrite" que quase sempre fracassa.

**Conceitos, na ordem de estudo**

1. **Por que rewrites fracassam:** regras escondidas no código antigo, o negócio não para enquanto você reescreve, entrega de valor só no fim.
2. **Entender antes de mudar:** arqueologia de código, testes de caracterização, mapear dependências e fluxos de dados, análise de hotspots (código que muda muito e é complexo).
3. **Strangler Fig:** interceptar chamadas e desviar funcionalidade por funcionalidade para o sistema novo, até o antigo poder ser desligado.
4. **Anti-corruption layer:** traduzir o modelo legado para o seu, sem deixar ele contaminar o novo sistema.
5. **Branch by abstraction:** trocar uma implementação interna atrás de uma abstração, com as duas convivendo.
6. **Migração de dados:** CDC do banco legado, eventos, backfill, reconciliação e verificação de paridade, corte final e plano de volta; dupla escrita na aplicação como a opção mais frágil.
7. **Execução paralela:** rodar o sistema novo em modo sombra, comparando resultados com o antigo antes de virar a chave (padrão usado pelo GitHub com a biblioteca Scientist).
8. **Decomposição de monólitos:** por onde começar (funcionalidades de borda, pouco acopladas, ou de grande valor), extrair dados junto com o código.
9. **Dívida técnica:** classificar (deliberada, acidental), medir impacto, priorizar com o negócio.
10. **Gestão da migração:** marcos visíveis, métricas de progresso, como manter o apoio da gestão ao longo de meses.

**Erros comuns**

- Propor reescrever tudo do zero.
- Extrair o código para um serviço novo, mas deixar os dados no banco compartilhado.
- Migrar sem métricas que comprovem que o novo se comporta igual ao antigo.
- Migração sem fim: o sistema novo e o antigo convivendo para sempre.

**Exercícios**

- *Básico:* escreva testes de caracterização para um módulo antigo e confuso do seu trabalho, capturando o comportamento atual, inclusive o "errado".
- *Intermediário:* no projeto integrador, simule um "legado" (um serviço com modelo ruim) e extraia uma funcionalidade dele com Strangler Fig: um gateway (Spring Cloud Gateway) roteia gradualmente o tráfego por porcentagem para o serviço novo.
- *Intermediário:* implemente uma anti-corruption layer entre o serviço novo e o legado, traduzindo modelos e códigos de status.
- *Avançado:* migre os dados de uma tabela do legado para o serviço novo com CDC, rodando os dois em paralelo, com um job de reconciliação que reporta divergências; defina os critérios para o corte final.
- *Avançado:* escreva um plano de modernização de verdade para um sistema do seu trabalho: estado atual, alvo, etapas reversíveis, riscos, métricas de progresso e como cada etapa entrega valor.

**Perguntas de entrevista**

- Como você migraria um monólito de 10 anos para outra arquitetura sem parar o negócio?
- Como garantir que o sistema novo calcula igual ao antigo?
- O que você faz com os dados ao extrair um serviço de um monólito?
- Como você convence a gestão a investir em dívida técnica?

**Recursos:** *Monolith to Microservices* (Sam Newman), *Working Effectively with Legacy Code* (Michael Feathers), *Kill It with Fire* (Marianne Bellotti), *Your Code as a Crime Scene* (Adam Tornhill) para análise de hotspots, artigo de Martin Fowler sobre Strangler Fig.

**Entregável:** o legado simulado e o serviço extraído no projeto integrador, com o gateway de roteamento, a ACL, o job de reconciliação e o plano de modernização.

## 23. System design

O objetivo é conduzir com segurança o design de um sistema do zero, numa entrevista de 45 minutos ou no início de um projeto real, juntando tudo o que você estudou nas fases anteriores.

**Conceitos, na ordem de estudo**

1. **O método (use sempre a mesma estrutura):**
   1. Esclarecer requisitos funcionais e não funcionais (escala, latência, consistência, disponibilidade) — cerca de 5 minutos.
   2. Estimativas de capacidade — 5 minutos.
   3. API e modelo de dados — 5 minutos.
   4. Arquitetura de alto nível — 10 minutos.
   5. Aprofundar 1 ou 2 componentes críticos — 15 minutos.
   6. Gargalos, falhas e evolução — 5 minutos.
2. **Estimativas de guardanapo:** números de latência que todo engenheiro deve saber, conversão de usuários diários em requisições por segundo, armazenamento por ano, banda; arredondar sem medo.
3. **Blocos de construção:** load balancers (L4 vs L7), API gateway, cache e CDN, filas e streams, bancos relacionais e NoSQL, armazenamento de objetos, busca, workers.
4. **Padrões recorrentes:** leitura intensa vs escrita intensa, fan-out na escrita vs na leitura, geração de IDs únicos distribuídos, rate limiting, hashing consistente, processamento assíncrono com filas, consistência entre serviços.
5. **Requisitos não funcionais na prática:** disponibilidade em "noves" e o que significa em minutos por mês, consistência forte vs eventual por funcionalidade, multi-região.
6. **Comunicação:** pensar em voz alta, desenhar, verificar com o entrevistador, explicitar trade-offs ("escolhi X, perdendo Y, porque Z"); nível staff: além do desenho, falar de evolução, custo, operação, migração do sistema atual e impacto nos times.
7. **Exemplo completo:** um design de ponta a ponta (sistema de lembretes de cobrança) seguindo o método.

**Erros comuns**

- Começar a desenhar sem perguntar requisitos.
- Jogar todas as tecnologias que conhece no desenho sem justificar.
- Não fazer nenhuma estimativa de escala.
- Ficar em silêncio pensando; o entrevistador avalia o raciocínio.

**Exercícios** (para cada sistema: documento de 1 página + diagrama, depois explicação em voz alta em 45 minutos, gravando se possível)

- *Básico:* encurtador de URL; rate limiter distribuído; sistema de armazenamento chave-valor simples.
- *Intermediário:* sistema de notificações multicanal (e-mail, SMS, push) com preferências e limites por usuário; agendador de jobs distribuído; sistema de cobrança com régua de contato (lembretes, escalonamento por atraso, acordos de pagamento).
- *Intermediário:* sistema de pagamentos com idempotência, integração com provedores externos e conciliação diária.
- *Avançado:* feed de notícias de uma rede social; chat em tempo real com status online; sistema de reservas (hotéis ou ingressos) com alta concorrência no mesmo item.
- *Avançado:* faça pelo menos 5 mock interviews com outras pessoas (colegas, comunidades brasileiras de tecnologia em Berlim, ou plataformas de mock interview) e anote os feedbacks.

**Perguntas de entrevista**

- Desenhe um sistema de pagamentos que nunca cobre duas vezes.
- Desenhe um rate limiter para uma API usada por milhares de clientes.
- Como seu design mudaria se o tráfego aumentasse 100 vezes?
- Onde está o ponto único de falha do seu desenho?

**Recursos:** System Design Primer (GitHub, gratuito), *System Design Interview* volumes 1 e 2 (Alex Xu), blog e newsletter ByteByteGo, Hello Interview (guias gratuitos e mock interviews), blogs de engenharia de empresas (Uber, Netflix, Stripe, Zalando, Delivery Hero).

**Entregável:** pasta `23-system-design/` com um documento e um diagrama por sistema praticado, e as anotações das mock interviews.

## 24. Decisões e documentação de arquitetura

O objetivo é tomar decisões de arquitetura de forma transparente, registrá-las de modo que o time entenda o porquê anos depois, e garantir que a arquitetura não se degrade com o tempo.

**Conceitos, na ordem de estudo**

1. **Decisões arquiteturais:** o que é significativo o suficiente para registrar (difícil de reverter, afeta vários times, tem trade-offs relevantes).
2. **ADRs (Architecture Decision Records):** formato (contexto, decisão, alternativas consideradas, consequências), status (proposta, aceita, substituída), onde guardar (no repositório, junto do código).
3. **Modelo C4:** quatro níveis de diagrama (contexto, containers, componentes, código), notação simples, diagramas como código (Structurizr DSL, PlantUML, Mermaid).
4. **Documentação viva:** arc42 como modelo de documento de arquitetura, documentação gerada do código (Spring Modulith, OpenAPI), docs-as-code.
5. **RFCs e design docs:** quando escrever, estrutura, processo de revisão com prazos e responsáveis pela decisão.
6. **Avaliação de arquitetura:** cenários de atributos de qualidade, ATAM simplificado, revisões de arquitetura leves.
7. **Fitness functions:** testes automáticos que protegem características da arquitetura (ArchUnit para dependências, testes de performance no CI, limites de tamanho de módulo).
8. **Governança leve:** padrões e "golden paths" em vez de aprovação centralizada, tech radar.
9. **Dívida técnica arquitetural:** identificar, registrar, priorizar e comunicar em termos de risco para o negócio.

**Erros comuns**

- Decisões importantes tomadas em reuniões sem registro algum.
- ADRs que registram só a decisão, sem as alternativas e o motivo.
- Diagramas desatualizados que ninguém confia (por isso, diagramas como código).
- Arquiteto como "torre de marfim" que aprova tudo e vira gargalo.

**Exercícios**

- *Básico:* escreva 5 ADRs para decisões já tomadas no projeto integrador (ex.: Kafka em vez de RabbitMQ, serviços separados em vez de monólito modular, PostgreSQL, Outbox, Keycloak).
- *Intermediário:* desenhe os níveis 1, 2 e 3 do C4 do sistema em que você trabalha usando Structurizr DSL ou Mermaid, versionados no repositório.
- *Intermediário:* escreva 5 fitness functions para o projeto integrador (regras de dependência com ArchUnit, nenhum ciclo entre módulos, tempo máximo de resposta num teste de carga no CI).
- *Avançado:* monte um tech radar para o seu time (adotar, experimentar, avaliar, evitar) com justificativa de cada item e apresente ao time.
- *Avançado:* proponha formalmente a adoção de ADRs no seu time de trabalho, com modelo, processo e o primeiro ADR já escrito.

**Perguntas de entrevista**

- Como você documenta decisões de arquitetura?
- Como evitar que a arquitetura se degrade ao longo dos anos?
- Conte de uma decisão de arquitetura que você tomou e depois teve que reverter. O que aprendeu?
- Como você garante que vários times sigam padrões sem virar um gargalo de aprovação?

**Recursos:** site adr.github.io (modelos de ADR), c4model.com (gratuito, de Simon Brown), modelo arc42 (gratuito), *Building Evolutionary Architectures* (Ford, Parsons, Kua, Sadalage, 2ª edição), Thoughtworks Technology Radar.

**Entregável:** pasta `docs/` no projeto integrador com os ADRs, os diagramas C4 como código, as fitness functions e o tech radar.

# Fase 2 — Sistemas distribuídos

Os tópicos desta fase são os que mais pesam em entrevistas de sênior e os que mais causam incidentes em produção. Os entregáveis ficam na pasta do tópico (`NN-nome-do-tópico/`); o código de aplicação dos tópicos 8, 9, 11, 12 e 13 vai para o projeto integrador, e o código do tópico 10 ganha um módulo Maven próprio neste repositório quando o tópico for estudado.

## 8. Design de APIs e integração

O objetivo é desenhar APIs que outros times usam sem dúvidas, que toleram retries e que evoluem sem quebrar clientes.

**Conceitos, na ordem de estudo**

1. **REST de verdade:** recursos e verbos, status codes corretos (201, 202, 204, 409, 422, 429), Problem Details (RFC 9457) para erros, HATEOAS em nível conceitual.
2. **Paginação, filtros e ordenação:** offset vs cursor (keyset), por que offset degrada em tabelas grandes.
3. **Idempotência:** métodos idempotentes por natureza, idempotency keys em `POST`, armazenamento e expiração das chaves, respostas repetidas.
4. **Concorrência na API:** ETags e `If-Match` para evitar lost updates.
5. **Contract-first:** OpenAPI como fonte da verdade, geração de código, revisão de contratos antes da implementação.
6. **Evolução e versionamento:** mudanças compatíveis e incompatíveis, versionamento por URL ou header, depreciação com header `Sunset`, tolerant reader.
7. **Outros estilos:** gRPC e Protocol Buffers (streaming, performance, compatibilidade de schema), GraphQL (quando faz sentido), webhooks (assinatura, retries, idempotência no receptor).
8. **Integração com terceiros:** timeouts, rate limits, anti-corruption layer, conciliação quando o parceiro não confirma.
9. **Operação de APIs:** API gateway, autenticação (OAuth2 client credentials entre serviços), rate limiting por cliente, documentação.

**Erros comuns**

- Retornar 200 com `{"error": ...}` no corpo.
- `POST` de pagamento sem idempotência: um timeout seguido de retry cobra duas vezes.
- Expor a entidade JPA diretamente como resposta da API.
- Remover ou renomear campos sem versionar.

**Exercícios**

- *Básico:* escreva o OpenAPI completo de uma API de faturas (criar, consultar, listar com cursor, cancelar) antes de qualquer código e gere os stubs do servidor.
- *Intermediário:* implemente idempotency keys no `POST /pagamentos`: guarde chave, hash do corpo e resposta; trate requisições simultâneas com a mesma chave e corpo diferente com a mesma chave. Prove com testes.
- *Intermediário:* implemente paginação por cursor e compare com offset numa tabela de 10 milhões de linhas, acessando a página 50.000.
- *Avançado:* exponha o mesmo serviço em REST e gRPC; meça latência e tamanho de payload com carga; escreva quando escolheria cada um.
- *Avançado:* implemente um emissor de webhooks com assinatura HMAC, retries com backoff e um receptor idempotente.

**Perguntas de entrevista**

- Como você garante que um pagamento não seja processado duas vezes?
- Como você faria uma mudança incompatível numa API usada por 20 clientes?
- REST ou gRPC para comunicação entre serviços internos? Justifique.
- Como você desenharia a paginação de uma API com milhões de registros?

**Recursos:** *API Design Patterns* (JJ Geewax), guias de API do Google (AIP) e da Zalando (RESTful API Guidelines, de uma empresa de Berlim), documentação da Stripe sobre idempotência — referência no assunto.

**Entregável:** pasta `08-api-design-integration/` (o código de aplicação vai para o projeto integrador) com o contrato OpenAPI, a implementação com idempotência e cursor e o emissor e receptor de webhooks.

## 9. Mensageria e arquitetura orientada a eventos

O objetivo é construir fluxos assíncronos em que nenhum evento se perde, nenhum é processado em duplicidade com efeito colateral, e os serviços ficam consistentes sem transação distribuída.

**Conceitos, na ordem de estudo**

1. **Por que assíncrono:** desacoplamento temporal, absorver picos, custo em complexidade e consistência eventual.
2. **Filas vs logs:** RabbitMQ/SQS (mensagem consumida e removida) vs Kafka (log retido, releitura, vários consumidores).
3. **Kafka a fundo:** tópicos, partições e chave de particionamento, ordenação só dentro da partição, consumer groups e rebalanceamento (incluindo o novo protocolo do Kafka 4 e o KRaft), offsets e commit, retenção e compaction, replicação e `acks`.
4. **Garantias de entrega:** at-most-once, at-least-once, exactly-once (o que o Kafka realmente garante e o que não garante fora dele).
5. **Dual write e Outbox:** por que salvar no banco e publicar no Kafka na mesma operação é um bug; Outbox com polling ou com CDC (Debezium).
6. **Consumidores idempotentes:** deduplicação por ID do evento, operações naturalmente idempotentes, inbox pattern.
7. **Tratamento de falhas:** retries, backoff, dead letter topic, poison messages, reprocessamento.
8. **Design de eventos:** event notification vs event-carried state transfer, schemas (Avro ou Protobuf com Schema Registry), evolução compatível, versionamento.
9. **Sagas:** coreografia vs orquestração, compensações, estados intermediários visíveis.
10. **Event sourcing e CQRS:** quando valem a complexidade (auditoria forte, histórico) e quando não.

**Erros comuns**

- Publicar o evento antes do commit no banco (ou depois, sem garantia).
- Assumir ordem global de mensagens no Kafka.
- Consumidor que não é idempotente com at-least-once.
- Eventos com o modelo interno do banco, que acoplam todos os consumidores.

**Exercícios**

- *Básico:* suba Kafka com Docker Compose; crie produtor e consumidor com Spring Kafka; derrube o consumidor no meio do processamento e observe reprocessamento e rebalanceamento.
- *Intermediário:* implemente o Outbox: a criação de fatura grava a fatura e o evento na mesma transação; um publicador envia ao Kafka. Mate o serviço entre os dois passos e prove que nada se perde.
- *Intermediário:* faça o consumidor de notificações idempotente com uma tabela de eventos processados; envie o mesmo evento 5 vezes e prove que só um e-mail sai.
- *Avançado:* implemente uma Saga orquestrada de pagamento (reservar limite, cobrar, emitir recibo) com compensação em cada falha e testes para cada cenário.
- *Avançado:* adicione Schema Registry com Avro, evolua o schema de forma compatível e depois tente uma mudança incompatível para ver o registry recusar.

**Perguntas de entrevista**

- Como garantir que um evento é publicado se, e somente se, a transação no banco fez commit?
- Como manter a ordem dos eventos de um mesmo cliente no Kafka?
- Exactly-once existe? O que o Kafka entrega de fato?
- Coreografia ou orquestração numa saga: como você decide?

**Recursos:** *Kafka: The Definitive Guide* (2ª edição), cursos gratuitos do Confluent Developer, microservices.io de Chris Richardson (padrões Outbox e Saga), *Designing Event-Driven Systems* (Ben Stopford, gratuito pela Confluent).

**Entregável:** pasta `09-messaging-event-driven/` (o código de aplicação vai para o projeto integrador) com Outbox, consumidor idempotente, dead letter topic e a Saga de pagamento, com um diagrama do fluxo no README.

## 10. Fundamentos de sistemas distribuídos

O objetivo é raciocinar corretamente sobre o que acontece quando a rede falha, um nó fica lento ou dois nós discordam, que é o normal num sistema distribuído.

**Conceitos, na ordem de estudo**

1. **As falácias da computação distribuída:** a rede não é confiável, latência não é zero, a banda não é infinita, a topologia muda.
2. **Modelos de falha:** crash, omissão, timeout ambíguo (a outra ponta processou ou não?), falhas parciais, nós lentos (gray failures).
3. **Replicação:** líder-seguidor, multi-líder, sem líder (estilo Dynamo); replicação síncrona vs assíncrona; lag de replicação e seus efeitos.
4. **Modelos de consistência:** linearizabilidade, consistência causal, read-your-writes, monotonic reads, consistência eventual.
5. **CAP e PACELC:** o que o CAP realmente diz (e o que não diz) e por que o PACELC (latência vs consistência no caso normal) é mais útil no dia a dia.
6. **Quorum:** R + W > N, sloppy quorum, hinted handoff.
7. **Tempo e ordem:** por que relógios físicos não ordenam eventos, relógios lógicos (Lamport), vector clocks, Hybrid Logical Clocks.
8. **Consenso:** o problema, Raft (eleição de líder, replicação de log, termos), onde é usado (etcd, Kafka KRaft, Consul).
9. **Coordenação:** locks distribuídos e leases, fencing tokens, por que Redlock é controverso.
10. **Transações distribuídas:** two-phase commit e seus problemas, por que sagas são a alternativa comum.

**Erros comuns**

- Tratar timeout como falha certa (a operação pode ter acontecido).
- Usar timestamps de máquinas diferentes para decidir "qual veio primeiro".
- Lock distribuído sem fencing token, que permite dois donos ao mesmo tempo após uma pausa de GC.
- Ler de uma réplica logo após escrever no líder e se surpreender com dado antigo.

**Exercícios**

- *Básico:* leia os capítulos de replicação, sharding, transações, problemas de sistemas distribuídos e consistência e consenso de *Designing Data-Intensive Applications* (capítulos 5 a 9 da 1ª edição; 6 a 10 da 2ª edição, de 2026) e escreva um resumo de uma página por capítulo, com um exemplo do seu trabalho para cada conceito.
- *Intermediário:* implemente um lock distribuído com Redis (`SET NX PX`); simule uma pausa longa no dono do lock e mostre dois processos na seção crítica. Corrija com fencing tokens verificados no banco.
- *Intermediário:* use Toxiproxy entre dois serviços para injetar latência, perda de pacotes e corte de conexão; documente como cada serviço reage.
- *Avançado:* configure PostgreSQL com uma réplica assíncrona, reproduza o problema de read-your-writes e implemente uma solução (ler do líder por alguns segundos após uma escrita).
- *Avançado:* faça os labs de Raft do MIT 6.5840 (em Go; vale como exercício de raciocínio, mesmo fora do Java).

**Perguntas de entrevista**

- Explique o teorema CAP com um exemplo real e diga onde ele é mal interpretado.
- Uma chamada a outro serviço deu timeout. O que você sabe e o que você não sabe?
- Como você implementaria um lock distribuído seguro?
- Por que não usar two-phase commit entre microsserviços?

**Recursos:** *Designing Data-Intensive Applications* (Martin Kleppmann) — o livro mais importante deste plano; série de aulas de Kleppmann "Distributed Systems" (gratuita no YouTube, Universidade de Cambridge); artigo "How to do distributed locking" de Kleppmann; site raft.github.io.

**Entregável:** pasta `10-distributed-systems/` com o lock com fencing token, os experimentos com Toxiproxy e os resumos do livro.

## 11. Cache

O objetivo é usar cache para ganhar performance sem criar bugs de dados desatualizados, e saber quando não usar.

**Conceitos, na ordem de estudo**

1. **Quando cachear:** razão leitura/escrita, custo de recalcular, tolerância a dado antigo, hit ratio esperado.
2. **Estratégias:** cache-aside, read-through, write-through, write-behind, refresh-ahead; vantagens e riscos de cada uma.
3. **Invalidação:** TTL, invalidação por evento, versionamento de chaves; por que é "um dos dois problemas difíceis da computação".
4. **Políticas de remoção:** LRU, LFU, W-TinyLFU (usado pelo Caffeine), tamanho máximo.
5. **Problemas clássicos:** cache stampede (thundering herd), cache penetration (consultas a chaves inexistentes), hot keys, inconsistência entre cache e banco em escritas concorrentes.
6. **Cache local vs distribuído:** Caffeine (rápido, por instância, inconsistente entre pods) vs Redis (compartilhado, rede, ponto de falha); cache em duas camadas.
7. **Redis a fundo:** estruturas (string, hash, list, set, sorted set, stream), operações atômicas e Lua, expiração, persistência (RDB, AOF), replicação, Redis Cluster e sharding por hash slot.
8. **Spring Cache:** `@Cacheable`, `@CacheEvict`, chaves, limitações (proxy, sem proteção contra stampede por padrão).
9. **Cache HTTP e CDN:** `Cache-Control`, ETag, cache em borda.

**Erros comuns**

- Adicionar cache sem estratégia de invalidação definida.
- Cachear dados que precisam ser sempre corretos (saldo, limite) sem pensar na consistência.
- Tratar o Redis como banco principal sem pensar em persistência e perda de dados.
- Serviço que cai junto quando o Redis cai, em vez de degradar para o banco.

**Exercícios**

- *Básico:* adicione cache com Caffeine a um endpoint de consulta, meça hit ratio e latência antes e depois com carga.
- *Intermediário:* implemente cache em duas camadas (Caffeine + Redis) com invalidação por evento no Kafka quando o dado muda, para que todos os pods descartem o valor antigo.
- *Intermediário:* simule um stampede (chave popular expirando sob 1.000 requisições simultâneas) e resolva com lock por chave e depois com expiração probabilística antecipada.
- *Avançado:* reproduza a inconsistência clássica de cache-aside (leitura antiga gravada no cache depois de uma escrita nova) e implemente uma solução (delete após commit com atraso, ou versionamento).
- *Avançado:* use estruturas do Redis para três casos: ranking com sorted set, rate limiter com script Lua atômico e fila simples com streams.

**Perguntas de entrevista**

- Como você mantém cache e banco consistentes?
- O que é cache stampede e como evitar?
- O Redis caiu. O que acontece com o seu serviço?
- Cache local ou distribuído para dados de configuração? E para sessões?

**Recursos:** documentação do Redis (seções de data types e de persistência), wiki do Caffeine no GitHub, artigo do Facebook "Scaling Memcache at Facebook" (clássico sobre consistência de cache).

**Entregável:** pasta `11-caching/` (o código de aplicação vai para o projeto integrador) com o cache em duas camadas, a proteção contra stampede e o rate limiter em Lua.

## 12. Resiliência

O objetivo é que a falha de uma dependência afete só o necessário, sem derrubar o seu serviço nem os serviços que dependem dele.

**Conceitos, na ordem de estudo**

1. **Falhas em cascata:** como uma dependência lenta esgota threads e conexões e derruba quem a chama; latência é pior que erro.
2. **Timeouts:** de conexão vs de leitura, orçamento de tempo de ponta a ponta (deadline propagation), como escolher valores com base no p99 da dependência.
3. **Retries:** só em erros transitórios e operações idempotentes, backoff exponencial com jitter, limite de tentativas, retry budget, retries em várias camadas que se multiplicam.
4. **Circuit breaker:** estados (fechado, aberto, meio-aberto), limiares por taxa de erro e lentidão, o que retornar com o circuito aberto.
5. **Bulkhead:** isolar recursos por dependência (pools de threads ou semáforos separados) para uma falha não consumir tudo.
6. **Rate limiting e load shedding:** proteger o próprio serviço de sobrecarga, rejeitar cedo (429/503) em vez de enfileirar até cair, backpressure.
7. **Fallbacks e degradação graciosa:** dado em cache, resposta parcial, funcionalidade desligada; o que é aceitável para o negócio.
8. **Resilience4j:** configuração de cada padrão, ordem de composição, métricas no Micrometer.
9. **Chaos engineering:** hipóteses, experimentos controlados, game days.

**Erros comuns**

- Chamadas HTTP sem timeout configurado (o padrão de vários clientes é infinito ou muito alto).
- Retry imediato e sem jitter, que vira um ataque de negação de serviço contra a dependência em recuperação.
- Retry em operação não idempotente, como uma cobrança.
- Circuit breaker com fallback que esconde falhas sem alertar ninguém.

**Exercícios**

- *Básico:* liste todas as chamadas externas de um serviço do seu trabalho com o timeout atual de cada uma. Provavelmente algumas não têm.
- *Intermediário:* crie um serviço A que chama um B configurável para ficar lento; sob carga, mostre A parando totalmente sem timeout. Adicione timeout, depois circuit breaker, depois bulkhead, medindo a cada passo.
- *Intermediário:* simule 50 clientes fazendo retry sem jitter contra um serviço que volta de uma queda e mostre os picos sincronizados; depois adicione jitter e compare os gráficos.
- *Avançado:* implemente load shedding baseado em concorrência (limite adaptativo) e mostre o serviço mantendo latência estável sob carga 3 vezes maior que a capacidade.
- *Avançado:* conduza um game day no projeto integrador: derrube o Kafka, o Redis e um serviço, um de cada vez; documente hipótese, resultado e correções.

**Perguntas de entrevista**

- Como você escolhe o valor de um timeout?
- Quando um retry piora a situação?
- Explique circuit breaker e bulkhead com um exemplo.
- Seu serviço está recebendo o triplo do tráfego normal. O que deve acontecer?

**Recursos:** *Release It!* (Michael Nygard, 2ª edição) — o livro clássico do tema; artigos da AWS Builders' Library sobre timeouts, retries e backoff com jitter; documentação do Resilience4j.

**Entregável:** pasta `12-resilience/` (o código de aplicação vai para o projeto integrador) com os experimentos e gráficos de antes e depois, e um runbook do game day.

## 13. Dados em escala

O objetivo é escolher e modelar o armazenamento certo para cada padrão de acesso e saber o que muda quando um banco só não basta.

**Conceitos, na ordem de estudo**

1. **Até onde vai o PostgreSQL:** escala vertical, réplicas de leitura, particionamento. A maioria dos sistemas nunca precisa sair dele.
2. **Famílias de NoSQL:** documento (MongoDB), chave-valor (DynamoDB, Redis), colunar largo (Cassandra), grafo (Neo4j), busca (Elasticsearch/OpenSearch), séries temporais. O que cada uma faz bem e o que abre mão.
3. **Modelagem por padrão de acesso:** começar pelas queries e não pelas entidades; desnormalização; single-table design no DynamoDB.
4. **Particionamento e sharding:** por hash, por intervalo, por diretório; escolha da chave; hot partitions; rebalanceamento; consultas que cruzam shards.
5. **Replicação na prática:** réplicas de leitura, lag, failover, multi-região em nível conceitual.
6. **CQRS e modelos de leitura:** separar escrita (normalizada, consistente) de leitura (desnormalizada, otimizada), atualizada por eventos.
7. **Change Data Capture:** Debezium lendo o WAL, enviando para Kafka e alimentando busca, cache ou data warehouse.
8. **Busca:** índice invertido, analisadores, relevância, por que não usar `LIKE '%texto%'` em escala.
9. **OLTP vs OLAP:** por que relatórios pesados não devem rodar no banco transacional; data warehouse, data lake e formatos colunares em nível conceitual.
10. **Dados e regulação:** retenção, direito ao esquecimento do GDPR, anonimização.

**Erros comuns**

- Escolher MongoDB ou Cassandra "porque escala", sem um problema de escala real.
- Modelar DynamoDB como se fosse relacional e precisar de scans.
- Chave de partição com baixa cardinalidade ou concentrada (ex.: data do dia).
- Rodar relatórios pesados no banco principal em horário de pico.

**Exercícios**

- *Básico:* liste os 10 padrões de acesso do domínio de faturas (por cliente, por status, por vencimento, busca por nome) e decida para cada um qual armazenamento atende melhor.
- *Intermediário:* modele o mesmo domínio no DynamoDB com single-table design, atendendo os 10 padrões sem scans. Compare com o modelo relacional.
- *Intermediário:* configure Debezium para capturar mudanças da tabela de faturas e manter um índice no OpenSearch com busca por nome e documento do devedor.
- *Avançado:* desenhe a estratégia de sharding para 1 bilhão de faturas: escolha da chave, como consultar "todas as faturas vencidas de hoje" sem varrer todos os shards e como adicionar shards depois.
- *Avançado:* implemente CQRS no projeto integrador: escrita no PostgreSQL e uma visão de "resumo por cliente" atualizada por eventos, com teste de consistência eventual.

**Perguntas de entrevista**

- Quando você trocaria um banco relacional por um NoSQL? Dê um caso real.
- Como você escolhe a chave de particionamento?
- Como manter um índice de busca sincronizado com o banco principal?
- O time de BI quer rodar relatórios no banco de produção. O que você propõe?

**Recursos:** *Designing Data-Intensive Applications* (modelos de dados, armazenamento e recuperação, sharding, processamento em lote e em stream: capítulos 2, 3, 6, 10 e 11 da 1ª edição; 3, 4, 7, 11 e 12 da 2ª edição), *The DynamoDB Book* (Alex DeBrie), documentação do Debezium, *Database Internals* (Alex Petrov) para quem quiser ir fundo.

**Entregável:** pasta `13-data-at-scale/` (o código de aplicação vai para o projeto integrador) com o modelo DynamoDB, o pipeline de CDC para busca e o documento de estratégia de sharding.

# 13.2 Famílias de NoSQL

| Família | Exemplos | Bom para | Abre mão de |
| --- | --- | --- | --- |
| Documento | MongoDB | Agregados com estrutura variável, lidos e gravados inteiros | Joins; transações entre documentos são mais limitadas e caras |
| Chave-valor | DynamoDB, Redis | Acesso por chave com latência previsível em qualquer escala | Consultas flexíveis; tudo precisa ser planejado pela chave |
| Colunar largo | Cassandra, ScyllaDB | Escrita massiva, séries temporais, multi-região ativo-ativo | Consultas fora da chave de partição; consistência forte |
| Busca | Elasticsearch, OpenSearch | Texto, relevância, filtros combinados, agregações rápidas | Ser a fonte da verdade; transações |
| Grafo | Neo4j | Relações profundas: detecção de fraude, redes de relacionamento | Escala horizontal simples; operações em massa |
| Séries temporais | TimescaleDB (extensão do PostgreSQL, da Tiger Data), InfluxDB | Métricas e eventos ordenados por tempo, com agregações por período | Uso geral |
| Colunar analítico | ClickHouse, BigQuery | Agregações sobre bilhões de linhas | Atualizações frequentes de linhas individuais |
| SQL distribuído (NewSQL) | Spanner, CockroachDB, YugabyteDB, TiDB, Aurora DSQL | SQL com transações ACID entre nós e, em vários deles, entre regiões; escala horizontal sem sharding manual | Latência (o commit precisa de consenso entre nós ou regiões) e, em geral, maturidade de extensões e compatibilidade total com o PostgreSQL |

O SQL distribuído não é "NoSQL", mas entra aqui porque é a resposta padrão para "preciso de SQL **e** escala horizontal **e** várias regiões". Pergunte primeiro se o PostgreSQL da aula 13.1 realmente não basta: o preço é latência em toda escrita e um sistema mais difícil de operar.

Um cuidado com o rótulo "NoSQL": cada família faz escolhas muito diferentes, e o que vale para uma não vale para outra. E vários bancos relacionais hoje oferecem recursos de documento (JSONB), assim como bancos NoSQL oferecem consultas parecidas com SQL.

**Por que esses bancos abrem mão de joins e de transações?** Para escalar horizontalmente com facilidade. Um join entre dados em máquinas diferentes exige trazer os dados pela rede; uma transação entre partições exige coordenação (aula 10.10). Ao exigir que cada operação toque uma única partição (uma chave), o banco pode distribuir os dados por centenas de nós sem coordenação. A restrição é o que permite a escala.

**Documento é igual a "JSON flexível, sem schema"?** O schema continua existindo, só que no código da aplicação, em vez do banco. Documentos de anos diferentes com formatos diferentes convivem na mesma coleção, e o código precisa lidar com todos. "Schemaless" na prática quer dizer "schema implícito e sem validação".

A escolha começa **sempre** pelos padrões de acesso e pelos requisitos (volume, latência, consistência, consultas necessárias), nunca pela tecnologia da moda ou pela vontade de aprender algo novo no projeto de produção.

**Transações hoje:** o MongoDB suporta transações entre documentos desde a versão 4.0 (em replica sets; em clusters com sharding, desde a 4.2), e o DynamoDB tem `TransactWriteItems` (com limites de itens e custo dobrado). Elas existem, mas são mais caras e limitadas que no relacional, e o modelo continua sendo pensado para que a maioria das operações não precise delas.

**Exercício:** para cada família da tabela, encontre um caso de uso no domínio de cobrança (ou num sistema que você conhece) em que ela seria a melhor escolha, e um em que seria uma escolha ruim. Justifique cada um.

- [ ] Sei o ponto forte e a limitação de cada família
- [ ] Sei por que a escolha começa pelos padrões de acesso
- [ ] Sei por que abrir mão de joins e transações permite escalar horizontalmente
- [ ] Sei que "schemaless" significa schema implícito na aplicação
- [ ] Sei quando o SQL distribuído é a alternativa e o que ele cobra

**Versões verificadas em nov/2026:** MongoDB 8.x (transações multi-documento desde a 4.0/4.2), TimescaleDB (Tiger Data), Aurora DSQL, CockroachDB, YugabyteDB, Spanner

---

[← 13.1 Até onde vai o PostgreSQL](01-ate-onde-vai-o-postgresql.md) · [← Índice](README.md) · [13.3 Modelagem por padrão de acesso →](03-modelagem-por-padrao-de-acesso.md)

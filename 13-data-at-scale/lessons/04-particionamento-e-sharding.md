# 13.4 Particionamento e sharding

Quando os dados ou a carga não cabem num nó, eles são divididos em **partições** (também chamadas de shards), cada uma num nó diferente. Três estratégias:

| Estratégia | Como funciona | Vantagem | Problema |
| --- | --- | --- | --- |
| Por hash da chave | `hash(devedor_id) % N` define o shard | Distribuição uniforme | Consultas por intervalo precisam ir a todos os shards |
| Por intervalo | Devedores de A a F no shard 1, de G a M no 2... ou por data | Consultas por intervalo eficientes | Pontos quentes (todas as escritas de hoje no mesmo shard) |
| Por diretório | Uma tabela de mapeamento diz onde está cada chave | Flexível; permite mover clientes grandes | Mais um componente crítico para manter |

A **chave de partição** é a decisão mais importante e a mais difícil de mudar depois. Ela precisa ter **alta cardinalidade** (muitos valores diferentes), **distribuir a carga** de forma equilibrada e estar presente na **maioria das consultas**. Consultas sem a chave viram "scatter-gather": perguntar a todos os shards e juntar as respostas, o que é lento e fica mais lento a cada shard novo.

**Por que é tão difícil mudar depois?** Porque mudar a chave significa mover praticamente todos os dados para outros shards, com o sistema funcionando, mantendo as duas distribuições coerentes durante a migração. É um projeto de meses. Por isso, analise os padrões de acesso (aula 13.3) e o crescimento esperado antes de escolher.

**E as transações?** Operações que tocam dados de um único shard continuam podendo ser transacionais. Operações entre shards voltam aos problemas da aula 10.10. Uma boa chave de partição faz com que as operações de negócio importantes fiquem dentro de um shard: com a chave sendo o devedor, tudo o que acontece com um devedor (dívidas, acordos, pagamentos) fica junto.

**Hot partitions** acontecem quando uma chave concentra tráfego desproporcional: um credor gigante com metade de todas as dívidas, ou a data de hoje como chave. Soluções: escolher outra chave, adicionar um sufixo aleatório para espalhar uma chave quente em várias partições (ao custo de consultar todas elas na leitura), ou tratar clientes enormes separadamente.

Com `hash % N`, adicionar um shard muda o destino de quase todas as chaves. O **hashing consistente** organiza os nós num anel e faz com que adicionar ou remover um nó mova apenas uma fração pequena das chaves. Outra solução comum é criar muitas partições lógicas (por exemplo, 1.024) desde o início e distribuir essas partições entre poucos nós, movendo partições inteiras quando necessário.

**E "todas as dívidas vencidas hoje", se a chave é o devedor?** É uma consulta sem a chave de partição. As opções: aceitar o scatter-gather (perguntar a todos os shards em paralelo) se for rara, como um job diário; manter um índice secundário ou um modelo de leitura particionado por data (aula 13.6); ou enviar os dados para um sistema analítico (aula 13.9). Cada consulta importante sem a chave precisa de uma resposta planejada.

**Sharding no PostgreSQL:** extensões como o Citus distribuem tabelas entre vários nós PostgreSQL, com a mesma interface SQL. Alternativas são bancos distribuídos compatíveis com PostgreSQL (CockroachDB, YugabyteDB) e sharding feito na aplicação. Todas cobram os custos acima; lembre a aula 13.1 antes de chegar aqui.

**Exercício:** desenhe a estratégia de sharding para uma tabela de 1 bilhão de dívidas: escolha da chave (e por que não as alternativas), como responder "todas as dívidas vencidas hoje" sem varrer todos os shards, como lidar com um credor que tem 30% das dívidas, e como adicionar shards no futuro.

- [ ] Sei as três estratégias de particionamento e seus trade-offs
- [ ] Sei escolher uma chave de partição e identificar hot partitions
- [ ] Sei por que usar hashing consistente ou partições lógicas
- [ ] Sei planejar consultas importantes que não usam a chave de partição

---

[← 13.3 Modelagem por padrão de acesso](03-modelagem-por-padrao-de-acesso.md) · [← Índice](README.md) · [13.5 Replicação na prática →](05-replicacao-na-pratica.md)

# 13.4 Particionamento e sharding

Duas palavras que se confundem, e a diferença é pergunta clássica de entrevista:

- **Particionamento** (partições declarativas do PostgreSQL, aula 7.9): a tabela é dividida em partes, mas todas continuam **no mesmo nó**. O ganho é de manutenção e de consulta (partition pruning, `DROP PARTITION` para apagar dados antigos), não de capacidade de escrita.
- **Sharding**: os dados são divididos entre **vários nós**, cada um com a sua fatia. O ganho é de escala de escrita e de armazenamento; o custo são consultas e transações entre shards.

O resto da aula trata de sharding. Quando os dados ou a carga não cabem num nó, eles são divididos em **partições** (também chamadas de shards), cada uma num nó diferente. Três estratégias:

| Estratégia | Como funciona | Vantagem | Problema |
| --- | --- | --- | --- |
| Por hash da chave | `hash(devedor_id) % N` define o shard | Distribuição uniforme | Consultas por intervalo precisam ir a todos os shards |
| Por intervalo | Faixas de data ou de id: janeiro no shard 1, fevereiro no 2... | Consultas por intervalo eficientes | Pontos quentes (todas as escritas de hoje no mesmo shard) |
| Por diretório | Uma tabela de mapeamento diz onde está cada chave | Flexível; permite mover clientes grandes | Mais um componente crítico para manter |

Cuidado com intervalos sobre dados "naturais": dividir devedores por inicial do sobrenome (A a F, G a M...) dá shards muito desiguais, porque a distribuição de iniciais é bem enviesada.

A **chave de partição** é a decisão mais importante e a mais difícil de mudar depois. Ela precisa ter **alta cardinalidade** (muitos valores diferentes), **distribuir a carga** de forma equilibrada e estar presente na **maioria das consultas**. Consultas sem a chave viram "scatter-gather": perguntar a todos os shards e juntar as respostas, o que é lento e fica mais lento a cada shard novo.

**Por que é tão difícil mudar depois?** Porque mudar a chave significa mover praticamente todos os dados para outros shards, com o sistema funcionando, mantendo as duas distribuições coerentes durante a migração. É um projeto de meses. Por isso, analise os padrões de acesso (aula 13.3) e o crescimento esperado antes de escolher.

**E as transações?** Operações que tocam dados de um único shard continuam podendo ser transacionais. Operações entre shards voltam aos problemas da aula 10.10. Uma boa chave de partição faz com que as operações de negócio importantes fiquem dentro de um shard: com a chave sendo o devedor, tudo o que acontece com um devedor (dívidas, acordos, pagamentos) fica junto.

**Hot partitions** acontecem quando uma chave concentra tráfego desproporcional: um credor gigante com metade de todas as dívidas, ou a data de hoje como chave. Soluções: escolher outra chave, adicionar um sufixo aleatório para espalhar uma chave quente em várias partições (ao custo de consultar todas elas na leitura), ou tratar clientes enormes separadamente.

Com `hash % N`, adicionar um shard muda o destino de quase todas as chaves. O **hashing consistente** organiza os nós num anel e faz com que adicionar ou remover um nó mova apenas uma fração pequena das chaves. Outra solução comum é criar muitas partições lógicas (por exemplo, 1.024) desde o início e distribuir essas partições entre poucos nós, movendo partições inteiras quando necessário.

**E "todas as dívidas vencidas hoje", se a chave é o devedor?** É uma consulta sem a chave de partição. As opções: aceitar o scatter-gather (perguntar a todos os shards em paralelo) se for rara, como um job diário; manter um índice secundário ou um modelo de leitura particionado por data (aula 13.6); ou enviar os dados para um sistema analítico (aula 13.9). Cada consulta importante sem a chave precisa de uma resposta planejada.

**O que quebra quando você faz sharding:**

- **Resharding:** mudar o número de shards (ou a chave) com o sistema no ar, mantendo leituras e escritas corretas durante a migração.
- **Unicidade global:** uma restrição `UNIQUE` que não inclui a chave de shard (por exemplo, o documento do devedor, se o shard é o `credor_id`) não pode ser verificada por um único nó.
- **Índices secundários globais:** ou ficam locais a cada shard (consulta em todos) ou são mantidos como outra estrutura distribuída, com custo de escrita e consistência.
- **IDs:** sequências por shard colidem; use UUID/ULID ou um gerador com o shard embutido.
- **Joins e transações entre shards:** viram scatter-gather e protocolos de coordenação (aula 10.10).
- **Backup e restauração consistentes** de vários nós ao mesmo ponto no tempo.

**Alternativas ao sharding feito à mão:** o **Citus** distribui tabelas entre vários nós PostgreSQL, com a mesma interface SQL; o **Vitess** faz o mesmo para MySQL; o **Aurora PostgreSQL Limitless Database** é sharding gerenciado e compatível com PostgreSQL na AWS (confira na documentação os limites e as versões suportadas); e há bancos distribuídos como CockroachDB e YugabyteDB (aula 13.2). Por fim, o sharding feito na aplicação. Todas cobrem os custos acima; lembre a aula 13.1 antes de chegar aqui.

**Exercício:** primeiro, estime se você precisa de sharding: para uma tabela de 1 bilhão de dívidas, calcule o tamanho (por exemplo, ~200 bytes por linha dá cerca de 200 GB, que cabe num único PostgreSQL com particionamento) e a taxa de escrita por segundo, e justifique por que (ou por que não) um nó só e as opções da aula 13.1 não bastam. Se concluir que precisa, desenhe a estratégia de sharding: escolha da chave (e por que não as alternativas), como responder "todas as dívidas vencidas hoje" sem varrer todos os shards, como lidar com um credor que tem 30% das dívidas, e como adicionar shards no futuro.

- [ ] Sei a diferença entre particionamento (um nó) e sharding (vários nós)
- [ ] Sei as três estratégias de sharding e seus trade-offs
- [ ] Sei escolher uma chave de partição e identificar hot partitions
- [ ] Sei por que usar hashing consistente ou partições lógicas
- [ ] Sei planejar consultas importantes que não usam a chave de partição
- [ ] Sei o que quebra num banco com sharding e as alternativas gerenciadas

**Versões verificadas em nov/2026:** Citus, Vitess, Aurora PostgreSQL Limitless Database, CockroachDB e YugabyteDB (verifique recursos e limites na documentação de cada um; mudam com frequência)

---

[← 13.3 Modelagem por padrão de acesso](03-modelagem-por-padrao-de-acesso.md) · [← Índice](README.md) · [13.5 Replicação na prática →](05-replicacao-na-pratica.md)

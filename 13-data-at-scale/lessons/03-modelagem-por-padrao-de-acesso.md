# 13.3 Modelagem por padrão de acesso

No relacional, você modela as entidades e seus relacionamentos e depois escreve qualquer consulta, porque joins e índices dão flexibilidade. Em bancos chave-valor e colunares, é o contrário: você lista **todas** as consultas que a aplicação vai fazer e desenha a estrutura para atender cada uma **diretamente pela chave**, duplicando dados quando necessário. Mudar os padrões de acesso depois é caro.

No DynamoDB, o **single-table design** guarda várias entidades relacionadas na mesma tabela, usando chaves compostas para agrupá-las e ordená-las:

| PK (partition key) | SK (sort key) | Atributos |
| --- | --- | --- |
| `DEVEDOR#42` | `PERFIL` | nome, documento, e-mail |
| `DEVEDOR#42` | `DIVIDA#2026-08-10#981` | valor, credor, status |
| `DEVEDOR#42` | `DIVIDA#2026-09-10#982` | valor, credor, status |
| `DEVEDOR#42` | `CONTATO#2026-10-01T09:00#c77` | canal, resultado |
| `CREDOR#7` | `PERFIL` | nome, taxa |

Com essa estrutura, uma única consulta resolve cada padrão de acesso:

| Padrão de acesso | Consulta |
| --- | --- |
| Perfil do devedor | `PK = DEVEDOR#42 AND SK = PERFIL` |
| Dívidas do devedor por vencimento | `PK = DEVEDOR#42 AND begins_with(SK, "DIVIDA#")` |
| Contatos do último mês | `PK = DEVEDOR#42 AND SK BETWEEN "CONTATO#2026-09-07" AND "CONTATO#2026-10-08"` |
| Tudo do devedor numa chamada | `PK = DEVEDOR#42` |
| Dívidas abertas de um credor | Índice secundário global (GSI) com `GSI1PK = CREDOR#7#ABERTA#<0..N>` (um sufixo de shard, explicado abaixo) |

O preço: padrões de acesso não previstos exigem novos índices ou uma cópia dos dados em outro lugar; e o modelo é bem menos legível que tabelas relacionais. Por isso, use esse estilo quando os padrões de acesso são conhecidos e estáveis e a escala realmente exige.

**Por que agrupar entidades diferentes na mesma partição?** Porque, no DynamoDB, uma consulta só lê uma partição de cada vez, e não há joins. Colocar o perfil, as dívidas e os contatos do devedor sob a mesma `PK` é o equivalente a "pré-calcular o join": uma única chamada traz tudo o que a tela do devedor precisa. A sort key ordena os itens dentro da partição, e o prefixo (`DIVIDA#`, `CONTATO#`) permite pedir só um tipo.

**O que é um scan e por que evitar?** É ler a tabela inteira, como um seq scan (aula 7.1), só que cobrado pelo **volume de dados lidos** (unidades de leitura por 4 KB varridos) e muito mais lento em tabelas grandes. O `FilterExpression` é aplicado **depois** da leitura: ele reduz o que volta para a aplicação, mas não o que você paga. É por isso que filtro não substitui índice. Num modelo bem feito, nenhum padrão de acesso da aplicação usa scan.

**E os índices secundários (GSI)?** Um GSI é, na prática, uma cópia dos dados com outra chave, mantida automaticamente e de forma assíncrona (leituras num GSI são eventualmente consistentes). Cada GSI tem custo de escrita e armazenamento, e há um limite de quantidade por tabela. Atenção à chave do GSI: `CREDOR#7#ABERTA` sozinha põe **todas** as dívidas abertas de um credor numa só partição do índice, o hot partition da aula 13.4. Se as escritas no GSI sofrem throttling, o problema volta para a tabela base. A saída é espalhar com um sufixo (`CREDOR#7#ABERTA#0` até `#N`, escolhido por hash do id da dívida) e, na leitura, consultar os N sufixos em paralelo e juntar o resultado.

**Limites que condicionam o modelo** (valores da documentação da AWS em nov/2026; confira na documentação atual, porque mudam):

| Limite | Efeito no desenho |
| --- | --- |
| Item: até 400 KB | Não guarde listas que crescem sem teto dentro de um item |
| `Query` e `Scan`: até 1 MB por resposta | A paginação (`LastEvaluatedKey`) é obrigatória |
| Por partição física: até 3.000 unidades de leitura e 1.000 de escrita por segundo | Uma chave muito acessada precisa ser espalhada (aula 13.4) |
| GSIs: 20 por tabela (padrão, ajustável) | Cada padrão de acesso novo custa um GSI, com custo de escrita |
| `TransactWriteItems`: até 100 itens, e cada item custa o dobro | Transação é exceção, não o caminho comum |

O primeiro limite tem uma consequência direta no exemplo: o histórico de contatos sob `DEVEDOR#42` cresce sem teto, e a partição do devedor vira um problema. A saída é incluir o período na chave (por exemplo, `PK = DEVEDOR#42#2026-10` para os contatos do mês) e consultar só os meses necessários.

**Quando várias tabelas são melhores?** O single-table design é um estilo, não um dogma. Ele reduz chamadas, mas piora a legibilidade, dificulta a evolução do schema, as ferramentas e a exportação para analytics (aula 13.9). Com poucas entidades que não são lidas juntas, tabelas separadas costumam ser mais simples. Quanto à capacidade, o modo on-demand evita planejar a capacidade por partição, mas custa mais por operação em carga estável e constante; o modo provisionado compensa quando a carga é previsível. Preço e limites na prática: aula 15.6.

**Quando o relacional continua melhor?** Quando os padrões de acesso ainda estão sendo descobertos (um produto novo), quando há muitas consultas ad hoc (operação e suporte fazem perguntas novas toda semana), ou quando a escala cabe num PostgreSQL. A flexibilidade de consulta tem um valor enorme, que só compensa perder quando a escala realmente exige.

**Exercício:** liste 8 padrões de acesso do domínio de cobrança (por devedor, por credor, por status, por vencimento, busca por documento, histórico de contatos, acordos ativos, pagamentos do dia) e modele no DynamoDB com single-table design, sem nenhum scan. Compare com o modelo relacional equivalente.

- [ ] Sei listar padrões de acesso antes de modelar
- [ ] Sei modelar entidades relacionadas numa única tabela do DynamoDB
- [ ] Sei o custo de mudar padrões de acesso depois
- [ ] Sei por que agrupar entidades sob a mesma chave substitui o join
- [ ] Sei o que é um GSI, o seu custo e como evitar um hot partition nele
- [ ] Sei os limites do DynamoDB que condicionam o modelo (400 KB por item, 1 MB por página, throughput por partição)

**Versões verificadas em nov/2026:** limites do Amazon DynamoDB conforme a documentação da AWS (item de 400 KB, 20 GSIs por tabela, 100 itens por transação)

---

[← 13.2 Famílias de NoSQL](02-familias-de-nosql.md) · [← Índice](README.md) · [13.4 Particionamento e sharding →](04-particionamento-e-sharding.md)

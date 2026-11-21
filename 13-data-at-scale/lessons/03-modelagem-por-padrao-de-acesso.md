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
| Dívidas abertas de um credor | Índice secundário global (GSI) com `GSI1PK = CREDOR#7#ABERTA` |

O preço: padrões de acesso não previstos exigem novos índices ou uma cópia dos dados em outro lugar; e o modelo é bem menos legível que tabelas relacionais. Por isso, use esse estilo quando os padrões de acesso são conhecidos e estáveis e a escala realmente exige.

**Por que agrupar entidades diferentes na mesma partição?** Porque, no DynamoDB, uma consulta só lê uma partição de cada vez, e não há joins. Colocar o perfil, as dívidas e os contatos do devedor sob a mesma `PK` é o equivalente a "pré-calcular o join": uma única chamada traz tudo o que a tela do devedor precisa. A sort key ordena os itens dentro da partição, e o prefixo (`DIVIDA#`, `CONTATO#`) permite pedir só um tipo.

**O que é um scan e por que evitar?** É ler a tabela inteira, como um seq scan (aula 7.1), só que cobrado por item lido e muito mais lento em tabelas grandes. Num modelo bem feito, nenhum padrão de acesso da aplicação usa scan.

**E os índices secundários (GSI)?** Um GSI é, na prática, uma cópia dos dados com outra chave, mantida automaticamente e de forma assíncrona (leituras num GSI são eventualmente consistentes). Cada GSI tem custo de escrita e armazenamento, e há um limite de quantidade por tabela.

**Quando o relacional continua melhor?** Quando os padrões de acesso ainda estão sendo descobertos (um produto novo), quando há muitas consultas ad hoc (operação e suporte fazem perguntas novas toda semana), ou quando a escala cabe num PostgreSQL. A flexibilidade de consulta tem um valor enorme, que só compensa perder quando a escala realmente exige.

**Exercício:** liste 8 padrões de acesso do domínio de cobrança (por devedor, por credor, por status, por vencimento, busca por documento, histórico de contatos, acordos ativos, pagamentos do dia) e modele no DynamoDB com single-table design, sem nenhum scan. Compare com o modelo relacional equivalente.

- [ ] Sei listar padrões de acesso antes de modelar
- [ ] Sei modelar entidades relacionadas numa única tabela do DynamoDB
- [ ] Sei o custo de mudar padrões de acesso depois
- [ ] Sei por que agrupar entidades sob a mesma chave substitui o join
- [ ] Sei o que é um GSI e o seu custo

---

[← 13.2 Famílias de NoSQL](02-familias-de-nosql.md) · [← Índice](README.md) · [13.4 Particionamento e sharding →](04-particionamento-e-sharding.md)

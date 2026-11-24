# 7.6 Modelagem

O esquema do banco costuma viver mais que o código que o usa: aplicações são reescritas, mas os dados e a estrutura deles ficam. Por isso decisões de modelagem merecem mais cuidado do que parece, e mudar uma tabela grande depois é bem mais caro do que acertar no começo (aula 7.8).

## Normalizar ou não

Normalize por padrão: cada fato guardado num único lugar, evitando que duas cópias fiquem diferentes. Desnormalize quando houver um motivo medido (relatórios pesados, leitura muito frequente de dados agregados), e saiba quem mantém a cópia atualizada.

"Quem mantém a cópia" é a pergunta central. Um campo `total_pago` na dívida, atualizado a cada pagamento, acelera muito as consultas, mas cria um risco: qualquer caminho que insira um pagamento sem atualizar o total (um script manual, uma correção de dados) deixa as duas informações divergentes. Opções, da mais segura para a menos: calcular na consulta (com índice), uma view materializada atualizada periodicamente, atualizar na mesma transação pelo mesmo código de domínio, e, por último, triggers.

Uma exceção legítima à normalização são os **dados históricos**: o endereço do devedor na data em que a carta foi enviada deve ser copiado para o registro da carta, porque o endereço atual pode mudar e o histórico precisa mostrar o que foi realmente usado.

## Decisões que aparecem em todo projeto

- **Dinheiro:** `numeric(19,2)` no banco e `BigDecimal` no Java. Nunca `float` ou `double`, que não representam valores decimais com exatidão (`0.1 + 0.2` dá `0.30000000000000004`). Guarde também a moeda. Taxas de juros e câmbio precisam de mais casas decimais (`numeric(12,8)`, por exemplo), e o arredondamento para centavos acontece só no resultado final, com uma regra explícita (tópico 32).
- **Chaves primárias:** sequências (`bigint generated always as identity`) são compactas e rápidas, mas revelam volumes ("somos o cliente 1.042") e exigem o banco para gerar o ID. UUIDs podem ser gerados em qualquer lugar e não revelam nada, mas o **UUID v4**, aleatório, espalha as inserções pelo índice inteiro e o fragmenta. O **UUID v7**, ordenado por tempo, resolve isso e é uma ótima opção atual.
- **Datas:** `timestamptz` para instantes ("o pagamento foi registrado às 14h03"); `date` para datas de negócio ("vencimento em 10/11"), sem fuso horário.
- **Restrições:** use `NOT NULL`, `CHECK`, `UNIQUE` e chaves estrangeiras. O banco é a última linha de defesa da integridade: bugs na aplicação, scripts manuais e outros sistemas passam pela validação do Java, mas não pela do banco.
- **Estados:** `text` com `CHECK` costuma ser mais fácil de evoluir do que tipos `enum` nativos do PostgreSQL.
- **Exclusão:** "soft delete" com uma coluna `excluida_em` mantém histórico, mas complica todas as consultas (todas precisam de `WHERE excluida_em IS NULL`) e os índices únicos. Para os índices, a saída é torná-los parciais: `CREATE UNIQUE INDEX uq_devedor_email ON devedor (email) WHERE excluida_em IS NULL` garante e-mail único só entre os registros ativos. Considere também uma tabela de arquivo ou de auditoria.

Alguns porquês que costumam gerar dúvida:

**Por que o UUID v4 fragmenta o índice?** O índice B-tree é ordenado. Com IDs sequenciais (ou UUID v7), cada inserção vai para o fim do índice, sempre na mesma página "quente", que está em memória. Com UUIDs aleatórios, cada inserção cai numa página qualquer do índice: com uma tabela grande, essas páginas não estão em memória, precisam ser lidas do disco, e se dividem com frequência, deixando o índice maior e esparso. Em tabelas pequenas, a diferença é irrelevante; em tabelas com centenas de milhões de linhas, é grande.

**Sequência ou UUID v7?** Para tabelas internas, sem IDs expostos, a sequência é a opção mais simples e compacta (8 bytes contra 16). UUIDs brilham quando o ID é exposto em APIs, gerado antes de tocar o banco (útil para idempotência e para eventos), ou quando dados de várias fontes precisam ser juntados. O UUID v7 revela o instante aproximado da criação; normalmente isso não é um problema, mas considere antes de expor.

**`timestamptz` guarda o fuso?** Não. Ele guarda um instante absoluto (em UTC, internamente) e converte para o fuso da sessão na exibição. O nome engana: o `timestamp` sem fuso é que é perigoso para instantes, porque não sabe a que fuso o valor se refere. Configure a sessão da aplicação em UTC e converta para o fuso do usuário só na apresentação.

**Por que `text` com `CHECK` e não `enum`?** Adicionar um valor a um enum é fácil (`ALTER TYPE ... ADD VALUE`), e renomear também (`ALTER TYPE ... RENAME VALUE`, desde o PostgreSQL 10), mas **remover** um valor não é suportado: é preciso criar um tipo novo e migrar as colunas. Além disso, os valores ficam espalhados entre o banco e o código. Com `CHECK`, mudar a lista é uma migração simples (trocar a restrição). Em ambos os casos, o JPA deve usar `@Enumerated(EnumType.STRING)`, nunca `ORDINAL`: com o ordinal, reordenar o enum Java corrompe silenciosamente todos os dados.

```sql
CREATE TABLE acordo (
    id            uuid PRIMARY KEY,                       -- UUID v7 gerado pela aplicação
    divida_id     uuid NOT NULL REFERENCES divida(id),
    valor_total   numeric(19,2) NOT NULL CHECK (valor_total > 0),
    moeda         text NOT NULL DEFAULT 'EUR' CHECK (moeda ~ '^[A-Z]{3}$'),
    parcelas      smallint NOT NULL CHECK (parcelas BETWEEN 1 AND 24),
    status        text NOT NULL CHECK (status IN ('ATIVO','CUMPRIDO','QUEBRADO','CANCELADO')),
    criado_em     timestamptz NOT NULL DEFAULT now(),
    versao        bigint NOT NULL DEFAULT 0
);
-- Um único acordo ativo por dívida, garantido pelo banco:
CREATE UNIQUE INDEX uq_acordo_ativo ON acordo (divida_id) WHERE status = 'ATIVO';
```

O índice único parcial do exemplo é uma forma elegante de garantir uma regra de negócio que, só na aplicação, seria vulnerável a condições de corrida: duas requisições simultâneas verificariam "não há acordo ativo" e criariam dois. Com o índice, a segunda falha com violação de unicidade, que a aplicação traduz em um erro de negócio (409).

Por que `text` com `CHECK` na moeda, e não `char(3)`? A documentação do PostgreSQL desaconselha `char(n)`: ele completa o valor com espaços e não traz ganho de desempenho em relação a `text`; o `CHECK` garante o formato de três letras do ISO 4217.

**Onde gerar o UUID v7?** Há três opções, cada uma com uma consequência:

- **No banco**, com `DEFAULT uuidv7()` (PostgreSQL 18+) e `@GeneratedValue` na entidade: o ID só existe depois do `INSERT`.
- **No Hibernate**, com `@Id @UuidGenerator(style = UuidGenerator.Style.VERSION_7)` (Hibernate 7.1+): o ID é gerado quando a entidade é persistida.
- **Na aplicação**, antes de chamar o repositório (por exemplo, com a biblioteca java-uuid-generator): útil para idempotência e para publicar eventos com o ID antes de gravar. Mas atenção à armadilha da aula 6.5: com o ID já preenchido, o `save()` do Spring Data não sabe se a entidade é nova e faz um `SELECT` antes do `INSERT` (ou um `merge`). A saída é implementar `Persistable<UUID>` com um `isNew()` explícito, ou usar o campo `@Version` para indicar entidades novas.

Lembre também de indexar as colunas de chave estrangeira (`divida_id` no exemplo): o PostgreSQL não cria esse índice automaticamente, e ele é necessário tanto para os joins quanto para apagar ou alterar linhas da tabela referenciada sem varrer a tabela inteira.

**Exercício:** revise o esquema de uma tabela importante do seu trabalho com esta lista: tipos de dinheiro e de data, restrições que faltam, chave primária, regras de negócio que poderiam ser garantidas por índices únicos parciais. Escreva a migração com as melhorias.

- [ ] Sei os tipos corretos para dinheiro e datas
- [ ] Sei os trade-offs entre sequência, UUID v4 e UUID v7, e onde gerar o UUID
- [ ] Uso restrições do banco para proteger regras de integridade
- [ ] Sei quando desnormalizar e quem mantém a cópia atualizada
- [ ] Indexo as colunas de chave estrangeira
- [ ] Sei manter índices únicos corretos com soft delete

**Versões verificadas em nov/2026:** PostgreSQL 18 (`uuidv7()` nativo), Hibernate 7.1 (`@UuidGenerator(style = VERSION_7)`)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-41 — Business rules guaranteed by the database](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-41-business-rules-guaranteed-by-the-database.md)

---

[← 7.5 Locks](05-locks.md) · [← Índice](README.md) · [7.7 Pool de conexões →](07-pool-de-conexoes.md)

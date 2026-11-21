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
- **Exclusão:** "soft delete" com uma coluna `excluida_em` mantém histórico, mas complica todas as consultas e os índices únicos; considere uma tabela de arquivo ou de auditoria.

Alguns porquês que costumam gerar dúvida:

**Por que o UUID v4 fragmenta o índice?** O índice B-tree é ordenado. Com IDs sequenciais (ou UUID v7), cada inserção vai para o fim do índice, sempre na mesma página "quente", que está em memória. Com UUIDs aleatórios, cada inserção cai numa página qualquer do índice: com uma tabela grande, essas páginas não estão em memória, precisam ser lidas do disco, e se dividem com frequência, deixando o índice maior e esparso. Em tabelas pequenas, a diferença é irrelevante; em tabelas com centenas de milhões de linhas, é grande.

**Sequência ou UUID v7?** Para tabelas internas, sem IDs expostos, a sequência é a opção mais simples e compacta (8 bytes contra 16). UUIDs brilham quando o ID é exposto em APIs, gerado antes de tocar o banco (útil para idempotência e para eventos), ou quando dados de várias fontes precisam ser juntados. O UUID v7 revela o instante aproximado da criação; normalmente isso não é um problema, mas considere antes de expor.

**`timestamptz` guarda o fuso?** Não. Ele guarda um instante absoluto (em UTC, internamente) e converte para o fuso da sessão na exibição. O nome engana: o `timestamp` sem fuso é que é perigoso para instantes, porque não sabe a que fuso o valor se refere. Configure a sessão da aplicação em UTC e converta para o fuso do usuário só na apresentação.

**Por que `text` com `CHECK` e não `enum`?** Adicionar um valor a um enum é fácil, mas remover ou renomear exige recriar o tipo, e os valores ficam espalhados entre o banco e o código. Com `CHECK`, mudar a lista é uma migração simples (trocar a restrição). Em ambos os casos, o JPA deve usar `@Enumerated(EnumType.STRING)`, nunca `ORDINAL`: com o ordinal, reordenar o enum Java corrompe silenciosamente todos os dados.

```sql
CREATE TABLE acordo (
    id            uuid PRIMARY KEY,                       -- UUID v7 gerado pela aplicação
    divida_id     uuid NOT NULL REFERENCES divida(id),
    valor_total   numeric(19,2) NOT NULL CHECK (valor_total > 0),
    moeda         char(3) NOT NULL DEFAULT 'EUR',
    parcelas      smallint NOT NULL CHECK (parcelas BETWEEN 1 AND 24),
    status        text NOT NULL CHECK (status IN ('ATIVO','CUMPRIDO','QUEBRADO','CANCELADO')),
    criado_em     timestamptz NOT NULL DEFAULT now(),
    versao        bigint NOT NULL DEFAULT 0
);
-- Um único acordo ativo por dívida, garantido pelo banco:
CREATE UNIQUE INDEX uq_acordo_ativo ON acordo (divida_id) WHERE status = 'ATIVO';
```

O índice único parcial do exemplo é uma forma elegante de garantir uma regra de negócio que, só na aplicação, seria vulnerável a condições de corrida: duas requisições simultâneas verificariam "não há acordo ativo" e criariam dois. Com o índice, a segunda falha com violação de unicidade, que a aplicação traduz em um erro de negócio (409).

A partir do PostgreSQL 18, a função `uuidv7()` gera UUIDs v7 no próprio banco; em versões anteriores, gere-os na aplicação (por exemplo, com a biblioteca java-uuid-generator).

Lembre também de indexar as colunas de chave estrangeira (`divida_id` no exemplo): o PostgreSQL não cria esse índice automaticamente, e ele é necessário tanto para os joins quanto para apagar ou alterar linhas da tabela referenciada sem varrer a tabela inteira.

**Exercício:** revise o esquema de uma tabela importante do seu trabalho com esta lista: tipos de dinheiro e de data, restrições que faltam, chave primária, regras de negócio que poderiam ser garantidas por índices únicos parciais. Escreva a migração com as melhorias.

- [ ] Sei os tipos corretos para dinheiro e datas
- [ ] Sei os trade-offs entre sequência, UUID v4 e UUID v7
- [ ] Uso restrições do banco para proteger regras de integridade
- [ ] Sei quando desnormalizar e quem mantém a cópia atualizada
- [ ] Indexo as colunas de chave estrangeira

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-41 — Business rules guaranteed by the database](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-41-business-rules-guaranteed-by-the-database.md)

---

[← 7.5 Locks](05-locks.md) · [← Índice](README.md) · [7.7 Pool de conexões →](07-pool-de-conexoes.md)

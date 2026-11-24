# 13.1 Até onde vai o PostgreSQL

Antes de trocar de banco, esgote o que o PostgreSQL oferece. Em ordem aproximada de custo permanente (operação, consistência, conhecimento que a equipe precisa manter):

1. **Índices certos e consultas otimizadas** (tópico 7): resolvem a maioria dos problemas de performance.
2. **Pool de conexões bem dimensionado** e PgBouncer com muitos pods.
3. **Escala vertical:** máquinas com dezenas de núcleos e centenas de GB de memória são comuns na nuvem, e muito mais simples do que um sistema distribuído.
4. **Réplicas de leitura** para aliviar consultas.
5. **Particionamento** de tabelas muito grandes.
6. **JSONB** com índices GIN para dados semiestruturados, sem precisar de um banco de documentos.
7. **Extensões:** busca textual nativa, `pg_trgm` para buscas aproximadas, TimescaleDB (extensão do PostgreSQL, hoje mantida pela Tiger Data) para séries temporais, pgvector para vetores, PostGIS para dados geográficos.
8. **Cache** na frente das consultas mais pesadas (tópico 11).

Um único PostgreSQL bem cuidado atende milhares de transações por segundo e terabytes de dados. Trocar de banco tem um custo alto e permanente: mais um sistema para operar, monitorar, fazer backup e conhecer a fundo, e a perda de transações e joins entre os dados que se separam.

**Por que a ordem importa?** A lista é aproximada, e o critério é o custo **permanente**, não o esforço inicial: em geral, quanto mais abaixo, mais coisa para operar e mais consistência a perder. Um índice custa uma migração; uma réplica traz o lag (aula 10.4); particionamento muda a chave primária (aula 7.9); um cache traz invalidação e dados desatualizados; um banco novo traz uma equipe inteira de conhecimento. Os itens do meio (JSONB, extensões, cache) nem sempre são mais baratos que particionar, então pense em faixas: barato (índices, pool, escala vertical), médio (réplicas, particionamento) e caro (cache, outro banco). Começar pelo fim da lista é pagar o preço mais alto por um problema que talvez um índice resolvesse.

**E o "PostgreSQL não escala" que se ouve tanto?** Normalmente vem de sistemas com problemas resolvíveis: consultas N+1, falta de índices, pools mal dimensionados, transações longas. Há empresas que operam produtos enormes sobre PostgreSQL. Quando ele realmente não basta, costuma ser para uma parte específica dos dados (eventos de telemetria, busca, analytics), e não para o núcleo transacional.

Sinais **reais** de que é hora de outro armazenamento: um volume de escrita que um único nó não sustenta mesmo otimizado; necessidade de busca textual com relevância, facetas e tolerância a erros de digitação; acesso chave-valor com latência de milissegundos em escala muito alta e global; consultas analíticas pesadas sobre bilhões de linhas; ou necessidade de alta disponibilidade multi-região com escrita em várias regiões.

Repare que cada sinal aponta para um armazenamento **adicional** para uma necessidade específica, não para substituir o PostgreSQL: busca vai para um motor de busca (aula 13.8), analytics para um data warehouse (aula 13.9), e o núcleo transacional continua no relacional. Essa arquitetura com vários armazenamentos especializados, cada um alimentado a partir da fonte da verdade, é chamada de *polyglot persistence*.

**Sinal falso:** "o banco está lento" sem uma análise de planos (aula 7.3) e de métricas. Sinal falso também: "outro time usa MongoDB e gostou".

**Exercício:** para o maior banco do seu trabalho, levante o tamanho, as transações por segundo nos picos, as 5 consultas mais caras e o uso de CPU e memória. Escreva quais itens da lista acima já são usados e quais poderiam resolver os gargalos atuais antes de qualquer mudança de tecnologia.

- [ ] Conheço as opções de escala do PostgreSQL antes de trocar de banco
- [ ] Sei os sinais reais de que é preciso outro armazenamento
- [ ] Sei por que a ordem da lista importa e qual o custo permanente de cada passo

**Versões verificadas em nov/2026:** PostgreSQL 18 (a versão 19 foi lançada em 19/11/2026), TimescaleDB (Tiger Data)

---

[← Índice](README.md) · [13.2 Famílias de NoSQL →](02-familias-de-nosql.md)

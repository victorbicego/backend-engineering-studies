# 13.9 OLTP versus OLAP

|  | OLTP (transacional) | OLAP (analítico) |
| --- | --- | --- |
| Operações | Muitas e pequenas: ler e escrever poucas linhas | Poucas e enormes: varrer milhões ou bilhões de linhas para agregar |
| Latência esperada | Milissegundos | Segundos ou minutos |
| Exemplo | Registrar um pagamento; abrir a tela do devedor | Taxa de recuperação por credor, por mês, nos últimos 3 anos |
| Armazenamento ideal | Por linha (PostgreSQL) | Por coluna (BigQuery, Snowflake, Redshift, ClickHouse) |

Bancos **colunares** guardam os valores de cada coluna juntos. Para "somar o valor de todas as dívidas por credor", eles leem só as colunas `valor` e `credor` (não a linha inteira), comprimem muito bem dados repetidos e processam em lote. São ordens de grandeza mais rápidos para análise, e ruins para atualizar linhas individuais.

Pense numa tabela com 40 colunas e 1 bilhão de linhas. Num banco por linha, somar uma coluna exige ler todas as páginas, com as 40 colunas de cada linha. Num banco colunar, lê-se só o arquivo daquela coluna, que ainda comprime muito bem (valores parecidos ficam juntos: um credor repetido milhões de vezes ocupa quase nada). A diferença de I/O é de dezenas de vezes, antes mesmo do processamento vetorizado.

**Por que são ruins para atualizar?** Porque uma linha está espalhada em dezenas de arquivos, comprimidos em blocos. Atualizar um valor exige reescrever blocos inteiros. Bancos colunares preferem cargas em lote e dados que só são acrescentados.

Rodar relatórios pesados no banco transacional de produção é uma causa clássica de incidentes: a consulta analítica consome CPU, I/O e memória, e o portal dos devedores fica lento. O caminho é replicar os dados (via CDC ou ETL periódico) para um **data warehouse** ou um **data lake** (arquivos em formato colunar, como Parquet, num armazenamento de objetos como o S3, consultados por ferramentas como Athena, Spark ou Trino) e rodar as análises lá. Ferramentas como o dbt organizam as transformações dentro do warehouse.

Uma réplica de leitura do PostgreSQL dedicada a relatórios é um meio-termo válido para volumes moderados.

Atenção: uma consulta longa na réplica pode ser cancelada por conflitar com a aplicação do WAL vindo do primário, ou, com `hot_standby_feedback` ligado, segurar a limpeza de versões antigas no primário (aula 7.9). Para relatórios longos e frequentes, um warehouse separado é mais saudável.

**E os dados pessoais no warehouse?** Muitas análises não precisam saber quem é a pessoa. Pseudonimize na carga (aula 13.10), e o warehouse deixa de ser mais um lugar com dados pessoais completos.

**Exercício:** escreva uma consulta de "taxa de recuperação por credor e por mês" sobre 10 milhões de dívidas no PostgreSQL e no DuckDB (um banco colunar que roda localmente) com os mesmos dados exportados em Parquet. Compare os tempos.

- [ ] Sei a diferença entre OLTP e OLAP
- [ ] Sei por que bancos colunares são rápidos para análise
- [ ] Sei propor uma alternativa a relatórios no banco de produção
- [ ] Sei os riscos de rodar consultas longas numa réplica de leitura

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-34 — Analytics export and collection-rate report](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-34-analytics-export-and-collection-rate-report.md)

---

[← 13.8 Busca](08-busca.md) · [← Índice](README.md) · [13.10 Dados e regulação →](10-dados-e-regulacao.md)

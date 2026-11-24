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

**ETL ou ELT?** No **ETL**, os dados são transformados antes de entrar no destino; no **ELT** (o padrão com warehouses em nuvem), carrega-se o dado bruto e transforma-se dentro do warehouse, com SQL (é aí que o dbt entra). O ELT guarda o dado bruto para reprocessar quando a regra mudar, ao custo de armazenar mais, e de cuidar de dados pessoais brutos (veja abaixo).

**Modelagem para análise:** em vez das tabelas normalizadas do OLTP, o warehouse costuma usar o **esquema estrela**: uma tabela de **fatos** (um evento mensurável, como `fato_pagamento` com valor e data) ligada a **dimensões** (`dim_credor`, `dim_tempo`, `dim_devedor`) que descrevem o contexto. Dimensões mudam com o tempo (um credor troca de segmento): as *slowly changing dimensions* (SCD tipo 2) guardam uma linha por versão, com a validade, para que o relatório de março use o segmento de março. Frescor custa dinheiro (carga a cada minuto é mais cara que diária), e a qualidade pede contratos de dados: o time dono da tabela de origem se compromete com o schema, e testes (como os do dbt) detectam colunas nulas ou duplicadas antes de o relatório quebrar.

**Do data lake ao lakehouse:** arquivos Parquet soltos no S3 são baratos, mas não têm transações, não deixam evoluir o schema com segurança e não permitem `UPDATE` ou `DELETE` por linha: apagar um titular de dados exige reescrever arquivos à mão (aula 13.10). Os formatos de tabela abertos (**Apache Iceberg**, Delta Lake, Hudi) acrescentam uma camada de metadados sobre os arquivos, com transações ACID, evolução de schema, *time travel*, `DELETE` e `MERGE` por linha, e compactação de arquivos pequenos. A tabela é registrada num catálogo e pode ser lida por Athena, Trino, Spark, Snowflake e outros; na AWS, o S3 Tables oferece Iceberg gerenciado (aula 15.5). Vale a complexidade quando há muitos dados, vários motores de consulta ou necessidade de exclusão por linha; para volumes moderados, um warehouse ou o próprio PostgreSQL bastam. Existem também alternativas híbridas, como ClickHouse ou o `pg_duckdb` (DuckDB dentro do PostgreSQL), para análises que não justificam uma plataforma separada.

**E os dados pessoais no warehouse?** Muitas análises não precisam saber quem é a pessoa. Pseudonimize na carga (aula 13.10): troque o identificador por um código. Mas atenção: dado **pseudonimizado continua sendo dado pessoal** no GDPR, porque quem tem a tabela de correspondência (ou outros dados) consegue reidentificar a pessoa. Ele reduz o risco, mas o warehouse continua no inventário e precisa de exclusão. Só dado **anonimizado** de verdade (agregado, sem como reidentificar) sai do escopo.

**Exercício:** escreva uma consulta de "taxa de recuperação por credor e por mês" sobre 10 milhões de dívidas no PostgreSQL e no DuckDB (um banco colunar que roda localmente) com os mesmos dados exportados em Parquet. Compare os tempos. Depois, modele no esquema estrela o fato `fato_pagamento` com as dimensões `dim_credor` e `dim_tempo` e reescreva a consulta sobre esse modelo.

- [ ] Sei a diferença entre OLTP e OLAP
- [ ] Sei por que bancos colunares são rápidos para análise
- [ ] Sei propor uma alternativa a relatórios no banco de produção
- [ ] Sei os riscos de rodar consultas longas numa réplica de leitura
- [ ] Sei a diferença entre ETL e ELT e o que são fato, dimensão e SCD
- [ ] Sei o que o lakehouse (Iceberg) acrescenta a arquivos Parquet soltos
- [ ] Sei que dado pseudonimizado continua sendo dado pessoal

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-34 — Analytics export and collection-rate report](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-34-analytics-export-and-collection-rate-report.md)

**Versões verificadas em nov/2026:** PostgreSQL 18, DuckDB 2.0, Apache Iceberg 1.12, Apache Parquet

---

[← 13.8 Busca](08-busca.md) · [← Índice](README.md) · [13.10 Dados e regulação →](10-dados-e-regulacao.md)

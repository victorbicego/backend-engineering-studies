# 7.1 Como o banco guarda os dados

Quase toda decisão de performance num banco relacional (criar um índice, mudar uma consulta, escolher um tipo de chave) fica mais fácil quando você sabe como os dados ficam no disco e na memória. Esta aula mostra o modelo do PostgreSQL, mas outros bancos funcionam de forma parecida.

## Páginas e heap

O PostgreSQL guarda as linhas de cada tabela em **páginas** de 8 KB, num arquivo chamado heap (sem relação com o heap da JVM). As linhas não ficam em nenhuma ordem particular. Sem índice, encontrar uma linha exige ler todas as páginas: é o **sequential scan**.

A página é a unidade de leitura e de escrita: para ler uma única linha de 100 bytes, o banco lê a página inteira de 8 KB. Por isso o que importa para a performance não é o número de linhas lidas, mas o número de **páginas** lidas. Linhas mais largas (muitas colunas, textos grandes) cabem em menos quantidade por página, e a mesma consulta precisa ler mais páginas. Valores grandes (acima de cerca de 2 KB) são guardados à parte, num mecanismo chamado TOAST, e só são lidos quando a coluna é pedida; mais um motivo para não usar `SELECT *`.

**E o MySQL?** O InnoDB (motor padrão do MySQL) guarda as linhas **dentro** do índice da chave primária, em ordem de chave (um *clustered index*). No PostgreSQL, a tabela e os índices são estruturas separadas, e todo índice aponta para a posição física da linha no heap. Essa diferença explica por que, no MySQL, a escolha da chave primária afeta tanto a performance de inserção.

## WAL

Toda alteração é escrita primeiro no **WAL** (write-ahead log), um arquivo onde os registros são apenas acrescentados ao final. Só depois as páginas da tabela são atualizadas, aos poucos. Se o servidor cair, o WAL é reaplicado na volta e nada que foi confirmado se perde. O WAL também alimenta a **replicação** (as réplicas recebem e aplicam o WAL) e o **CDC** (ferramentas como o Debezium leem o WAL para publicar eventos).

**Por que escrever duas vezes é mais rápido?** Escrever no fim de um arquivo (escrita sequencial) é muito mais barato do que atualizar páginas espalhadas pelo disco (escrita aleatória). O commit só precisa esperar o WAL chegar ao disco (`fsync`); as páginas da tabela são gravadas depois, em lote, pelos processos de *checkpoint* e *background writer*. A durabilidade fica garantida pelo WAL, e a gravação das páginas pode ser preguiçosa.

É por isso que o tempo de um commit depende tanto da latência do disco, e que muitas transações pequenas (uma por linha) são bem mais lentas que uma transação com muitas linhas: cada commit espera um `fsync`.

## Memória e acesso ao disco

As páginas usadas com frequência ficam em memória (no `shared_buffers` do PostgreSQL e no cache de arquivos do sistema operacional). Ler da memória é muito mais rápido que do disco, e, no disco, ler páginas em sequência é muito mais barato do que buscar páginas espalhadas. Por isso, para buscar uma fração grande da tabela (digamos, 30% das linhas), o planejador muitas vezes prefere um seq scan mesmo havendo um índice: ir ao índice e depois a cada página aleatória custaria mais.

Isso também explica o comportamento comum de "a primeira execução é lenta, as seguintes são rápidas": na primeira, as páginas vêm do disco; nas seguintes, já estão em memória. Ao medir uma consulta, rode-a algumas vezes e olhe os `BUFFERS` do plano (aula 7.3) para saber de onde os dados vieram.

O tamanho do **conjunto de trabalho** (as páginas realmente usadas com frequência) em relação à memória é um dos números mais importantes de um banco. Enquanto ele cabe em memória, quase tudo é rápido; quando passa, a performance cai de forma brusca, porque cada consulta passa a depender do disco.

```sql
-- Tamanho de uma tabela e dos seus índices
SELECT pg_size_pretty(pg_relation_size('fatura'))       AS tabela,
       pg_size_pretty(pg_indexes_size('fatura'))        AS indices;

-- Proporção de leituras atendidas pela memória (o ideal é acima de 99% em OLTP)
SELECT sum(heap_blks_hit) * 100.0 / nullif(sum(heap_blks_hit) + sum(heap_blks_read), 0) AS cache_hit
FROM pg_statio_user_tables;
```

Atenção: o `heap_blks_read` conta leituras que não estavam no `shared_buffers`, mas elas podem ter vindo do cache do sistema operacional, que também é memória. Um cache hit ratio de 95% não significa necessariamente 5% de leituras do disco físico; use-o como tendência, junto com as métricas de I/O do servidor.

**Exercício:** suba um PostgreSQL em container, crie uma tabela de faturas com 5 milhões de linhas usando `generate_series` e meça o tempo de uma busca por um campo sem índice. Veja o tamanho da tabela e o cache hit ratio antes e depois de rodar a consulta várias vezes.

- [ ] Sei o que são páginas, heap e WAL
- [ ] Sei para que o WAL é usado além da durabilidade
- [ ] Sei por que um seq scan às vezes é a escolha certa
- [ ] Sei por que escrever no WAL antes deixa o banco mais rápido, e não mais lento
- [ ] Sei por que o conjunto de trabalho caber em memória importa tanto

---

[← Índice](README.md) · [7.2 Índices →](02-indices.md)

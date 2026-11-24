# 7.1 Como o banco guarda os dados

Quase toda decisão de performance num banco relacional (criar um índice, mudar uma consulta, escolher um tipo de chave) fica mais fácil quando você sabe como os dados ficam no disco e na memória. Esta aula mostra o modelo do PostgreSQL, mas outros bancos funcionam de forma parecida.

## Páginas e heap

O PostgreSQL guarda as linhas de cada tabela em **páginas** de 8 KB, num arquivo chamado heap (sem relação com o heap da JVM). As linhas não ficam em nenhuma ordem particular. Sem índice, encontrar uma linha exige ler todas as páginas: é o **sequential scan**.

A página é a unidade de leitura e de escrita: para ler uma única linha de 100 bytes, o banco lê a página inteira de 8 KB. Por isso o que importa para a performance não é o número de linhas lidas, mas o número de **páginas** lidas. Linhas mais largas (muitas colunas, textos grandes) cabem em menos quantidade por página, e a mesma consulta precisa ler mais páginas. Valores grandes (acima de cerca de 2 KB) são guardados à parte, num mecanismo chamado TOAST, e só são lidos quando a coluna é pedida; mais um motivo para não usar `SELECT *`.

## O que a página guarda

Cada linha (tecnicamente, cada *versão* de linha, ou tupla) carrega um pequeno cabeçalho com dois números: `xmin`, o ID da transação que a criou, e `xmax`, o ID da que a apagou ou substituiu. Um `UPDATE` não altera a linha no lugar: ele cria uma versão nova e marca a antiga com o `xmax`. É isso que sustenta o MVCC (aula 7.4), e é por isso que as versões velhas precisam ser limpas depois (aula 7.9). O `ctid` é o endereço físico da versão (página, posição) e é o que os índices guardam; você pode vê-lo com `SELECT ctid, xmin, xmax, * FROM fatura LIMIT 5`.

Como todo índice aponta para o `ctid`, uma versão nova numa página diferente obrigaria a inserir entradas novas em todos os índices da tabela. O PostgreSQL evita isso quando pode: no **HOT update** (*heap-only tuple*), se nenhuma coluna indexada mudou **e** há espaço livre na mesma página, a versão nova fica ali e os índices não são tocados. Reservar espaço com `fillfactor` menor que 100 (por exemplo, 90) aumenta a chance de HOT em tabelas muito atualizadas, ao custo de tabelas um pouco maiores. Mais detalhes na aula 7.2.

O **visibility map** é um mapa de bits por página que diz "todas as linhas desta página são visíveis para todo mundo". O VACUUM o mantém, e o index-only scan (aula 7.2) depende dele para não ir ao heap.

**E o MySQL?** O InnoDB (motor padrão do MySQL) guarda as linhas **dentro** do índice da chave primária, em ordem de chave (um *clustered index*). No PostgreSQL, a tabela e os índices são estruturas separadas, e todo índice aponta para a posição física da linha no heap. Essa diferença explica por que, no MySQL, a escolha da chave primária afeta tanto a performance de inserção.

## WAL

Toda alteração é escrita primeiro no **WAL** (write-ahead log), um arquivo onde os registros são apenas acrescentados ao final. Só depois as páginas da tabela são atualizadas, aos poucos. Se o servidor cair, o WAL é reaplicado na volta e nada que foi confirmado se perde. O WAL também alimenta a **replicação** (as réplicas recebem e aplicam o WAL) e o **CDC** (ferramentas como o Debezium leem o WAL para publicar eventos).

**Por que escrever duas vezes é mais rápido?** Escrever no fim de um arquivo (escrita sequencial) é muito mais barato do que atualizar páginas espalhadas pelo disco (escrita aleatória). O commit só precisa esperar o WAL chegar ao disco (`fsync`); as páginas da tabela são gravadas depois, em lote, pelos processos de *checkpoint* e *background writer*. A durabilidade fica garantida pelo WAL, e a gravação das páginas pode ser preguiçosa.

É por isso que o tempo de um commit depende tanto da latência do disco, e que muitas transações pequenas (uma por linha) são bem mais lentas que uma transação com muitas linhas: cada commit espera um `fsync`. Commits que acontecem ao mesmo tempo, em conexões diferentes, dividem o mesmo `fsync` (*group commit*); um laço de commits sequenciais numa única conexão não ganha nada com isso.

Existe um atalho: `synchronous_commit = off` devolve o commit antes do `fsync`. A latência cai, mas, se o servidor travar, as últimas transações confirmadas (segundo a documentação, até cerca de três vezes `wal_writer_delay`, ou 600 ms por padrão) podem ser perdidas. O banco não corrompe, mas a promessa de durabilidade do commit deixa de valer. Serve para dados que podem ser refeitos (métricas, logs de acesso), nunca para pagamentos. Pode ser ligado só por transação (`SET LOCAL synchronous_commit = off`).

## Memória e acesso ao disco

As páginas usadas com frequência ficam em memória (no `shared_buffers` do PostgreSQL e no cache de arquivos do sistema operacional). Ler da memória é muito mais rápido que do disco, e, no disco, ler páginas em sequência é muito mais barato do que buscar páginas espalhadas. Por isso, para buscar uma fração grande da tabela (digamos, 30% das linhas), o planejador muitas vezes prefere um seq scan mesmo havendo um índice: ir ao índice e depois a cada página aleatória custaria mais.

Isso também explica o comportamento comum de "a primeira execução é lenta, as seguintes são rápidas": na primeira, as páginas vêm do disco; nas seguintes, já estão em memória. Ao medir uma consulta, rode-a algumas vezes e olhe os `BUFFERS` do plano (aula 7.3) para saber de onde os dados vieram.

Duas configurações de memória que costumam aparecer: o `shared_buffers` (o cache do próprio PostgreSQL), para o qual a documentação sugere começar com cerca de 25% da RAM do servidor dedicado, e o `effective_cache_size`, que **não reserva memória**: é só a estimativa que o planejador usa de quanto cache existe no total (`shared_buffers` mais o cache do sistema operacional). Se for baixo demais, o planejador acha que o índice vai custar disco e escolhe seq scan sem necessidade.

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

## Novidades do PostgreSQL 17 e 18 que mexem nesta aula

No PostgreSQL 18, o `initdb` passa a habilitar *checksums* de dados por padrão (detectam páginas corrompidas no disco), e o novo subsistema de I/O assíncrono (`io_method`, padrão `worker`) permite ao banco enfileirar várias leituras de uma vez, o que ajuda seq scans, bitmap scans e VACUUM. No 17, o VACUUM deixou de ter o teto silencioso de 1 GB de memória (`maintenance_work_mem`/`autovacuum_work_mem`). Nada disso muda o modelo (páginas, heap, WAL), mas explica diferenças de comportamento entre versões.

**Exercício:** suba um PostgreSQL em container, crie uma tabela de faturas com 5 milhões de linhas usando `generate_series` e meça o tempo de uma busca por um campo sem índice. Veja o tamanho da tabela e o cache hit ratio antes e depois de rodar a consulta várias vezes.

- [ ] Sei o que são páginas, heap e WAL
- [ ] Sei para que o WAL é usado além da durabilidade
- [ ] Sei por que um seq scan às vezes é a escolha certa
- [ ] Sei por que escrever no WAL antes deixa o banco mais rápido, e não mais lento
- [ ] Sei o que `xmin`, `xmax` e `ctid` guardam e por que um `UPDATE` cria uma versão nova da linha
- [ ] Sei o que `synchronous_commit = off` troca por latência
- [ ] Sei por que o conjunto de trabalho caber em memória importa tanto

**Versões verificadas em nov/2026:** PostgreSQL 18 (comandos testados no 18.7; as notas sobre 17 vêm das release notes; o 19, lançado em 19/11/2026, não foi avaliado)

---

[← Índice](README.md) · [7.2 Índices →](02-indices.md)

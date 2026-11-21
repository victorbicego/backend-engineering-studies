# 7.8 Migrações sem downtime

Durante um deploy gradual, a versão antiga e a nova da aplicação rodam ao mesmo tempo, usando o mesmo banco. Toda migração precisa funcionar com as **duas** versões. E alguns comandos de DDL travam a tabela inteira enquanto rodam, bloqueando a aplicação.

Há ainda um terceiro motivo para cuidado: o **rollback**. Se a versão nova tiver um bug, você quer voltar para a anterior em minutos. Isso só é possível se a versão anterior funcionar com o esquema novo. Uma migração que remove ou renomeia uma coluna no mesmo deploy que passa a usá-la torna o rollback impossível.

## Expand-contract

O padrão **expand-contract**, para renomear `valor` para `valor_original`:

1. **Expandir:** `ALTER TABLE divida ADD COLUMN valor_original numeric(19,2);` (nula, sem travar).
2. **Escrita dupla:** deploy da aplicação gravando nas duas colunas.
3. **Migrar os dados antigos** em lotes pequenos, para não travar linhas por muito tempo nem gerar WAL demais de uma vez:

```sql
UPDATE divida SET valor_original = valor
WHERE id IN (SELECT id FROM divida WHERE valor_original IS NULL LIMIT 5000);
-- repetir até não sobrar nenhuma linha (um job ou um script com pausa entre os lotes)
```

4. **Leitura da nova:** deploy da aplicação lendo de `valor_original`.
5. **Contrair:** num deploy posterior, parar de escrever na antiga e removê-la.

São vários deploys para uma "simples" renomeação, e é por isso que vale pensar bem nos nomes no começo. Em cada passo, a versão anterior continua funcionando: depois do passo 1, a aplicação antiga ignora a coluna nova; depois do passo 2, as duas colunas estão sempre coerentes para as linhas novas; e assim por diante. Entre um passo e outro, você pode parar e voltar atrás com segurança.

**Por que em lotes?** Um único `UPDATE` em 5 milhões de linhas bloqueia todas elas até o fim (escritas da aplicação nessas linhas esperam), gera um volume enorme de WAL de uma vez (atrasando réplicas, aula 7.9) e cria milhões de versões mortas para o VACUUM. Lotes pequenos, com commit entre eles, mantêm cada transação curta. O índice em `valor_original IS NULL` (ou a busca por faixas de ID) evita que cada lote precise varrer a tabela.

**Passos 2 e 3 podem ser trocados por um trigger?** Pode: um trigger que copia o valor para a coluna nova a cada escrita substitui a escrita dupla na aplicação. É mais rápido de fazer, mas é lógica escondida no banco; se usar, documente e remova no passo de contrair.

## Comandos que exigem cuidado

Comandos que exigem cuidado no PostgreSQL:

| Operação | Problema | Alternativa segura |
| --- | --- | --- |
| `CREATE INDEX` | Bloqueia escritas durante a criação | `CREATE INDEX CONCURRENTLY` (fora de transação; no Flyway, migração separada) |
| `ADD COLUMN ... NOT NULL` sem default | Falha se houver linhas | Adicionar nula, preencher, depois `NOT NULL` |
| `SET NOT NULL` | Varre a tabela com lock exclusivo | `ADD CONSTRAINT ... CHECK (col IS NOT NULL) NOT VALID`, depois `VALIDATE CONSTRAINT`; a partir daí `SET NOT NULL` é instantâneo |
| `ADD FOREIGN KEY` | Valida todas as linhas com lock | `NOT VALID` e depois `VALIDATE CONSTRAINT` |
| Mudar o tipo de uma coluna | Reescreve a tabela | Nova coluna com expand-contract |

Algumas operações são seguras e rápidas desde versões recentes: `ADD COLUMN` com um `DEFAULT` constante não reescreve mais a tabela (PostgreSQL 11+), e aumentar o tamanho de um `varchar` também é instantâneo.

O truque do `NOT VALID`: a restrição passa a valer imediatamente para linhas novas e alteradas (com um lock rápido), mas as linhas existentes não são verificadas. O `VALIDATE CONSTRAINT`, depois, verifica as existentes com um lock fraco, que não bloqueia leituras nem escritas.

Um `CREATE INDEX CONCURRENTLY` que falha no meio deixa um índice **inválido** para trás, que ocupa espaço e é atualizado nas escritas, mas não é usado. Verifique (`pg_index.indisvalid`), remova e crie de novo.

## lock_timeout

Configure `SET lock_timeout = '5s'` nas migrações: se uma migração ficar esperando um lock (por causa de uma transação longa da aplicação), todas as consultas seguintes ficam enfileiradas atrás dela, e o sistema para. Com o timeout, a migração falha e pode ser repetida em outro momento.

Esse é o detalhe que mais surpreende: até um `ALTER TABLE ... ADD COLUMN`, que leva milissegundos, precisa de um lock exclusivo por um instante. Se uma transação de relatório de 10 minutos está lendo a tabela, a migração espera; e, enquanto espera na fila, ela bloqueia **todas** as consultas que chegam depois, até as leituras simples. O sistema inteiro para por causa de uma operação "instantânea".

## Migrações e o deploy

Rode as migrações antes da nova versão da aplicação começar a receber tráfego: um job de Kubernetes antes do deploy, ou o Flyway na inicialização da aplicação (mais simples, mas várias instâncias subindo juntas disputam a migração; o Flyway usa um lock para isso, e uma migração longa atrasa a inicialização e pode estourar as probes). Para migrações de dados grandes (o passo 3), prefira um job separado, que pode rodar por horas sem afetar o deploy.

Revise as migrações no code review com a mesma atenção do código: elas são uma das causas mais comuns de incidentes em deploys. Ferramentas como o squawk analisam migrações SQL e apontam operações perigosas automaticamente no CI.

**Exercício:** com a aplicação rodando sob carga contínua de escrita, faça a renomeação de uma coluna numa tabela de 5 milhões de linhas com expand-contract, sem nenhum erro nas requisições. Depois crie um índice com e sem `CONCURRENTLY` e observe o efeito nas escritas.

- [ ] Sei aplicar expand-contract numa renomeação de coluna
- [ ] Sei os comandos de DDL que travam tabelas e as alternativas
- [ ] Uso `lock_timeout` nas migrações
- [ ] Sei por que uma migração "instantânea" pode parar o sistema
- [ ] Planejo migrações que permitem voltar para a versão anterior da aplicação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-43 — Zero-downtime column rename](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-43-zero-downtime-column-rename.md)

---

[← 7.7 Pool de conexões](07-pool-de-conexoes.md) · [← Índice](README.md) · [7.9 Escala no banco relacional →](09-escala-no-banco-relacional.md)

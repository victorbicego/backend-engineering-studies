# 7.4 Transações e níveis de isolamento

Uma transação garante **ACID**: atomicidade (tudo ou nada), consistência (as restrições valem ao final), isolamento (transações concorrentes não se atrapalham, até certo ponto) e durabilidade (o que foi confirmado não se perde). O "até certo ponto" do isolamento é definido pelo nível escolhido, e cada nível permite certas anomalias.

Por que não usar sempre o isolamento máximo? Porque ele custa: mais transações abortadas que precisam ser repetidas, e menos concorrência. Os níveis mais fracos existem porque a maioria das operações não sofre com as anomalias que eles permitem, e as que sofrem podem ser protegidas pontualmente (com locks, aula 7.5, ou fazendo a conta no banco).

## As anomalias

| Anomalia | O que acontece | Exemplo |
| --- | --- | --- |
| Dirty read | Ler dados ainda não confirmados de outra transação | Ver um pagamento que depois sofre rollback |
| Non-repeatable read | Ler a mesma linha duas vezes e obter valores diferentes | O saldo muda entre duas leituras do mesmo relatório |
| Phantom read | Repetir uma consulta e aparecerem ou sumirem linhas | A contagem de faturas abertas muda no meio do processamento |
| Lost update | Duas transações leem, alteram e gravam; uma alteração se perde | Dois operadores atualizam o mesmo acordo e um apaga o trabalho do outro |
| Write skew | Duas transações leem o mesmo conjunto, decidem com base nele e gravam linhas diferentes, violando uma regra global | Dois descontos aprovados ao mesmo tempo ultrapassam o limite mensal do credor |

## Os níveis no PostgreSQL

No PostgreSQL, o padrão é `READ COMMITTED`: cada comando vê o que já foi commitado antes dele começar; permite non-repeatable reads, phantoms e lost updates. Dirty reads nunca acontecem no PostgreSQL, em nenhum nível (`READ UNCOMMITTED` se comporta como `READ COMMITTED`).

`REPEATABLE READ` usa um único snapshot para a transação inteira: evita non-repeatable reads e também phantoms (no PostgreSQL, é mais forte do que o padrão SQL exige), e, se duas transações alteram a mesma linha, a segunda falha com erro de serialização, o que evita lost updates. Mas ainda permite **write skew**.

`SERIALIZABLE` evita todas as anomalias; transações em conflito falham e precisam ser repetidas pela aplicação. O resultado é equivalente a executar as transações uma de cada vez, em alguma ordem. O PostgreSQL implementa isso sem bloquear leituras (*Serializable Snapshot Isolation*): ele observa quais dados cada transação leu e escreveu, e aborta uma delas quando detecta um padrão que poderia gerar uma anomalia.

**O que a aplicação precisa fazer em `REPEATABLE READ` e `SERIALIZABLE`?** Estar pronta para receber o erro de serialização (`SQLSTATE 40001`) e **repetir a transação inteira**, desde o começo, inclusive as leituras. No Spring, isso é um retry em volta do método transacional (com o retry **fora** da transação, aula 6.2). Sem o retry, os usuários veem erros aleatórios sob carga.

**E o MySQL?** O padrão do InnoDB é `REPEATABLE READ`, mas com semântica diferente: as leituras comuns usam snapshot, mas as escritas e os `SELECT ... FOR UPDATE` leem a versão mais recente e usam *gap locks*. Os mesmos nomes de nível não significam o mesmo comportamento em bancos diferentes; consulte a documentação do banco que você usa.

## MVCC

O PostgreSQL implementa isso com **MVCC** (controle de concorrência multiversão): cada alteração cria uma nova versão da linha, e cada transação enxerga as versões válidas para o seu snapshot. Por isso, leitores nunca bloqueiam escritores e vice-versa. O custo são as versões antigas que precisam ser limpas pelo VACUUM (aula 7.9).

Cada versão de linha guarda o ID da transação que a criou e o da que a apagou (um `UPDATE` é, na prática, apagar a versão antiga e inserir uma nova). Um snapshot é basicamente a lista de transações que estavam em andamento quando ele foi tirado; uma versão é visível se foi criada por uma transação já confirmada antes do snapshot e não foi apagada por uma também confirmada antes dele.

## Reproduzindo um lost update

Reproduzindo um lost update em `READ COMMITTED`, com dois terminais:

```sql
-- Terminal A                                   -- Terminal B
BEGIN;                                          BEGIN;
SELECT saldo FROM conta WHERE id = 1;  -- 100   SELECT saldo FROM conta WHERE id = 1;  -- 100
UPDATE conta SET saldo = 100 + 50 WHERE id = 1; 
COMMIT;                                         UPDATE conta SET saldo = 100 - 30 WHERE id = 1;
                                                COMMIT;   -- saldo final 70: o crédito de 50 sumiu
```

A aplicação calculou o novo valor com base numa leitura antiga. Soluções na próxima aula, ou fazendo a conta no próprio banco (`SET saldo = saldo + 50`).

Por que a conta no banco funciona? Em `READ COMMITTED`, quando um `UPDATE` encontra uma linha que outra transação está alterando, ele espera essa transação terminar e então **relê a versão mais recente** da linha antes de aplicar a expressão. `saldo = saldo + 50` é calculado sobre o valor atualizado; `saldo = 150` (um valor calculado na aplicação) sobrescreve.

Esse é exatamente o padrão do JPA: carregar a entidade, alterar o campo em Java e deixar o dirty checking gravar o valor calculado. Sem `@Version` (aula 7.5), o JPA está sujeito a lost updates.

## Write skew na prática

O write skew é a anomalia mais traiçoeira, porque não envolve a mesma linha. Duas transações leem a soma dos descontos do mês (400 euros), cada uma verifica que cabe mais 600 dentro do limite de 1.000, e cada uma insere a sua linha. Nenhuma linha foi alterada pelas duas, então nem `REPEATABLE READ` detecta. Soluções: `SERIALIZABLE`, um lock numa linha que representa a regra (`SELECT ... FROM limite_credor WHERE id = ? FOR UPDATE`, que serializa as aprovações daquele credor), ou uma restrição no banco quando for possível expressar a regra.

**Exercício:** reproduza com dois terminais cada anomalia da tabela no nível em que ela acontece, e verifique que o nível seguinte a impede. Para o write skew, use a regra "o limite mensal de descontos do credor é de 1.000 euros" com duas transações aprovando 600 euros cada.

- [ ] Sei reproduzir cada anomalia
- [ ] Sei o que cada nível de isolamento evita no PostgreSQL
- [ ] Sei explicar MVCC
- [ ] Sei que níveis mais altos exigem retry da transação inteira na aplicação
- [ ] Sei por que `SET saldo = saldo + 50` evita o lost update e o dirty checking do JPA não

---

[← 7.3 Plano de execução](03-plano-de-execucao.md) · [← Índice](README.md) · [7.5 Locks →](05-locks.md)

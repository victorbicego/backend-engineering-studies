# 6.5 Spring Data JPA e Hibernate

O JPA economiza muito código, mas esconde o SQL. Quase todos os problemas de performance e os bugs estranhos com JPA vêm de não saber o que o Hibernate está fazendo por baixo. Esta aula cobre os quatro conceitos que mais importam: persistence context, lazy loading, N+1 e escrita em lote.

## Persistence context e dirty checking

O **persistence context** é um cache de primeiro nível que vive durante a transação: toda entidade carregada fica "gerenciada". Ao final da transação (no flush), o Hibernate compara cada entidade gerenciada com o estado original (**dirty checking**) e gera os `UPDATE`s necessários, sem que você chame `save`.

```java
@Transactional
public void reajustar(Long id) {
    var fatura = repo.findById(id).orElseThrow();
    fatura.reajustar(new BigDecimal("1.05"));
    // nenhum save(): o UPDATE acontece no commit, por dirty checking
}
```

Consequências práticas:

- Buscar a mesma entidade duas vezes na mesma transação devolve **o mesmo objeto**, sem uma segunda consulta.
- Qualquer alteração numa entidade gerenciada vai para o banco, mesmo sem intenção. Um método que "só formata" um campo para exibição pode gravar a mudança.
- Carregar dezenas de milhares de entidades numa transação enche a memória e deixa o flush lento (o Hibernate compara todas). Para processamentos grandes, processe em lotes, chamando `flush()` e `clear()`, ou use projeções e JDBC.
- O **flush** acontece no commit, mas também antes de uma consulta JPQL que possa ser afetada por mudanças pendentes. Por isso uma exceção de constraint às vezes aparece numa linha que só faz uma consulta.

**E o `save()` do Spring Data?** Para uma entidade nova, ele chama `persist`; para uma existente, `merge`. O Spring Data decide se é nova olhando o ID (nulo é novo). Com IDs atribuídos pela aplicação (como UUIDs gerados no código), ele acha que a entidade já existe e faz um `SELECT` antes de cada `INSERT`. Use um campo `@Version` ou implemente `Persistable` para resolver.

## Lazy loading

Relacionamentos `LAZY` (padrão em `@OneToMany` e `@ManyToMany`) só são carregados quando acessados. Acessá-los fora da transação gera `LazyInitializationException`.

Atenção: `@ManyToOne` e `@OneToOne` são `EAGER` por padrão, o que costuma carregar muito mais do que o necessário. Marque-os como `LAZY` explicitamente e busque junto só quando precisar.

O Spring Boot liga por padrão o **Open Session in View** (`spring.jpa.open-in-view=true`, com um aviso no log), que mantém a sessão aberta até o fim da requisição HTTP para que o lazy loading funcione no controller. Isso esconde o problema: consultas são disparadas durante a serialização do JSON, fora de qualquer controle, e a conexão fica presa a requisição inteira. Desligue (`false`) e carregue explicitamente o que cada caso de uso precisa.

## O problema N+1

O **problema N+1** é o problema de performance mais comum com JPA: buscar 100 faturas e, para cada uma, acessar o cliente gera 1 consulta para as faturas mais 100 para os clientes.

```java
// N+1: 1 query + uma query por fatura
List<Fatura> faturas = repo.findByStatus(ABERTA);
faturas.forEach(f -> println(f.getCliente().getNome()));

// Solução 1: buscar junto com fetch join
@Query("select f from Fatura f join fetch f.cliente where f.status = :status")
List<Fatura> abertasComCliente(StatusFatura status);

// Solução 2: @EntityGraph no método do repositório
@EntityGraph(attributePaths = "cliente")
List<Fatura> findByStatus(StatusFatura status);

// Solução 3: projeção (DTO) com só as colunas necessárias, sem entidades gerenciadas
@Query("select new com.exemplo.ResumoFatura(f.id, f.valor, c.nome) from Fatura f join f.cliente c where f.status = :status")
List<ResumoFatura> resumos(StatusFatura status);
```

**Qual escolher?** Para leituras que só exibem dados (listagens, relatórios), a projeção é a melhor: busca só as colunas necessárias e não cria entidades gerenciadas. Para casos de uso que vão **alterar** as entidades, use fetch join ou entity graph. Uma quarta opção, para coleções, é `@BatchSize` (ou `hibernate.default_batch_fetch_size`): o Hibernate carrega as coleções de várias entidades numa única consulta com `IN`, reduzindo N+1 consultas para algumas poucas.

Para detectar N+1, ative o log de SQL em testes (`spring.jpa.show-sql` ou o log do Hibernate), ou use bibliotecas que contam queries e falham o teste acima de um limite. Cuidado com `join fetch` em duas coleções ao mesmo tempo (produto cartesiano) e com paginação junto de `fetch` de coleções (o Hibernate pagina em memória, com o aviso `HHH90003004` no log: ele carrega **todas** as linhas e corta na aplicação).

## Escrita em lote

Configure `spring.jpa.properties.hibernate.jdbc.batch_size=50` e `order_inserts=true`. IDs com `GenerationType.IDENTITY` impedem inserts em lote, porque o Hibernate precisa executar cada `INSERT` na hora para descobrir o ID gerado; use sequências (`GenerationType.SEQUENCE` com `allocationSize`, que reserva vários IDs de uma vez). Para volumes muito grandes, JDBC direto (`JdbcClient`) ou `COPY` do PostgreSQL são bem mais rápidos que JPA.

**JPA ou não?** JPA é ótimo para o lado de escrita do domínio: carregar um agregado, aplicar regras, gravar. Para consultas de leitura complexas, relatórios e cargas em massa, SQL direto (`JdbcClient`, jOOQ) é mais claro e mais rápido. Não há problema em usar os dois no mesmo serviço.

**Exercício:** ative o log de SQL num endpoint de listagem do seu projeto e conte as queries. Se houver N+1, corrija com as três soluções e compare número de queries e tempo. Depois insira 100.000 registros com `saveAll` com e sem batch e com `JdbcClient`, medindo o tempo de cada um.

- [ ] Sei explicar persistence context e dirty checking
- [ ] Sei detectar e corrigir N+1 de três formas
- [ ] Sei configurar escrita em lote e quando sair do JPA
- [ ] Sei por que desligar o Open Session in View
- [ ] Sei o problema do `save()` com IDs atribuídos pela aplicação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-32 — Bulk invoice import](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-32-bulk-invoice-import.md)

---

[← 6.4 Transações](04-transacoes.md) · [← Índice](README.md) · [6.6 Spring Security →](06-spring-security.md)

# 9.5 O problema do dual write e o padrão Outbox

Um serviço precisa gravar no banco **e** publicar um evento no Kafka. São dois sistemas diferentes, sem uma transação comum. Qualquer ordem falha:

```java
@Transactional
public void registrarPagamento(Pagamento p) {
    repo.save(p);
    kafka.send("pagamento.eventos", p.id(), evento(p));   // e se o commit falhar depois? evento publicado de algo que não existe
}
// Publicar depois do commit: e se o processo cair entre o commit e o envio? Pagamento sem evento.
```

Esse bug é traiçoeiro porque quase nunca aparece em testes: as janelas de falha são de milissegundos. Em produção, com milhões de operações, deploys e reinícios diários, ele acontece com certeza, e o resultado são inconsistências silenciosas entre serviços (um pagamento registrado que a fatura nunca soube, ou uma fatura quitada sem pagamento).

**E o `@TransactionalEventListener(AFTER_COMMIT)`?** Ele resolve o primeiro caso (não publica se a transação falhar), mas não o segundo: se o processo cair depois do commit e antes do envio, o evento se perde (aula 6.4). **E o XA (transação distribuída entre banco e broker)?** O Kafka não participa de XA, e mesmo onde é possível, o custo e a complexidade são altos (tópico 10).

## Outbox

O **Outbox** resolve: na **mesma transação** do banco, grave a mudança e uma linha numa tabela `outbox` com o evento. As duas gravações são atômicas: ou as duas acontecem ou nenhuma. Um processo separado lê a outbox, publica no Kafka e marca como enviado.

```sql
CREATE TABLE outbox (
  id            uuid PRIMARY KEY,
  agregado      text NOT NULL,          -- "pagamento"
  agregado_id   text NOT NULL,          -- usado como chave da mensagem (ordem por entidade)
  tipo          text NOT NULL,          -- "PagamentoRegistrado"
  payload       jsonb NOT NULL,
  versao        bigint NOT NULL,        -- versão do agregado neste evento (ordem, ver abaixo)
  criado_em     timestamptz NOT NULL DEFAULT now(),
  enviado_em    timestamptz,
  UNIQUE (agregado_id, versao)
);
```

```java
@Transactional
public void registrarPagamento(Pagamento p) {
    pagamentoRepo.save(p);
    outboxRepo.save(OutboxEvent.de("pagamento", p.id(), p.versao(), "PagamentoRegistrado", json(p)));
}   // as duas linhas entram juntas ou nenhuma entra

// Publicador por polling (com vários pods, SKIP LOCKED evita publicar em duplicidade)
@Scheduled(fixedDelay = 500)
@Transactional
public void publicarPendentes() {
    for (var e : outboxRepo.pendentesParaPublicar(100)) {          // ... FOR UPDATE SKIP LOCKED, ordem por agregado_id, versao
        kafka.send(e.agregado() + ".eventos", e.agregadoId(), e.payload()).join();
        e.marcarEnviado();
    }
}
```

O problema foi transformado: em vez de "gravar em dois sistemas atomicamente" (impossível), passou a ser "publicar de forma confiável o que está numa tabela" (fácil, com retries). O evento só deixa de ser pendente depois que o Kafka confirmou o recebimento (por isso o `.join()`); se o envio falhar, a linha continua pendente e é tentada de novo no próximo ciclo. Se o lote falhar no meio (o 40º de 100 envios dá erro), a transação faz rollback e desfaz também o `marcarEnviado` dos 39 já enviados: eles serão publicados de novo. É aceitável, porque os consumidores são idempotentes, mas é bom saber que acontece.

O `id` da outbox é o ID do evento, gerado uma única vez: se a publicação se repetir, o consumidor reconhece a duplicata (aula 9.4).

## Ordem

Os eventos de um mesmo agregado precisam sair na ordem em que ocorreram. A armadilha é ordenar por `criado_em`: o `now()` do PostgreSQL é o **início** da transação, não o commit. Se uma transação antiga faz commit depois de uma mais nova, o evento dela só aparece na outbox depois, e é publicado depois, mesmo com um único publicador. O mesmo vale para ordenar por um ID sequencial: o ID menor pode ficar visível depois do maior.

A ordem confiável é a do **agregado**: cada evento grava a versão do agregado (coluna `versao`, a mesma do lock otimista ou pessimista da aula 7.5), na mesma transação da mudança. Duas transações sobre o mesmo agregado não se ultrapassam (uma espera ou falha pela outra), então a versão 8 só existe depois do commit da 7, e a unicidade em `(agregado_id, versao)` garante que não há buracos nem duplicatas. O publicador ordena por `agregado_id, versao`.

Resta o paralelismo: com `SKIP LOCKED` e vários publicadores, um pega os eventos 1 e 2 de um agregado e outro pega o 3, e o 3 pode chegar ao Kafka antes do 2. Se a ordem por agregado importa (normalmente importa), garanta um único publicador ativo (um advisory lock, aula 7.5, ou ShedLock) ou particione o trabalho por agregado (por exemplo, pelo hash do `agregado_id`). Com CDC, a ordem do WAL, que é a ordem de commit, é preservada naturalmente; e a versão (aula 9.8) segue sendo a proteção do consumidor (aula 9.6).

## Polling ou CDC

Duas formas de publicar: **polling** (um job como o acima; simples, com atraso de alguns segundos e carga extra no banco) ou **CDC com Debezium** (lê o WAL do banco e publica cada linha nova da outbox, sem polling e com menos atraso, mas com o Kafka Connect para operar). Como a publicação pode repetir (o processo cai depois de enviar e antes de marcar), os consumidores precisam ser idempotentes. Limpe a tabela periodicamente. O Spring Modulith oferece suporte pronto a esse padrão para eventos entre módulos.

Para volumes moderados, o polling é a escolha mais simples e suficiente: um índice parcial em `enviado_em IS NULL` deixa a busca de pendentes barata. O Debezium compensa com volumes altos, quando a latência importa, ou quando a empresa já opera Kafka Connect. Com CDC, a linha da outbox pode até ser apagada logo depois de inserida (o Debezium lê o `INSERT` do WAL), o que mantém a tabela vazia. O Debezium traz o *Outbox Event Router*, uma transformação (SMT) que converte as linhas da outbox em eventos e escolhe o tópico e a chave a partir das colunas, e o PostgreSQL permite ainda emitir a mensagem direto no WAL com `pg_logical_emit_message`, sem tabela (consulte a documentação do Debezium sobre o suporte a essas mensagens).

**Riscos operacionais do CDC** (mais em aula 13.7):

- **Replication slot parado enche o disco:** o PostgreSQL retém o WAL até o conector consumi-lo. Se o conector para por dias, o WAL cresce até esgotar o disco do banco. Monitore o atraso do slot (`pg_replication_slots`) e considere `max_slot_wal_keep_size`.
- **Snapshot inicial:** ao subir (ou refazer) o conector, ele pode ler o estado atual do banco antes de seguir o WAL; saiba qual `snapshot.mode` está usando e se isso republica linhas.
- **Mudanças de schema** na tabela monitorada precisam ser coordenadas com o conector.
- **`REPLICA IDENTITY`:** define o que o WAL registra em `UPDATE` e `DELETE`; para uma outbox só de `INSERT`, o padrão basta.

**Limpeza:** apague (ou mova para um arquivo) as linhas enviadas há mais de alguns dias, num job em lotes. Uma outbox que cresce sem limite deixa as consultas lentas. Monitore também a idade do evento pendente mais antigo: se ela cresce, o publicador está parado.

**Exercício:** implemente o Outbox com polling no projeto integrador. Encerre o processo em pontos diferentes (antes do commit, depois do commit e antes do envio, depois do envio e antes de marcar) e prove que nenhum evento se perde e que as duplicatas são tratadas pelo consumidor.

- [ ] Sei explicar por que o dual write é um bug
- [ ] Sei implementar Outbox com polling e `SKIP LOCKED`
- [ ] Sei como o Debezium substitui o polling, e os riscos operacionais (slot parado, snapshot, schema)
- [ ] Sei por que `criado_em` não garante a ordem e como garantir a ordem por agregado (versão, publicador único)
- [ ] Monitoro a idade do evento pendente mais antigo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-12 — Events with the Outbox pattern](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-12-events-with-the-outbox-pattern.md)

**Versões verificadas em nov/2026:** Apache Kafka 4.4, Debezium 3.7 (Outbox Event Router)

---

[← 9.4 Garantias de entrega](04-garantias-de-entrega.md) · [← Índice](README.md) · [9.6 Consumidores idempotentes →](06-consumidores-idempotentes.md)

# 9.6 Consumidores idempotentes

Com at-least-once, todo consumidor **vai** receber duplicatas, por rebalanceamentos, retries do produtor ou reprocessamentos. Não é um caso raro a tratar "se der tempo": é o comportamento normal do sistema, e um consumidor que não lida com isso tem um bug esperando o próximo deploy para aparecer. Três técnicas para lidar com isso:

## 1. Operações naturalmente idempotentes

"Marcar a fatura 123 como paga" ou "definir o status do acordo como QUEBRADO" podem ser repetidas sem efeito extra. "Somar 100 ao saldo" ou "enviar um e-mail" não podem. Sempre que possível, desenhe os eventos e as operações para serem do primeiro tipo.

A diferença costuma estar em operar com **valores absolutos** em vez de **deltas**: "o saldo agora é 70" é idempotente; "debite 30" não é. Inserções com uma chave natural também são: `INSERT ... ON CONFLICT (pagamento_id) DO NOTHING` grava o pagamento uma única vez, não importa quantas vezes o evento chegue.

O cuidado: "naturalmente idempotente" deixa de ser verdade com eventos fora de ordem. Aplicar "status = ATIVO" depois de "status = QUEBRADO" (porque chegaram invertidos) desfaz a quebra. Combine com a técnica 3.

## 2. Tabela de mensagens processadas (inbox)

Grave o ID do evento numa tabela com restrição única, **na mesma transação** do efeito. Se o ID já existe, a mensagem é uma duplicata e é ignorada.

```sql
CREATE TABLE evento_processado (
  evento_id   uuid PRIMARY KEY,
  processado_em timestamptz NOT NULL DEFAULT now()
);
```

```java
@KafkaListener(topics = "pagamento.eventos", groupId = "faturas")
@Transactional
public void on(PagamentoRegistrado e) {
    int inseridos = jdbc.sql("INSERT INTO evento_processado (evento_id) VALUES (?) ON CONFLICT DO NOTHING")
                        .param(e.eventoId()).update();
    if (inseridos == 0) return;                          // duplicata: já processado
    faturaService.quitar(e.faturaId(), e.valor());       // efeito e marcação na mesma transação
}
```

Se a marcação fosse feita numa transação separada, uma queda entre as duas deixaria o efeito aplicado sem a marcação (e ele seria aplicado de novo) ou a marcação sem o efeito (e o evento seria perdido).

Repare que, com a marcação e o efeito na mesma transação, a ordem dentro dela não importa: se algo falhar, os dois são desfeitos juntos, e a mensagem é processada de novo na próxima entrega. É o mesmo raciocínio do Outbox (aula 9.5), do lado de quem consome.

Detalhes práticos:

- **Por consumidor:** se o mesmo serviço tem dois listeners (dois grupos de consumidores, como `faturas` e `contabilidade`) lendo o mesmo evento e usando a mesma tabela, a chave precisa incluir o consumidor (`(consumidor, evento_id)`); senão um marca o evento e o outro o ignora. (Dois serviços compartilhando o mesmo banco seria um antipadrão: cada serviço tem a sua própria tabela, no seu próprio banco.)
- **Limpeza:** a tabela cresce sem parar. Apague registros mais antigos que a janela em que uma duplicata ainda pode chegar (alguns dias acima da retenção do tópico, se reprocessamentos forem possíveis). O risco: se uma mensagem do DLT (aula 9.7) é reprocessada depois dessa janela, o ID já foi apagado e a duplicata passa. Para esses casos, a versão por entidade (técnica 3) continua protegendo.
- **Sem banco?** Se o efeito não é no banco, a técnica não se aplica diretamente; veja os efeitos externos abaixo.

## 3. Versão por entidade

Cada evento carrega a versão do agregado. O consumidor guarda a última versão aplicada e ignora eventos com versão menor ou igual. Isso também resolve **eventos fora de ordem**.

```sql
UPDATE acordo_local SET status = :status, versao = :versao
WHERE id = :id AND versao < :versao;     -- 0 linhas atualizadas: evento antigo ou repetido
```

Ignorar eventos antigos só é correto se cada evento levar o **estado completo** relevante (transferência de estado, aula 9.8). Se os eventos forem deltas, pular o evento 2 porque o 3 já chegou perderia a mudança do 2. Nesse caso, o consumidor precisa guardar o evento 3 e esperar o 2, ou buscar o estado atual no produtor.

**Mas a chave de partição não garante a ordem?** Garante dentro do Kafka, para mensagens da mesma chave. A ordem ainda pode quebrar antes (dois publicadores na outbox, aula 9.5), na mudança do número de partições, ao reprocessar um DLT (aula 9.7) ou em retries com tópicos intermediários. A versão é a proteção que funciona em todos esses casos.

## Efeitos externos

Para efeitos externos que não participam da sua transação (enviar um e-mail ou um SMS), passe uma chave de idempotência ao provedor quando ele aceitar, ou registre o envio antes, aceitando o risco raro de um envio a mais ou a menos, conforme o que for menos grave para o negócio.

Um bom padrão é separar: o consumidor grava, de forma idempotente, uma **tarefa** "enviar SMS X" numa tabela (com o ID do evento como chave), e um processo de envio trata as tarefas com retries e com a chave de idempotência do provedor. Assim, as duplicatas do Kafka param na tabela, e só o envio em si precisa lidar com a incerteza.

**Qual é o mais grave: um SMS a mais ou a menos?** Depende. Para um lembrete de cobrança, um SMS duplicado incomoda o devedor e pode ter implicações regulatórias (limites de contato); um lembrete perdido é recuperado no ciclo seguinte. Para uma confirmação de pagamento, perder pode gerar ligações para o atendimento. Essa é uma decisão de negócio, não técnica, e vale ser registrada.

**Exercício:** envie o mesmo evento 5 vezes para um consumidor sem idempotência e veja o efeito repetido. Implemente a tabela de eventos processados e repita. Depois envie eventos de versões 3, 2, 4 para a mesma entidade e implemente a técnica de versão para que o resultado final seja o da versão 4.

- [ ] Sei as três técnicas de idempotência
- [ ] Sei por que a marcação deve estar na mesma transação do efeito
- [ ] Sei lidar com eventos fora de ordem
- [ ] Sei por que ignorar versões antigas exige eventos com estado completo
- [ ] Sei separar efeitos externos em tarefas com chave de idempotência

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-13 — Idempotent and order-safe consumers](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-13-idempotent-and-order-safe-consumers.md)
- [P2-14 — `notifications` service with the contact schedule](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-14-notifications-service-with-the-contact-schedule.md)
- [P2-15 — Contact rules: quiet hours, holidays and weekly cap](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-15-contact-rules-quiet-hours-holidays-and-weekly-cap.md)
- [P2-16 — Core reacts to reminders: stage fees, Reminding, Uncollectible](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-16-core-reacts-to-reminders-stage-fees-reminding-uncollectible.md)

---

[← 9.5 O problema do dual write e o padrão Outbox](05-o-problema-do-dual-write-e-o-padrao-outbox.md) · [← Índice](README.md) · [9.7 Tratamento de falhas →](07-tratamento-de-falhas.md)

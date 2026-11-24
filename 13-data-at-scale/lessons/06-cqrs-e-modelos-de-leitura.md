# 13.6 CQRS e modelos de leitura

O modelo ideal para **gravar** (normalizado, com regras e restrições, transações) raramente é o ideal para **ler** (telas que juntam dados de várias entidades, filtros, ordenações e agregações). Forçar um modelo a servir os dois leva a consultas com dez joins, agregações calculadas a cada requisição e índices que atrapalham as escritas.

O **CQRS** (Command Query Responsibility Segregation) separa os dois: os **comandos** alteram o modelo de escrita; **eventos** (ou CDC) alimentam um ou mais **modelos de leitura**, desnormalizados e otimizados para cada tela ou consulta.

```text
Escrita (normalizada)                         Leitura (desnormalizada)
 divida, acordo, parcela,      eventos         resumo_devedor
 pagamento, contato          ─────────►       (devedor_id, nome, total_aberto, qtd_dividas,
                                                ultimo_contato, acordo_ativo, status_geral)
                                               -> a tela principal lê UMA linha, sem joins
```

```java
@KafkaListener(topics = "eventos-pagamento", groupId = "resumo-devedor")
@Transactional   // atômica só no banco: o commit do offset no Kafka é outro, então o evento pode chegar de novo
void on(PagamentoRegistrado e) {
    if (!processados.registrarSeNovo(e.eventoId())) return;          // idempotência (tópico 9)
    jdbc.sql("""
        UPDATE resumo_devedor
        SET total_aberto = total_aberto - ?, atualizado_em = now()
        WHERE devedor_id = ?
        """).params(e.valor(), e.devedorId()).update();
}
```

O `@Transactional` não dá "exatamente uma vez": ele garante que o `UPDATE` e o registro em `processados` acontecem juntos no banco, e é essa tabela que descarta a repetição quando o Kafka reentrega o evento.

**De onde vem o evento?** Ele precisa sair de forma atômica com a escrita no modelo de escrita. Gravar no banco e depois chamar `kafkaTemplate.send(...)` é um *dual write*: se o processo cai entre o commit e o envio, o modelo de leitura diverge para sempre. O evento sai por Outbox ou CDC (aula 13.7), nunca por um publish direto depois do commit.

O custo é a **consistência eventual**: a tela pode mostrar um dado alguns segundos atrasado, e isso precisa ser aceitável para o negócio (e às vezes indicado na tela). Outro requisito essencial: conseguir **reconstruir** o modelo de leitura do zero (por exemplo, reprocessando os eventos desde o início, ou recalculando a partir do modelo de escrita), porque bugs nos projetores acontecem e corrompem os dados de leitura.

**Reconstruir como?** Duas formas comuns: reprocessar todos os eventos desde o início (exige que eles estejam retidos, num tópico com retenção longa ou num event store, aula 9.10), ou recalcular a partir das tabelas de escrita (um job que monta o resumo com consultas sobre o modelo normalizado). Para reconstruir sem tirar a tela do ar, construa numa tabela nova e troque quando terminar.

**Os eventos chegam fora de ordem ou repetidos?** Podem chegar (aula 9.6). O exemplo usa a tabela de eventos processados contra duplicatas; repare que ele aplica um delta (`total_aberto - ?`), o que é sensível à perda de eventos. Projetores que gravam valores absolutos com versão (aula 9.6) são mais robustos, e uma verificação periódica (o "teste de consistência" do exercício, rodando em produção) detecta divergências.

**CQRS não é Event Sourcing.** São ideias independentes, e a confusão é comum em entrevistas. CQRS separa o modelo de escrita do de leitura. Event Sourcing guarda os **eventos** como fonte da verdade (o estado é a soma deles). Dá para ter CQRS com um banco relacional tradicional como escrita (o caso desta aula) e dá para ter Event Sourcing sem modelos de leitura separados, embora na prática o segundo quase sempre peça o primeiro.

**Quando não usar CQRS:** em CRUD simples, onde o mesmo modelo serve bem às duas pontas; em times pequenos, que não têm folga para operar projetores, reconstrução e monitoramento de divergência; e quando a tela exige consistência imediata depois de gravar. Nesses casos, uma consulta bem escrita ou uma view materializada resolve com muito menos peça móvel.

**Preciso de Kafka para isso?** Não. Um modelo de leitura pode ser uma tabela no mesmo banco, atualizada na mesma transação da escrita (consistência imediata, mas acopla a escrita à leitura), ou uma view materializada atualizada periodicamente. Eventos e CDC entram quando o modelo de leitura está em outro serviço ou em outro armazenamento (um índice de busca, um cache). Comece pelo mais simples que resolve.

**Exercício:** implemente o modelo de leitura `resumo_devedor` no projeto integrador, atualizado por eventos, com um teste de consistência eventual (após os eventos, o resumo bate com o cálculo a partir das tabelas de escrita) e um job que reconstrói o modelo do zero.

- [ ] Sei separar modelos de escrita e de leitura
- [ ] Sei quando a consistência eventual é aceitável
- [ ] Sei reconstruir um modelo de leitura
- [ ] Sei por que projetores com deltas são frágeis e como detectar divergências
- [ ] Sei que o evento sai por Outbox/CDC (sem dual write) e por que a tabela de eventos processados existe
- [ ] Sei distinguir CQRS de Event Sourcing e quando não usar CQRS

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-32 — Debtor summary read model](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-32-debtor-summary-read-model.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Spring for Apache Kafka, `JdbcClient`), Apache Kafka 4.x

---

[← 13.5 Replicação na prática](05-replicacao-na-pratica.md) · [← Índice](README.md) · [13.7 Change Data Capture →](07-change-data-capture.md)

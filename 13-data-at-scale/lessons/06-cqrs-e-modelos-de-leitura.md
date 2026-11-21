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
@Transactional
void on(PagamentoRegistrado e) {
    if (!processados.registrarSeNovo(e.eventoId())) return;          // idempotência (tópico 9)
    jdbc.sql("""
        UPDATE resumo_devedor
        SET total_aberto = total_aberto - ?, atualizado_em = now()
        WHERE devedor_id = ?
        """).params(e.valor(), e.devedorId()).update();
}
```

O custo é a **consistência eventual**: a tela pode mostrar um dado alguns segundos atrasado, e isso precisa ser aceitável para o negócio (e às vezes indicado na tela). Outro requisito essencial: conseguir **reconstruir** o modelo de leitura do zero (por exemplo, reprocessando os eventos desde o início, ou recalculando a partir do modelo de escrita), porque bugs nos projetores acontecem e corrompem os dados de leitura.

**Reconstruir como?** Duas formas comuns: reprocessar todos os eventos desde o início (exige que eles estejam retidos, num tópico com retenção longa ou num event store, aula 9.10), ou recalcular a partir das tabelas de escrita (um job que monta o resumo com consultas sobre o modelo normalizado). Para reconstruir sem tirar a tela do ar, construa numa tabela nova e troque quando terminar.

**Os eventos chegam fora de ordem ou repetidos?** Podem chegar (aula 9.6). O exemplo usa a tabela de eventos processados contra duplicatas; repare que ele aplica um delta (`total_aberto - ?`), o que é sensível à perda de eventos. Projetores que gravam valores absolutos com versão (aula 9.6) são mais robustos, e uma verificação periódica (o "teste de consistência" do exercício, rodando em produção) detecta divergências.

**Preciso de Kafka para isso?** Não. Um modelo de leitura pode ser uma tabela no mesmo banco, atualizada na mesma transação da escrita (consistência imediata, mas acopla a escrita à leitura), ou uma view materializada atualizada periodicamente. Eventos e CDC entram quando o modelo de leitura está em outro serviço ou em outro armazenamento (um índice de busca, um cache). Comece pelo mais simples que resolve.

**Exercício:** implemente o modelo de leitura `resumo_devedor` no projeto integrador, atualizado por eventos, com um teste de consistência eventual (após os eventos, o resumo bate com o cálculo a partir das tabelas de escrita) e um job que reconstrói o modelo do zero.

- [ ] Sei separar modelos de escrita e de leitura
- [ ] Sei quando a consistência eventual é aceitável
- [ ] Sei reconstruir um modelo de leitura
- [ ] Sei por que projetores com deltas são frágeis e como detectar divergências

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-32 — Debtor summary read model](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-32-debtor-summary-read-model.md)

---

[← 13.5 Replicação na prática](05-replicacao-na-pratica.md) · [← Índice](README.md) · [13.7 Change Data Capture →](07-change-data-capture.md)

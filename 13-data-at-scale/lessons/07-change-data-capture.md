# 13.7 Change Data Capture

O **CDC** captura cada alteração do banco lendo o log de transações (o WAL, no PostgreSQL) e a publica como evento, sem tocar no código da aplicação e sem consultas de polling. O **Debezium** é a ferramenta mais usada: roda no Kafka Connect e gera um evento por linha inserida, alterada ou removida, com os valores antes e depois da mudança.

Por que ler o log, e não fazer consultas periódicas por "o que mudou desde a última vez"? O polling perde exclusões (a linha apagada não aparece mais na consulta), perde mudanças intermediárias (se uma linha mudou duas vezes entre duas consultas, só a última aparece), exige uma coluna de "atualizado em" confiável em todas as tabelas, e consulta o banco o tempo todo. O log tem todas as mudanças, na ordem em que foram confirmadas, sem carga extra de consultas.

```json
{
  "op": "u",
  "before": { "id": 981, "status": "ABERTA", "valor": 150.00 },
  "after":  { "id": 981, "status": "PAGA",   "valor": 150.00 },
  "source": { "table": "divida", "lsn": 24023128, "ts_ms": 1759845791000 }
}
```

Usos comuns:

- Implementar o **Outbox** sem polling (o Debezium tem um componente específico que lê a tabela outbox e publica os eventos no tópico certo).
- Alimentar **índices de busca** e **caches**.
- Replicar dados para um **data warehouse** ou data lake.
- **Extrair dados de um sistema legado** sem alterá-lo (tópico 22).

Cuidados:

- Os eventos refletem o **schema da tabela**, não eventos de negócio. Expô-los diretamente para outros times acopla todos à estrutura interna do seu banco; prefira o Outbox para eventos públicos e use o CDC bruto para usos internos.
- O CDC usa um **slot de replicação**. Se o conector parar, o PostgreSQL guarda o WAL que ainda não foi lido, e o disco pode encher. Monitore o atraso dos slots e tenha alertas.
- **Mudanças de schema** precisam ser coordenadas com os consumidores.
- A carga inicial (snapshot) de tabelas grandes precisa ser planejada.

**Garantias de entrega:** o Debezium entrega pelo menos uma vez (aula 9.4): depois de uma falha, ele pode republicar eventos que já tinha publicado. Os consumidores precisam ser idempotentes, usando a posição no log (o `lsn`) ou a chave da linha com uma versão.

**Dados sensíveis:** eventos de CDC carregam todas as colunas da tabela, inclusive dados pessoais que o consumidor não precisa. Configure o conector para incluir só as colunas necessárias, ou mascarar as sensíveis (aula 13.10).

**Exercício:** suba PostgreSQL, Kafka e Debezium com Docker Compose. Capture as mudanças da tabela de dívidas, observe os eventos de insert, update e delete, depois pare o conector, gere muitas escritas e acompanhe o crescimento do WAL retido pelo slot.

- [ ] Sei como o Debezium captura alterações
- [ ] Sei os usos do CDC e quando preferir o Outbox
- [ ] Sei os riscos operacionais dos slots de replicação
- [ ] Sei por que ler o log é melhor que polling por data de alteração
- [ ] Sei que o CDC entrega pelo menos uma vez

---

[← 13.6 CQRS e modelos de leitura](06-cqrs-e-modelos-de-leitura.md) · [← Índice](README.md) · [13.8 Busca →](08-busca.md)

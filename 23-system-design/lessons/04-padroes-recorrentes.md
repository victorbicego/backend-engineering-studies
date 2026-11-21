# 23.4 Padrões recorrentes

Problemas que aparecem em muitos desenhos diferentes, e as soluções conhecidas:

- **Leitura intensa:** cache, réplicas de leitura, CDN, modelos de leitura desnormalizados (CQRS).
- **Escrita intensa:** filas para absorver picos, escrita em lote, particionamento, bancos otimizados para escrita (Cassandra), append-only.
- **Fan-out na escrita versus na leitura** (feeds): calcular o feed de cada seguidor no momento em que alguém publica (leitura muito rápida; escrita cara para quem tem milhões de seguidores) ou montar o feed na hora da leitura (escrita barata; leitura mais lenta). Sistemas reais misturam: fan-out na escrita para a maioria, na leitura para contas muito grandes.
- **IDs únicos distribuídos:** UUID v7 (ordenado por tempo, sem coordenação), Snowflake (tempo + ID da máquina + sequência, em 64 bits), ou sequências por partição.
- **Rate limiting:** token bucket ou janela deslizante, com contadores no Redis (tópicos 11 e 12).
- **Hashing consistente:** distribuir chaves entre nós de forma que adicionar ou remover um nó mova poucas chaves (tópico 13).
- **Processamento assíncrono com status:** aceitar o pedido, responder 202 com um ID, processar em segundo plano, e oferecer consulta do status ou notificação ao terminar.
- **Exatamente uma vez no efeito:** idempotency keys, Outbox e consumidores idempotentes (tópicos 8 e 9).
- **Agendamento em larga escala:** milhões de tarefas com horário (lembretes, vencimentos): guardar por horário (tabela particionada por tempo ou sorted set), e workers que buscam o próximo lote vencido com `SKIP LOCKED` ou equivalente.
- **Contadores em alta escala:** contadores distribuídos (sharded counters) ou agregação periódica, em vez de um único registro atualizado por todos.

**Cuidado com padrões aplicados por reflexo.** Cada padrão tem um custo (cache traz inconsistência, fila traz atraso, particionamento traz consultas entre partições). O caminho certo é sempre do requisito para o padrão, como no exemplo abaixo, e não do padrão conhecido para um lugar onde encaixá-lo. Numa entrevista, dizer o padrão e o custo dele ("um cache aqui, aceitando até 1 minuto de atraso no total exibido") vale muito mais que só o nome.

```text
Escolha de padrão a partir do requisito:
  "Mostrar o total em aberto de cada devedor na tela principal, com 5.000 leituras/s"
    -> leitura intensa, dado calculado -> modelo de leitura desnormalizado + cache
  "Registrar cada abertura de e-mail de cobrança (picos de 20.000/s)"
    -> escrita intensa, pode atrasar -> fila/Kafka + gravação em lote + armazenamento particionado
```

**Exercício:** para cada padrão da lista, escreva um requisito do domínio de cobrança em que ele seria a solução certa, no formato do exemplo.

- [ ] Sei aplicar cada padrão ao problema certo
- [ ] Sei partir do requisito para o padrão
- [ ] Apresento cada padrão junto com o custo que ele traz

---

[← 23.3 Blocos de construção](03-blocos-de-construcao.md) · [← Índice](README.md) · [23.5 Requisitos não funcionais na prática →](05-requisitos-nao-funcionais-na-pratica.md)

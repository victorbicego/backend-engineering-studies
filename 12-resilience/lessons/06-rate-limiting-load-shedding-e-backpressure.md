# 12.6 Rate limiting, load shedding e backpressure

Os padrões anteriores protegem você das suas **dependências**. Estes protegem você do **excesso de demanda**.

**Rate limiting** limita quantas requisições cada cliente pode fazer por período e responde 429 com `Retry-After` acima disso. Protege contra clientes abusivos, com bug (um laço infinito chamando a sua API) ou simplesmente grandes demais. Algoritmos comuns: **token bucket** (permite rajadas curtas até o tamanho do balde, com reposição a uma taxa fixa) e **janela deslizante**. Em sistemas com vários pods, o contador fica num lugar compartilhado (Redis) ou no gateway.

**Token bucket na prática:** um balde com capacidade de 20 fichas, reposto a 5 fichas por segundo. Cada requisição consome uma ficha; sem fichas, recebe 429. O cliente pode fazer uma rajada de 20 requisições de uma vez, mas a média de longo prazo fica limitada a 5 por segundo. É o mesmo algoritmo usado em gateways e em provedores de nuvem.

**Rate limiting por cliente não protege contra todos os clientes juntos.** Cada um pode estar dentro do seu limite e a soma ultrapassar a capacidade do serviço. Para isso existe o load shedding.

**Load shedding** acontece quando o **próprio serviço** está no limite: em vez de aceitar tudo e deixar a latência explodir para todos (e, no fim, falhar para todos), ele rejeita cedo uma parte das requisições com 503, mantendo as outras rápidas. Funciona melhor com prioridades: requisições de usuários antes de jobs internos; consultas de pagamento antes de relatórios.

Por que rejeitar é melhor que aceitar tudo? Acima da capacidade, aceitar mais requisições não aumenta o número de requisições atendidas: só aumenta a fila, e todas ficam lentas. Quando a latência passa do timeout dos clientes, eles desistem, e o servidor continua trabalhando em respostas que ninguém vai receber, enquanto os clientes fazem retries. O throughput útil cai a quase zero. Rejeitar cedo mantém o serviço trabalhando só no que ele consegue entregar a tempo.

**Como decidir quando rejeitar?** Por um limite de requisições simultâneas, pelo tempo que a requisição já esperou na fila (se esperou mais que o timeout do cliente, descartar), ou pela latência recente. A rejeição precisa ser **barata**: se rejeitar exige autenticar, consultar o banco e montar uma resposta complexa, ela não alivia nada.

**Backpressure** é o consumidor sinalizar ao produtor para diminuir o ritmo, em vez de acumular trabalho sem limite: filas limitadas, `CallerRunsPolicy` em pools (tópico 3), pausar o consumo do Kafka quando o processamento está atrasado.

No Kafka, o backpressure é natural: o consumidor puxa as mensagens no ritmo dele, e o lag cresce no broker, que guarda tudo em disco. Onde não há esse mecanismo (uma fila em memória entre duas partes da aplicação), uma fila sem limite transforma sobrecarga em `OutOfMemoryError`. Toda fila precisa de um limite e de uma política para quando ele é atingido.

Um **limite de concorrência adaptativo** (como o da biblioteca concurrency-limits, da Netflix) ajusta automaticamente o número de requisições simultâneas aceitas conforme a latência sobe ou desce, sem que você precise adivinhar o número certo.

```text
Sem load shedding, com o triplo da capacidade:  todas as requisições levam 8 s; quase todas dão timeout
Com load shedding:                              2/3 recebem 503 em 5 ms; 1/3 é atendido em 150 ms
```

**Exercício:** implemente rate limiting por cliente com Resilience4j ou com o Redis (tópico 11) e load shedding baseado em um limite de requisições simultâneas. Rode uma carga 3 vezes maior que a capacidade e compare latência e taxa de sucesso com e sem load shedding.

- [ ] Sei a diferença entre rate limiting e load shedding
- [ ] Sei aplicar backpressure com filas limitadas
- [ ] Sei o que é um limite de concorrência adaptativo
- [ ] Sei por que aceitar tudo acima da capacidade derruba o throughput útil
- [ ] Toda fila em memória dos meus serviços tem limite

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-28 — Load shedding](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-28-load-shedding.md)

---

[← 12.5 Bulkhead](05-bulkhead.md) · [← Índice](README.md) · [12.7 Fallbacks e degradação graciosa →](07-fallbacks-e-degradacao-graciosa.md)

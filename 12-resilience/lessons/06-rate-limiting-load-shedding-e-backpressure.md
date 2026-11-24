# 12.6 Rate limiting, load shedding e backpressure

Os padrões anteriores protegem você das suas **dependências**. Estes protegem você do **excesso de demanda**.

**Rate limiting** limita quantas requisições cada cliente pode fazer por período e responde 429 com `Retry-After` acima disso. Protege contra clientes abusivos, com bug (um laço infinito chamando a sua API) ou simplesmente grandes demais. Algoritmos comuns: **token bucket** (permite rajadas curtas até o tamanho do balde, com reposição a uma taxa fixa) e **janela deslizante**. Em sistemas com vários pods, o contador fica num lugar compartilhado (Redis) ou no gateway.

**Token bucket na prática:** um balde com capacidade de 20 fichas, reposto a 5 fichas por segundo. Cada requisição consome uma ficha; sem fichas, recebe 429. O cliente pode fazer uma rajada de 20 requisições de uma vez, mas a média de longo prazo fica limitada a 5 por segundo. É o mesmo algoritmo usado em gateways e em provedores de nuvem.

**Onde implementar?** Em camadas, cada uma com um papel:

| Camada | Opções | Quando usar |
|---|---|---|
| Borda | WAF, AWS API Gateway (planos de uso), CloudFront | proteção grosseira contra abuso e ataques, antes de chegar ao cluster |
| Gateway | Spring Cloud Gateway (`RequestRateLimiter`, com Redis), Envoy, Kong | limites por cliente ou por chave de API, compartilhados entre todos os pods |
| Aplicação | Bucket4j com Redis (distribuído, por chave) | regras de negócio (por credor, por operação) que o gateway não conhece |

Atenção a uma confusão comum: o `RateLimiter` do **Resilience4j** é **local à JVM** e por instância nomeada. Ele limita quantas vezes **este pod** chama algo (útil para respeitar o limite de um provedor externo), mas não serve para limitar **cada cliente** num serviço com vários pods. Para isso, o contador precisa estar compartilhado (Redis, gateway).

Para o cliente saber o limite antes de recebê-lo, informe-o nos cabeçalhos da resposta. O formato está sendo padronizado num rascunho do IETF (`RateLimit-Policy` e `RateLimit`), que substitui os antigos e não padronizados `X-RateLimit-Limit`/`X-RateLimit-Remaining`; até a publicação final, confirme o formato em uso pelo seu gateway.

**Rate limiting por cliente não protege contra todos os clientes juntos.** Cada um pode estar dentro do seu limite e a soma ultrapassar a capacidade do serviço. Para isso existe o load shedding.

**Load shedding** acontece quando o **próprio serviço** está no limite: em vez de aceitar tudo e deixar a latência explodir para todos (e, no fim, falhar para todos), ele rejeita cedo uma parte das requisições com 503, mantendo as outras rápidas. Funciona melhor com prioridades: requisições de usuários antes de jobs internos; consultas de pagamento antes de relatórios.

Por que rejeitar é melhor que aceitar tudo? Acima da capacidade, aceitar mais requisições não aumenta o número de requisições atendidas: só aumenta a fila, e todas ficam lentas. Quando a latência passa do timeout dos clientes, eles desistem, e o servidor continua trabalhando em respostas que ninguém vai receber, enquanto os clientes fazem retries. O throughput útil cai a quase zero. Rejeitar cedo mantém o serviço trabalhando só no que ele consegue entregar a tempo.

**Como decidir quando rejeitar?** Por um limite de requisições simultâneas, pelo tempo que a requisição já esperou na fila (se esperou mais que o timeout do cliente, descartar: é a ideia do algoritmo CoDel, de redes), ou pela latência recente. A rejeição precisa ser **barata**: se rejeitar exige autenticar, consultar o banco e montar uma resposta complexa, ela não alivia nada.

**E no Spring?** Com threads de plataforma, o próprio Tomcat já limitava a concorrência: `server.tomcat.threads.max` (200 por padrão) requisições em processamento, `accept-count` na fila do sistema operacional e `max-connections` conexões abertas. É um load shedding grosseiro, sem prioridade. Com **virtual threads** (aula 3.7), esse limite deixa de existir na prática: cada requisição ganha uma thread barata, e o gargalo passa a ser o banco ou a dependência, que é esmagado. Por isso, com virtual threads, o limite precisa ser **explícito**. Um esqueleto de filtro:

```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class LoadSheddingFilter extends OncePerRequestFilter {
    private final Semaphore emVoo = new Semaphore(150);          // calibre com teste de carga

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        boolean prioritaria = req.getRequestURI().startsWith("/api/pagamentos");
        // As prioritárias esperam um pouco por uma vaga; as outras são rejeitadas na hora
        boolean entrou = prioritaria ? tentar(50) : emVoo.tryAcquire();
        if (!entrou) {
            res.setStatus(503);
            res.setHeader("Retry-After", "1");
            return;                                               // rejeição barata: antes de autenticar e de tocar no banco
        }
        try {
            chain.doFilter(req, res);
        } finally {
            emVoo.release();
        }
    }

    private boolean tentar(long ms) {
        try { return emVoo.tryAcquire(ms, TimeUnit.MILLISECONDS); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
    }
}
```

O `@ConcurrencyLimit` do Spring Framework 7 limita a concorrência de um método, mas **bloqueia** quem excede o limite em vez de rejeitar, então não serve como load shedding (aula 12.8). Fora da aplicação, Envoy e balanceadores também oferecem limites de conexões e requisições pendentes.

**Backpressure** é o consumidor sinalizar ao produtor para diminuir o ritmo, em vez de acumular trabalho sem limite: filas limitadas, `CallerRunsPolicy` em pools (tópico 3), pausar o consumo do Kafka quando o processamento está atrasado.

No Kafka, o backpressure é natural: o consumidor puxa as mensagens no ritmo dele, e o lag cresce no broker, que guarda tudo em disco. Onde não há esse mecanismo (uma fila em memória entre duas partes da aplicação), uma fila sem limite transforma sobrecarga em `OutOfMemoryError`. Toda fila precisa de um limite e de uma política para quando ele é atingido.

Um **limite de concorrência adaptativo** (como o da biblioteca concurrency-limits, da Netflix) ajusta automaticamente o número de requisições simultâneas aceitas conforme a latência sobe ou desce, sem que você precise adivinhar o número certo.

```text
Sem load shedding, com o triplo da capacidade:  todas as requisições levam 8 s; quase todas dão timeout
Com load shedding:                              2/3 recebem 503 em 5 ms; 1/3 é atendido em 150 ms
```

**Exercício:** implemente rate limiting por cliente com Bucket4j e Redis (tópico 11), ou no Spring Cloud Gateway, e load shedding com o filtro acima. Rode uma carga 3 vezes maior que a capacidade, com virtual threads ligadas, e compare latência e taxa de sucesso com e sem load shedding.

- [ ] Sei a diferença entre rate limiting e load shedding
- [ ] Sei aplicar backpressure com filas limitadas
- [ ] Sei o que é um limite de concorrência adaptativo
- [ ] Sei por que aceitar tudo acima da capacidade derruba o throughput útil
- [ ] Toda fila em memória dos meus serviços tem limite
- [ ] Sei em que camada fazer rate limiting e por que o `RateLimiter` do Resilience4j não limita por cliente
- [ ] Sei por que, com virtual threads, o limite de concorrência precisa ser explícito

**Versões verificadas em nov/2026:** Spring Boot 4.1 (Tomcat 11), Spring Framework 7 (`@ConcurrencyLimit`), Bucket4j 8, Spring Cloud Gateway 5; cabeçalhos `RateLimit` ainda em rascunho no IETF

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-28 — Load shedding](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-28-load-shedding.md)

---

[← 12.5 Bulkhead](05-bulkhead.md) · [← Índice](README.md) · [12.7 Fallbacks e degradação graciosa →](07-fallbacks-e-degradacao-graciosa.md)

# 17.3 Métricas

Métricas são números agregados ao longo do tempo: baratas de coletar, guardar e consultar, ideais para dashboards e alertas. Os quatro tipos:

| Tipo | Comportamento | Exemplo |
| --- | --- | --- |
| Counter | Só cresce (zera ao reiniciar) | Total de requisições, total de pagamentos recusados |
| Gauge | Sobe e desce | Tamanho de uma fila, conexões ativas |
| Histogram | Distribuição em faixas (buckets); permite calcular percentis entre instâncias | Duração das requisições |
| Summary | Percentis calculados no próprio cliente; **não podem ser agregados** entre instâncias | Raramente a melhor escolha |

O grande risco é a **cardinalidade**: cada combinação diferente de valores de labels vira uma série temporal separada. Um label com o ID do devedor cria milhões de séries, derruba o Prometheus e multiplica a conta de qualquer fornecedor de observabilidade. Labels devem ter **poucos valores possíveis**: endpoint (o template, `/acordos/{id}`, nunca a URL real), status, método, provedor, credor (se forem dezenas, não milhares).

**Por que cardinalidade custa tanto?** O Prometheus guarda cada série separadamente, em memória e em disco, com o seu próprio índice. Uma métrica com 5 endpoints, 4 status e 3 métodos tem 60 séries; acrescente um label `devedor_id` com 2 milhões de valores e passa a ter 120 milhões. Cuidado especial com labels que **parecem** de baixa cardinalidade e não são: a URL com IDs dentro (`/acordos/981`), mensagens de erro com valores variáveis, nomes de Pods (que mudam a cada deploy).

```java
Counter.builder("cobranca.pagamentos")
    .description("Pagamentos processados")
    .tag("provedor", provedor)        // poucos valores: ok
    .tag("resultado", resultado)      // aprovado / recusado / erro: ok
    .register(registry)
    .increment();                     // nunca .tag("devedor", devedorId)

Timer.builder("cobranca.provedor.chamada")
    .tag("provedor", provedor)
    .publishPercentileHistogram()     // histogram: permite percentis no Prometheus
    .register(registry)
    .record(() -> provedor.cobrar(c));
```

**Por que não calcular a média de latência?** Porque a média esconde o que importa: se 99% das requisições levam 50 ms e 1% leva 10 s, a média é de 150 ms, um número que não descreve a experiência de ninguém. Os percentis mostram a cauda, que é onde estão os usuários insatisfeitos (e, num sistema com muitas chamadas por página, quase todo usuário acaba encontrando a cauda).

**Por que histogramas e não summaries?** Percentis não podem ser somados nem tirada a média entre instâncias: o p99 de três Pods não é a média dos três p99. O histogram guarda contagens por faixa, que podem ser somadas entre Pods, e o percentil é calculado depois, sobre o total. O custo é a precisão limitada pelas faixas escolhidas.

Consultas básicas em **PromQL**:

```promql
# Requisições por segundo, por endpoint
sum by (uri) (rate(http_server_requests_seconds_count{application="cobranca"}[5m]))

# Taxa de erros (respostas 5xx) em %
100 * sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
    / sum(rate(http_server_requests_seconds_count[5m]))

# Latência p99 por endpoint
histogram_quantile(0.99, sum by (le, uri) (rate(http_server_requests_seconds_bucket[5m])))
```

**Exercício:** adicione ao projeto integrador métricas de negócio (pagamentos por resultado, acordos criados, lembretes enviados por canal) e um timer para cada dependência externa. Escreva as consultas PromQL de taxa, erro e p99 para cada uma, e verifique a cardinalidade total das suas métricas.

- [ ] Sei os quatro tipos de métrica e quando usar cada um
- [ ] Sei evitar explosão de cardinalidade
- [ ] Sei escrever consultas básicas em PromQL
- [ ] Sei por que a média de latência engana e por que usar percentis
- [ ] Sei por que percentis de várias instâncias exigem histogramas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-22 — Business and dependency metrics](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-22-business-and-dependency-metrics.md)

---

[← 17.2 Logs estruturados](02-logs-estruturados.md) · [← Índice](README.md) · [17.4 RED, USE e os quatro sinais de ouro →](04-red-use-e-os-quatro-sinais-de-ouro.md)

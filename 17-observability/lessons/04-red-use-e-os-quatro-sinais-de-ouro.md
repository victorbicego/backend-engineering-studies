# 17.4 RED, USE e os quatro sinais de ouro

Três métodos ajudam a decidir **o que** medir e onde olhar primeiro:

- **RED**, para **serviços** (do ponto de vista de quem os usa): **R**ate (requisições por segundo), **E**rrors (taxa de erros), **D**uration (latência em percentis). Um dashboard RED por serviço responde "o serviço está saudável para quem o usa?".
- **USE**, para **recursos**: **U**tilization (quanto do tempo o recurso está ocupado), **S**aturation (quanto trabalho está **esperando** por ele: fila, threads aguardando conexão), **E**rrors. Aplique a CPU, memória, disco, pool de conexões, pool de threads e filas.
- **Quatro sinais de ouro** do Google (livro *Site Reliability Engineering*, capítulo 6): latência, tráfego, erros e saturação. Na prática, é o RED com a saturação acrescentada, tudo visto do ponto de vista do serviço. O mesmo capítulo recomenda medir a latência das requisições **bem-sucedidas** separada da latência dos **erros**: um erro rápido (um 500 em 5 ms) puxa a média para baixo e esconde a lentidão das respostas boas.

A **saturação** é o sinal mais esquecido e um dos mais úteis: um pool de conexões com 100% de uso mas nenhuma requisição esperando está bem; com 50 requisições esperando por conexão, está prestes a causar timeouts, mesmo que a CPU esteja baixa.

**E a CPU a 90%?** Não é necessariamente um problema: uma máquina cara ociosa é desperdício. O que importa é se há trabalho esperando (saturação) e se a latência está boa (RED). Para a JVM, sinais de saturação típicos: tempo em GC alto, threads bloqueadas esperando locks, requisições pendentes por conexão no Hikari, throttling de CPU (aula 14.4) e o lag dos consumidores Kafka.

Um roteiro de investigação: comece pelo **RED** do serviço afetado (o que está ruim: taxa, erros ou latência? em todos os endpoints ou num só?); depois o **USE** dos recursos dele (CPU, memória, GC, pools); depois o **RED das dependências** (o banco, o provedor, outros serviços). Normalmente a causa aparece em poucos minutos.

**Por que separar latência de sucesso e de erro?** Erros costumam ser rápidos (um 400 de validação responde em 2 ms), e misturá-los com as respostas de sucesso melhora artificialmente a latência justamente quando o serviço está falhando. Olhe a latência das respostas de sucesso separadamente.

```text
Dashboard "Serviço de cobrança"
  Linha 1 (RED):  req/s por endpoint | % de erros por endpoint | p50/p95/p99 por endpoint
  Linha 2 (USE):  CPU e throttling | heap e pausas de GC | threads | pool Hikari (ativas, pendentes)
  Linha 3 (dependências): latência e erros do banco, do provedor de pagamento, do Kafka (lag)
  Linha 4 (negócio): pagamentos por resultado | acordos criados | lembretes enviados
```

**Exercício:** monte no Grafana o dashboard acima para um serviço do projeto integrador. Depois provoque três problemas (uma dependência lenta, o pool de conexões esgotado, uma carga acima da capacidade) e veja se o dashboard mostra a causa de cada um em menos de dois minutos.

- [ ] Monto dashboards RED por serviço
- [ ] Sei aplicar USE a pools, CPU e JVM
- [ ] Tenho um roteiro de investigação com RED e USE
- [ ] Separo a latência das respostas de sucesso e de erro

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-23 — RED and USE dashboards](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-23-red-and-use-dashboards.md)

---

[← 17.3 Métricas](03-metricas.md) · [← Índice](README.md) · [17.5 Tracing distribuído →](05-tracing-distribuido.md)

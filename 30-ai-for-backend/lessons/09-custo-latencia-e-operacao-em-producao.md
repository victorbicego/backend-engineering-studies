# 30.9 Custo, latência e operação em produção

Uma funcionalidade com IA que funciona na demonstração pode ficar cara, lenta ou instável em produção. Os pontos de atenção:

**Custo.** Ele cresce com o número de chamadas e com os tokens de entrada e de saída. Formas de controlar:

- **Escolher o menor modelo que atende** ao nível de qualidade definido pela avaliação (aula 30.8). Tarefas simples (classificar, extrair) raramente precisam do modelo maior.
- **Reduzir o contexto:** enviar só o necessário (os trechos relevantes, não o histórico inteiro).
- **Limitar a saída** (`max-tokens`) e pedir respostas objetivas.
- **Cache:** de respostas idênticas na aplicação (tópico 11), e o **cache de prompt** dos fornecedores, que cobra menos pela parte repetida das instruções. Os detalhes variam por fornecedor, mas a lógica é a mesma: o cache cobre só um **prefixo idêntico** do prompt (as instruções e os exemplos precisam vir **primeiro** e não mudar de uma chamada para outra; qualquer dado variável, como a data ou o nome do usuário, vai depois); há um tamanho mínimo de prefixo para o cache valer; o cache expira depois de alguns minutos sem uso; e, em vários fornecedores, **gravar** no cache custa um pouco mais que a entrada normal, enquanto **ler** dele custa bem menos. Compensa quando o mesmo prefixo é usado muitas vezes em pouco tempo.
- **Tokens de raciocínio:** modelos que "pensam" antes de responder (*extended thinking*, *reasoning*) geram tokens de raciocínio que são **cobrados como saída**, mesmo quando não aparecem na resposta. Uma classificação que devolve 10 tokens pode consumir centenas de tokens de raciocínio. Limite o orçamento de raciocínio (os fornecedores oferecem um parâmetro para isso), ou desligue-o, nas tarefas que não precisam dele, e meça o custo real por chamada.
- **Processamento em lote** para o que não é urgente (classificar as mensagens da noite): muitos fornecedores oferecem APIs de lote mais baratas.
- **Orçamentos e alertas** por funcionalidade (tópico 27).

```text
Estimativa de custo mensal (exemplo, com preços fictícios):
  50.000 mensagens de devedores por mês
  × (800 tokens de entrada + 100 de saída) por classificação
  Modelo grande:   entrada 3 € / milhão de tokens, saída 15 € / milhão  -> cerca de 195 € por mês
  Modelo pequeno:  entrada 0,25 € / milhão, saída 1,25 € / milhão        -> cerca de 16 € por mês
  Se a avaliação mostrar qualidade equivalente, o modelo pequeno custa 12 vezes menos.
```

**Latência.** Respostas levam de centenas de milissegundos a dezenas de segundos. Para interfaces, use **streaming** (mostrar o texto enquanto é gerado); para processos, use **processamento assíncrono** (tópico 9): a mensagem entra numa fila, a classificação acontece em segundo plano, e o resultado atualiza a fila do operador.

**Resiliência** (tópico 12): timeouts curtos, retries com backoff para erros temporários e de limite de taxa (429), circuit breaker, e um **fallback** definido com o negócio (sem classificação, a mensagem vai para a fila geral). Fornecedores têm limites de requisições e de tokens por minuto; respeite-os com um rate limiter do seu lado.

**Observabilidade** (tópico 17): métricas de latência, erros, **tokens e custo** por funcionalidade e por modelo; traces das chamadas (o Spring AI se integra ao Micrometer); e registro das entradas e saídas para depuração, **sem dados pessoais** ou com pseudonimização (aula 30.10).

**Versionamento:** instruções, modelo e parâmetros fazem parte da versão da funcionalidade. Mudanças passam pela avaliação e podem ser liberadas com feature flags e canary (tópico 18). Fornecedores também descontinuam versões de modelos: fixe a versão e planeje as migrações.

**Onde o custo costuma explodir?** No contexto reenviado a cada chamada (instruções longas, histórico de conversa inteiro, documentos demais no RAG), em retries sem limite, e em usar o modelo maior para tarefas simples. Meça tokens por chamada e por funcionalidade desde o primeiro dia, como qualquer outra métrica de custo (aula 27.8), e alerte quando um padrão de uso muda.

**Como reduzir a latência percebida?** Streaming (mostrar a resposta enquanto ela é gerada), modelos menores para as etapas simples, menos tokens de saída (respostas curtas e estruturadas), e cache de respostas para entradas repetidas, quando fizer sentido. Para processamentos que não precisam de resposta imediata, filas e lotes (aula 9.1) costumam ser mais baratos.

**Exercício:** adicione ao classificador do projeto integrador métricas de tokens e custo estimado por chamada, um painel no Grafana, processamento assíncrono por fila, e um fallback quando o modelo estiver indisponível. Calcule o custo mensal estimado com dois modelos diferentes.

- [ ] Sei estimar e controlar o custo de uma funcionalidade com IA
- [ ] Uso streaming ou processamento assíncrono para lidar com a latência
- [ ] Monitoro tokens, custo, latência e erros por funcionalidade
- [ ] Meço tokens por chamada e por funcionalidade desde o início
- [ ] Sei como o cache de prompt funciona (prefixo estável) e por que os tokens de raciocínio pesam no custo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-07 — AI cost, latency and budgets per creditor](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-07-ai-cost-latency-and-budgets-per-creditor.md)

---

[← 30.8 Avaliação e testes](08-avaliacao-e-testes.md) · [← Índice](README.md) · [30.10 Segurança, privacidade e regulação →](10-seguranca-privacidade-e-regulacao.md)

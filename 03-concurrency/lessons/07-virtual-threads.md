# 3.7 Virtual threads

Virtual threads (definitivas no Java 21) são threads leves gerenciadas pela JVM, e não pelo sistema operacional. Elas permitem escrever código bloqueante simples ("chama o banco, espera, chama a API, espera") e ainda assim atender dezenas de milhares de requisições simultâneas, algo que antes exigia programação reativa.

## Como funcionam

Uma thread de plataforma é uma thread do sistema operacional: cara para criar, com stack grande e limitada a alguns milhares por processo. Uma virtual thread é um objeto Java que roda "montado" sobre um pequeno número de threads de plataforma, chamadas **carrier threads** (por padrão, uma por núcleo disponível).

Quando uma virtual thread bloqueia em I/O (esperando o banco, uma chamada HTTP, um `sleep`, uma fila), a JVM a **desmonta**: guarda a sua stack no heap e libera a carrier para executar outra virtual thread. Quando a resposta chega, ela é montada de novo, possivelmente em outra carrier, e continua de onde parou. Para o código, nada muda: ele parece bloquear normalmente.

O resultado: é possível ter centenas de milhares de threads simultâneas com o código de sempre. Para um serviço que passa a maior parte do tempo esperando I/O (a maioria dos serviços de backend), isso aumenta muito a capacidade de atender requisições simultâneas.

```java
// Uma virtual thread por tarefa: o padrão recomendado
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (var id : idsDeClientes) {
        executor.submit(() -> notificar(id));
    }
}   // o close() espera todas terminarem

// Criar diretamente
Thread.ofVirtual().name("lembrete-", 0).start(() -> enviarLembrete(divida));
```

No Spring Boot 3.2+, `spring.threads.virtual.enabled=true` faz o Tomcat, o `@Async`, os listeners do Kafka e as tarefas agendadas usarem virtual threads.

## O que elas melhoram e o que não melhoram

Virtual threads aumentam o **throughput** (quantas requisições simultâneas cabem), não a **latência** de uma requisição: uma consulta que leva 50 ms continua levando 50 ms. Elas ajudam quando o gargalo era o número de threads (o pool do Tomcat com 200 threads, todas esperando I/O). Não ajudam quando o gargalo é CPU, o banco ou uma dependência lenta.

**E a programação reativa (WebFlux, Reactor)?** Ela resolve o mesmo problema (atender muitas requisições com poucas threads) com um modelo de programação diferente, mais difícil de escrever, ler, depurar e testar. Com virtual threads, a maior parte dos serviços consegue a mesma escalabilidade com código imperativo. A programação reativa ainda faz sentido para streaming e para controle fino de backpressure, mas deixou de ser necessária só para "escalar".

## Cuidados

- **Não use pool de virtual threads:** elas são baratas; crie uma por tarefa. Pools existem para economizar threads caras. Um "pool de 100 virtual threads" é, na prática, um limite de concorrência mal disfarçado; se é isso que você quer, use um `Semaphore`.
- **Recursos escassos continuam escassos:** 10.000 virtual threads podem tentar abrir 10.000 conexões com o banco ou disparar 10.000 chamadas a um parceiro com limite de taxa. Antes, o pool de 200 threads limitava isso sem querer; agora é preciso limitar de propósito, com `Semaphore` ou com o tamanho do pool de conexões (que faz as threads esperarem por uma conexão livre).

```java
private final Semaphore limiteProvedor = new Semaphore(50);   // no máximo 50 chamadas simultâneas
void enviarSms(Sms sms) throws InterruptedException {
    limiteProvedor.acquire();
    try { provedorSms.enviar(sms); } finally { limiteProvedor.release(); }
}
```

- **Pinning:** em alguns casos a virtual thread não pode ser desmontada e prende a carrier enquanto espera. Até o Java 23, isso acontecia ao bloquear dentro de `synchronized`; foi corrigido no Java 24. Ainda acontece durante chamadas nativas e em alguns casos raros. Com poucas carriers, poucas threads presas bastam para travar o serviço. Detecte com o evento `jdk.VirtualThreadPinned` do JFR.
- **`ThreadLocal`** continua funcionando, mas cada virtual thread tem a sua cópia: objetos grandes em `ThreadLocal` (caches por thread, um `SimpleDateFormat` reutilizado) multiplicados por milhões de threads consomem muita memória, e o truque de "reutilizar por thread" deixa de economizar alguma coisa. Prefira scoped values para contexto (aula 3.8).
- **Trabalho de CPU** não fica mais rápido: virtual threads não criam núcleos novos, e um cálculo longo ocupa a carrier enquanto roda.
- **Thread dumps** comuns (`jstack`) não mostram as virtual threads; use `jcmd <pid> Thread.dump_to_file -format=json` (aula 2.5).

## Como adotar num serviço existente

1. Atualize para Java 21+ (de preferência 24+, por causa da correção do `synchronized`) e ligue a propriedade do Spring Boot.
2. Revise os pontos onde o limite de threads protegia algo sem querer: pool de conexões do banco, chamadas a parceiros com limite de taxa, uso de memória por requisição.
3. Rode um teste de carga comparando antes e depois (latência, throughput, conexões no banco) e procure pinning no JFR.

**Exercício:** crie um endpoint que chama um serviço lento (300 ms). Rode um teste de carga com Tomcat em threads de plataforma (200 threads) e depois com virtual threads. Compare throughput e latência. Em seguida adicione um limite de 20 conexões no pool do banco e observe o que acontece com virtual threads sem e com `Semaphore`.

- [ ] Sei como virtual threads funcionam (montagem, desmontagem, carrier)
- [ ] Sei quando ajudam e quando não (throughput versus latência, I/O versus CPU)
- [ ] Sei limitar a concorrência sobre recursos escassos
- [ ] Sei detectar pinning com JFR e sei o que mudou no Java 24
- [ ] Sei comparar virtual threads com programação reativa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-14 — Virtual threads with bounded database access](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-14-virtual-threads-with-bounded-database-access.md)

---

[← 3.6 CompletableFuture](06-completablefuture.md) · [← Índice](README.md) · [3.8 Structured concurrency e scoped values →](08-structured-concurrency-e-scoped-values.md)

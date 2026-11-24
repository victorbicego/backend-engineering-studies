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

No Spring Boot 3.2+, `spring.threads.virtual.enabled=true` faz o Tomcat, o `@Async` (`applicationTaskExecutor`), as tarefas agendadas e, pela auto-configuração do Boot, os listeners do Kafka usarem virtual threads. Com a propriedade ligada, as propriedades que configuram pools (`server.tomcat.threads.max`, `spring.task.execution.pool.*`) **deixam de ter efeito**: segundo a documentação do Spring Boot, as virtual threads são escalonadas num pool de plataforma da JVM, e não em pools dedicados. Para o Spring, o recomendado é Java 24 ou mais recente (veja o pinning abaixo).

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

- **Pinning:** em alguns casos a virtual thread não pode ser desmontada e prende a carrier enquanto espera. O que mudou, por versão:
  - **Java 21 a 23:** bloquear dentro de `synchronized` (ou em `Object.wait()`) prendia a carrier. Quem está no **Java 21** (um LTS ainda muito usado) continua com esse problema: troque o `synchronized` que envolve I/O por `ReentrantLock` ou suba de versão. A propriedade `-Djdk.tracePinnedThreads`, que imprimia a stack nesses casos, **foi removida no Java 24** (setá-la não tem mais efeito).
  - **Java 24 em diante (JEP 491):** `synchronized` e `Object.wait()` desmontam a virtual thread normalmente. O que sobra de pinning é bloquear com um **frame nativo** na pilha (um método `native` ou o FFM que chama de volta código Java que bloqueia) e, na JEP, bloquear durante o carregamento ou a inicialização de uma classe.
  - Com poucas carriers, poucas threads presas bastam para travar o serviço. O que resta de pinning se detecta com o evento `jdk.VirtualThreadPinned` do JFR (aula 2.5).
- **Agendamento cooperativo, sem fatiamento de tempo:** uma virtual thread só libera a carrier quando bloqueia. Um laço de CPU longo monopoliza a carrier, e com poucos núcleos pode atrasar todas as outras. O I/O de **arquivo** também bloqueia a carrier (o escalonador compensa criando carriers extras, até `jdk.virtualThreadScheduler.maxPoolSize`, padrão 256). O número de carriers vem de `jdk.virtualThreadScheduler.parallelism` (padrão: núcleos disponíveis).
- **Virtual threads são daemon:** se só sobrarem virtual threads, a JVM encerra. No Spring Boot, se a aplicação depende delas para ficar viva (um `@Scheduled`, por exemplo), defina `spring.main.keep-alive=true`.
- **`ThreadLocal`** continua funcionando, mas cada virtual thread tem a sua cópia: objetos grandes em `ThreadLocal` (caches por thread, um `SimpleDateFormat` reutilizado) multiplicados por milhões de threads consomem muita memória, e o truque de "reutilizar por thread" deixa de economizar alguma coisa. Prefira scoped values para contexto (aula 3.8).
- **Trabalho de CPU** não fica mais rápido: virtual threads não criam núcleos novos, e um cálculo longo ocupa a carrier enquanto roda.
- **Thread dumps** comuns (`jstack`) não mostram as virtual threads; use `jcmd <pid> Thread.dump_to_file -format=json` (aula 2.5).

## Como adotar num serviço existente

1. Atualize para Java 21+ (de preferência 24+, por causa da correção do `synchronized`) e ligue a propriedade do Spring Boot.
2. Revise os pontos onde o limite de threads protegia algo sem querer: pool de conexões do banco, chamadas a parceiros com limite de taxa, uso de memória por requisição.
3. Rode um teste de carga comparando antes e depois (latência, throughput, conexões no banco) e procure pinning no JFR.

**Exercício:** crie um endpoint que chama um serviço lento (300 ms). Rode um teste de carga com Tomcat em threads de plataforma (200 threads) e depois com virtual threads. Compare throughput e latência. Em seguida adicione um limite de 20 conexões no pool do banco (Hikari) e observe o que acontece com virtual threads sem e com `Semaphore`: sem o `Semaphore`, milhares de virtual threads esperam por uma das 20 conexões e começam a estourar o `connectionTimeout` do Hikari (30 s por padrão); observe os erros de timeout e a métrica de threads esperando conexão (`hikaricp.connections.pending`).

- [ ] Sei como virtual threads funcionam (montagem, desmontagem, carrier)
- [ ] Sei quando ajudam e quando não (throughput versus latência, I/O versus CPU)
- [ ] Sei limitar a concorrência sobre recursos escassos
- [ ] Sei detectar pinning com JFR e sei o que mudou no Java 24 (e o que continua valendo no Java 21)
- [ ] Sei os outros cuidados: escalonamento cooperativo, threads daemon (`spring.main.keep-alive`) e pools do Spring que deixam de valer
- [ ] Sei comparar virtual threads com programação reativa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-14 — Virtual threads with bounded database access](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-14-virtual-threads-with-bounded-database-access.md)

**Versões verificadas em nov/2026:** Java 21 (virtual threads definitivas; `synchronized` ainda prende), Java 24 (JEP 491), Java 25, Spring Boot 4.2 (`spring.threads.virtual.enabled`; recomendação de Java 24+)

---

[← 3.6 CompletableFuture](06-completablefuture.md) · [← Índice](README.md) · [3.8 Structured concurrency e scoped values →](08-structured-concurrency-e-scoped-values.md)

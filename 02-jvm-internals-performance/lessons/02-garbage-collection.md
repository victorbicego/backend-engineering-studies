# 2.2 Garbage collection

O garbage collector (GC) libera a memória de objetos que não podem mais ser alcançados pelo programa. Você não decide quando um objeto morre; decide apenas quais referências mantém. Entender como o GC trabalha explica pausas, picos de latência, consumo de CPU e a maioria dos "vazamentos de memória" em Java.

## Alcançabilidade e o que é um leak em Java

A partir das **GC roots** (variáveis locais nas stacks das threads, campos estáticos, referências mantidas por código nativo), o GC marca tudo o que é alcançável; o resto é lixo. Um memory leak em Java, portanto, não é "memória esquecida" como em C: é um objeto que **ainda é alcançável** sem que você precise dele. Os casos mais comuns:

- coleções estáticas ou caches sem limite, que só crescem;
- listeners e callbacks registrados e nunca removidos;
- `ThreadLocal` nunca limpo em threads de pool (a thread vive para sempre, e o valor também);
- classloaders retidos (comum em hot reload), que seguram todas as classes e campos estáticos que carregaram.

## A hipótese geracional

A maioria dos objetos morre jovem: objetos criados durante uma requisição HTTP viram lixo assim que a resposta é enviada. Por isso os coletores dividem o heap em gerações. A **young generation** é coletada com frequência e rapidez (*minor GC*): o coletor copia os poucos sobreviventes e descarta o resto de uma vez, então o custo é proporcional aos **vivos**, não ao lixo. Objetos que sobrevivem a várias coletas são **promovidos** para a **old generation**, coletada com menos frequência num processo mais caro.

Consequência prática: o custo do GC depende muito da **taxa de alocação** (quantos MB por segundo a aplicação cria) e de quantos objetos vivem "tempo médio" (sobrevivem algumas coletas e depois morrem na old generation, o pior caso, típico de caches mal dimensionados).

## Pausas e safepoints

Algumas fases do GC exigem que todas as threads da aplicação parem (*stop-the-world*). A JVM só consegue parar as threads em pontos seguros do código (*safepoints*). Uma pausa observada inclui o tempo até todas as threads chegarem ao safepoint; laços longos sem safepoint podem atrasar a pausa inteira. Por isso os logs mostram tanto o tempo da pausa quanto o tempo para chegar ao safepoint.

## Os coletores

| Coletor | Pausas | Custo | Quando usar |
| --- | --- | --- | --- |
| **G1** (padrão) | Dezenas a centenas de ms, buscando uma meta (`-XX:MaxGCPauseMillis`, padrão 200 ms) | Equilibrado | Uso geral, de containers pequenos (a partir de ~2 CPUs e ~2 GB) até heaps grandes |
| **ZGC** | Abaixo de 1 ms, independente do tamanho do heap | Um pouco mais de CPU e memória | APIs sensíveis a latência, heaps grandes |
| **Shenandoah** | Muito baixas, como o ZGC | Semelhante ao ZGC | Alternativa ao ZGC; não vem nos builds da Oracle, só em várias outras distribuições do OpenJDK |
| **Parallel** | Longas | Maior throughput | Jobs em lote onde pausa não importa |
| **Serial** | Longas, uma única thread | Mínimo de memória | Até o Java 26, escolhido automaticamente em "máquinas pequenas" (aula 2.4); no Java 27 o G1 é sempre o padrão (JEP 523) |

**Como escolher cada um:** `-XX:+UseG1GC`, `-XX:+UseZGC`, `-XX:+UseParallelGC`, `-XX:+UseSerialGC` e `-XX:+UseShenandoahGC`. Notas de versão:

- No ZGC só existe o modo **geracional**: ele virou o padrão do ZGC no Java 23 e o modo antigo, não geracional, foi removido no Java 24 (JEP 490).
- O Shenandoah geracional é recurso de produto desde o Java 25 (JEP 521): `-XX:+UseShenandoahGC -XX:ShenandoahGCMode=generational`. Segundo o JEP 535, ele passa a ser o modo padrão do Shenandoah no Java 28.
- O G1 como escolha automática em qualquer máquina vale a partir do Java 27 (JEP 523). Antes disso, a regra de "máquina pequena → Serial" continua valendo.

O **G1** divide o heap em regiões e coleta primeiro as regiões com mais lixo (daí o nome, *garbage first*), escolhendo quantas regiões coletar para tentar respeitar a meta de pausa. Objetos muito grandes (maiores que metade de uma região, os *humongous*) vão direto para regiões especiais e, se forem muitos, causam coletas extras e fragmentação; arrays enormes de bytes (arquivos inteiros carregados em memória) são a causa típica.

O **ZGC** faz quase todo o trabalho (marcar, mover objetos, atualizar referências) em paralelo com a aplicação, com pausas curtíssimas.

**Por que então não usar sempre o ZGC?** Porque não existe almoço grátis: ele usa mais CPU e alguma memória extra para trabalhar em paralelo, e o throughput total costuma ser um pouco menor que o do G1 e do Parallel. Se o serviço tem p99 de 300 ms dominado por banco e rede, pausas de 30 ms do G1 não são o problema. O ZGC brilha quando as pausas do G1 aparecem nos percentis altos de latência, ou com heaps grandes. A escolha deve vir de medição (exercício abaixo).

**Full GC** é o sinal de alerta em qualquer coletor: uma coleta completa, normalmente longa, que acontece quando o coletor não consegue acompanhar a alocação (a old generation encheu). Full GCs frequentes indicam leak, heap pequeno demais ou taxa de alocação alta demais.

## Lendo GC logs

Ler GC logs é obrigatório para quem cuida de serviços Java em produção:

```bash
java -Xlog:gc*:file=gc.log:time,uptime,level,tags:filecount=5,filesize=20m -jar app.jar
# Ferramentas como GCeasy ou o GCViewer transformam o log em gráficos
```

O que observar:

- **Frequência das coletas** e **duração das pausas** (máximo e percentis, não média).
- **Ocupação da old generation logo depois de cada coleta.** Esse é o "piso" de memória viva. Se o piso sobe sempre, há leak. Se fica estável, o heap está saudável, mesmo que o gráfico "suba e desça" o tempo todo (o formato de dente de serra é normal).
- **Full GCs** e eventos *to-space exhausted* / *evacuation failure* no G1, que indicam falta de espaço para copiar objetos.
- **Taxa de alocação** e de promoção.

### Um GC log do G1, linha a linha

Cada linha traz o tempo desde o início, o número da coleta, o tipo, o motivo e `antes->depois(tamanho do heap)` seguido da duração. Um trecho real (JDK 25, heap de 512 MB, serviço só alocando):

```text
[0.021s][info][gc] GC(0) Pause Young (Normal) (G1 Evacuation Pause) 48M->2M(512M) 0.671ms
[0.046s][info][gc] GC(1) Pause Young (Normal) (G1 Evacuation Pause) 236M->7M(512M) 1.011ms
```

Leia assim: coleta nº 1, pausa da young generation, o heap foi de 236 MB para 7 MB, em ~1 ms. É o caso saudável: tudo morreu jovem. Os tipos que aparecem:

- **Pause Young (Normal):** coleta rotineira só da young generation.
- **Pause Young (Concurrent Start)**, seguida de uma linha **Concurrent Mark Cycle** (e depois *Pause Remark* e *Pause Cleanup*): o G1 percebeu que a old generation está enchendo e começou a marcação concorrente. Com o motivo `(G1 Humongous Allocation)`, quem disparou foi um objeto enorme.
- **Pause Young (Mixed):** coleta a young generation e também regiões da old com mais lixo. É o G1 trabalhando como projetado.
- **Pause Full (G1 Compaction Pause):** o alarme. O G1 não acompanhou a alocação e parou tudo para compactar o heap. Num teste de leak (heap de 256 MB, objetos de 100 KB retidos) apareceu assim:

```text
[0.043s][info][gc] GC(10) Pause Young (Concurrent Start) (G1 Evacuation Pause) (Evacuation Failure: Allocation) 255M->255M(256M) 0.220ms
[0.043s][info][gc] GC(11) Pause Full (G1 Compaction Pause) 255M->255M(256M) 0.929ms
```

`Evacuation Failure` (também chamado *to-space exhausted* em versões antigas) significa que não havia espaço livre para copiar os sobreviventes. Repare no `255M->255M`: a coleta completa não liberou nada, ou seja, o conteúdo está vivo (leak ou heap pequeno demais), e logo vem o `OutOfMemoryError`.

### E no ZGC

O ZGC não tem "Pause Full": as linhas descrevem ciclos concorrentes, e as pausas reais (de microssegundos a menos de 1 ms) só aparecem nos logs mais detalhados (`-Xlog:gc*`).

```text
[0.076s][info][gc] GC(3) Minor Collection (Allocation Rate)
[0.079s][info][gc] GC(3) Minor Collection (Allocation Rate) 294M(57%)->60M(12%) 0.003s
```

O texto entre parênteses é o motivo do ciclo (`Allocation Rate`, `Warmup` no início do processo, `Proactive`...). O número a vigiar é o **Allocation Stall**: quando a aplicação aloca mais rápido do que o ZGC libera, a própria thread de aplicação fica parada esperando memória, e o log mostra algo como:

```text
[0.049s][info][gc] Allocation Stall (main) 1.804ms
```

Stalls frequentes são o equivalente do Full GC no ZGC: falta heap (ou sobra alocação). A correção é dar mais heap ou reduzir a taxa de alocação, não "mexer em flags".

## Ajuste sem se enganar

Antes de qualquer flag, a ordem é: (1) heap com tamanho adequado, com folga sobre o piso de memória viva medido no log; (2) reduzir a taxa de alocação, que muitas vezes custa menos do que qualquer ajuste; (3) só então flags, uma por vez e medindo (aula 2.6). Alguns pontos para o G1:

- `-XX:MaxGCPauseMillis` é uma **meta**, não uma garantia; metas agressivas demais deixam o G1 coletar menos por ciclo e podem aumentar a frequência (e o consumo de CPU).
- Os números de threads de GC e a divisão do heap em gerações o G1 já ajusta sozinho: não mexa sem uma evidência clara no log.
- Muitas *humongous allocations* (objetos maiores que meia região) se resolvem alterando o código (processar em streaming em vez de carregar o arquivo inteiro) antes de aumentar o tamanho da região (`-XX:G1HeapRegionSize`).
- `-Xms` igual a `-Xmx` evita redimensionar o heap sob carga (aula 2.4), mas, com o ZGC, também desliga a devolução de memória ao sistema (aula 2.1).

## Detalhes que costumam aparecer

- **`System.gc()`** pede uma coleta completa; em produção quase sempre é um erro. Algumas bibliotecas chamam; `-XX:+DisableExplicitGC` ignora essas chamadas (cuidado com código que libera memória direta assim).
- **Referências fracas** (`WeakReference`, `WeakHashMap`) e **soft** permitem que o GC libere objetos usados como cache, mas tornam o comportamento imprevisível. Prefira um cache com limite explícito, como o Caffeine (tópico 11).
- **Finalizers** (`finalize()`) estão *deprecated for removal* desde o Java 18 (JEP 421), mas ainda existem; `--finalization=disabled` os desliga. Use try-with-resources e `Cleaner`.
- **Mais heap não é sempre melhor:** um heap maior reduz a frequência das coletas, mas com o G1 pode aumentar a duração de algumas pausas, e custa memória do container.

**Exercício:** rode o mesmo serviço sob a mesma carga com G1 e com ZGC, por 10 minutos cada. Monte uma tabela com: pausa máxima, p99 da latência das requisições, uso de CPU e memória total. Escreva qual coletor escolheria para uma API de pagamentos e para um job noturno, e por quê.

- [ ] Sei o que são GC roots e por que leak em Java é "objeto ainda alcançável"
- [ ] Sei explicar a hipótese geracional e por que a taxa de alocação importa
- [ ] Sei o que são pausas stop-the-world e safepoints
- [ ] Sei escolher entre G1, ZGC e Parallel, e por que o ZGC não é sempre a melhor escolha
- [ ] Consigo ler um GC log (G1 e ZGC) e identificar leak, Full GC e *allocation stall*
- [ ] Sei por onde começar a ajustar o GC e por que `MaxGCPauseMillis` é só uma meta

**Versões verificadas em nov/2026:** Java 25 (ZGC só geracional, Shenandoah geracional como recurso de produto), Java 27 (G1 como padrão em qualquer máquina, JEP 523)

---

[← 2.1 Áreas de memória](01-areas-de-memoria.md) · [← Índice](README.md) · [2.3 JIT e warm-up →](03-jit-e-warm-up.md)

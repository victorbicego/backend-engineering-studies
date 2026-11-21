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
| **G1** (padrão) | Dezenas a centenas de ms, buscando uma meta (`-XX:MaxGCPauseMillis`, padrão 200 ms) | Equilibrado | Uso geral, heaps de 1 a 32 GB |
| **ZGC** (geracional; o modo padrão do ZGC desde o Java 23) | Abaixo de 1 ms, independente do tamanho do heap | Um pouco mais de CPU e memória | APIs sensíveis a latência, heaps grandes |
| **Shenandoah** | Muito baixas, como o ZGC | Semelhante ao ZGC | Alternativa ao ZGC, presente em várias distribuições do OpenJDK |
| **Parallel** | Longas | Maior throughput | Jobs em lote onde pausa não importa |
| **Serial** | Longas, uma única thread | Mínimo de memória | Escolhido automaticamente em "máquinas pequenas" (aula 2.4) |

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

## Detalhes que costumam aparecer

- **`System.gc()`** pede uma coleta completa; em produção quase sempre é um erro. Algumas bibliotecas chamam; `-XX:+DisableExplicitGC` ignora essas chamadas (cuidado com código que libera memória direta assim).
- **Referências fracas** (`WeakReference`, `WeakHashMap`) e **soft** permitem que o GC libere objetos usados como cache, mas tornam o comportamento imprevisível. Prefira um cache com limite explícito, como o Caffeine (tópico 11).
- **Finalizers** (`finalize()`) estão depreciados e serão removidos; use try-with-resources e `Cleaner`.
- **Mais heap não é sempre melhor:** um heap maior reduz a frequência das coletas, mas com o G1 pode aumentar a duração de algumas pausas, e custa memória do container.

**Exercício:** rode o mesmo serviço sob a mesma carga com G1 e com ZGC, por 10 minutos cada. Monte uma tabela com: pausa máxima, p99 da latência das requisições, uso de CPU e memória total. Escreva qual coletor escolheria para uma API de pagamentos e para um job noturno, e por quê.

- [ ] Sei o que são GC roots e por que leak em Java é "objeto ainda alcançável"
- [ ] Sei explicar a hipótese geracional e por que a taxa de alocação importa
- [ ] Sei o que são pausas stop-the-world e safepoints
- [ ] Sei escolher entre G1, ZGC e Parallel, e por que o ZGC não é sempre a melhor escolha
- [ ] Consigo ler um GC log e identificar leak e Full GC

---

[← 2.1 Áreas de memória](01-areas-de-memoria.md) · [← Índice](README.md) · [2.3 JIT e warm-up →](03-jit-e-warm-up.md)

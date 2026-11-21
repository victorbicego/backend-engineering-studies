# 2.1 Áreas de memória

A JVM divide a memória do processo em várias regiões, cada uma com regras próprias de crescimento, limite e falha. Entender cada uma é o primeiro passo para diagnosticar qualquer problema de memória, e responde à pergunta que mais aparece com containers: "por que o processo usa bem mais memória do que o `-Xmx`?".

## As regiões

- **Heap:** onde ficam todos os objetos criados com `new` (inclusive arrays e o pool de strings). É a única região gerenciada pelo garbage collector. Nos coletores geracionais, divide-se em **young generation** (o Eden, onde objetos nascem, e dois *survivor spaces*, onde ficam os que sobreviveram a algumas coletas) e **old generation** (objetos que sobreviveram a várias coletas). O tamanho máximo é definido por `-Xmx` ou `-XX:MaxRAMPercentage`.
- **Stacks das threads:** cada thread de plataforma tem a sua, com um *frame* por método em execução, guardando variáveis locais, parâmetros e referências para objetos (os objetos em si ficam no heap). Recursão profunda demais gera `StackOverflowError`. O tamanho máximo padrão é 1 MB por thread (`-Xss`). As **virtual threads** (aula 3.7) guardam os seus frames no heap, em pedaços que crescem conforme a necessidade, por isso custam poucos KB.
- **Metaspace:** metadados das classes carregadas (estrutura, métodos, bytecode). Cresce com o número de classes. **Não tem limite por padrão**; vazamentos aqui acontecem quando classloaders não são liberados (comum em hot reload e em bibliotecas que geram classes em tempo de execução). Defina `-XX:MaxMetaspaceSize` para que um leak vire um erro claro em vez de consumir a memória do container.
- **Code cache:** o código de máquina gerado pelo JIT (aula 2.3). Se encher, o JIT para de compilar e o desempenho cai, com um aviso `CodeCache is full` no log.
- **Memória direta (off-heap):** buffers usados por NIO, Netty (presente no Spring WebFlux, no Reactor Netty e em vários clientes), drivers de banco e compressão. Fica fora do heap e é limitada por `-XX:MaxDirectMemorySize`, que por padrão é igual ao tamanho máximo do heap.
- **Estruturas internas da JVM e do GC:** tabelas do G1 e do ZGC, símbolos, dados do JIT. Costumam somar de 5% a 15% do heap.
- **Memória das bibliotecas nativas e do alocador do sistema:** o `malloc` da glibc cria várias "arenas" por thread, que podem reter memória já liberada. É uma causa conhecida de RSS crescendo devagar sem leak no heap; limitar com a variável de ambiente `MALLOC_ARENA_MAX=2` costuma resolver.

## Por que o processo usa mais que o `-Xmx`

Somando tudo, um processo com `-Xmx2g` pode facilmente usar 2,6 a 3 GB de memória real: 2 GB de heap, mais metaspace (100 a 300 MB num serviço Spring), code cache (até 240 MB), stacks das threads, buffers diretos e estruturas do GC. É o motivo número um de containers Java serem mortos por falta de memória (aula 2.4) mesmo com o heap "sob controle".

Dois detalhes que costumam confundir:

- **Memória reservada não é memória usada.** A JVM *reserva* espaço de endereçamento (por exemplo, 1 MB por stack de thread) mas só *compromete* páginas físicas conforme usa. O que importa para o container é o **RSS** (memória residente), não o espaço reservado. 500 threads reservam 500 MB, mas podem usar bem menos, dependendo da profundidade das chamadas.
- **O heap nem sempre devolve memória ao sistema.** Depois de crescer, o heap comprometido pode ficar alto mesmo após uma coleta. O G1 devolve memória ociosa periodicamente em algumas condições, e o ZGC devolve por padrão. Por isso, em containers, é comum fixar o heap inicial igual ao máximo (aula 2.4) e dimensionar o limite do container de acordo.

## Ponteiros comprimidos e o "limite de 32 GB"

Com heaps de até cerca de 32 GB, a JVM guarda referências a objetos em 4 bytes em vez de 8 (*compressed oops*). Acima disso, cada referência passa a ocupar 8 bytes, e o mesmo conjunto de objetos ocupa bem mais memória. Por isso se vê heaps de "31 GB" em vez de 32 ou 40: passar do limite pode deixar menos espaço útil do que antes. Em serviços de backend comuns (heaps de 512 MB a 4 GB), isso não é um problema.

## Medindo com Native Memory Tracking

```bash
# Ligar o rastreamento de memória nativa (custo de 5 a 10% de desempenho, use para investigar)
java -XX:NativeMemoryTracking=summary -jar app.jar

# Ver o resumo por categoria: Java Heap, Class, Thread, Code, GC, Internal...
jcmd <pid> VM.native_memory summary

# Comparar com uma linha de base para ver o que cresce
jcmd <pid> VM.native_memory baseline
jcmd <pid> VM.native_memory summary.diff
```

No resumo, cada categoria mostra **reserved** (reservado) e **committed** (comprometido). Compare o total *committed* com o RSS do processo (`ps -o rss <pid>` ou a métrica de memória do container). Se o RSS for bem maior que o total do NMT, a diferença está em memória que a JVM não controla: bibliotecas nativas e o alocador `malloc`.

## Sinais de cada problema

| Sintoma | Região provável |
| --- | --- |
| `OutOfMemoryError: Java heap space` | Heap (leak ou heap pequeno demais) |
| `OutOfMemoryError: Metaspace` | Classes demais ou classloaders vazando |
| `OutOfMemoryError: Direct buffer memory` | Buffers diretos (Netty, NIO) |
| `OutOfMemoryError: unable to create native thread` | Threads demais ou limite de processos do sistema |
| `StackOverflowError` | Recursão profunda ou infinita |
| Container morto (OOMKilled) sem `OutOfMemoryError` | Soma de tudo passou do limite do container (aula 2.4) |

**Exercício:** rode um serviço Spring Boot com Native Memory Tracking, gere carga, e monte uma tabela com quanto cada categoria ocupa. Compare o total com o RSS do processo (`ps -o rss`). Depois suba 1.000 threads de plataforma e veja quanto a categoria Thread cresce; repita com virtual threads.

- [ ] Sei descrever heap, stack, metaspace, code cache e memória direta
- [ ] Sei explicar por que o processo usa mais memória que o `-Xmx`
- [ ] Sei a diferença entre memória reservada, comprometida e RSS
- [ ] Sei usar Native Memory Tracking com baseline e diff
- [ ] Sei associar cada tipo de `OutOfMemoryError` à região que acabou

---

[← Índice](README.md) · [2.2 Garbage collection →](02-garbage-collection.md)

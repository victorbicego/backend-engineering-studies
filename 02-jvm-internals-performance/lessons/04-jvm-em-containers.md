# 2.4 JVM em containers

Desde o Java 10 (e no Java 8 a partir da atualização 191), a JVM lê os limites de CPU e de memória do *cgroup* do container, em vez dos recursos da máquina inteira. Isso resolveu o problema antigo de uma JVM num container de 1 GB achar que tinha os 64 GB do servidor. Mas os **padrões** da JVM continuam pensados para máquinas compartilhadas, não para um container dedicado a um único processo, e é preciso ajustá-los.

## O padrão desperdiça memória

Sem nenhuma flag, a JVM usa por padrão **25% da memória do container** como heap máximo. Num container de 1 GB, são 256 MB de heap e 750 MB praticamente sem uso. Por isso, configure o heap explicitamente, em **percentuais**, para que a mesma imagem funcione em ambientes com limites diferentes:

```bash
JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:InitialRAMPercentage=70 -XX:+ExitOnOutOfMemoryError -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/dumps"
```

- `MaxRAMPercentage=70`: o heap pode usar até 70% do limite do container; os outros 30% ficam para a memória fora do heap (metaspace, threads, code cache, buffers; aula 2.1). Em containers pequenos (512 MB), reduza para 60% ou menos, porque a parte fora do heap tem um tamanho mínimo que não diminui junto.
- `InitialRAMPercentage` igual ao máximo evita que o heap cresça aos poucos sob carga (cada crescimento custa coletas). Não espere que isso mostre logo no início se a memória cabe no container: o heap inicial é só *comprometido*, e as páginas físicas só entram no RSS quando são tocadas (aula 2.1). Para forçar isso você precisaria de `-XX:+AlwaysPreTouch`, que toca o heap inteiro no start e alonga a inicialização. E, com o ZGC, heap inicial igual ao máximo desliga a devolução de memória ao sistema.
- `ExitOnOutOfMemoryError`: depois de um `OutOfMemoryError`, a JVM fica num estado imprevisível (threads mortas no meio do trabalho, caches pela metade); é melhor terminar e deixar o Kubernetes reiniciar.
- `HeapDumpOnOutOfMemoryError`: guarda a evidência para investigar. Use um volume montado, senão o arquivo some quando o container reinicia. Lembre que um heap dump contém **dados pessoais** que estavam em memória (aula 2.5).

**`JAVA_TOOL_OPTIONS` ou `JAVA_OPTS`?** `JAVA_TOOL_OPTIONS` é lida pela própria JVM, em qualquer forma de inicialização (por isso a JVM imprime "Picked up JAVA_TOOL_OPTIONS" no log). `JAVA_OPTS` é só uma convenção de scripts de inicialização e não funciona se o `ENTRYPOINT` chama `java` diretamente. O efeito colateral de `JAVA_TOOL_OPTIONS` é que **toda** ferramenta Java iniciada naquele ambiente (`java -version`, `jcmd`...) imprime a mensagem "Picked up ...", o que pode poluir scripts que leem a saída desses comandos.

## Dois cenários de falha bem diferentes

|  | OutOfMemoryError | OOMKilled |
| --- | --- | --- |
| Quem decide | A JVM | O kernel do Linux |
| Causa | O heap (ou metaspace, ou memória direta) acabou | A memória total do processo passou do limite do container |
| Evidência | Stack trace e heap dump | Só o evento do Kubernetes (`Last State: OOMKilled`, exit code 137) |
| Correção típica | Leak ou heap pequeno demais | Percentual de heap alto demais, memória nativa, muitas threads |

No OOMKilled a JVM não tem chance de reagir: o processo é encerrado com `SIGKILL`, sem log, sem shutdown gracioso. Por isso ele é mais difícil de investigar. Containers normalmente não têm swap, então não existe "ficar lento antes de morrer": passou do limite, morre.

Um detalhe que surpreende: a memória que o cgroup conta contra o limite não é só a da JVM. Ela inclui o *page cache* (arquivos lidos e escritos) e volumes `emptyDir` com `medium: Memory` (tmpfs). Um serviço que grava arquivos grandes ou relatórios num `emptyDir` em memória pode ser morto sem que o RSS da JVM tenha crescido.

## CPU: o que a JVM enxerga

A JVM calcula quantos processadores tem a partir do **limite de CPU** do container (a cota do cgroup) e usa esse número para dimensionar as threads de GC, as threads do JIT, o `ForkJoinPool` comum (usado por streams paralelos e por `CompletableFuture` sem executor) e os pools padrão de várias bibliotecas.

Num pod Kubernetes **sem limite de CPU** (só com *request*), as versões atuais da JVM não usam o request; elas veem todos os núcleos do nó. Num nó de 32 núcleos, isso cria dezenas de threads de GC e JIT disputando a CPU que o pod realmente recebe. Se você não define limite de CPU (uma prática comum, tópico 14), informe o número explicitamente: `-XX:ActiveProcessorCount=2`.

**Limite de CPU e throttling.** Com um limite de CPU, o kernel aplica uma cota por janela de tempo (CFS quota, em geral 100 ms). A JVM vê, por exemplo, 1 processador, mas as threads de aplicação, de GC e de JIT **somadas** consomem a mesma cota; quando ela acaba, *todas* as threads do pod ficam paradas até a próxima janela (*throttling*). O sintoma são picos de latência com o uso médio de CPU aparentemente baixo, e muitas vezes coincidem com uma coleta de GC ou com o warm-up. Observe as métricas `container_cpu_cfs_throttled_periods_total` e `container_cpu_cfs_throttled_seconds_total` (do cAdvisor): se crescem, o pod está sendo limitado. É o trade-off da pergunta clássica "limite de CPU em Java, sim ou não?": com limite, você tem previsibilidade e isolamento, mas paga em throttling; sem limite, o pod usa a folga do nó, mas você precisa de `ActiveProcessorCount` para a JVM dimensionar suas threads, e vizinhos barulhentos viram problema. Se mantiver o limite, dê folga (1 a 2 CPUs) e acompanhe o throttling.

## A JVM se acha "máquina pequena"

Se o container tem menos de 2 CPUs **ou** menos de cerca de 1,8 GB de memória, a JVM se considera uma "máquina pequena" e escolhe o coletor **Serial** por padrão, com pausas longas de uma única thread que aparecem como picos de latência. Essa regra vale até o Java 26: no Java 27, o G1 passa a ser o coletor padrão em qualquer ambiente (JEP 523). Se você roda no Java 25 ou 26 em containers pequenos, defina o coletor explicitamente (`-XX:+UseG1GC`) e confira qual está em uso com `jcmd <pid> VM.flags`. Limites de CPU muito baixos (0,5) também reduzem as threads de GC e de JIT e alongam o warm-up (aula 2.3); serviços Java costumam precisar de 1 a 2 CPUs.

```bash
# Ver o que a JVM decidiu dentro do container
kubectl exec deploy/cobranca -- java -XX:+PrintFlagsFinal -version | grep -E "MaxHeapSize|UseSerialGC|UseG1GC|ActiveProcessorCount"
# Ou, no processo já rodando:
kubectl exec deploy/cobranca -- jcmd 1 VM.flags
```

## Como dimensionar o limite do container

1. Rode o serviço com carga realista e observe a memória total (RSS) estabilizada, não só o heap.
2. Some uma margem (20% a 30%) para picos.
3. Defina o limite de memória do container e ajuste o percentual de heap para que heap + memória fora do heap caibam com folga.
4. Use **request igual ao limit** para memória no Kubernetes, para que o pod seja menos candidato a remoção quando o nó fica sem memória (tópico 14). Atenção ao nome: o pod só recebe a classe de QoS *Guaranteed* se **CPU e memória** tiverem request igual ao limit em todos os containers; só com memória igual ele fica *Burstable*, com risco menor, mas sem a garantia total.

**Exercício:** rode um serviço num container com limite de 1 GB e 1 CPU sem nenhuma flag e descubra qual coletor e qual heap a JVM escolheu. Depois provoque um OOMKilled (heap em 95% e uma carga que usa memória nativa) e um OutOfMemoryError (um leak no heap), e compare as evidências de cada um.

- [ ] Sei configurar memória com `MaxRAMPercentage` e sei por que o padrão de 25% desperdiça memória
- [ ] Sei a diferença entre OutOfMemoryError e OOMKilled
- [ ] Sei quando a JVM escolhe o coletor Serial sozinha
- [ ] Sei como a JVM conta processadores com e sem limite de CPU, e como identificar CPU throttling
- [ ] Sei dimensionar o limite de memória de um container Java (incluindo page cache e tmpfs)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-08 — JVM settings for containers](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-08-jvm-settings-for-containers.md)

**Versões verificadas em nov/2026:** Java 25 e 26 (Serial automático em "máquina pequena"), Java 27 (G1 como padrão em qualquer ambiente, JEP 523)

---

[← 2.3 JIT e warm-up](03-jit-e-warm-up.md) · [← Índice](README.md) · [2.5 Ferramentas de diagnóstico →](05-ferramentas-de-diagnostico.md)

# 2.4 JVM em containers

Desde o Java 10 (e no Java 8 a partir da atualização 191), a JVM lê os limites de CPU e de memória do *cgroup* do container, em vez dos recursos da máquina inteira. Isso resolveu o problema antigo de uma JVM num container de 1 GB achar que tinha os 64 GB do servidor. Mas os **padrões** da JVM continuam pensados para máquinas compartilhadas, não para um container dedicado a um único processo, e é preciso ajustá-los.

## O padrão desperdiça memória

Sem nenhuma flag, a JVM usa por padrão **25% da memória do container** como heap máximo. Num container de 1 GB, são 256 MB de heap e 750 MB praticamente sem uso. Por isso, configure o heap explicitamente, em **percentuais**, para que a mesma imagem funcione em ambientes com limites diferentes:

```bash
JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:InitialRAMPercentage=70 -XX:+ExitOnOutOfMemoryError -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/dumps"
```

- `MaxRAMPercentage=70`: o heap pode usar até 70% do limite do container; os outros 30% ficam para a memória fora do heap (metaspace, threads, code cache, buffers; aula 2.1). Em containers pequenos (512 MB), reduza para 60% ou menos, porque a parte fora do heap tem um tamanho mínimo que não diminui junto.
- `InitialRAMPercentage` igual ao máximo evita que o heap cresça aos poucos sob carga (cada crescimento custa coletas) e mostra logo no início se a memória cabe no container.
- `ExitOnOutOfMemoryError`: depois de um `OutOfMemoryError`, a JVM fica num estado imprevisível (threads mortas no meio do trabalho, caches pela metade); é melhor terminar e deixar o Kubernetes reiniciar.
- `HeapDumpOnOutOfMemoryError`: guarda a evidência para investigar. Use um volume montado, senão o arquivo some quando o container reinicia. Lembre que um heap dump contém **dados pessoais** que estavam em memória (aula 2.5).

**`JAVA_TOOL_OPTIONS` ou `JAVA_OPTS`?** `JAVA_TOOL_OPTIONS` é lida pela própria JVM, em qualquer forma de inicialização (por isso a JVM imprime "Picked up JAVA_TOOL_OPTIONS" no log). `JAVA_OPTS` é só uma convenção de scripts de inicialização e não funciona se o `ENTRYPOINT` chama `java` diretamente.

## Dois cenários de falha bem diferentes

|  | OutOfMemoryError | OOMKilled |
| --- | --- | --- |
| Quem decide | A JVM | O kernel do Linux |
| Causa | O heap (ou metaspace, ou memória direta) acabou | A memória total do processo passou do limite do container |
| Evidência | Stack trace e heap dump | Só o evento do Kubernetes (`Last State: OOMKilled`, exit code 137) |
| Correção típica | Leak ou heap pequeno demais | Percentual de heap alto demais, memória nativa, muitas threads |

No OOMKilled a JVM não tem chance de reagir: o processo é encerrado com `SIGKILL`, sem log, sem shutdown gracioso. Por isso ele é mais difícil de investigar. Containers normalmente não têm swap, então não existe "ficar lento antes de morrer": passou do limite, morre.

## CPU: o que a JVM enxerga

A JVM calcula quantos processadores tem a partir do **limite de CPU** do container (a cota do cgroup) e usa esse número para dimensionar as threads de GC, as threads do JIT, o `ForkJoinPool` comum (usado por streams paralelos e por `CompletableFuture` sem executor) e os pools padrão de várias bibliotecas.

Num pod Kubernetes **sem limite de CPU** (só com *request*), as versões atuais da JVM não usam o request; elas veem todos os núcleos do nó. Num nó de 32 núcleos, isso cria dezenas de threads de GC e JIT disputando a CPU que o pod realmente recebe. Se você não define limite de CPU (uma prática comum, tópico 14), informe o número explicitamente: `-XX:ActiveProcessorCount=2`.

## A JVM se acha "máquina pequena"

Se o container tem menos de 2 CPUs **ou** menos de cerca de 1,8 GB de memória, a JVM se considera uma "máquina pequena" e escolhe o coletor **Serial** por padrão, com pausas longas de uma única thread que aparecem como picos de latência. Em containers pequenos, defina o coletor explicitamente (`-XX:+UseG1GC`) e confira qual está em uso com `jcmd <pid> VM.flags`. Limites de CPU muito baixos (0,5) também reduzem as threads de GC e de JIT e alongam o warm-up (aula 2.3); serviços Java costumam precisar de 1 a 2 CPUs.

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
4. Use **request igual ao limit** para memória no Kubernetes, para que o pod não seja o primeiro a ser removido quando o nó fica sem memória (tópico 14).

**Exercício:** rode um serviço num container com limite de 1 GB e 1 CPU sem nenhuma flag e descubra qual coletor e qual heap a JVM escolheu. Depois provoque um OOMKilled (heap em 95% e uma carga que usa memória nativa) e um OutOfMemoryError (um leak no heap), e compare as evidências de cada um.

- [ ] Sei configurar memória com `MaxRAMPercentage` e sei por que o padrão de 25% desperdiça memória
- [ ] Sei a diferença entre OutOfMemoryError e OOMKilled
- [ ] Sei quando a JVM escolhe o coletor Serial sozinha
- [ ] Sei como a JVM conta processadores com e sem limite de CPU
- [ ] Sei dimensionar o limite de memória de um container Java

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-08 — JVM settings for containers](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-08-jvm-settings-for-containers.md)

---

[← 2.3 JIT e warm-up](03-jit-e-warm-up.md) · [← Índice](README.md) · [2.5 Ferramentas de diagnóstico →](05-ferramentas-de-diagnostico.md)

# 2.5 Ferramentas de diagnóstico

Quando um serviço fica lento, consome memória demais ou trava em produção, adivinhar a causa custa horas. O JDK traz ferramentas que respondem perguntas específicas com dados. O segredo é saber **qual ferramenta responde qual pergunta** e ter um roteiro pronto antes do incidente.

## As ferramentas

| Ferramenta | Para que serve | Custo em produção |
| --- | --- | --- |
| `jcmd` | Canivete suíço: heap dump, thread dump, flags, JFR, memória nativa, histograma de classes | Depende do comando |
| `jstat -gcutil <pid> 1s` | Uso das gerações e GC em tempo real | Desprezível |
| `jcmd <pid> Thread.print` | Thread dump: o que cada thread de plataforma está fazendo agora | Pausa curta |
| `jcmd <pid> Thread.dump_to_file -format=json arquivo` | Thread dump que inclui as virtual threads | Pausa curta |
| `jcmd <pid> GC.class_histogram` | Quantos objetos de cada classe existem, sem gerar um dump inteiro | Pausa (faz uma coleta completa) |
| Heap dump + Eclipse MAT | Encontrar o que ocupa memória e quem segura cada objeto | Pausa longa, arquivo do tamanho do heap |
| Java Flight Recorder (JFR) | Gravação contínua de eventos: CPU, alocações, locks, I/O, GC, compilações | Abaixo de 1% com as configurações padrão |
| JDK Mission Control | Analisar gravações do JFR | Roda na sua máquina |
| async-profiler | Flame graphs de CPU, alocação, locks e tempo real (*wall clock*) | Baixo |

## Um roteiro de investigação por sintoma

- **Memória crescendo:** histograma de classes em dois momentos (as classes que mais crescem são as suspeitas) → heap dump → no MAT, "Leak Suspects" e o **dominator tree** (quais objetos, se fossem liberados, liberariam mais memória) → "Path to GC Roots" para descobrir **quem segura** o objeto. A resposta costuma ser um campo estático, um cache ou um `ThreadLocal`.
- **CPU alta:** async-profiler em modo `cpu` ou JFR → flame graph → os blocos mais largos no topo são onde o tempo vai. Antes, confira no GC log se a CPU não está sendo gasta pelo próprio GC (sinal de falta de memória).
- **Lento, mas CPU baixa:** o tempo está sendo gasto esperando. async-profiler em modo `wall` ou thread dumps em sequência → as threads esperam o quê? Um lock, o banco, uma chamada HTTP, uma conexão livre no pool (aula 7.7)?
- **Travado:** 3 thread dumps com 5 segundos de intervalo; threads presas no mesmo ponto em todos indicam o problema. O thread dump detecta e mostra deadlocks automaticamente (aula 3.9).

## Lendo um flame graph

Cada caixa é um método; a largura é a proporção de amostras em que ele aparecia (tempo, não ordem cronológica); embaixo de cada caixa está quem a chamou. Procure as caixas **largas no topo** da pilha: é ali que a CPU (ou a espera, no modo wall) realmente é gasta. Uma caixa larga embaixo só significa que muito trabalho passou por ela.

## Lendo um thread dump

O estado de cada thread ajuda, mas engana: uma thread em `RUNNABLE` dentro de `SocketInputStream.read` está, na prática, **esperando a rede**, não usando CPU. Olhe a pilha, não só o estado. Threads `BLOCKED` esperam um `synchronized`; o dump diz qual thread segura o lock.

## Obtendo os dados de dentro de um container

```bash
jcmd <pid> GC.heap_dump /tmp/heap.hprof
jcmd <pid> JFR.start duration=120s filename=/tmp/rec.jfr settings=profile
./asprof -d 60 -e cpu -f /tmp/cpu.html <pid>    # flame graph em HTML
kubectl cp cobranca-abc:/tmp/heap.hprof ./heap.hprof
```

Problemas comuns em containers:

- **Imagens mínimas** (distroless, só JRE) não têm `jcmd`. Use um container efêmero de depuração (`kubectl debug -it <pod> --image=eclipse-temurin:25-jdk --target=<container>`), que compartilha o processo, ou mantenha o JFR ligado continuamente com gravação em arquivo.
- O `jcmd` precisa rodar **com o mesmo usuário** do processo Java.
- O async-profiler precisa de permissões do kernel (`perf_events`), que costumam estar bloqueadas em containers; nesse caso use o modo `itimer` ou o JFR.

## Cuidados em produção

- **Um heap dump pausa a JVM** durante a escrita e pode ter vários GB. Se possível, tire de uma instância retirada do balanceamento.
- **Um heap dump contém dados pessoais e segredos** que estavam em memória: nomes, IBANs, tokens. Trate-o como dado sensível (proteção de dados, tópico 19): não copie para o seu notebook sem necessidade, apague depois da análise e siga as regras da empresa.
- **O JFR com as configurações padrão** tem custo abaixo de 1% e pode ficar sempre ligado, guardando os últimos minutos em disco. Quando acontece um incidente, basta exportar a gravação.

**Exercício:** crie três problemas num serviço de teste (um leak com mapa estático, um método com loop pesado de CPU e uma chamada que espera um lock disputado) e diagnostique cada um usando apenas as ferramentas da tabela, escrevendo os passos como um runbook.

- [ ] Sei tirar heap dump, thread dump e gravação JFR de um pod, inclusive sem JDK na imagem
- [ ] Sei usar o dominator tree e o "Path to GC Roots" do MAT
- [ ] Sei ler um flame graph de CPU e de wall clock
- [ ] Sei interpretar estados de threads num thread dump
- [ ] Tenho um roteiro de investigação por sintoma
- [ ] Sei por que um heap dump é dado sensível

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-09 — Diagnostics runbook and JFR on demand](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-09-diagnostics-runbook-and-jfr-on-demand.md)

---

[← 2.4 JVM em containers](04-jvm-em-containers.md) · [← Índice](README.md) · [2.6 Metodologia de performance →](06-metodologia-de-performance.md)

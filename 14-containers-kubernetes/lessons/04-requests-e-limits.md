# 14.4 Requests e limits

**Requests** são o que o scheduler reserva para o Pod ao escolher em qual nó colocá-lo: um nó só recebe o Pod se tiver aquela quantidade livre. **Limits** são o máximo que o container pode usar.

O comportamento ao passar do limite é diferente para cada recurso:

- Passar do limite de **memória** **mata** o container (OOMKilled), e o Kubernetes o reinicia.
- Passar do limite de **CPU** não mata, mas causa **throttling**: o processo é pausado até o próximo período de cota. Isso aparece como picos de latência inexplicáveis, inclusive durante o GC e a compilação JIT, que usam várias threads ao mesmo tempo.

Por que o throttling dói tanto em Java? O limite de CPU é aplicado por períodos de 100 ms: com limite de 500m, o container pode usar 50 ms de CPU a cada 100 ms. Se o GC usa 8 threads ao mesmo tempo (porque a JVM dimensionou o número de threads pelos núcleos do nó, ou porque alguém forçou `ParallelGCThreads`), ele consome os 50 ms em pouco mais de 6 ms de tempo real, e o container fica parado pelo resto do período. Uma pausa de GC que seria curta vira 90 ms de latência. O mesmo acontece no início da aplicação, quando o JIT compila muito código (aula 2.3).

Por isso, muitos times definem o limite de memória igual ao request (previsível) e **não definem limite de CPU**, apenas o request (deixando o container usar CPU ociosa do nó sem throttling). Outros preferem limites de CPU por isolamento entre times; nesse caso, monitore a métrica de throttling.

```yaml
resources:
  requests: { cpu: "500m", memory: "1Gi" }   # 500m = meio núcleo
  limits:   { memory: "1Gi" }                 # sem limite de CPU para evitar throttling
```

Com memória de 1 GiB e `MaxRAMPercentage=70` (tópico 2), o heap fica em torno de 700 MiB, sobrando espaço para a memória nativa. Essa configuração (limite de memória igual ao request e CPU só com request) é **Burstable**; para ser Guaranteed, o request de CPU também teria de ser igual ao limite. As **classes de QoS** definem quem é removido primeiro quando o nó fica sem memória: **Guaranteed** (requests iguais aos limits em todos os recursos) é a última; **Burstable** (algum request definido) fica no meio; **BestEffort** (nenhum request) é a primeira.

**Flags que acompanham o limite (aula 2.4):** a JVM lê o cgroup e se ajusta, mas com surpresas. Com menos de cerca de 1,8 GB de memória ou menos de 2 CPUs visíveis, ela se considera uma máquina pequena e escolhe o coletor **Serial**, e não o G1; se você quer o G1 num container de 1 GiB, declare `-XX:+UseG1GC` (ou aceite o Serial de propósito). E, **sem limite de CPU**, a JVM ignora o `request` e enxerga **todos os núcleos do nó** em `availableProcessors()`, o que dimensiona GC, ForkJoin e pools: fixe `-XX:ActiveProcessorCount` em um valor próximo do request (arredondado para cima). Junto com `-XX:MaxRAMPercentage`, são os três ajustes que ligam o limite do Kubernetes ao comportamento da JVM.

**Ajuste vertical sem reiniciar:** desde o Kubernetes 1.35 (beta na 1.33), o **in-place pod resize** é estável: é possível alterar requests e limits de CPU e memória de um Pod em execução, pelo subrecurso `resize`, sem recriá-lo. Isso ajuda no problema do warm-up descrito acima (dar mais CPU na partida e reduzi-la depois, sem reiniciar) e é usado pelo VerticalPodAutoscaler no modo `InPlaceOrRecreate` (verifique o estado do VPA na versão que você usa). Cuidados: o heap da JVM é calculado na partida, então aumentar a memória do container não aumenta o heap, e reduzir memória tem restrições (o kubelet pode recusar ou adiar o ajuste); e, se você fixou `-XX:ActiveProcessorCount`, o valor não acompanha o novo limite.

**E se o container for morto por OOM mesmo com o heap abaixo do limite?** O limite do container vale para **todo** o processo: heap, metaspace, pilhas das threads, buffers diretos, code cache. Um `MaxRAMPercentage` muito alto (90%, por exemplo) deixa pouca sobra para o resto, e o container é morto pelo kernel sem nenhum `OutOfMemoryError` no log, só o exit code 137 (aula 2.4).

Dimensione os requests pelo uso real (o p95 do uso de CPU e o pico de memória observados nas métricas), não por palpite. Requests altos demais desperdiçam dinheiro (o nó fica reservado e ocioso); baixos demais colocam Pods demais num nó e geram disputa.

**Exercício:** rode um serviço Java sob carga com limite de CPU de 500m e depois sem limite, e compare o p99 de latência e a métrica `container_cpu_cfs_throttled_periods_total`. Depois ajuste os requests de um serviço do seu trabalho com base nas métricas reais de uso.

- [ ] Sei a diferença entre requests e limits
- [ ] Sei por que limite de CPU causa latência
- [ ] Sei alinhar o limite de memória com o heap da JVM
- [ ] Sei dimensionar requests pelo uso real
- [ ] Sei os flags que ligam o limite à JVM (coletor, `ActiveProcessorCount`, `MaxRAMPercentage`) e a classe de QoS da minha configuração
- [ ] Sei o que o in-place pod resize resolve e o que ele não muda na JVM
- [ ] Sei por que um container pode ser morto por OOM com o heap abaixo do limite

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-03 — Requests and limits from measurements](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-03-requests-and-limits-from-measurements.md)

**Versões verificadas em nov/2026:** Kubernetes 1.35 a 1.37 (in-place pod resize estável desde a 1.35), Java 25

---

[← 14.3 Objetos básicos do Kubernetes](03-objetos-basicos-do-kubernetes.md) · [← Índice](README.md) · [14.5 Probes →](05-probes.md)

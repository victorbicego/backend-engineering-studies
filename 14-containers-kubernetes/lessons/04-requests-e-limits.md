# 14.4 Requests e limits

**Requests** são o que o scheduler reserva para o Pod ao escolher em qual nó colocá-lo: um nó só recebe o Pod se tiver aquela quantidade livre. **Limits** são o máximo que o container pode usar.

O comportamento ao passar do limite é diferente para cada recurso:

- Passar do limite de **memória** **mata** o container (OOMKilled), e o Kubernetes o reinicia.
- Passar do limite de **CPU** não mata, mas causa **throttling**: o processo é pausado até o próximo período de cota. Isso aparece como picos de latência inexplicáveis, inclusive durante o GC e a compilação JIT, que usam várias threads ao mesmo tempo.

Por que o throttling dói tanto em Java? O limite de CPU é aplicado por períodos de 100 ms: com limite de 500m, o container pode usar 50 ms de CPU a cada 100 ms. Se o GC usa 8 threads ao mesmo tempo, ele consome os 50 ms em pouco mais de 6 ms de tempo real, e o container fica parado pelo resto do período. Uma pausa de GC que seria curta vira 90 ms de latência. O mesmo acontece no início da aplicação, quando o JIT compila muito código (aula 2.3).

Por isso, muitos times definem o limite de memória igual ao request (previsível) e **não definem limite de CPU**, apenas o request (deixando o container usar CPU ociosa do nó sem throttling). Outros preferem limites de CPU por isolamento entre times; nesse caso, monitore a métrica de throttling.

```yaml
resources:
  requests: { cpu: "500m", memory: "1Gi" }   # 500m = meio núcleo
  limits:   { memory: "1Gi" }                 # sem limite de CPU para evitar throttling
```

Com memória de 1 GiB e `MaxRAMPercentage=70` (tópico 2), o heap fica em torno de 700 MiB, sobrando espaço para a memória nativa. As **classes de QoS** definem quem é removido primeiro quando o nó fica sem memória: **Guaranteed** (requests iguais aos limits em todos os recursos) é a última; **Burstable** (algum request definido) fica no meio; **BestEffort** (nenhum request) é a primeira.

**E se o container for morto por OOM mesmo com o heap abaixo do limite?** O limite do container vale para **todo** o processo: heap, metaspace, pilhas das threads, buffers diretos, code cache. Um `MaxRAMPercentage` muito alto (90%, por exemplo) deixa pouca sobra para o resto, e o container é morto pelo kernel sem nenhum `OutOfMemoryError` no log, só o exit code 137 (aula 2.4).

Dimensione os requests pelo uso real (o p95 do uso de CPU e o pico de memória observados nas métricas), não por palpite. Requests altos demais desperdiçam dinheiro (o nó fica reservado e ocioso); baixos demais colocam Pods demais num nó e geram disputa.

**Exercício:** rode um serviço Java sob carga com limite de CPU de 500m e depois sem limite, e compare o p99 de latência e a métrica `container_cpu_cfs_throttled_periods_total`. Depois ajuste os requests de um serviço do seu trabalho com base nas métricas reais de uso.

- [ ] Sei a diferença entre requests e limits
- [ ] Sei por que limite de CPU causa latência
- [ ] Sei alinhar o limite de memória com o heap da JVM
- [ ] Sei dimensionar requests pelo uso real
- [ ] Sei por que um container pode ser morto por OOM com o heap abaixo do limite

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-03 — Requests and limits from measurements](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-03-requests-and-limits-from-measurements.md)

---

[← 14.3 Objetos básicos do Kubernetes](03-objetos-basicos-do-kubernetes.md) · [← Índice](README.md) · [14.5 Probes →](05-probes.md)

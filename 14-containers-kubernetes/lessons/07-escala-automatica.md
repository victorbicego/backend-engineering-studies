# 14.7 Escala automática

O **HorizontalPodAutoscaler** (HPA) ajusta o número de réplicas com base em métricas:

- **CPU:** a métrica mais comum e a mais simples, mas ruim para serviços limitados por I/O, que ficam lentos sem usar muita CPU.
- **Memória:** raramente útil para Java, porque a JVM não devolve memória ao sistema operacional com facilidade; o uso fica alto mesmo sem carga.
- **Métricas customizadas:** requisições por segundo por Pod, latência, tamanho de uma fila interna, via Prometheus Adapter. Costumam refletir melhor a carga real.

```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata: { name: cobranca }
spec:
  scaleTargetRef: { apiVersion: apps/v1, kind: Deployment, name: cobranca }
  minReplicas: 3
  maxReplicas: 20
  metrics:
    - type: Resource
      resource: { name: cpu, target: { type: Utilization, averageUtilization: 60 } }  # % do request
  behavior:
    scaleDown: { stabilizationWindowSeconds: 300 }    # espera 5 min antes de reduzir: evita oscilação
```

O **KEDA** escala por eventos externos: o tamanho de uma fila SQS, o lag de um consumer group do Kafka, uma consulta no banco ou uma agenda ("aumentar às 8h no primeiro dia útil do mês"). E pode escalar até **zero** réplicas quando não há trabalho, economizando custo em workers.

**Escalar consumidores Kafka tem um teto:** o número de partições (aula 9.3). Com 12 partições, o 13º consumidor fica parado. Configure o máximo do KEDA de acordo, e lembre que cada mudança no número de consumidores causa um rebalanceamento.

Cuidados: o warm-up da JVM faz Pods novos responderem mais devagar justamente no pico; mantenha um mínimo de réplicas e escale um pouco antes do limite. Mais Pods significam mais conexões com o banco (tópico 7) e mais chamadas às dependências. E, para o número de Pods crescer, o cluster precisa de nós disponíveis: o **Cluster Autoscaler** ou o **Karpenter** adicionam nós, o que leva minutos.

**Como o HPA decide?** Ele calcula `réplicas desejadas = réplicas atuais × (métrica atual / alvo)`. Com 4 réplicas a 90% de CPU e alvo de 60%, ele pede 6. O alvo abaixo de 100% é a folga para absorver o pico enquanto os Pods novos sobem. E a CPU é medida em relação ao **request**: requests mal dimensionados (aula 14.4) fazem o HPA reagir errado.

**Escala vertical:** o VerticalPodAutoscaler ajusta os requests de cada Pod com base no uso, útil sobretudo no modo de recomendação, para descobrir os valores certos. Não combine VPA e HPA na mesma métrica de CPU, porque um anula o outro.

**Exercício:** configure um HPA por CPU e depois por requisições por segundo, gere uma carga em degraus e compare a velocidade de reação e a latência durante a escala. Em seguida, configure o KEDA para escalar um consumidor Kafka pelo lag.

- [ ] Sei escolher a métrica certa para o HPA
- [ ] Sei quando o KEDA é mais adequado
- [ ] Conheço os efeitos colaterais da escala (warm-up, conexões, nós)
- [ ] Sei como o HPA calcula o número de réplicas
- [ ] Sei que o número de partições limita a escala de consumidores Kafka

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-06 — Autoscaling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-06-autoscaling.md)

---

[← 14.6 Ciclo de vida e deploys sem perda](06-ciclo-de-vida-e-deploys-sem-perda.md) · [← Índice](README.md) · [14.8 Outros tipos de workload →](08-outros-tipos-de-workload.md)

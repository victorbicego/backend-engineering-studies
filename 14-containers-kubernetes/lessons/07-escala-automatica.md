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
    scaleUp:
      stabilizationWindowSeconds: 0                    # reage na hora ao pico
      policies: [{ type: Percent, value: 100, periodSeconds: 30 }]   # pode dobrar as réplicas a cada 30 s
    scaleDown:
      stabilizationWindowSeconds: 600                  # o padrão é 300 s; aqui, 10 min antes de reduzir
      policies: [{ type: Pods, value: 1, periodSeconds: 60 }]        # reduz no máximo 1 Pod por minuto
```

O bloco `behavior` ajusta a velocidade: o padrão do `scaleDown` já é uma janela de estabilização de **300 s** (5 min), e o do `scaleUp` não tem janela (sobe logo), então o exemplo acima é um ajuste real: subir agressivamente e descer devagar, porque o warm-up da JVM torna caro ter poucos Pods no pico. Há também uma **tolerância** de 10% em volta do alvo (padrão do controlador): o HPA não age se a métrica está dentro dela.

Com **sidecars** (service mesh, agente de telemetria, proxy de banco), a métrica `Resource` de CPU soma **todos os containers do Pod**, e um sidecar ocioso ou ocupado distorce a utilização da aplicação. A métrica **`ContainerResource`** (estável desde o Kubernetes 1.30) mede só o container indicado:

```yaml
    - type: ContainerResource
      containerResource: { name: cpu, container: app, target: { type: Utilization, averageUtilization: 60 } }
```

O **KEDA** escala por eventos externos: o tamanho de uma fila SQS, o lag de um consumer group do Kafka, uma consulta no banco ou uma agenda ("aumentar às 8h no primeiro dia útil do mês"). A divisão de responsabilidades é esta: o KEDA ativa e desativa o workload (de **0 para 1** réplica e de 1 para 0, quando não há trabalho, o que economiza custo em workers), e entre 1 e N quem escala é o HPA, que o KEDA cria e alimenta com as métricas externas. Para trabalhos em lote disparados por evento, o KEDA tem o `ScaledJob`, que cria um Job por unidade de trabalho em vez de escalar um Deployment.

**Escalar consumidores Kafka tem um teto:** o número de partições (aula 9.3). Com 12 partições, o 13º consumidor fica parado. Configure o máximo do KEDA de acordo, e lembre que cada mudança no número de consumidores causa um rebalanceamento.

Cuidados: o warm-up da JVM faz Pods novos responderem mais devagar justamente no pico; mantenha um mínimo de réplicas e escale um pouco antes do limite. Mais Pods significam mais conexões com o banco (tópico 7) e mais chamadas às dependências. E, para o número de Pods crescer, o cluster precisa de nós disponíveis: o **Cluster Autoscaler** ou o **Karpenter** adicionam nós, o que leva de dezenas de segundos a minutos. O Karpenter (API v1, estável) escolhe o tipo de instância sob demanda, em vez de depender de grupos de nós fixos, e consolida nós subutilizados; no EKS, o **EKS Auto Mode** (lançado em dez/2024) gerencia os nós por você, com o Karpenter por baixo (aula 15.4). Para absorver o pico enquanto um nó novo sobe e a JVM aquece, mantenha uma **folga proposital**: Pods "de espaço" (`pause`) com prioridade baixa (`PriorityClass` negativa) reservam capacidade e são despejados no instante em que um Pod real precisa do lugar, forçando o nó novo a subir antes da hora.

**Como o HPA decide?** Ele calcula `réplicas desejadas = réplicas atuais × (métrica atual / alvo)`. Com 4 réplicas a 90% de CPU e alvo de 60%, ele pede 6. O alvo abaixo de 100% é a folga para absorver o pico enquanto os Pods novos sobem. E a CPU é medida em relação ao **request**: requests mal dimensionados (aula 14.4) fazem o HPA reagir errado.

**Escala vertical:** o VerticalPodAutoscaler ajusta os requests de cada Pod com base no uso, útil sobretudo no modo de recomendação, para descobrir os valores certos. Não combine VPA e HPA na mesma métrica de CPU, porque um anula o outro.

**Exercício:** configure um HPA por CPU e depois por requisições por segundo, gere uma carga em degraus e compare a velocidade de reação e a latência durante a escala. Em seguida, configure o KEDA para escalar um consumidor Kafka pelo lag.

- [ ] Sei escolher a métrica certa para o HPA
- [ ] Sei quando o KEDA é mais adequado
- [ ] Conheço os efeitos colaterais da escala (warm-up, conexões, nós)
- [ ] Sei como o HPA calcula o número de réplicas
- [ ] Sei que o número de partições limita a escala de consumidores Kafka
- [ ] Sei ajustar `behavior` (scaleUp e scaleDown) e usar `ContainerResource` quando há sidecars
- [ ] Sei que o KEDA liga e desliga (0↔1) e o HPA escala de 1 a N, e como escalar nós com folga

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-06 — Autoscaling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-06-autoscaling.md)

**Versões verificadas em nov/2026:** Kubernetes 1.35 a 1.37 (`autoscaling/v2`; `ContainerResource` estável desde a 1.30), Karpenter v1, KEDA 2.x

---

[← 14.6 Ciclo de vida e deploys sem perda](06-ciclo-de-vida-e-deploys-sem-perda.md) · [← Índice](README.md) · [14.8 Outros tipos de workload →](08-outros-tipos-de-workload.md)

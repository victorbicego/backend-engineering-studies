# 14.8 Outros tipos de workload

| Workload | Quando usar | Cuidados |
| --- | --- | --- |
| StatefulSet | Pods com identidade estável (nome fixo) e volume próprio que acompanha o Pod: bancos, Kafka, Elasticsearch | Operar bancos no Kubernetes exige muita experiência; na maioria dos casos, prefira serviços gerenciados |
| Job | Uma tarefa que roda até terminar: uma migração, uma importação pontual | Defina `backoffLimit`, `activeDeadlineSeconds` e `ttlSecondsAfterFinished`; a tarefa deve ser idempotente, porque pode ser repetida. Para dividir o trabalho entre Pods, use Indexed Jobs (`completionMode: Indexed`); `podFailurePolicy` (estável desde a 1.31) decide quais falhas valem nova tentativa |
| CronJob | Job agendado: relatórios noturnos, limpezas | `concurrencyPolicy: Forbid` para não rodar duas execuções ao mesmo tempo; `startingDeadlineSeconds`; limite o histórico (`successfulJobsHistoryLimit`, `failedJobsHistoryLimit`); `suspend: true` pausa o agendamento; atenção ao fuso horário (`timeZone`, estável desde a 1.27) |
| DaemonSet | Um Pod por nó: agentes de log, de monitoramento, de rede | Normalmente gerenciado pelo time de plataforma |

```yaml
apiVersion: batch/v1
kind: CronJob
metadata: { name: lembretes-diarios }
spec:
  schedule: "0 8 * * 1-5"
  timeZone: "Europe/Berlin"
  concurrencyPolicy: Forbid
  startingDeadlineSeconds: 300
  successfulJobsHistoryLimit: 3
  failedJobsHistoryLimit: 3
  jobTemplate:
    spec:
      backoffLimit: 2
      activeDeadlineSeconds: 3600
      ttlSecondsAfterFinished: 86400          # remove o Job e os Pods 1 dia depois de terminar
      template:
        spec:
          restartPolicy: Never
          containers: [{ name: job, image: ghcr.io/empresa/lembretes:3f9a2c1 }]
```

Uma alternativa a CronJobs para tarefas da própria aplicação é o `@Scheduled` do Spring com ShedLock (para rodar em um só Pod); CronJobs separados são melhores para tarefas pesadas, que não devem disputar recursos com a API.

**Por que a idempotência é obrigatória em Jobs?** O Kubernetes **tenta** completar o Job, até o `backoffLimit` de falhas (depois disso o Job é marcado como falho), e não garante que ele roda exatamente uma vez: um Pod pode ser morto no meio (um nó que cai, uma manutenção) e o Job é reiniciado do começo. Um job que envia lembretes precisa saber quais já foram enviados (uma tabela de envios, aula 9.6). O CronJob também não é exato: segundo a documentação, ele pode criar **zero ou dois** Jobs para um mesmo horário (por exemplo, quando o controlador fica fora do ar ou perde o estado), e até `concurrencyPolicy: Forbid` não elimina isso, então o próprio job deve ser seguro contra execução duplicada.

**Init containers e sidecars nativos:** os *init containers* rodam em sequência, antes dos containers da aplicação (uma migração de banco, um download de configuração). Os **sidecars nativos** (estáveis desde o Kubernetes 1.33) são init containers com `restartPolicy: Always`: sobem antes da aplicação, ficam rodando junto com ela e são desligados **depois** dela, o que garante a ordem certa para um proxy ou agente de telemetria. Resolvem também um problema clássico dos Jobs: com um sidecar comum (proxy de service mesh ou de banco), o Pod do Job nunca termina porque o sidecar continua rodando; como o sidecar nativo é encerrado quando os containers principais acabam, o Job conclui.

```yaml
spec:
  template:
    spec:
      restartPolicy: Never
      initContainers:
        - name: proxy-banco
          image: ghcr.io/empresa/proxy-banco:1.4
          restartPolicy: Always               # torna o init container um sidecar nativo
      containers: [{ name: job, image: ghcr.io/empresa/lembretes:3f9a2c1 }]
```

**Bancos no Kubernetes:** é possível, com operadores maduros (CloudNativePG para PostgreSQL, Strimzi para Kafka), que automatizam failover, backup e upgrades. Mas o time passa a ser responsável por tudo isso. Com serviços gerenciados disponíveis, a recomendação para a maioria dos times é usá-los e deixar o Kubernetes para as aplicações sem estado.

**Exercício:** transforme uma tarefa agendada do projeto integrador num CronJob, garantindo que ela é idempotente. Provoque uma falha e verifique as tentativas, e confirme que duas execuções nunca rodam juntas.

- [ ] Sei quando usar cada tipo de workload
- [ ] Sei configurar CronJobs com segurança
- [ ] Sei que um Job pode rodar mais de uma vez (e um CronJob, zero ou duas) e por isso precisa ser idempotente
- [ ] Sei limpar e limitar o histórico de Jobs (`ttlSecondsAfterFinished`, `*HistoryLimit`) e conheço Indexed Jobs e `podFailurePolicy`
- [ ] Sei o que são sidecars nativos e por que evitam o Job que nunca termina

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-07 — Daily case-opening job as a Kubernetes CronJob](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-07-daily-case-opening-job-as-a-kubernetes-cronjob.md)

**Versões verificadas em nov/2026:** Kubernetes 1.35 a 1.37 (sidecars nativos estáveis desde a 1.33; `podFailurePolicy` desde a 1.31; `timeZone` do CronJob desde a 1.27)

---

[← 14.7 Escala automática](07-escala-automatica.md) · [← Índice](README.md) · [14.9 Helm e Kustomize →](09-helm-e-kustomize.md)

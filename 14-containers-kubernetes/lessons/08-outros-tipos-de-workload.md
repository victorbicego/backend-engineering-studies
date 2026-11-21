# 14.8 Outros tipos de workload

| Workload | Quando usar | Cuidados |
| --- | --- | --- |
| StatefulSet | Pods com identidade estável (nome fixo) e volume próprio que acompanha o Pod: bancos, Kafka, Elasticsearch | Operar bancos no Kubernetes exige muita experiência; na maioria dos casos, prefira serviços gerenciados |
| Job | Uma tarefa que roda até terminar: uma migração, uma importação pontual | Defina `backoffLimit` e `activeDeadlineSeconds`; a tarefa deve ser idempotente, porque pode ser repetida |
| CronJob | Job agendado: relatórios noturnos, limpezas | `concurrencyPolicy: Forbid` para não rodar duas execuções ao mesmo tempo; `startingDeadlineSeconds`; atenção ao fuso horário (`timeZone`) |
| DaemonSet | Um Pod por nó: agentes de log, de monitoramento, de rede | Normalmente gerenciado pelo time de plataforma |

```yaml
apiVersion: batch/v1
kind: CronJob
metadata: { name: lembretes-diarios }
spec:
  schedule: "0 8 * * 1-5"
  timeZone: "Europe/Berlin"
  concurrencyPolicy: Forbid
  jobTemplate:
    spec:
      backoffLimit: 2
      activeDeadlineSeconds: 3600
      template:
        spec:
          restartPolicy: Never
          containers: [{ name: job, image: ghcr.io/empresa/lembretes:3f9a2c1 }]
```

Uma alternativa a CronJobs para tarefas da própria aplicação é o `@Scheduled` do Spring com ShedLock (para rodar em um só Pod); CronJobs separados são melhores para tarefas pesadas, que não devem disputar recursos com a API.

**Por que a idempotência é obrigatória em Jobs?** O Kubernetes garante que o Job **completa** pelo menos uma vez, não que ele roda exatamente uma vez: um Pod pode ser morto no meio (um nó que cai, uma manutenção) e o Job é reiniciado do começo. Um job que envia lembretes precisa saber quais já foram enviados (uma tabela de envios, aula 9.6). Em casos raros, até `concurrencyPolicy: Forbid` não impede duas execuções (por exemplo, quando o controlador perde o estado), então o próprio job deve ser seguro contra isso.

**Bancos no Kubernetes:** é possível, com operadores maduros (CloudNativePG para PostgreSQL, Strimzi para Kafka), que automatizam failover, backup e upgrades. Mas o time passa a ser responsável por tudo isso. Com serviços gerenciados disponíveis, a recomendação para a maioria dos times é usá-los e deixar o Kubernetes para as aplicações sem estado.

**Exercício:** transforme uma tarefa agendada do projeto integrador num CronJob, garantindo que ela é idempotente. Provoque uma falha e verifique as tentativas, e confirme que duas execuções nunca rodam juntas.

- [ ] Sei quando usar cada tipo de workload
- [ ] Sei configurar CronJobs com segurança
- [ ] Sei que um Job pode rodar mais de uma vez e por isso precisa ser idempotente

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-07 — Daily case-opening job as a Kubernetes CronJob](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-07-daily-case-opening-job-as-a-kubernetes-cronjob.md)

---

[← 14.7 Escala automática](07-escala-automatica.md) · [← Índice](README.md) · [14.9 Helm e Kustomize →](09-helm-e-kustomize.md)

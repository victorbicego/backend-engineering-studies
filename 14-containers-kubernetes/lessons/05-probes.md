# 14.5 Probes

O Kubernetes usa três tipos de verificação de saúde, cada uma com uma consequência diferente:

| Probe | Pergunta | Se falhar |
| --- | --- | --- |
| Startup | "Já terminei de subir?" | As outras probes esperam; se nunca passar, o container é reiniciado |
| Readiness | "Posso receber tráfego agora?" | O Pod sai do Service (para de receber requisições), mas **não é reiniciado** |
| Liveness | "Estou travado sem conserto?" | O container é **reiniciado** |

O erro mais comum e mais perigoso: uma **liveness que depende do banco** ou de outros serviços. Se o banco cair, todas as liveness falham, o Kubernetes reinicia todos os Pods ao mesmo tempo, e eles voltam enfrentando o mesmo banco fora, num ciclo de reinicializações que só piora tudo (e ainda gera uma carga enorme de conexões quando o banco voltar). A liveness deve verificar apenas se a **própria aplicação** está viva.

A readiness, por outro lado, pode considerar dependências **essenciais** sem as quais o Pod não consegue atender nenhuma requisição, e é a forma de um Pod sair do balanceamento durante o desligamento ou o warm-up.

Cuidado mesmo na readiness: se uma dependência compartilhada (o banco) cai e todas as readiness falham, todos os Pods saem do Service, e o serviço inteiro responde com erro de conexão em vez de um 503 com uma mensagem clara. Às vezes é melhor manter os Pods na rotação e deixar a aplicação responder rapidamente com erro (e com circuit breaker, aula 12.4). Inclua na readiness só o que torna aquele **Pod específico** incapaz de atender, enquanto os outros Pods ainda conseguem.

**E a startup probe, para que serve?** Sem ela, a liveness começaria a verificar durante a inicialização, e uma aplicação que leva 60 segundos para subir seria reiniciada antes de terminar, em ciclo. A startup probe dá um tempo generoso só para subir, e depois entrega o controle para a liveness, que pode ser mais rigorosa.

```yaml
startupProbe:
  httpGet: { path: /actuator/health/liveness, port: 8081 }
  periodSeconds: 2
  failureThreshold: 60          # até 120 s para subir
livenessProbe:
  httpGet: { path: /actuator/health/liveness, port: 8081 }
  periodSeconds: 10
  timeoutSeconds: 3             # o padrão é 1 s
  failureThreshold: 3
readinessProbe:
  httpGet: { path: /actuator/health/readiness, port: 8081 }
  periodSeconds: 5
  timeoutSeconds: 3
  failureThreshold: 2
```

A porta 8081 é a porta de gerenciamento do Actuator, separada da porta da API (`management.server.port=8081` no `application.yml`), para que os endpoints de saúde não fiquem expostos pelo mesmo caminho do tráfego público. Ela precisa ser a mesma que o health check do balanceador usa (por exemplo, o ALB, aula 15.8) e a que o `containerPort` expõe.

O campo **`timeoutSeconds`** (padrão: 1 s) é o tempo que o kubelet espera a resposta: se passar disso, a probe conta como falha. É a causa mais comum de reinício, depois do banco na liveness: uma pausa de GC ou um pico de CPU maior que 1 s faz a liveness falhar `failureThreshold` vezes seguidas, e o container reiniciado é justamente o que estava só ocupado. Use 2 a 3 s e acompanhe as pausas de GC.

Além de `httpGet`, as probes podem ser `tcpSocket` (a porta aceita conexão), `grpc` (protocolo de health do gRPC, GA desde o Kubernetes 1.27) e `exec` (roda um comando no container). Para uma API HTTP com Actuator, o `httpGet` é o mais informativo.

No Spring Boot, com `management.endpoint.health.probes.enabled=true`, os grupos `liveness` e `readiness` refletem o estado da aplicação, e você escolhe quais indicadores entram em cada grupo (aula 6.8). Com o `server.shutdown=graceful`, no início do desligamento a readiness passa a `REFUSING_TRAFFIC` e começa a falhar, mantendo a liveness `CORRECT`: o Pod sai do balanceamento sem ser reiniciado (relação direta com o `preStop` da aula 14.6).

**O que a liveness deve detectar, então?** Situações em que só reiniciar resolve: um deadlock que travou todas as threads, um estado interno corrompido. Na prática, o endpoint de liveness do Actuator responde se a aplicação está viva e se o seu estado interno é `CORRECT`. Ela deve ser barata e não pode demorar: uma liveness lenta sob carga pode reiniciar Pods que só estavam ocupados.

**Exercício:** configure as probes acima. Depois coloque o indicador do banco na liveness, derrube o banco e observe o ciclo de reinicializações; corrija movendo-o para a readiness (ou removendo-o) e repita o experimento.

- [ ] Sei o que cada probe deve verificar e o que acontece quando falha
- [ ] Sei por que a liveness não deve depender do banco
- [ ] Sei configurar as probes com o Actuator, na porta de gerenciamento, e por que ajustar `timeoutSeconds`
- [ ] Conheço os tipos de probe (HTTP, TCP, gRPC, exec) e a relação entre readiness e desligamento
- [ ] Incluo na readiness só o que torna aquele Pod específico incapaz de atender

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-04 — Correct liveness, readiness and startup probes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-04-correct-liveness-readiness-and-startup-probes.md)

**Versões verificadas em nov/2026:** Kubernetes 1.35 a 1.37 (probes gRPC estáveis desde a 1.27), Spring Boot 4.1

---

[← 14.4 Requests e limits](04-requests-e-limits.md) · [← Índice](README.md) · [14.6 Ciclo de vida e deploys sem perda →](06-ciclo-de-vida-e-deploys-sem-perda.md)

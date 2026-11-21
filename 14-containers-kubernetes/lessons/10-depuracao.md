# 14.10 Depuração

| Sintoma | O que significa | Onde olhar e o que fazer |
| --- | --- | --- |
| `Pending` | Nenhum nó tem recursos (ou cumpre as regras de afinidade) para o Pod | `kubectl describe pod`: os eventos dizem o motivo ("Insufficient memory") |
| `ImagePullBackOff` | A imagem ou a tag não existe, ou falta permissão no registry | `describe pod`; confira o nome da imagem e o `imagePullSecret` |
| `CrashLoopBackOff` | O container inicia e morre repetidamente | `kubectl logs --previous` mostra os logs da execução que morreu |
| `OOMKilled` | Passou do limite de memória | `describe pod` (Last State, exit code 137); revise heap e limites (tópico 2) |
| `Running`, mas sem tráfego | A readiness está falhando | `describe pod` (eventos de probe) e `kubectl get endpoints` |
| `CreateContainerConfigError` | ConfigMap ou Secret referenciado não existe | `describe pod` |
| Lento sem motivo aparente | Throttling de CPU, nó sobrecarregado | Métricas de throttling e do nó; `kubectl top pod` |

Um roteiro de comandos que resolve a maioria dos problemas:

```bash
kubectl get pods -o wide                              # estado, reinícios, nó de cada Pod
kubectl describe pod cobranca-7d9f-abc                # eventos: o primeiro lugar a olhar
kubectl get events --sort-by=.lastTimestamp           # eventos recentes do namespace
kubectl logs deploy/cobranca --previous --tail=200    # logs da execução anterior (que morreu)
kubectl top pod                                       # uso atual de CPU e memória
kubectl exec -it cobranca-7d9f-abc -- jcmd 1 Thread.print   # thread dump (o Java é o PID 1)
kubectl port-forward svc/cobranca 8080:80             # acessar o serviço localmente
kubectl debug -it cobranca-7d9f-abc --image=busybox --target=app   # container de debug em imagens sem shell
```

Em imagens distroless, sem shell, o `kubectl debug` adiciona um container efêmero com ferramentas ao Pod em execução. Para problemas de rede entre serviços, teste a resolução de DNS e a conectividade a partir de um Pod temporário no mesmo namespace.

**A ordem que mais economiza tempo:** primeiro os **eventos** (`describe` e `get events`), que dizem o que o Kubernetes tentou fazer e por que falhou; depois os **logs** (da execução atual e da anterior); depois as **métricas**. Muita gente começa pelos logs da aplicação quando o problema é de agendamento ou de imagem, que nunca chega a gerar log.

**Exit codes que ajudam:** 137 significa que o processo recebeu SIGKILL (normalmente OOM, ou o fim do tempo de desligamento); 143 significa SIGTERM (desligamento normal); 1 é um erro da própria aplicação, e a causa está nos logs.

**Cuidado em produção:** `kubectl exec` e `port-forward` dão acesso direto a um Pod com dados reais. Use com permissões restritas, registre o acesso, e prefira as ferramentas de observabilidade (tópico 17) para o dia a dia.

**Exercício:** provoque e resolva cada estado da tabela num cluster local: um Pod com request maior que o nó (Pending), uma tag errada (ImagePullBackOff), uma variável de ambiente obrigatória faltando (CrashLoopBackOff), um limite de memória pequeno (OOMKilled), uma readiness errada e um Secret inexistente. Escreva um runbook com os passos de diagnóstico de cada um.

- [ ] Sei diagnosticar cada estado de erro da tabela
- [ ] Sei os comandos essenciais de depuração
- [ ] Sei depurar Pods sem shell com `kubectl debug`
- [ ] Sei interpretar os exit codes 137 e 143

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-09 — Kubernetes troubleshooting runbook](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-09-kubernetes-troubleshooting-runbook.md)

---

[← 14.9 Helm e Kustomize](09-helm-e-kustomize.md) · [← Índice](README.md) · [14.11 Segurança no Kubernetes →](11-seguranca-no-kubernetes.md)

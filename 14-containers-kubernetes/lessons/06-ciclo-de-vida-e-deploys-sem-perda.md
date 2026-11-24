# 14.6 Ciclo de vida e deploys sem perda

No **rolling update**, o Deployment cria Pods novos e remove os antigos aos poucos, controlado por `maxSurge` (quantos Pods a mais podem existir durante a troca) e `maxUnavailable` (quantos podem ficar indisponíveis). Para nenhuma requisição se perder:

1. **Entrada:** o Pod novo só recebe tráfego quando a readiness passa (e, idealmente, depois do warm-up).
2. **Saída:** ao remover um Pod antigo, duas coisas começam **em paralelo**: (a) o Pod é removido dos endpoints do Service, o que leva alguns segundos para se propagar pelo cluster (kube-proxy, Ingress, load balancers); e (b) o kubelet executa o `preStop`, se existir. O **SIGTERM só é enviado depois que o `preStop` termina**. Se a aplicação receber o SIGTERM e parar imediatamente, as requisições que ainda chegam enquanto os endpoints se propagam falham.
3. Um **`preStop`** com uma pequena pausa (5 a 10 s) atrasa o SIGTERM até a remoção se propagar. O `terminationGracePeriodSeconds` conta **desde o início do `preStop`**, e não desde o SIGTERM.
4. Ao receber o SIGTERM, a aplicação para de aceitar conexões novas e **termina as requisições em andamento** (`server.shutdown=graceful`), e para de consumir mensagens.
5. Se passar do `terminationGracePeriodSeconds`, o processo recebe **SIGKILL** e morre na hora.

```yaml
spec:
  strategy:
    rollingUpdate: { maxSurge: 1, maxUnavailable: 0 }    # nunca ficar com menos réplicas que o desejado
  template:
    spec:
      terminationGracePeriodSeconds: 45                  # maior que preStop + tempo de shutdown da aplicação
      containers:
        - name: app
          lifecycle:
            preStop: { sleep: { seconds: 10 } }
```

A ação `sleep` do `preStop` existe desde o Kubernetes 1.29 (alpha), vem ligada por padrão desde a 1.30 (beta) e é estável a partir da **1.34**. Ela foi criada para imagens distroless, que não têm o binário `sleep`. Em clusters mais antigos, use `exec: { command: ["sleep", "10"] }`, o que exige o binário na imagem.

```yaml
# application.yml
server.shutdown: graceful
spring.lifecycle.timeout-per-shutdown-phase: 25s
```

Um **PodDisruptionBudget** (por exemplo, `maxUnavailable: 1`) impede que manutenções **voluntárias** do cluster (atualização e `drain` de nós, por exemplo) derrubem réplicas demais ao mesmo tempo. Ele não protege contra falhas involuntárias (um nó que cai). Cuidado com `minAvailable` igual ao número de réplicas: nenhuma réplica pode ser removida, e o `drain` do nó (e o upgrade do cluster) fica bloqueado para sempre; por isso `maxUnavailable` costuma ser a escolha mais segura. E **anti-affinity** ou **topology spread constraints** espalham as réplicas por nós e zonas diferentes, para que a perda de um nó não derrube todas.

**Com um balanceador fora do cluster (ALB na AWS):** o tráfego também depende do balanceador. No EKS com o AWS Load Balancer Controller e `target-type: ip`, o alvo do Pod precisa ser desregistrado do target group, e o ALB leva alguns segundos para parar de enviar requisições novas a ele; enquanto isso vale o **deregistration delay** do target group (padrão: 300 s), que deixa terminar as conexões em andamento. Esse tempo de propagação define quantos segundos de `preStop` você precisa (meça, e costuma ser mais que os 5 a 10 s do cluster), e a falta dele é uma causa muito comum de erros 502 em deploys na AWS (aula 15.8). Na entrada, as **readiness gates** do controlador fazem o Pod só ser considerado pronto quando o alvo está saudável no target group, para que o rolling update não remova os Pods antigos antes de os novos receberem tráfego de verdade.

**Observando e voltando atrás:** `minReadySeconds` exige que o Pod novo fique pronto por esse tempo antes de contar como disponível, e `progressDeadlineSeconds` marca o rollout como falho se ele não avançar (o Deployment não desfaz sozinho). Para voltar à revisão anterior, use `kubectl rollout undo deploy/cobranca` (ou, em GitOps, reverta o commit; aula 14.9). O rolling update é só uma das estratégias: **blue/green** (duas versões completas, com troca de tráfego de uma vez) e **canary** (uma fração do tráfego para a versão nova, por exemplo com pesos em um `HTTPRoute` da Gateway API, como na aula 14.3, ou com o Argo Rollouts) dão mais controle; as estratégias de deploy e o rollback ficam nas aulas 18.6 e 18.7.

**Por que o `preStop` com pausa, e não só o graceful shutdown?** Porque o problema acontece **antes** de a aplicação parar de aceitar requisições: nos segundos em que o Pod ainda aparece como destino em algum balanceador, ele já recebeu o SIGTERM e fechou o servidor. A pausa mantém a aplicação funcionando normalmente até que todos os balanceadores tenham parado de mandar tráfego. É um detalhe que parece estranho e é responsável por boa parte dos erros em deploys.

**E os consumidores Kafka e jobs em andamento?** O graceful shutdown do Spring para os listeners e espera o processamento atual terminar, dentro do tempo configurado. O que não terminar será reprocessado por outro Pod (aula 9.4), por isso a idempotência importa também nos deploys. Jobs longos devem ser capazes de retomar de onde pararam.

**Exercício:** rode um teste de carga contínuo com k6 contra o serviço e faça vários rolling updates seguidos. Conte os erros sem `preStop` e sem graceful shutdown, e depois com a configuração acima, até chegar a zero erros. Por fim, faça um deploy com uma imagem quebrada e volte com `kubectl rollout undo`.

- [ ] Sei a sequência de desligamento de um Pod
- [ ] Sei configurar deploys sem perda de requisições
- [ ] Sei usar PodDisruptionBudget (e por que `minAvailable` igual às réplicas bloqueia o `drain`) e espalhar réplicas por zonas
- [ ] Sei por que um ALB exige mais tempo de `preStop` e conheço rollback e estratégias progressivas
- [ ] Sei por que o `preStop` é necessário mesmo com graceful shutdown

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-05 — Rolling updates without lost requests](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-05-rolling-updates-without-lost-requests.md)

**Versões verificadas em nov/2026:** Kubernetes 1.35 a 1.37 (`preStop` com `sleep` estável desde a 1.34), Spring Boot 4.1, AWS Load Balancer Controller

---

[← 14.5 Probes](05-probes.md) · [← Índice](README.md) · [14.7 Escala automática →](07-escala-automatica.md)

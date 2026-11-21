# 14.6 Ciclo de vida e deploys sem perda

No **rolling update**, o Deployment cria Pods novos e remove os antigos aos poucos, controlado por `maxSurge` (quantos Pods a mais podem existir durante a troca) e `maxUnavailable` (quantos podem ficar indisponíveis). Para nenhuma requisição se perder:

1. **Entrada:** o Pod novo só recebe tráfego quando a readiness passa (e, idealmente, depois do warm-up).
2. **Saída:** ao remover um Pod antigo, o Kubernetes faz duas coisas **ao mesmo tempo**: envia **SIGTERM** ao container e o remove dos endpoints do Service. Essa remoção leva alguns segundos para se propagar pelo cluster (kube-proxy, Ingress, load balancers). Se a aplicação parar imediatamente, as requisições que ainda chegam nesses segundos falham.
3. Um **`preStop`** com uma pequena pausa (5 a 10 s) atrasa o SIGTERM até a remoção se propagar.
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

```yaml
# application.yml
server.shutdown: graceful
spring.lifecycle.timeout-per-shutdown-phase: 25s
```

Um **PodDisruptionBudget** (por exemplo, `minAvailable: 2`) impede que manutenções voluntárias do cluster (atualização de nós, por exemplo) derrubem réplicas demais ao mesmo tempo. E **anti-affinity** ou **topology spread constraints** espalham as réplicas por nós e zonas diferentes, para que a perda de um nó não derrube todas.

**Por que o `preStop` com pausa, e não só o graceful shutdown?** Porque o problema acontece **antes** de a aplicação parar de aceitar requisições: nos segundos em que o Pod ainda aparece como destino em algum balanceador, ele já recebeu o SIGTERM e fechou o servidor. A pausa mantém a aplicação funcionando normalmente até que todos os balanceadores tenham parado de mandar tráfego. É um detalhe que parece estranho e é responsável por boa parte dos erros em deploys.

**E os consumidores Kafka e jobs em andamento?** O graceful shutdown do Spring para os listeners e espera o processamento atual terminar, dentro do tempo configurado. O que não terminar será reprocessado por outro Pod (aula 9.4), por isso a idempotência importa também nos deploys. Jobs longos devem ser capazes de retomar de onde pararam.

**Exercício:** rode um teste de carga contínuo com k6 contra o serviço e faça vários rolling updates seguidos. Conte os erros sem `preStop` e sem graceful shutdown, e depois com a configuração acima, até chegar a zero erros.

- [ ] Sei a sequência de desligamento de um Pod
- [ ] Sei configurar deploys sem perda de requisições
- [ ] Sei usar PodDisruptionBudget e espalhar réplicas por zonas
- [ ] Sei por que o `preStop` é necessário mesmo com graceful shutdown

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-05 — Rolling updates without lost requests](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-05-rolling-updates-without-lost-requests.md)

---

[← 14.5 Probes](05-probes.md) · [← Índice](README.md) · [14.7 Escala automática →](07-escala-automatica.md)

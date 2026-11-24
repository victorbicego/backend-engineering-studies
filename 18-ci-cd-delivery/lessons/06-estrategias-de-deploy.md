# 18.6 Estratégias de deploy

| Estratégia | Como funciona | Vantagem | Custo |
| --- | --- | --- | --- |
| Recreate | Derruba a versão antiga e sobe a nova | Simples; nunca há duas versões ao mesmo tempo | Indisponibilidade durante a troca |
| Rolling | Substitui instâncias aos poucos (o padrão do Kubernetes) | Sem indisponibilidade, sem infraestrutura extra | Duas versões rodando ao mesmo tempo; rollback é outro rolling |
| Blue-green | Dois ambientes completos; o tráfego troca de uma vez para o novo | Rollback instantâneo (voltar o tráfego) | Dobro de infraestrutura durante a troca |
| Canary | Uma pequena fração do tráfego vai para a versão nova; observa-se antes de aumentar | Problemas atingem poucos usuários; decisão baseada em dados | Exige boas métricas e automação |
| Shadow | A versão nova recebe uma cópia do tráfego, sem responder ao usuário | Testa com tráfego real sem nenhum risco ao usuário | Efeitos colaterais (gravações, chamadas externas) precisam ser desligados |

O **canary** com análise automática é o padrão em empresas maduras. Com Argo Rollouts ou Flagger, o deploy avança em passos (5%, 25%, 50%, 100%) e, durante os passos, consulta métricas (taxa de erro, latência, métricas de negócio) comparando a versão nova com a antiga. Se piorar, o rollback é automático.

Dois detalhes que decidem se o rolling e o blue-green realmente funcionam sem indisponibilidade: no **rolling**, `maxSurge`/`maxUnavailable` e as readiness probes precisam estar certos (aula 14.6); no **blue-green**, o banco e outros estados compartilhados não são duplicados, então a troca só é reversível se as duas versões forem compatíveis com o mesmo esquema (aula 18.7).

**Por que comparar com a versão antiga, e não com um limite fixo?** Porque a taxa de erro "normal" varia ao longo do dia e com a carga. Se a versão antiga tem 0,8% de erros naquele momento (um parceiro instável) e a nova também, o problema não é da versão nova. Comparar as duas ao mesmo tempo, com o mesmo tráfego, isola o efeito da mudança.

**O canary pega tudo?** Não. Ele pega problemas que aparecem nas métricas observadas, com o tráfego que passou pela versão nova. Um bug que afeta só um tipo raro de requisição pode passar pelos 5% sem aparecer. Por isso a escolha das métricas importa (o postmortem da aula 17.9 é exatamente um caso de canary que olhava só a latência), e as métricas de negócio (pagamentos aprovados por provedor) costumam pegar o que as técnicas não pegam.

```yaml
# Argo Rollouts: canary com análise automática (compara canary x stable)
apiVersion: argoproj.io/v1alpha1
kind: Rollout
metadata: { name: cobranca }
spec:
  # ... selector, template do pod etc. como num Deployment
  strategy:
    canary:
      stableService: cobranca-stable
      canaryService: cobranca-canary
      trafficRouting:                 # sem isso, o peso é só uma proporção de réplicas
        istio:                        # ou Gateway API, ALB... conforme o seu ambiente
          virtualService: { name: cobranca, routes: [primary] }
      steps:
        - setWeight: 5
        - pause: { duration: 5m }
        - analysis: &analise
            templates: [{ templateName: taxa-de-erro }]
            args:
              - name: hash-canary
                valueFrom: { podTemplateHashValue: Latest }
              - name: hash-stable
                valueFrom: { podTemplateHashValue: Stable }
        - setWeight: 25
        - pause: { duration: 10m }
        - analysis: *analise
        - setWeight: 50
        - pause: { duration: 10m }
        - analysis: *analise
        - setWeight: 100
---
# AnalysisTemplate "taxa-de-erro": falha se o canary erra mais de 1 ponto percentual
# acima do stable, medidos ao mesmo tempo e com o mesmo tráfego
apiVersion: argoproj.io/v1alpha1
kind: AnalysisTemplate
metadata: { name: taxa-de-erro }
spec:
  args:
    - name: hash-canary
    - name: hash-stable
  metrics:
    - name: erro-canary-menos-stable
      interval: 1m
      count: 5
      failureLimit: 1
      successCondition: result[0] < 0.01
      provider:
        prometheus:
          address: http://prometheus.monitoring:9090
          query: |
            (
              sum(rate(http_server_requests_seconds_count{app="cobranca",rollouts_pod_template_hash="{{args.hash-canary}}",status=~"5.."}[5m]))
              / sum(rate(http_server_requests_seconds_count{app="cobranca",rollouts_pod_template_hash="{{args.hash-canary}}"}[5m]))
              or vector(0)
            ) - (
              sum(rate(http_server_requests_seconds_count{app="cobranca",rollouts_pod_template_hash="{{args.hash-stable}}",status=~"5.."}[5m]))
              / sum(rate(http_server_requests_seconds_count{app="cobranca",rollouts_pod_template_hash="{{args.hash-stable}}"}[5m]))
              or vector(0)
            )
```

Pontos que fazem esse YAML funcionar de verdade:

- **`args` declarados no template e passados no passo `analysis`.** O Argo Rollouts injeta o hash do ReplicaSet novo (`Latest`) e do antigo (`Stable`) com `podTemplateHashValue`; sem os dois argumentos a análise nem inicia.
- **O label `rollouts_pod_template_hash` precisa existir nas métricas.** O Argo Rollouts coloca o hash como label `rollouts-pod-template-hash` em cada pod; o Prometheus precisa copiá-lo para as séries (relabel do pod label na configuração de scrape). O label `version` não é padrão do Spring Boot, então não dependa dele.
- **`or vector(0)`**: com 5% do tráfego e poucos erros, a série de erros pode simplesmente não existir. Sem tratar isso, a consulta devolve vazio ou `NaN` e a análise reprova (ou fica inconclusiva) sem que a versão tenha problema. Se nem o canary receber tráfego, o resultado também é 0 e a análise "passa" sem medir nada; por isso o `pause` antes da análise e, na prática, uma métrica extra de volume mínimo.
- **`trafficRouting`**: sem Ingress, Gateway API ou service mesh controlando o tráfego, `setWeight: 5` é aproximado pela proporção de réplicas (5% exigiria pelo menos 20 réplicas); com `trafficRouting`, o peso é aplicado de verdade, independentemente do número de réplicas.

**Exercício:** instale o Argo Rollouts num cluster local e configure um canary com análise de taxa de erro (canary contra stable). Faça o deploy de uma versão que falha em 10% das requisições e verifique que o rollback acontece automaticamente, com poucos usuários afetados.

- [ ] Sei escolher a estratégia de deploy adequada
- [ ] Sei configurar um canary com análise automática
- [ ] Sei por que o canary compara as versões ao mesmo tempo, e seus limites

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-32 — Canary releases with automatic rollback](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-32-canary-releases-with-automatic-rollback.md)

**Versões verificadas em nov/2026:** Argo Rollouts 1.10, Prometheus (PromQL).

---

[← 18.5 Deploy versus release e feature flags](05-deploy-versus-release-e-feature-flags.md) · [← Índice](README.md) · [18.7 Rollback e compatibilidade →](07-rollback-e-compatibilidade.md)

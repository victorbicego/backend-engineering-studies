# 18.6 Estratégias de deploy

| Estratégia | Como funciona | Vantagem | Custo |
| --- | --- | --- | --- |
| Recreate | Derruba a versão antiga e sobe a nova | Simples; nunca há duas versões ao mesmo tempo | Indisponibilidade durante a troca |
| Rolling | Substitui instâncias aos poucos (o padrão do Kubernetes) | Sem indisponibilidade, sem infraestrutura extra | Duas versões rodando ao mesmo tempo; rollback é outro rolling |
| Blue-green | Dois ambientes completos; o tráfego troca de uma vez para o novo | Rollback instantâneo (voltar o tráfego) | Dobro de infraestrutura durante a troca |
| Canary | Uma pequena fração do tráfego vai para a versão nova; observa-se antes de aumentar | Problemas atingem poucos usuários; decisão baseada em dados | Exige boas métricas e automação |
| Shadow | A versão nova recebe uma cópia do tráfego, sem responder ao usuário | Testa com tráfego real sem nenhum risco ao usuário | Efeitos colaterais (gravações, chamadas externas) precisam ser desligados |

O **canary** com análise automática é o padrão em empresas maduras. Com Argo Rollouts ou Flagger, o deploy avança em passos (5%, 25%, 50%, 100%) e, a cada passo, consulta métricas (taxa de erro, latência, métricas de negócio) comparando a versão nova com a antiga. Se piorar, o rollback é automático.

**Por que comparar com a versão antiga, e não com um limite fixo?** Porque a taxa de erro "normal" varia ao longo do dia e com a carga. Se a versão antiga tem 0,8% de erros naquele momento (um parceiro instável) e a nova também, o problema não é da versão nova. Comparar as duas ao mesmo tempo, com o mesmo tráfego, isola o efeito da mudança.

**O canary pega tudo?** Não. Ele pega problemas que aparecem nas métricas observadas, com o tráfego que passou pela versão nova. Um bug que afeta só um tipo raro de requisição pode passar pelos 5% sem aparecer. Por isso a escolha das métricas importa (o postmortem da aula 17.9 é exatamente um caso de canary que olhava só a latência), e as métricas de negócio (pagamentos aprovados por provedor) costumam pegar o que as técnicas não pegam.

```yaml
# Argo Rollouts: canary com análise automática
strategy:
  canary:
    steps:
      - setWeight: 5
      - pause: { duration: 5m }
      - analysis: { templates: [{ templateName: taxa-de-erro }] }
      - setWeight: 25
      - pause: { duration: 10m }
      - analysis: { templates: [{ templateName: taxa-de-erro }] }
      - setWeight: 100
---
# AnalysisTemplate "taxa-de-erro": falha se mais de 1% de erros na versão nova
metrics:
  - name: taxa-erro
    interval: 1m
    failureLimit: 1
    successCondition: result[0] < 0.01
    provider:
      prometheus:
        query: |
          sum(rate(http_server_requests_seconds_count{app="cobranca",version="{{args.versao}}",status=~"5.."}[2m]))
          / sum(rate(http_server_requests_seconds_count{app="cobranca",version="{{args.versao}}"}[2m]))
```

**Exercício:** instale o Argo Rollouts num cluster local e configure um canary com análise de taxa de erro. Faça o deploy de uma versão que falha em 10% das requisições e verifique que o rollback acontece automaticamente, com poucos usuários afetados.

- [ ] Sei escolher a estratégia de deploy adequada
- [ ] Sei configurar um canary com análise automática
- [ ] Sei por que o canary compara as versões ao mesmo tempo, e seus limites

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-32 — Canary releases with automatic rollback](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-32-canary-releases-with-automatic-rollback.md)

---

[← 18.5 Deploy versus release e feature flags](05-deploy-versus-release-e-feature-flags.md) · [← Índice](README.md) · [18.7 Rollback e compatibilidade →](07-rollback-e-compatibilidade.md)

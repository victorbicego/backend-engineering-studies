# 14.9 Helm e Kustomize

Com vários serviços e ambientes, escrever e manter YAML à mão vira repetição e erro. Duas ferramentas resolvem de formas diferentes:

**Helm** empacota os manifests como **charts**: templates com variáveis, preenchidos por arquivos `values.yaml` (um por ambiente). Permite versionar, instalar, atualizar e reverter releases (`helm rollback`). É também o formato padrão para instalar software de terceiros (Prometheus, Kafka, ingress controllers).

```yaml
# templates/deployment.yaml (trecho)
spec:
  replicas: {{ .Values.replicas }}
  template:
    spec:
      containers:
        - name: app
          image: "{{ .Values.image.repository }}:{{ .Values.image.tag }}"
          resources: {{- toYaml .Values.resources | nindent 12 }}

# values-prod.yaml
replicas: 6
image: { repository: ghcr.io/empresa/cobranca, tag: 3f9a2c1 }
resources: { requests: { cpu: 500m, memory: 1Gi }, limits: { memory: 1Gi } }
```

**Kustomize** (embutido no `kubectl`) usa outra abordagem: uma **base** em YAML puro e **overlays** por ambiente com "patches" ("em produção, mudar as réplicas para 6"), sem linguagem de template. É mais simples de ler e de revisar.

Regra prática: Helm para distribuir e instalar aplicações (inclusive as de terceiros) e para charts reutilizados por muitos serviços; Kustomize para variações simples dos seus próprios manifests. Muitas empresas têm um chart padrão da plataforma usado por todos os serviços, que só preenchem os values. Em GitOps (Argo CD, Flux), os dois funcionam.

**Os riscos do Helm:** templates com muita lógica (condicionais, laços, funções) ficam difíceis de ler, e um erro de indentação gera YAML inválido ou, pior, válido e errado. Revise o resultado renderizado (`helm template`) nos pull requests, não só o template. E guarde os values por ambiente no Git, nunca passados à mão na linha de comando, para que o que está em produção seja sempre reproduzível.

**Segredos não vão nos values em texto aberto.** Use referências a segredos de um gerenciador externo (External Secrets Operator), ou valores criptografados (SOPS, Sealed Secrets) (tópico 19).

**Exercício:** crie um chart Helm para o serviço de cobrança com values para dev e prod (réplicas, recursos, imagem, probes, HPA). Instale, atualize, e faça um rollback. Depois crie a mesma estrutura com Kustomize e compare a legibilidade.

- [ ] Sei criar um chart Helm com values por ambiente
- [ ] Sei a diferença de abordagem entre Helm e Kustomize
- [ ] Reviso o YAML renderizado, e não só os templates
- [ ] Não coloco segredos em texto aberto nos values

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-08 — Helm charts with dev and prod values](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-08-helm-charts-with-dev-and-prod-values.md)

---

[← 14.8 Outros tipos de workload](08-outros-tipos-de-workload.md) · [← Índice](README.md) · [14.10 Depuração →](10-depuracao.md)

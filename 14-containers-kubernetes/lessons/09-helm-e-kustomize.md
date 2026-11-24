# 14.9 Helm e Kustomize

Com vários serviços e ambientes, escrever e manter YAML à mão vira repetição e erro. Duas ferramentas resolvem de formas diferentes:

**Helm** empacota os manifests como **charts**: templates com variáveis, preenchidos por arquivos `values.yaml` (um por ambiente). Permite versionar, instalar, atualizar e reverter releases (`helm rollback`). É também o formato padrão para instalar software de terceiros (Prometheus, Kafka, ingress controllers). Esta aula usa o **Helm 4** (lançado em nov/2025; a linha 4.x é a mantida, e o Helm 3 está chegando ao fim de vida). Para os comandos do exercício, as diferenças que importam: em instalações novas o Helm 4 aplica os manifests com *server-side apply* por padrão (uma atualização segue o método usado pela release anterior, então releases criadas pelo Helm 3 continuam com *client-side apply* até você pedir `--server-side`), e algumas flags mudaram de nome: `--atomic` virou `--rollback-on-failure` e `--force` virou `--force-replace` (o nome antigo ainda funciona com aviso de deprecação, mas `--force-replace` não combina com server-side apply). Os charts em formato `v2` do Helm 3 continuam funcionando.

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
image: { repository: ghcr.io/empresa/cobranca, tag: "3f9a2c1" }   # sempre entre aspas
resources: { requests: { cpu: 500m, memory: 1Gi }, limits: { memory: 1Gi } }
```

**Kustomize** (embutido no `kubectl`) usa outra abordagem: uma **base** em YAML puro e **overlays** por ambiente com "patches" ("em produção, mudar as réplicas para 6"), sem linguagem de template. É mais simples de ler e de revisar.

Regra prática: Helm para distribuir e instalar aplicações (inclusive as de terceiros) e para charts reutilizados por muitos serviços; Kustomize para variações simples dos seus próprios manifests. Muitas empresas têm um chart padrão da plataforma usado por todos os serviços, que só preenchem os values. Em GitOps (Argo CD, Flux), os dois funcionam, mas muda o jeito de operar: o Argo e o Flux **renderizam** o chart e aplicam o resultado, então o estado de verdade está no Git, e o rollback é um `git revert`, não um `helm rollback` manual (que o controlador desfaria na próxima sincronização, por divergir do Git).

**Os riscos do Helm:** templates com muita lógica (condicionais, laços, funções) ficam difíceis de ler, e um erro de indentação gera YAML inválido ou, pior, válido e errado. Revise o resultado renderizado (`helm template`) nos pull requests, não só o template. E guarde os values por ambiente no Git, nunca passados à mão na linha de comando, para que o que está em produção seja sempre reproduzível.

Alguns cuidados que evitam surpresas:

- **Validação no pipeline:** `values.schema.json` (o Helm valida os values contra ele), `helm lint`, `helm template | kubeconform` (valida os manifests contra os schemas do Kubernetes) e o plugin `helm diff upgrade`, que mostra o que vai mudar antes de aplicar.
- **ConfigMap e Secret alterados não reiniciam o Deployment** (aula 14.3). O padrão é uma anotação no template com o hash do arquivo, para que a mudança de configuração gere um novo rollout: `checksum/config: {{ include (print $.Template.BasePath "/configmap.yaml") . | sha256sum }}`.
- **CRDs e hooks:** o Helm instala CRDs só na primeira instalação (pasta `crds/`) e não as atualiza nem remove; para atualizá-las, gerencie-as à parte. Hooks (`pre-upgrade`, por exemplo) rodam tarefas como a migração do banco, mas ficam fora do controle normal da release e complicam o GitOps; prefira um Job separado e idempotente.
- **Distribuição:** charts podem ser publicados num registry OCI (o mesmo que guarda as imagens), com `helm push` e `helm pull oci://...`.
- **Tags de imagem viram número no YAML:** uma tag como `1234567` é lida como inteiro, e `12e4567` como float em notação científica, e o chart renderiza a imagem errada. Escreva `tag: "3f9a2c1"` entre aspas, use `| quote` em campos de texto no template e, em CI, `--set-string image.tag=...`.

**Segredos não vão nos values em texto aberto.** Use referências a segredos de um gerenciador externo (External Secrets Operator), ou valores criptografados (SOPS, Sealed Secrets) (tópico 19).

**Exercício:** crie um chart Helm para o serviço de cobrança com values para dev e prod (réplicas, recursos, imagem, probes, HPA). Instale, atualize, e faça um rollback. Depois crie a mesma estrutura com Kustomize e compare a legibilidade.

- [ ] Sei criar um chart Helm com values por ambiente
- [ ] Sei a diferença de abordagem entre Helm e Kustomize
- [ ] Reviso o YAML renderizado, e não só os templates
- [ ] Sei que versão do Helm uso e as mudanças do Helm 4 que afetam meus comandos
- [ ] Sei por que o rollback em GitOps é um `git revert`, e como forçar um rollout quando um ConfigMap muda
- [ ] Valido charts com schema, `helm lint`, `kubeconform` e `helm diff`, e escrevo tags de imagem entre aspas
- [ ] Não coloco segredos em texto aberto nos values

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-08 — Helm charts with dev and prod values](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-08-helm-charts-with-dev-and-prod-values.md)

**Versões verificadas em nov/2026:** Helm 4.x (4.3), Kubernetes 1.35 a 1.37, Kustomize embutido no `kubectl`

---

[← 14.8 Outros tipos de workload](08-outros-tipos-de-workload.md) · [← Índice](README.md) · [14.10 Depuração →](10-depuracao.md)

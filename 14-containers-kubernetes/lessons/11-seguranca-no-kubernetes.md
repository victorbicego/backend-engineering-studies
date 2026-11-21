# 14.11 Segurança no Kubernetes

Um cluster com as configurações padrão é permissivo: containers podem rodar como root, todos os Pods podem conversar entre si, e todo Pod recebe automaticamente um token para chamar a API do Kubernetes. Se uma aplicação for comprometida, isso facilita muito a vida do atacante. As proteções básicas:

**1. securityContext em todos os containers:**

```yaml
spec:
  automountServiceAccountToken: false        # a aplicação não chama a API do Kubernetes: não precisa de token
  securityContext:
    runAsNonRoot: true
    runAsUser: 10001
    seccompProfile: { type: RuntimeDefault }
  containers:
    - name: app
      securityContext:
        allowPrivilegeEscalation: false
        readOnlyRootFilesystem: true           # o atacante não consegue gravar arquivos no container
        capabilities: { drop: ["ALL"] }
      volumeMounts:
        - { name: tmp, mountPath: /tmp }       # a JVM e o Spring precisam de um /tmp gravável
  volumes:
    - { name: tmp, emptyDir: {} }
```

**2. Pod Security Standards:** o Kubernetes define três níveis de política (`privileged`, `baseline` e `restricted`) e os aplica por namespace com um label. Com `restricted`, Pods sem as configurações acima são recusados na criação:

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: cobranca
  labels:
    pod-security.kubernetes.io/enforce: restricted
```

**3. RBAC com menor privilégio:** cada pessoa, pipeline e ServiceAccount recebe só as permissões de que precisa, de preferência restritas a um namespace (`Role` e `RoleBinding`, em vez de `ClusterRole`). O pipeline de deploy de um time não precisa de permissão para ler os Secrets de outros times.

**4. NetworkPolicy** para limitar quem conversa com quem (tópico 19), começando por uma política que nega tudo e liberando só o necessário.

**5. Controle do que roda no cluster:** políticas de admissão (Kyverno, OPA Gatekeeper) que exigem imagens assinadas (tópico 18), de registries aprovados, com recursos definidos e sem a tag `latest`.

**6. Secrets:** criptografia no etcd, acesso restrito por RBAC, ou segredos vindos de um gerenciador externo (tópico 19).

Por que cada uma dessas proteções importa? Pense no que um atacante faz depois de explorar uma vulnerabilidade na aplicação: tenta ganhar root (bloqueado por `runAsNonRoot` e sem escalada de privilégio), gravar e executar ferramentas (bloqueado pelo sistema de arquivos somente leitura), usar o token do Pod para listar Secrets ou criar Pods na API do Kubernetes (bloqueado pela ausência do token e pelo RBAC), e se mover para outros serviços e para o banco (limitado pela NetworkPolicy). Cada camada transforma uma invasão de um Pod num problema contido, e não num comprometimento do cluster inteiro.

No dia a dia, boa parte disso vem pronta no chart padrão da plataforma (aula 14.9); o seu papel é garantir que a aplicação funciona com as restrições (por exemplo, com o sistema de arquivos somente leitura) e não pedir exceções sem necessidade.

**Exercício:** aplique o nível `restricted` ao namespace do projeto integrador num cluster local e corrija o deploy até ele ser aceito, com o sistema de arquivos somente leitura. Depois crie uma NetworkPolicy que nega todo o tráfego de entrada e libere só o necessário. Tente executar um shell dentro do container e gravar um arquivo fora do `/tmp`.

- [ ] Meus Pods rodam sem root, sem escalada de privilégio e com sistema de arquivos somente leitura
- [ ] Sei aplicar Pod Security Standards e RBAC de menor privilégio
- [ ] Sei restringir a comunicação com NetworkPolicy e políticas de admissão
- [ ] Sei explicar o que cada proteção impede depois de uma invasão

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-10 — Kubernetes security baseline](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-10-kubernetes-security-baseline.md)

---

[← 14.10 Depuração](10-depuracao.md) · [← Índice](README.md)

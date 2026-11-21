# 14.3 Objetos básicos do Kubernetes

O Kubernetes é **declarativo**: você descreve o estado desejado em YAML ("quero 3 réplicas desta imagem, com esta configuração") e **controladores** trabalham continuamente para que o estado real corresponda. Se um Pod morre, o controlador cria outro; se você muda a imagem, ele substitui os Pods aos poucos.

**Por que declarativo e não comandos?** Com comandos ("crie 3 Pods"), se algo falhar no meio, você precisa saber o que já foi feito para continuar. Com o estado desejado, o controlador compara continuamente o desejado com o real e corrige a diferença, não importa o que aconteceu: um nó que caiu, um Pod apagado por engano, uma atualização interrompida. Esse ciclo de reconciliação é a ideia central do Kubernetes, e também a base do GitOps (tópico 18): o estado desejado fica no Git.

| Objeto | Função |
| --- | --- |
| Pod | Um ou mais containers que rodam juntos, com IP próprio; a menor unidade. Pods são descartáveis |
| Deployment | Mantém N réplicas de um Pod e faz atualizações graduais (via ReplicaSets) |
| Service | Nome DNS e IP estáveis que distribuem tráfego entre os Pods que combinam com um seletor |
| Ingress / Gateway API | Expõe Services HTTP para fora do cluster, com regras de rota por host e caminho, e TLS |
| ConfigMap | Configuração não sensível, montada como variáveis ou arquivos |
| Secret | Dados sensíveis. Por padrão, apenas codificados em base64; habilite criptografia no etcd ou use um gerenciador externo |
| Namespace | Separação lógica de recursos, permissões e cotas |
| ServiceAccount | A identidade do Pod para acessar a API do Kubernetes e, na nuvem, outros serviços |

**Por que Pods são descartáveis?** Eles podem ser recriados a qualquer momento, em outro nó, com outro IP: num deploy, numa falha de nó, num rebalanceamento do cluster. Nada importante deve ficar no sistema de arquivos do Pod nem na memória dele sem ser reconstruível. Estado vai para bancos, caches e volumes persistentes. Por isso a comunicação usa o nome do Service, nunca o IP de um Pod.

```yaml
apiVersion: apps/v1
kind: Deployment
metadata: { name: cobranca, labels: { app: cobranca } }
spec:
  replicas: 3
  selector: { matchLabels: { app: cobranca } }
  template:
    metadata: { labels: { app: cobranca } }
    spec:
      containers:
        - name: app
          image: ghcr.io/empresa/cobranca:3f9a2c1
          ports: [{ containerPort: 8080 }]
          envFrom: [{ configMapRef: { name: cobranca-config } }]
---
apiVersion: v1
kind: Service
metadata: { name: cobranca }
spec:
  selector: { app: cobranca }          # todos os Pods com este label recebem tráfego
  ports: [{ port: 80, targetPort: 8080 }]
# Outros serviços chamam http://cobranca (no mesmo namespace) ou http://cobranca.<namespace>.svc
```

**Ingress ou Gateway API?** O objeto Ingress é simples, mas limitado: recursos como divisão de tráfego por peso, cabeçalhos e timeouts dependem de anotações específicas de cada controlador. A **Gateway API** é a sua sucessora oficial: separa a infraestrutura (`Gateway`, mantido pelo time de plataforma) das rotas (`HTTPRoute`, mantidas por cada time), e suporta de forma padronizada divisão de tráfego (útil para canary, tópico 18), headers e timeouts. A comunidade Kubernetes também anunciou o fim da manutenção do ingress-nginx, o controlador de Ingress mais usado, em 2026. Para projetos novos, prefira a Gateway API, com um controlador que a implemente (Envoy Gateway, Istio, Cilium, ou o AWS Load Balancer Controller no EKS).

```yaml
apiVersion: gateway.networking.k8s.io/v1
kind: HTTPRoute
metadata: { name: acordos }
spec:
  parentRefs: [{ name: gateway-publico }]
  rules:
    - matches: [{ path: { type: PathPrefix, value: /acordos } }]
      backendRefs:
        - { name: acordos-v1, port: 80, weight: 90 }
        - { name: acordos-v2, port: 80, weight: 10 }   # 10% do tráfego para a versão nova
```

**Exercício:** suba um cluster local com kind e faça o deploy do serviço acima. Apague um Pod manualmente e veja outro ser criado. Mude a imagem e observe o ReplicaSet novo surgindo. Chame o serviço a partir de outro Pod pelo nome DNS.

- [ ] Sei o papel de cada objeto básico
- [ ] Sei explicar o modelo declarativo e os controladores
- [ ] Sei como Services encontram os Pods por labels
- [ ] Sei por que Pods são descartáveis e onde o estado deve ficar

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-02 — Local Kubernetes cluster](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-02-local-kubernetes-cluster.md)

---

[← 14.2 Imagens Java de qualidade](02-imagens-java-de-qualidade.md) · [← Índice](README.md) · [14.4 Requests e limits →](04-requests-e-limits.md)

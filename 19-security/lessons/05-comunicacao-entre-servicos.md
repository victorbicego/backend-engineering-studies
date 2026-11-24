# 19.5 Comunicação entre serviços

O modelo antigo de "rede interna confiável" (tudo dentro do firewall é seguro) não se sustenta: um único serviço comprometido daria acesso a todos os outros. O modelo de **zero trust** assume que a rede pode estar comprometida, e que **cada serviço deve autenticar quem o chama** e autorizar cada chamada.

As opções, que podem ser combinadas:

- **OAuth2 client credentials:** cada serviço tem a sua própria identidade no servidor de autorização e recebe tokens com os seus escopos. A API chamada valida o token como qualquer outro. Fica explícito, por exemplo, que o serviço de notificações pode ler faturas mas não criar acordos.
- **mTLS** (TLS mútuo): os dois lados apresentam certificados, e cada um verifica o do outro. Garante a identidade do serviço na camada de transporte e criptografa o tráfego. Gerenciar certificados à mão é trabalhoso; um **service mesh** fornece mTLS de forma transparente, com certificados emitidos e rotacionados automaticamente, além de políticas de quem pode chamar quem. O **Istio** tem hoje o modo *ambient*, sem sidecar em cada Pod (um proxy por nó faz o mTLS, e um proxy opcional por namespace aplica as políticas de L7), o que reduz bastante o custo; no **Linkerd**, desde 2024 as versões estáveis são distribuídas pela empresa mantenedora, e o projeto aberto publica só versões *edge*. Por baixo, muitas dessas soluções usam o padrão **SPIFFE** para a identidade de cada carga de trabalho (um ID como `spiffe://cobranca/ns/prod/sa/pagamentos`), com o **SPIRE** como implementação de referência.
- **NetworkPolicy** do Kubernetes: limita, na rede, quais Pods podem falar com quais. Por padrão, todos os Pods de um cluster podem se comunicar. Atenção: a NetworkPolicy é só uma declaração, e quem a aplica é o plugin de rede (CNI). Sem um CNI que a suporte, ela é aceita pela API e **ignorada** em silêncio. No EKS, é preciso habilitar o suporte a NetworkPolicy no VPC CNI ou usar Calico ou Cilium.

**Qual usar?** São camadas diferentes. A NetworkPolicy limita quem consegue sequer abrir uma conexão; o mTLS garante que o outro lado é quem diz ser e criptografa o tráfego; o token com escopos diz o que aquele serviço pode fazer (e pode carregar a identidade do usuário original). Juntas, implementam a defesa em profundidade (aula 19.1). Um mínimo razoável é TLS em tudo, NetworkPolicy e tokens com escopos; o service mesh acrescenta mTLS e políticas sem mudar o código.

**E a identidade do usuário que originou a chamada?** Quando o serviço A chama B em nome de um devedor, B muitas vezes precisa saber quem é o devedor para aplicar a autorização por dono. As opções são repassar o token do usuário (simples, mas o token passa a ser aceito por vários serviços, o que pede cuidado com a audiência) ou trocá-lo por um token novo para B (*token exchange*, RFC 8693). Nunca repasse a identidade num header simples que qualquer serviço poderia forjar.

```yaml
# 1. Nega tudo por padrão no namespace (entrada e saída): o que não for liberado explicitamente, não passa
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata: { name: negar-tudo, namespace: cobranca }
spec:
  podSelector: {}
  policyTypes: [Ingress, Egress]
---
# 2. Só o serviço de acordos e o gateway (que roda em outro namespace) podem chamar o de pagamentos
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata: { name: pagamentos-entrada, namespace: cobranca }
spec:
  podSelector: { matchLabels: { app: pagamentos } }
  policyTypes: [Ingress]
  ingress:
    - from:
        - podSelector: { matchLabels: { app: acordos } }
        - namespaceSelector: { matchLabels: { kubernetes.io/metadata.name: gateway } }
          podSelector: { matchLabels: { app: gateway } }
      ports: [{ port: 8080 }]
---
# 3. Com saída negada por padrão, cada serviço precisa de regras de egress (aqui, só o DNS do cluster)
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata: { name: permitir-dns, namespace: cobranca }
spec:
  podSelector: {}
  policyTypes: [Egress]
  egress:
    - to:
        - namespaceSelector: { matchLabels: { kubernetes.io/metadata.name: kube-system } }
          podSelector: { matchLabels: { k8s-app: kube-dns } }
      ports: [{ port: 53, protocol: UDP }, { port: 53, protocol: TCP }]
```

Repare no item `namespaceSelector` + `podSelector` **no mesmo elemento** da lista: significa "Pods com `app: gateway` **no** namespace `gateway`". Separados em dois itens, significariam "qualquer Pod do namespace `gateway` **ou** qualquer Pod com `app: gateway`", um erro comum e perigoso.

```java
// Cliente com client credentials no Spring: o token é obtido e renovado automaticamente
@Bean
RestClient pagamentosClient(RestClient.Builder builder, OAuth2AuthorizedClientManager manager) {
    var interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
    interceptor.setClientRegistrationIdResolver(request -> "pagamentos");   // registro em spring.security.oauth2.client
    return builder.baseUrl("https://pagamentos").requestInterceptor(interceptor).build();
}
```

Por que `https`? Porque o token viaja no cabeçalho: em HTTP puro, qualquer um que observe a rede interna o captura (aula 19.7). Um `http://` interno só é aceitável quando um service mesh faz o mTLS entre os Pods de forma transparente, e isso precisa estar documentado.

**E fora de uma requisição?** O `OAuth2AuthorizedClientManager` que o Spring Boot configura por padrão depende do contexto de uma requisição HTTP (ele guarda o cliente autorizado na sessão). Num consumidor do Kafka ou num `@Scheduled`, não há requisição, e ele falha. Para client credentials em segundo plano, declare um `AuthorizedClientServiceOAuth2AuthorizedClientManager`, que guarda os tokens no `OAuth2AuthorizedClientService` e funciona em qualquer thread.

**Exercício:** configure a chamada do serviço de acordos ao de pagamentos com client credentials no projeto integrador, e uma NetworkPolicy que só permite essa comunicação. Verifique que outro serviço do cluster não consegue chamar o de pagamentos, nem pela rede nem com um token próprio sem o escopo necessário.

- [ ] Sei as opções para autenticar chamadas entre serviços
- [ ] Sei o que é mTLS e o papel de um service mesh
- [ ] Sei restringir a comunicação com NetworkPolicy, começando por negar tudo, e sei que ela depende do CNI
- [ ] Sei obter tokens de client credentials fora de uma requisição HTTP
- [ ] Sei propagar a identidade do usuário entre serviços de forma segura

**Versões verificadas em nov/2026:** Kubernetes 1.34, Istio 1.27 (modo ambient), Spring Security 7, SPIFFE/SPIRE

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-39 — Service-to-service authentication](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-39-service-to-service-authentication.md)

---

[← 19.4 Tokens e JWT](04-tokens-e-jwt.md) · [← Índice](README.md) · [19.6 Gestão de segredos →](06-gestao-de-segredos.md)

# 19.5 Comunicação entre serviços

O modelo antigo de "rede interna confiável" (tudo dentro do firewall é seguro) não se sustenta: um único serviço comprometido daria acesso a todos os outros. O modelo de **zero trust** assume que a rede pode estar comprometida, e que **cada serviço deve autenticar quem o chama** e autorizar cada chamada.

As opções, que podem ser combinadas:

- **OAuth2 client credentials:** cada serviço tem a sua própria identidade no servidor de autorização e recebe tokens com os seus escopos. A API chamada valida o token como qualquer outro. Fica explícito, por exemplo, que o serviço de notificações pode ler faturas mas não criar acordos.
- **mTLS** (TLS mútuo): os dois lados apresentam certificados, e cada um verifica o do outro. Garante a identidade do serviço na camada de transporte e criptografa o tráfego. Gerenciar certificados à mão é trabalhoso; um **service mesh** (Istio, Linkerd) fornece mTLS de forma transparente, com certificados emitidos e rotacionados automaticamente, além de políticas de quem pode chamar quem.
- **NetworkPolicy** do Kubernetes: limita, na rede, quais Pods podem falar com quais. Por padrão, todos os Pods de um cluster podem se comunicar.

**Qual usar?** São camadas diferentes. A NetworkPolicy limita quem consegue sequer abrir uma conexão; o mTLS garante que o outro lado é quem diz ser e criptografa o tráfego; o token com escopos diz o que aquele serviço pode fazer (e pode carregar a identidade do usuário original). Juntas, implementam a defesa em profundidade (aula 19.1). Um mínimo razoável é TLS em tudo, NetworkPolicy e tokens com escopos; o service mesh acrescenta mTLS e políticas sem mudar o código.

**E a identidade do usuário que originou a chamada?** Quando o serviço A chama B em nome de um devedor, B muitas vezes precisa saber quem é o devedor para aplicar a autorização por dono. As opções são repassar o token do usuário (simples, mas o token passa a ser aceito por vários serviços, o que pede cuidado com a audiência) ou trocá-lo por um token novo para B (*token exchange*, RFC 8693). Nunca repasse a identidade num header simples que qualquer serviço poderia forjar.

```yaml
# Só o serviço de acordos e o gateway podem chamar o serviço de pagamentos
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata: { name: pagamentos-entrada }
spec:
  podSelector: { matchLabels: { app: pagamentos } }
  policyTypes: [Ingress]
  ingress:
    - from:
        - podSelector: { matchLabels: { app: acordos } }
        - podSelector: { matchLabels: { app: gateway } }
      ports: [{ port: 8080 }]
```

```java
// Cliente com client credentials no Spring: o token é obtido e renovado automaticamente
@Bean
RestClient pagamentosClient(RestClient.Builder builder, OAuth2AuthorizedClientManager manager) {
    var interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
    interceptor.setClientRegistrationIdResolver(request -> "pagamentos");   // registro em spring.security.oauth2.client
    return builder.baseUrl("http://pagamentos").requestInterceptor(interceptor).build();
}
```

**Exercício:** configure a chamada do serviço de acordos ao de pagamentos com client credentials no projeto integrador, e uma NetworkPolicy que só permite essa comunicação. Verifique que outro serviço do cluster não consegue chamar o de pagamentos, nem pela rede nem com um token próprio sem o escopo necessário.

- [ ] Sei as opções para autenticar chamadas entre serviços
- [ ] Sei o que é mTLS e o papel de um service mesh
- [ ] Sei restringir a comunicação com NetworkPolicy
- [ ] Sei propagar a identidade do usuário entre serviços de forma segura

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-39 — Service-to-service authentication](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-39-service-to-service-authentication.md)

---

[← 19.4 Tokens e JWT](04-tokens-e-jwt.md) · [← Índice](README.md) · [19.6 Gestão de segredos →](06-gestao-de-segredos.md)

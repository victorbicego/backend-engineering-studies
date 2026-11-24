# 15.8 Borda e entrada de tráfego

| Serviço | Camada | Para quê |
| --- | --- | --- |
| Route 53 | DNS | Domínios, health checks e roteamento por latência, peso, geolocalização ou failover entre regiões |
| CloudFront | CDN | Conteúdo estático e cache de APIs perto do usuário; proteção na borda com WAF e Shield |
| ALB (Application Load Balancer) | 7 (HTTP) | Rotas por caminho e por host, terminação TLS, autenticação com OIDC, integração com ECS, EKS e Lambda |
| NLB (Network Load Balancer) | 4 (TCP/UDP) | Latência muito baixa, milhões de conexões, IPs fixos, protocolos não HTTP |
| API Gateway | 7 (APIs) | Gerenciamento de APIs: autenticação, chaves de API, cotas e rate limiting, integração direta com Lambda |

Para um serviço Spring em containers, o arranjo mais comum é Route 53 → (CloudFront, se houver conteúdo público) → ALB → ECS ou EKS. No EKS, o AWS Load Balancer Controller cria ALBs a partir de Ingress e, nas versões mais recentes, de recursos da Gateway API (para ALB, `HTTPRoute` e `GRPCRoute` exigem o controlador na versão 2.14 ou superior, verificado em nov/2026; confirme a maturidade antes de adotar). Certificados TLS gratuitos e renovados automaticamente vêm do **ACM** (Certificate Manager).

**Por que terminar o TLS no ALB?** O certificado fica num lugar só, renovado automaticamente pelo ACM, e a aplicação não precisa lidar com isso. Do ALB até a aplicação, o tráfego fica dentro da VPC; para exigências mais rígidas (dados financeiros, regulação), é possível recriptografar até o container.

**ALB e a aplicação: timeouts, deregistration e health checks.** Três pontos causam a maioria dos erros 502 e 504 atrás de um ALB:

- **Idle timeout × keep-alive:** o ALB fecha conexões ociosas após **60 segundos** (padrão). Se o servidor da aplicação fechar a conexão ociosa *antes* (o Tomcat do Spring Boot usa 60 s por padrão, o mesmo valor), pode fechar justo quando o ALB acabou de enviar uma requisição por ela, e o ALB devolve 502. A recomendação é o servidor ter um timeout **maior** que o do ALB: por exemplo, `server.tomcat.keep-alive-timeout=65s`.
- **Deregistration delay:** ao retirar um alvo (deploy, scale-in), o ALB espera **300 segundos** por padrão antes de encerrar a deregistração, enquanto as requisições em andamento terminam. Em rolling updates, isso faz o deploy demorar e, se a aplicação encerrar antes de o ALB parar de enviar tráfego, gera erros. Reduza o valor para algo próximo ao maior tempo de requisição e combine com o `preStop` e o `terminationGracePeriodSeconds` do Pod (aula 14.6) e com o desligamento gracioso do Spring.
- **Health checks:** o ALB só envia tráfego a alvos saudáveis. Se a aplicação expõe a readiness numa **porta de gerenciamento** separada (aula 14.5), configure a porta do health check explicitamente (no ECS, na target group; no EKS, `alb.ingress.kubernetes.io/healthcheck-port` e `healthcheck-path` no Ingress), senão o ALB usa a porta de tráfego e pode não encontrar o endpoint.

**API Gateway ou ALB?** O ALB é mais simples e barato para tráfego alto entre clientes conhecidos e os seus serviços. O API Gateway agrega funcionalidades de gestão de APIs (chaves por cliente, cotas, transformações), cobra por requisição e tem limites próprios. Existem dois produtos: o **REST API** (mais recursos, como planos de uso e chaves de API, validação de requisições, cache; mais caro) e o **HTTP API** (mais barato e simples, com autorizadores JWT, mas com menos recursos). Limites (verificados em nov/2026 na documentação): timeout de integração de **29 segundos** no REST API (pode ser aumentado, com redução da cota de throttling da conta) e **30 segundos** no HTTP API, e payload de **10 MB** nos dois. Ou seja, uma operação longa não cabe numa resposta síncrona atrás do API Gateway (responda 202 e processe de forma assíncrona, por exemplo com uma fila). Para APIs públicas com muitos clientes externos, ele (ou um gateway próprio, aula 8.9) faz sentido; para tráfego de um front-end próprio, o ALB costuma bastar.

Um cenário típico de prova: "é preciso um IP fixo para o cliente liberar no firewall dele" → NLB (ou Global Accelerator); "é preciso rotear `/api/acordos` para um serviço e `/api/pagamentos` para outro" → ALB.

**Exercício:** coloque dois serviços do projeto integrador atrás de um único ALB com rotas por caminho, TLS com um certificado do ACM e um domínio no Route 53. Configure os health checks do ALB apontando para a readiness (na porta de gerenciamento, se ela for separada), ajuste o deregistration delay e o keep-alive do Tomcat, e confirme que um deploy em andamento não gera 502 sob carga.

- [ ] Sei escolher entre ALB, NLB e API Gateway (REST API ou HTTP API) e os limites principais do API Gateway
- [ ] Sei o papel do Route 53, do CloudFront e do ACM
- [ ] Sei por que terminar TLS no ALB e quando recriptografar
- [ ] Sei evitar 502 por idle timeout × keep-alive e configurar deregistration delay e health checks (inclusive em porta separada)

**Versões verificadas em nov/2026:** ALB com idle timeout de 60 s e deregistration delay de 300 s (padrões); API Gateway com timeout de 29 s (REST API) ou 30 s (HTTP API) e payload de 10 MB; AWS Load Balancer Controller 2.14+ para Gateway API com ALB; Spring Boot 4.1 (`server.tomcat.keep-alive-timeout`).

---

[← 15.7 Integração entre serviços](07-integracao-entre-servicos.md) · [← Índice](README.md) · [15.9 Operação e segurança →](09-operacao-e-seguranca.md)

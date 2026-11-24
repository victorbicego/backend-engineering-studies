# 8.9 Operação de APIs

Uma API em produção precisa de mais do que código correto: alguém precisa controlar quem entra, quanto cada cliente pode usar, como os consumidores aprendem a usá-la, e como saber, rapidamente, quem será afetado por uma mudança ou um incidente.

## API gateway

Ponto de entrada único na frente dos serviços, com roteamento, terminação de TLS, autenticação, rate limiting por cliente, logs de acesso e métricas. Exemplos: Kong, AWS API Gateway, Spring Cloud Gateway, ou, no Kubernetes, a **Gateway API** (implementada por Envoy Gateway e outros). Cuidado com o `ingress-nginx`, ainda muito presente em tutoriais: o projeto foi aposentado em março de 2026, sem mais correções de segurança, e o caminho recomendado pelo Kubernetes é migrar para a Gateway API.

O gateway centraliza o que é igual para todos os serviços, para que cada time não reimplemente autenticação e limites. O risco é o oposto: colocar **regras de negócio** no gateway (transformações complexas, decisões por cliente, agregações). Ele vira um ponto central que todos os times precisam alterar, com deploys arriscados e lógica escondida. Mantenha-o "burro": roteamento e preocupações transversais.

**Autenticar no gateway dispensa autenticar no serviço?** Não. Se o serviço confiar em qualquer requisição que chega da rede interna, um atacante que entra na rede (ou um serviço comprometido) tem acesso a tudo. O padrão seguro é o gateway validar o token e os serviços **também** validarem (ou receberem um token interno assinado). É o princípio de *zero trust* (tópico 19).

## Autenticação entre serviços

OAuth2 client credentials, em que cada serviço tem a sua identidade e os seus escopos (tópico 19), ou mTLS. Com client credentials, o serviço obtém um token do servidor de identidade e o reutiliza até perto de expirar (guarde-o em cache, não peça um token novo a cada chamada). Com mTLS, a identidade é o certificado do cliente, normalmente gerenciado por um service mesh. Em ambos os casos, cada serviço tem só as permissões de que precisa.

Falta uma peça: a identidade do **usuário final**. O client credentials diz *qual serviço* está chamando, não *em nome de quem*. Quando o serviço de baixo precisa saber quem é o devedor ou o operador (para autorizar por objeto, por exemplo), há duas saídas: repassar o JWT do usuário adiante (simples, mas o token foi emitido para o primeiro serviço, com a audiência e os escopos dele) ou trocá-lo por um token novo, restrito ao próximo serviço, com *token exchange* (RFC 8693). Mais detalhes na aula 19.5.

## Rate limiting

Por cliente e por endpoint, com respostas 429 e o header `Retry-After`, e cotas diferentes por tipo de cliente.

O rate limiting protege a API de dois problemas: abuso (um cliente mal-intencionado ou com um bug que faz milhões de chamadas) e o "vizinho barulhento" (um cliente legítimo que, num pico, consome a capacidade de todos). O algoritmo mais comum é o *token bucket*, que permite picos curtos dentro de uma média (aula 12.6). Com várias instâncias do gateway, o contador precisa ser compartilhado, normalmente no Redis.

Publique os limites na documentação e envie headers com a situação atual (quantas chamadas restam, quando o contador zera), para que os clientes se ajustem antes de levar um 429. Não há um padrão final para os nomes: o IETF tem um *draft* (`RateLimit` e `RateLimit-Policy`), e o que se vê na prática são os `X-RateLimit-Limit`, `X-RateLimit-Remaining` e `X-RateLimit-Reset`. Escolha um conjunto e documente.

Rate limit é parte de uma lista maior: o *OWASP API Security Top 10* (aula 19.2) reúne os riscos típicos de APIs, como BOLA (acessar o objeto de outra pessoa trocando o ID), *mass assignment* (aceitar no corpo campos que o cliente não deveria definir) e consumo irrestrito de recursos (sem limites de taxa, de tamanho de página e de corpo, aula 8.2). O gateway ajuda com o último; BOLA e mass assignment só se resolvem no código do serviço.

## Documentação

A especificação OpenAPI publicada num portal, com exemplos reais, descrição de erros, guia de autenticação e um ambiente de testes. Uma API sem boa documentação gera perguntas e erros de integração constantes.

O conteúdo que mais faz falta, na experiência de quem integra: como obter credenciais e o primeiro token; um exemplo completo e funcional de cada operação principal; o significado de cada erro e o que fazer com ele; os limites de uso; o que é idempotente e como fazer retries; e o histórico de mudanças. Com contract-first (aula 8.5), a referência é gerada do contrato e nunca fica desatualizada; o guia de uso é escrito à mão.

## Observabilidade

Métricas por endpoint **e por cliente consumidor** (quem chama, quanto, com que taxa de erro). Isso permite saber quem será afetado antes de mudar algo, e falar com o time certo quando um cliente se comporta mal.

Para isso, cada requisição precisa carregar a identidade do cliente (o `client_id` do token) e ela precisa aparecer como tag nas métricas e como campo nos logs. A cardinalidade é aceitável: dezenas ou centenas de clientes, não milhões de usuários (aula 6.8). Inclua também um correlation ID (ou o trace ID) em todas as respostas, para que um consumidor que reporta um erro diga exatamente qual requisição falhou.

## SLOs

Latência e disponibilidade publicadas e acompanhadas (tópico 17). Um SLO como "99,9% das requisições bem-sucedidas em 30 dias, e 95% abaixo de 300 ms" diz aos consumidores o que esperar (por exemplo, como configurar os timeouts deles) e diz ao seu time quando a confiabilidade precisa de atenção, antes de os clientes reclamarem.

**Exercício:** adicione ao projeto integrador um Spring Cloud Gateway (Spring Cloud 2025.1, para Spring Boot 4: use o starter `spring-cloud-starter-gateway-server-webflux` ou `-webmvc`; os artefatos antigos foram removidos e as propriedades ficam sob `spring.cloud.gateway.server.webflux.*` ou `.webmvc.*`) na frente dos serviços, com autenticação, rate limiting por cliente (usando o Redis) e métricas por cliente e rota. Publique a documentação OpenAPI de todos os serviços num único lugar.

- [ ] Sei o papel de um API gateway
- [ ] Sei aplicar rate limiting por cliente
- [ ] Sei medir quem consome cada endpoint antes de alterá-lo
- [ ] Sei por que não colocar regras de negócio no gateway
- [ ] Sei por que os serviços também validam a autenticação
- [ ] Sei como o usuário final é identificado entre serviços (repasse do token ou token exchange)
- [ ] Sei que o gateway não cobre os riscos de autorização da API (BOLA, mass assignment)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-10 — API gateway in front of the services](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-10-api-gateway-in-front-of-the-services.md)

**Versões verificadas em nov/2026:** Spring Cloud 2025.1 "Oakwood" (Spring Boot 4.1.x/4.0.x), Kubernetes Gateway API (ingress-nginx aposentado em mar/2026)

---

[← 8.8 Integração com terceiros](08-integracao-com-terceiros.md) · [← Índice](README.md)

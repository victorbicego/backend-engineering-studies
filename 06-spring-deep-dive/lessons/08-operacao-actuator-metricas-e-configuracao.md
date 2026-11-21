# 6.8 Operação: Actuator, métricas e configuração

Uma aplicação pronta para produção precisa responder a perguntas que o código de negócio não responde: está viva? Está pronta para receber tráfego? Quantas requisições falharam na última hora? Qual versão está rodando? O Spring Boot resolve a maior parte disso com o Actuator, o Micrometer e o sistema de configuração.

## Actuator

O **Actuator** expõe endpoints de operação. Os mais úteis: `/actuator/health` (com os grupos `liveness` e `readiness` para o Kubernetes), `/info` (versão e commit em produção), `/metrics` e `/prometheus`, `/loggers` (mudar o nível de log em tempo de execução, sem reiniciar), `/conditions`, `/env` e `/threaddump`. Exponha só o necessário, numa porta separada se possível, e nunca `/env` ou `/heapdump` publicamente: o primeiro mostra configuração (com valores mascarados, mas ainda reveladora), o segundo é um dump da memória, com dados de clientes e segredos.

```yaml
management:
  server.port: 8081                       # porta separada, fora do Ingress público
  endpoints.web.exposure.include: health,info,prometheus,loggers
  endpoint.health.probes.enabled: true    # /actuator/health/liveness e /readiness
  endpoint.health.group.readiness.include: readinessState,db
```

**Liveness e readiness são diferentes.** Liveness responde "o processo está saudável, ou precisa ser reiniciado?"; readiness responde "posso receber tráfego agora?". Um erro clássico é colocar o banco na liveness: se o banco cai, o Kubernetes reinicia todos os pods, o que não resolve nada e piora a recuperação. Dependências externas vão, no máximo, na readiness (e com cuidado, para não tirar todos os pods do ar ao mesmo tempo por uma falha momentânea). Detalhes no tópico 14.

Para o `/info` mostrar versão e commit, use o plugin `build-info` do Spring Boot e o plugin do git (`git-commit-id`). Saber exatamente o que está rodando é o primeiro passo de qualquer investigação.

## Métricas com Micrometer

O **Micrometer** é uma fachada de métricas (como o SLF4J é para logs): o código registra métricas numa API única, e o registry escolhido (Prometheus, Datadog, CloudWatch) as exporta. Ele fornece métricas automáticas de HTTP, JVM, pool de conexões, Kafka e cache. Métricas de negócio próprias ajudam muito na operação:

```java
@Component
class MetricasCobranca {
    private final Counter acordosCriados;
    MetricasCobranca(MeterRegistry registry) {
        acordosCriados = Counter.builder("cobranca.acordos.criados").register(registry);
    }
    void acordoCriado() { acordosCriados.increment(); }
}
```

Os tipos principais: **Counter** (só cresce: acordos criados, pagamentos recebidos), **Gauge** (valor atual que sobe e desce: tamanho de uma fila, dívidas em aberto), **Timer** (duração e contagem: tempo do cálculo de encargos) e **DistributionSummary** (distribuição de valores que não são tempo: valor dos pagamentos).

**Cuidado com a cardinalidade das tags.** Cada combinação diferente de valores de tags é uma série temporal separada. Tags como `canal=SMS` ou `resultado=sucesso` são ótimas; tags como `devedorId` ou a URL com o ID dentro criam milhões de séries e derrubam o Prometheus (tópico 17).

Uma alternativa às métricas manuais é a **Observation API** (`@Observed` ou `Observation.createNotStarted(...)`), que gera métricas e traces ao mesmo tempo a partir de um único ponto do código.

## Graceful shutdown

**Graceful shutdown** (`server.shutdown=graceful`) faz a aplicação parar de aceitar requisições novas e terminar as que estão em andamento antes de desligar, essencial para deploys sem erro (tópico 14). O tempo máximo de espera é configurado com `spring.lifecycle.timeout-per-shutdown-phase` (padrão de 30 segundos) e precisa ser menor que o tempo que o Kubernetes espera antes de matar o processo. Consumidores Kafka e jobs agendados também precisam terminar o que estão processando, o que o Spring faz ao fechar o contexto.

## Configuração

Use `@ConfigurationProperties` com records e validação, em vez de vários `@Value` espalhados. Valores diferentes por ambiente vêm de profiles ou de variáveis de ambiente; segredos vêm de fora (Vault, Secrets Manager), nunca do repositório.

```java
@ConfigurationProperties(prefix = "cobranca")
@Validated
record CobrancaProperties(@NotNull Duration prazoLembrete, @Min(1) @Max(24) int maxParcelas) {}
// Configuração inválida = a aplicação nem sobe, em vez de falhar no meio da noite
```

Vantagens sobre `@Value`: tipos ricos (`Duration` aceita `7d` ou `30m`, `DataSize` aceita `10MB`), validação na inicialização, um único lugar que documenta toda a configuração do serviço, e autocompletar no IDE (com o `spring-boot-configuration-processor`).

**Precedência:** a mesma propriedade pode vir de vários lugares, e o Spring Boot tem uma ordem definida. Simplificando, do mais forte para o mais fraco: argumentos de linha de comando, variáveis de ambiente, `application-{profile}.yml`, `application.yml`. Variáveis de ambiente usam o formato com sublinhados e maiúsculas: `COBRANCA_MAXPARCELAS` sobrescreve `cobranca.max-parcelas`. Isso permite manter um único artefato e configurar cada ambiente de fora, como recomenda o Twelve-Factor App.

Use profiles com moderação: muitos profiles combinados viram uma fonte de surpresas. Um profile por ambiente, e um para desenvolvimento local, costuma bastar.

**Exercício:** configure as probes do Actuator numa porta separada, crie duas métricas de negócio e um painel no Grafana com elas, e migre todos os `@Value` de um serviço para `@ConfigurationProperties` validadas.

- [ ] Configuro probes e endpoints do Actuator com segurança
- [ ] Crio métricas de negócio com Micrometer
- [ ] Uso `@ConfigurationProperties` tipadas e validadas
- [ ] Sei a diferença entre liveness e readiness, e por que o banco não vai na liveness
- [ ] Sei evitar tags de alta cardinalidade nas métricas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-35 — Actuator, business metrics and typed configuration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-35-actuator-business-metrics-and-typed-configuration.md)

---

[← 6.7 Camada web](07-camada-web.md) · [← Índice](README.md) · [6.9 Novidades do Spring Boot 3 →](09-novidades-do-spring-boot-3.md)

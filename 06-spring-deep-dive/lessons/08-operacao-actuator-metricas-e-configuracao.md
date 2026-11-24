# 6.8 Operação: Actuator, métricas e configuração

Uma aplicação pronta para produção precisa responder a perguntas que o código de negócio não responde: está viva? Está pronta para receber tráfego? Quantas requisições falharam na última hora? Qual versão está rodando? O Spring Boot resolve a maior parte disso com o Actuator, o Micrometer e o sistema de configuração.

## Actuator

O **Actuator** expõe endpoints de operação. Os mais úteis: `/actuator/health` (com os grupos `liveness` e `readiness` para o Kubernetes), `/info` (versão e commit em produção), `/metrics` e `/prometheus`, `/loggers` (mudar o nível de log em tempo de execução, sem reiniciar), `/conditions`, `/env` e `/threaddump`. Exponha só o necessário, numa porta separada se possível, e nunca `/env` ou `/heapdump` publicamente: o primeiro mostra configuração (com valores mascarados, mas ainda reveladora), o segundo é um dump da memória, com dados de clientes e segredos.

```yaml
management:
  server.port: 8081                       # porta separada, fora do Ingress público
  endpoints.web.exposure.include: health,info,prometheus,loggers
  endpoint.health.group.readiness.include: readinessState,db
```

As probes (`/actuator/health/liveness` e `/readiness`) mudaram de padrão: no **Spring Boot 4** já vêm **ligadas** (e podem ser desligadas com `management.endpoint.health.probes.enabled=false`); no Boot 3.x só eram ligadas automaticamente quando o Boot detectava que rodava em Kubernetes, e fora dele era preciso `management.endpoint.health.probes.enabled=true`.

**Liveness e readiness são diferentes.** Liveness responde "o processo está saudável, ou precisa ser reiniciado?"; readiness responde "posso receber tráfego agora?". Um erro clássico é colocar o banco na liveness: se o banco cai, o Kubernetes reinicia todos os pods, o que não resolve nada e piora a recuperação. Dependências externas vão, no máximo, na readiness (e com cuidado, para não tirar todos os pods do ar ao mesmo tempo por uma falha momentânea). Detalhes na aula 14.5.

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

Três detalhes que fazem diferença em produção:

- **Gauge guarda uma referência fraca** ao objeto que observa. Se nada mais o referencia, o GC o coleta e a série some (ou vira `NaN`). Mantenha o objeto observado num campo do seu bean (ou use `registry.gauge(nome, objetoMantidoPorVoce, ...)` com algo de vida longa).
- **Percentis e SLO:** a média de um `Timer` esconde a cauda. Habilite histogramas para o que importa (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) e defina *buckets* alinhados ao SLO (`management.metrics.distribution.slo.http.server.requests=100ms,500ms,1s`). Prefira histogramas a percentis calculados na aplicação, porque só os histogramas podem ser agregados entre instâncias (aula 17.3).
- **`MeterFilter`:** um bean `MeterFilter` permite renomear, descartar ou limitar tags de métricas (inclusive as de bibliotecas), o que ajuda a conter cardinalidade.

**Cuidado com a cardinalidade das tags.** Cada combinação diferente de valores de tags é uma série temporal separada. Tags como `canal=SMS` ou `resultado=sucesso` são ótimas; tags como `devedorId` ou a URL com o ID dentro criam milhões de séries e derrubam o Prometheus (aula 17.3).

Uma alternativa às métricas manuais é a **Observation API** (`@Observed` ou `Observation.createNotStarted(...)`), que gera métricas e traces ao mesmo tempo a partir de um único ponto do código. No Spring Boot 4, as anotações baseadas em aspecto (`@Observed`, `@Timed`, `@Counted`) exigem o `spring-boot-starter-aspectj` (o antigo `-aop` foi renomeado); a API programática não depende disso. Também no Boot 4, as métricas vêm do `spring-boot-starter-micrometer-metrics` e o OpenTelemetry (traces e export OTLP) do `spring-boot-starter-opentelemetry`.

## Graceful shutdown

**Graceful shutdown** (`server.shutdown=graceful`) faz a aplicação parar de aceitar requisições novas e terminar as que estão em andamento antes de desligar, essencial para deploys sem erro (aula 14.6). Nas versões atuais do Spring Boot ele já é o **padrão** (a documentação do Boot 3.4 em diante descreve assim); só precisa ser declarado se você quiser deixar explícito ou desligá-lo (`immediate`). O tempo máximo de espera é configurado com `spring.lifecycle.timeout-per-shutdown-phase` (padrão de 30 segundos) e precisa ser menor que o tempo que o Kubernetes espera antes de matar o processo. Consumidores Kafka e jobs agendados também precisam terminar o que estão processando, o que o Spring faz ao fechar o contexto.

## Configuração

Use `@ConfigurationProperties` com records e validação, em vez de vários `@Value` espalhados. Valores diferentes por ambiente vêm de profiles ou de variáveis de ambiente; segredos vêm de fora (Vault, Secrets Manager), nunca do repositório.

```java
@ConfigurationProperties(prefix = "cobranca")
@Validated
record CobrancaProperties(@NotNull Duration prazoLembrete, @Min(1) @Max(24) int maxParcelas) {}
// Registro: @ConfigurationPropertiesScan na classe principal (ou @EnableConfigurationProperties(CobrancaProperties.class))
// Configuração inválida = a aplicação nem sobe, em vez de falhar no meio da noite
```

Vantagens sobre `@Value`: tipos ricos (`Duration` aceita `7d` ou `30m`, `DataSize` aceita `10MB`), validação na inicialização, um único lugar que documenta toda a configuração do serviço, e autocompletar no IDE (com o `spring-boot-configuration-processor`).

**Precedência:** a mesma propriedade pode vir de vários lugares, e o Spring Boot tem uma ordem definida. Simplificando, do mais forte para o mais fraco: argumentos de linha de comando, propriedades de sistema (`-Dchave=valor`), variáveis de ambiente, `application-{profile}.yml`, `application.yml`. Variáveis de ambiente usam o formato com sublinhados e maiúsculas: `COBRANCA_MAXPARCELAS` sobrescreve `cobranca.max-parcelas`. Isso permite manter um único artefato e configurar cada ambiente de fora, como recomenda o Twelve-Factor App.

No Kubernetes, segredos costumam chegar como **arquivos** montados de um Secret. O `spring.config.import=optional:configtree:/etc/segredos/` lê um diretório assim, com um arquivo por propriedade, sem precisar copiar o valor para variáveis de ambiente.

Use profiles com moderação: muitos profiles combinados viram uma fonte de surpresas. Um profile por ambiente, e um para desenvolvimento local, costuma bastar.

**Exercício:** configure as probes do Actuator numa porta separada, crie duas métricas de negócio e um painel no Grafana com elas, e migre todos os `@Value` de um serviço para `@ConfigurationProperties` validadas.

- [ ] Configuro probes e endpoints do Actuator com segurança
- [ ] Crio métricas de negócio com Micrometer
- [ ] Uso `@ConfigurationProperties` tipadas e validadas
- [ ] Sei a diferença entre liveness e readiness, e por que o banco não vai na liveness
- [ ] Sei evitar tags de alta cardinalidade nas métricas e sei o gotcha do `Gauge`
- [ ] Sei habilitar histogramas/SLO para latência

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-35 — Actuator, business metrics and typed configuration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-35-actuator-business-metrics-and-typed-configuration.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (vale também para 4.1; probes ligadas por padrão a partir do 4.0)

---

[← 6.7 Camada web](07-camada-web.md) · [← Índice](README.md) · [6.9 Novidades do Spring Boot 3 →](09-novidades-do-spring-boot-3.md)

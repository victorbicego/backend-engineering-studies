# 6.10 Spring Boot 4 e Spring Framework 7

O Spring Framework 7 e o Spring Boot 4 foram lançados no fim de 2025. Muitas empresas ainda estão no Spring Boot 3, mas projetos novos e entrevistas já cobram as mudanças. Diferente da passagem do 2 para o 3, esta migração não tem uma mudança tão disruptiva quanto o `javax` para `jakarta`; o trabalho maior costuma estar no Jackson 3 e nas dependências de terceiros.

## As principais mudanças

- **Base mantida em Java 17**, com recomendação de Java 21 ou 25, e atualização para o **Jakarta EE 11**.
- **Nulabilidade com JSpecify** em todo o portfólio do Spring (aula 4.9): o IntelliJ e o NullAway passam a avisar quando você usa de forma insegura um retorno do próprio Spring que pode ser nulo.
- **Jackson 3** como padrão, com novo pacote (`tools.jackson` em vez de `com.fasterxml.jackson`) e algumas mudanças de comportamento. O suporte ao Jackson 2 continua por um período, para facilitar a migração.
- **Versionamento de APIs nativo:** o Spring MVC e o WebFlux passam a entender versões de API (por header, por parâmetro, pelo caminho ou pelo media type) e a escolher o método do controller certo (tópico 8).
- **Resiliência no core:** anotações como `@Retryable` e `@ConcurrencyLimit` no próprio Spring Framework, para casos simples sem uma biblioteca extra (tópico 12).
- **Clientes HTTP declarativos mais simples:** grupos de interfaces `@HttpExchange` registrados com `@ImportHttpServices`, com configuração por propriedades.
- **Auto-configuration modularizada:** o antigo jar único de auto-configuration foi dividido em módulos menores, um por tecnologia, e os starters correspondentes ficaram mais focados.
- Novas ferramentas de teste (como o `RestTestClient`) e um starter para OpenTelemetry.

**Por que o Jackson 3 dá trabalho?** Além do pacote novo (todos os imports mudam), algumas configurações padrão mudaram (por exemplo, na serialização de datas), as exceções do Jackson passam a ser unchecked, e o `ObjectMapper` passa a ser imutável, configurado por um builder. Serializadores próprios, configurações do `ObjectMapper` e qualquer código que dependa do formato exato do JSON precisam ser revisados. É exatamente o tipo de mudança que os testes de contrato (aula 5.6) e de aprovação (aula 5.9) pegam: um campo de data que muda de formato quebra os clientes da API.

**Por que modularizar a auto-configuration?** Aplicações menores e inicialização mais rápida (menos classes de auto-configuration avaliadas), e dependências mais explícitas: o que está no classpath é o que você pediu. A consequência na migração é que alguns recursos que vinham "de graça" passam a exigir um starter específico.

## Versionamento e resiliência

```java
// Versionamento de API (Spring Framework 7)
@Configuration
class WebConfig implements WebMvcConfigurer {
    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer.useRequestHeader("API-Version");
    }
}

@RestController
@RequestMapping("/acordos")
class AcordoController {
    @GetMapping(path = "/{id}", version = "1")
    AcordoV1 buscarV1(@PathVariable UUID id) { ... }

    @GetMapping(path = "/{id}", version = "2")   // valor como objeto {quantia, moeda}
    AcordoV2 buscarV2(@PathVariable UUID id) { ... }
}

// Resiliência sem bibliotecas extras
@Configuration @EnableResilientMethods
class ResilienciaConfig {}

@Service
class NotificadorSms {
    @Retryable(maxRetries = 3, delay = 200, multiplier = 2)   // retry com backoff exponencial
    @ConcurrencyLimit(20)                                     // no máximo 20 chamadas simultâneas
    public void enviar(Sms sms) { provedor.enviar(sms); }
}
```

O versionamento nativo resolve o roteamento, mas não a parte difícil: manter duas versões do contrato e decidir quando a antiga pode sair. Antes de criar uma v2, verifique se uma mudança compatível (adicionar um campo, sem remover nem mudar o significado de nenhum) não resolve (aula 8.6). Configure também o que acontece quando o cliente não envia versão (uma versão padrão, ou erro) e como anunciar a depreciação.

As anotações de resiliência do core são proxies como as outras (aula 6.2): não funcionam em chamadas internas. Elas cobrem casos simples. Para circuit breaker, rate limiter e métricas detalhadas de cada mecanismo, o Resilience4j (aula 12.8) continua sendo a escolha. E lembre que retry só é seguro em operações idempotentes: repetir um envio de SMS que chegou a ser entregue manda duas mensagens ao devedor.

## Como migrar do Spring Boot 3

1. Atualize primeiro para a **última versão 3.x** e elimine todos os avisos de APIs depreciadas: o que foi depreciado no 3 tende a ter sido removido no 4.
2. Leia o **guia de migração** oficial do Spring Boot 4 e as notas de versão do Spring Framework 7.
3. Use as receitas do **OpenRewrite** para automatizar a maior parte das mudanças mecânicas (dependências, pacotes, propriedades renomeadas).
4. Atenção especial ao **Jackson 3** (serializadores e configurações próprias), às **dependências de terceiros** que precisam de versões compatíveis, e aos **starters** que mudaram de nome.
5. Rode a suíte de testes completa, compare o comportamento em staging, e faça o deploy de forma gradual (tópico 18).

**Vale migrar agora?** Para projetos novos, sim: começar no 4 evita uma migração depois. Para sistemas existentes, planeje a migração antes do fim do suporte gratuito da versão 3.x em uso, mas sem pressa de ser o primeiro: esperar algumas versões de correção e as bibliotecas de terceiros alcançarem a nova versão reduz o risco.

Como a versão é recente, confira sempre a documentação oficial: detalhes de APIs e de nomes podem ter mudado em versões menores.

**Exercício:** crie um projeto novo com o Spring Boot 4 (pelo start.spring.io) e implemente nele: um endpoint versionado por header, um método com `@Retryable` e `@ConcurrencyLimit`, e um cliente `@HttpExchange`. Depois escreva um plano de migração do Spring Boot 3 para o 4 para um serviço do seu trabalho, listando as dependências que precisam de versões compatíveis.

- [ ] Conheço as principais mudanças do Spring Boot 4 e do Spring Framework 7
- [ ] Sei usar versionamento de API e as anotações de resiliência do core
- [ ] Sei planejar a migração do Spring Boot 3 para o 4
- [ ] Sei quando as anotações do core bastam e quando usar o Resilience4j

---

[← 6.9 Novidades do Spring Boot 3](09-novidades-do-spring-boot-3.md) · [← Índice](README.md)

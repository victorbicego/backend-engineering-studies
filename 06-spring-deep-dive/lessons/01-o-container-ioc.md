# 6.1 O container IoC

Inversão de controle (IoC) significa que não é o seu código que cria e conecta os objetos: o **container** do Spring faz isso. A classe declara do que precisa (no construtor), e o container decide qual implementação entregar. É isso que permite trocar o `Clock` real por um fixo nos testes, ou o cliente HTTP de produção por um fake, sem mudar uma linha da classe.

## O que acontece na inicialização

Na inicialização, o `ApplicationContext`:

1. **Lê as definições de beans** a partir do component scan (`@Component`, `@Service`, `@Repository`, `@Controller`), de métodos `@Bean` em classes `@Configuration` e da auto-configuration do Spring Boot.
2. **Resolve o grafo de dependências** e decide a ordem de criação.
3. Para cada bean: **instancia**, **injeta as dependências** e então inicializa, nesta ordem: `BeanPostProcessor`s de "antes da inicialização" (é um deles que dispara o `@PostConstruct`), `afterPropertiesSet()`/`initMethod` e, por último, `BeanPostProcessor`s de "depois da inicialização" — é neste passo final que os proxies de `@Transactional`, `@Async`, `@Cacheable` e afins são criados. Só então o bean é registrado.
4. No desligamento, chama `@PreDestroy`.

Uma consequência da ordem acima: dentro do `@PostConstruct` o bean ainda é o objeto "cru", sem proxy. Se ele chamar um método seu anotado com `@Transactional` ou `@Cacheable`, a anotação não vale (mesmo problema da chamada interna, aula 6.2). Para trabalho de inicialização que precisa de transação, use um `@EventListener` de `ApplicationReadyEvent` ou um `SmartLifecycle`, que rodam com o contexto já completo.

Repare que as definições são lidas **antes** de qualquer bean ser criado. Existe uma etapa intermediária: os `BeanFactoryPostProcessor`s podem alterar as **definições** (é assim que os placeholders `${...}` são resolvidos, por exemplo), enquanto os `BeanPostProcessor`s alteram as **instâncias**. Você raramente escreve um deles, mas saber que existem explica muito do "mágico" do Spring.

Por padrão, todos os singletons são criados na inicialização (*eager*). Isso é bom: um erro de configuração (um bean faltando, uma propriedade inválida) derruba a aplicação ao subir, e não na primeira requisição às três da manhã. `spring.main.lazy-initialization=true` acelera a inicialização em desenvolvimento, mas esconde esses erros; evite em produção.

## Injeção por construtor

Prefira **injeção por construtor**:

```java
// Injeção por campo: dependências escondidas, impossível usar final, difícil de testar sem Spring
@Service
class AcordoService {
    @Autowired private AcordoRepository repo;
    @Autowired private Clock clock;
}

// Injeção por construtor: dependências explícitas, campos final, testável com new
@Service
class AcordoService {
    private final AcordoRepository repo;
    private final Clock clock;
    AcordoService(AcordoRepository repo, Clock clock) {    // com um único construtor, @Autowired é opcional
        this.repo = repo;
        this.clock = clock;
    }
}
```

Com injeção por construtor, uma classe com oito dependências fica visivelmente desconfortável, o que é um bom sinal de que ela tem responsabilidades demais. E dependências circulares aparecem como erro na inicialização, em vez de bugs sutis. (Desde o Spring Boot 2.6, referências circulares são proibidas por padrão mesmo com injeção por campo. Se aparecer um ciclo, a solução é redesenhar: extrair a parte comum para um terceiro bean, ou trocar a chamada direta por um evento.)

Injeção por setter ainda tem um uso legítimo: dependências realmente **opcionais**. Para isso, também existem `ObjectProvider<T>` (que permite verificar se o bean existe, ou criá-lo só quando necessário) e `Optional<T>` no construtor.

## Escopos

- `singleton` (padrão): uma instância por contexto, compartilhada por todas as threads; por isso **precisa ser thread-safe**, sem estado mutável compartilhado. Um campo como `private Fatura faturaAtual` num `@Service` é um bug de concorrência: duas requisições simultâneas escrevem no mesmo campo. Guarde estado em variáveis locais, em parâmetros ou no banco. Campos imutáveis (`final`, com dependências e configuração) são seguros. Caches internos precisam de estruturas concorrentes (`ConcurrentHashMap`, aula 3.4).
- `prototype`: uma nova instância a cada injeção. Atenção: injetar um prototype num singleton cria **uma** instância só, no momento da injeção. Para obter uma nova a cada uso, injete `ObjectProvider<T>` e chame `getObject()`.
- `request` e `session`: por requisição ou sessão HTTP. Para injetá-los num singleton, o bean precisa de um **proxy de escopo**, que encontra a instância certa da requisição atual: `@RequestScope` e `@SessionScope` já o incluem, e com `@Scope("request")` puro é preciso declarar `proxyMode = ScopedProxyMode.TARGET_CLASS` (ou injetar um `ObjectProvider<T>`). Sem isso, a aplicação falha com `Scope 'request' is not active`.

## Várias implementações

Para escolher entre várias implementações da mesma interface, use `@Qualifier` ou `@Primary`, ou injete todas como `List` (ou `Map<String, T>`, com o nome do bean como chave). Injetar todas é a forma natural de implementar Strategy (aula 4.4) com o Spring: cada canal de notificação é um bean, e o serviço escolhe pelo tipo.

```java
@Service
class Notificador {
    private final Map<Canal, CanalNotificacao> canais;
    Notificador(List<CanalNotificacao> todos) {
        this.canais = todos.stream().collect(toMap(CanalNotificacao::canal, c -> c));
    }
}
```

## Quando usar `@Bean` e quando `@Component`

`@Component` (e derivadas) para as suas próprias classes. `@Bean` num `@Configuration` para objetos de bibliotecas (que você não pode anotar), para objetos que precisam de configuração na criação (um `Clock` com fuso, um `RestClient` com timeouts), ou quando você quer manter o domínio livre de anotações do Spring (aula 20.4).

**Exercício:** troque toda a injeção por campo de um serviço por injeção por construtor e escreva um teste unitário dele criando a classe com `new`, sem Spring. Depois liste os beans singleton do projeto que têm campos mutáveis e verifique se algum tem problema de concorrência.

- [ ] Sei descrever o ciclo de vida de um bean e por que o `@PostConstruct` roda antes de o proxy existir
- [ ] Uso injeção por construtor e sei por que ela é melhor
- [ ] Sei por que beans singleton precisam ser thread-safe
- [ ] Sei o que acontece ao injetar um prototype num singleton
- [ ] Sei quando um bean `request`/`session` precisa de proxy de escopo
- [ ] Sei injetar várias implementações para montar uma Strategy

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.2 (vale também para 4.1), Spring Framework 7.1 (7.0 no Boot 4.1)

---

[← Índice](README.md) · [6.2 Proxies e AOP →](02-proxies-e-aop.md)

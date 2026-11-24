# 5.8 Testes de arquitetura com ArchUnit

Regras de arquitetura escritas só num documento são violadas aos poucos, sem ninguém perceber. Cada violação parece inofensiva ("só este controller vai chamar o repositório direto"), e em um ano a arquitetura desenhada não existe mais. O code review até pega algumas, mas depende da atenção de quem revisa. O ArchUnit transforma essas regras em testes comuns: se alguém fizer o domínio depender do Spring, ou criar um ciclo entre pacotes, o build quebra.

O ArchUnit lê o bytecode compilado das classes e monta um modelo das dependências entre elas (quem importa, chama, estende ou anota com o quê). As regras são consultas sobre esse modelo, escritas numa API fluente, e rodam como testes JUnit normais, em poucos segundos.

Para o JUnit 6 (a base deste projeto), a dependência é `archunit-junit6`; a partir da série 1.5 o ArchUnit publica um artefato por geração do JUnit, e o `archunit-junit5` continua existindo para quem ainda usa o JUnit 5. O Java 25 é suportado desde o ArchUnit 1.4.1.

```xml
<dependency>
  <groupId>com.tngtech.archunit</groupId>
  <artifactId>archunit-junit6</artifactId>
  <version>1.5.1</version>
  <scope>test</scope>
</dependency>
```

```java
@AnalyzeClasses(packages = "com.exemplo.cobranca", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule dominio_nao_depende_de_infra = noClasses()
        .that().resideInAPackage("..dominio..")
        .should().dependOnClassesThat().resideInAnyPackage("..infra..", "org.springframework..", "jakarta.persistence..");

    @ArchTest
    static final ArchRule camadas = layeredArchitecture().consideringAllDependencies()
        .layer("Web").definedBy("..web..")
        .layer("Aplicacao").definedBy("..aplicacao..")
        .layer("Dominio").definedBy("..dominio..")
        .whereLayer("Web").mayNotBeAccessedByAnyLayer()
        .whereLayer("Aplicacao").mayOnlyBeAccessedByLayers("Web");

    @ArchTest
    static final ArchRule sem_ciclos = slices().matching("com.exemplo.cobranca.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule controllers_nao_usam_repositorios = noClasses()
        .that().areAnnotatedWith(RestController.class)
        .should().dependOnClassesThat().areAssignableTo(Repository.class);
}
```

A sintaxe `..dominio..` significa "qualquer pacote que contenha `dominio`", em qualquer nível. O `consideringAllDependencies()` (o padrão da documentação do ArchUnit) faz as regras de acesso valerem para **qualquer** classe como origem, inclusive as que estão fora das camadas declaradas: se uma classe do pacote `config` acessar a camada `Aplicacao`, isso conta como violação de `mayOnlyBeAccessedByLayers("Web")`. Se o projeto tem muitos pacotes fora das camadas e isso gera falsos positivos, `consideringOnlyDependenciesInLayers()` avalia só as dependências entre as camadas declaradas.

**Um trade-off antes de copiar a primeira regra:** proibir `jakarta.persistence..` no domínio pressupõe um **domínio puro**, com um mapeamento separado entre o modelo de domínio e as entidades JPA. Num projeto Spring típico, a mesma classe costuma ser entidade JPA *e* modelo de domínio; aí a regra seria violada em todo lugar, e vale escolher conscientemente: ou aceitar as anotações JPA no domínio (e proibir só `org.springframework..` e `..infra..`), ou pagar o custo do mapeamento em troca de um domínio sem dependências de framework.

## Que regras valem a pena

Boas regras protegem decisões que custam caro desfazer:

- **Direção das dependências:** o domínio não conhece infraestrutura nem frameworks (aula 20.4). É a regra mais valiosa: um `import org.springframework` no domínio parece pequeno, mas é o começo do acoplamento.
- **Ausência de ciclos** entre pacotes ou módulos: ciclos impedem extrair um módulo depois e tornam qualquer mudança mais arriscada.
- **Usos proibidos:** `LocalDate.now()` e `Instant.now()` fora do `Clock` (aula 5.4), `System.out`, `java.util.Date`, a anotação `@Transactional` em controllers, injeção por campo com `@Autowired`.
- **Convenções:** classes anotadas com `@RestController` terminam em `Controller` e ficam no pacote `web`; eventos de domínio são records.

Evite regras sobre detalhes que mudam o tempo todo ou que só refletem gosto pessoal: cada regra é uma restrição que o time vai precisar entender e manter. Dê a cada regra um nome claro e, se preciso, uma justificativa com `.because("...")`, que aparece na mensagem de erro e ensina quem a violou.

## Código legado: freeze

Para código legado com muitas violações, ninguém vai consertar tudo antes de ativar a regra. O recurso **freeze** do ArchUnit registra as violações existentes num arquivo (o "violation store", versionado no repositório) e só falha com violações **novas**, permitindo melhorar aos poucos. Quando uma violação antiga é corrigida, ela sai do arquivo e não pode voltar.

```java
@ArchTest
static final ArchRule dominio_sem_spring = FreezingArchRule.freeze(
    noClasses().that().resideInAPackage("..dominio..")
        .should().dependOnClassesThat().resideInAPackage("org.springframework.."));
```

O freeze precisa de uma configuração, que muita gente esquece. Por padrão, o ArchUnit **não cria** o violation store: sem permissão explícita, o teste falha na primeira execução. Crie `src/test/resources/archunit.properties`:

```properties
# execução local, na primeira vez: permite criar o store (pasta archunit_store/, que vai para o git)
freeze.store.default.allowStoreCreation=true
```

Rode o teste, confira e comite a pasta `archunit_store/`; em seguida **remova** essa linha do arquivo (ou use a propriedade de sistema `-Darchunit.freeze.store.default.allowStoreCreation=true` só na primeira execução), para que o CI nunca crie um store do zero. No **CI**, proíba também qualquer escrita no store, para que ninguém "congele" uma violação nova sem perceber (ela aparece como falha em vez de ser absorvida em silêncio): passe `-Darchunit.freeze.store.default.allowStoreUpdate=false` (qualquer propriedade do `archunit.properties` pode ser sobrescrita como propriedade de sistema com o prefixo `archunit.`). Quando alguém corrige violações antigas, rode localmente com a atualização permitida (o padrão) para o store encolher, e comite a mudança.

## ArchUnit e Spring Modulith

Num monólito modular (aula 20.5), o **Spring Modulith** já verifica as regras de módulos com uma linha (`ApplicationModules.of(App.class).verify()`): cada pacote de primeiro nível é um módulo, e só o que está na raiz do módulo (ou em pacotes marcados como API) pode ser usado pelos outros. Ele usa o ArchUnit por baixo. Use o Modulith para as fronteiras entre módulos e o ArchUnit para as regras dentro de cada módulo (camadas, usos proibidos, convenções).

**Exercício:** escreva 5 regras ArchUnit para o seu projeto (dependências entre camadas, ausência de ciclos, convenções de nomes, uso proibido de alguma classe, como `LocalDate.now()` no domínio). Use freeze se o código atual já violar alguma.

- [ ] Sei escrever regras de dependência entre camadas (e o efeito de `consideringAllDependencies()`)
- [ ] Sei detectar ciclos entre pacotes
- [ ] Sei usar freeze para introduzir regras em código legado, com a configuração do violation store e a política de CI
- [ ] Sei escolher regras que valem a pena e explicá-las com `because`
- [ ] Sei quando usar o Spring Modulith e quando o ArchUnit

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-26 — Architecture rules with ArchUnit](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-26-architecture-rules-with-archunit.md)

**Versões verificadas em nov/2026:** Java 25 (suportado desde o ArchUnit 1.4.1), ArchUnit 1.5.1 (`archunit-junit6`; `archunit-junit5` para quem usa JUnit 5), JUnit 6.1, Spring Modulith 2.x

---

[← 5.7 Mutation testing](07-mutation-testing.md) · [← Índice](README.md) · [5.9 Outros tipos de teste →](09-outros-tipos-de-teste.md)

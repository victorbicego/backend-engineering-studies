# 20.5 Monólito modular

Um monólito modular é **um único deploy** dividido internamente em **módulos com fronteiras fortes**:

- Cada módulo corresponde a uma área de negócio (acordos, pagamentos, notificações), idealmente a um bounded context (tópico 21).
- Cada módulo tem uma **API pública** pequena e esconde todo o resto (classes internas não podem ser usadas por outros módulos).
- Os módulos se comunicam **pela API pública ou por eventos**, nunca acessando as entidades ou os repositórios uns dos outros.
- Cada módulo é **dono das suas tabelas**: nenhum outro módulo lê ou escreve nelas diretamente.

Você ganha boa parte da organização e da autonomia dos microsserviços sem os custos de rede, consistência distribuída, deploy coordenado e operação de muitos serviços. As transações continuam locais e simples.

**Qual a diferença para um monólito comum?** Num monólito comum, qualquer classe pode usar qualquer outra, e com os anos tudo depende de tudo: mudar algo em pagamentos quebra algo em notificações, e ninguém consegue trabalhar numa parte sem entender o todo. O monólito modular mantém um único deploy, mas impõe (e verifica automaticamente) que as partes só se falem por contratos. O que limita o crescimento de um monólito não é ser um único deploy, é a falta de fronteiras.

**E o banco compartilhado?** Os módulos usam o mesmo servidor de banco, mas cada um é dono das suas tabelas (de preferência num schema próprio). Joins entre tabelas de módulos diferentes devem ser proibidos pela mesma regra que proíbe usar classes internas: se o relatório precisa de dados de dois módulos, ele usa as APIs ou um modelo de leitura alimentado por eventos (aula 13.6).

O **Spring Modulith** (linha 2.x, a compatível com o Spring Boot 4) trata cada pacote de primeiro nível abaixo da classe principal como um módulo, verifica as fronteiras em testes, gera documentação dos módulos e oferece eventos entre módulos com um **registro de publicação** (*event publication registry*), semelhante ao Outbox: a publicação para cada listener é gravada na mesma transação do negócio e marcada como concluída quando o listener termina com sucesso. Isso dá entrega **pelo menos uma vez** (*at-least-once*), não exatamente uma vez, então o consumidor precisa ser **idempotente** (aula 9.6). O registro precisa de um starter de persistência (`spring-modulith-starter-jpa`, `-jdbc` ou `-mongodb`), e publicações que falharam ou ficaram incompletas precisam ser reprocessadas: por configuração (`spring.modulith.events.republish-outstanding-events-on-restart`) ou pelas APIs `IncompleteEventPublications` e `FailedEventPublications`.

```java
// com.exemplo.cobranca.acordos (módulo) publica um evento
@Service
class AcordoService {
    private final ApplicationEventPublisher eventos;
    @Transactional
    public void criar(...) { ...; eventos.publishEvent(new AcordoCriado(id, devedorId)); }
}

// com.exemplo.cobranca.notificacoes (outro módulo) reage, sem conhecer as classes internas de acordos
@Component
class AoCriarAcordo {
    @ApplicationModuleListener          // transacional, assíncrono, depois do commit, com registro de publicação
    void on(AcordoCriado e) { notificador.enviarConfirmacao(e.devedorId()); }
}

// Teste que falha se algum módulo acessar o interior de outro, ou se houver ciclos
class ModulosTest {
    static final ApplicationModules modulos = ApplicationModules.of(CobrancaApplication.class);

    @Test
    void verificaModulos() {
        modulos.verify();
    }

    @Test
    void geraDocumentacao() {
        new Documenter(modulos).writeDocumentationSnippets();   // diagramas e "canvas" de cada módulo
    }
}

// Sobe só o módulo de notificações (e as dependências que ele declara) para testar o listener
@ApplicationModuleTest
class NotificacoesModuleTest { ... }
```

**O que o Modulith não verifica.** `ApplicationModules.verify()` olha só as dependências entre **tipos Java**: acesso a pacotes internos e ciclos entre módulos. Ele **não enxerga SQL**, chaves estrangeiras entre schemas nem joins, então "cada módulo é dono das suas tabelas" continua sendo uma regra sua. Reforce-a com um schema (e um usuário de banco) por módulo, migrações Flyway por módulo e uma regra ArchUnit que barra `@Query` ou `JdbcTemplate` tocando tabelas de outro módulo.

Se um dia um módulo precisar de escala independente, de um ciclo de deploy próprio ou de um time separado, **extraí-lo para um serviço é muito mais fácil**, porque as fronteiras, as APIs e os eventos já existem. Para a maioria dos times e produtos, o monólito modular é o ponto de partida mais sensato.

**Exercício:** estruture o núcleo do projeto integrador como monólito modular com Spring Modulith (módulos de dívidas, acordos, pagamentos e notificações). Faça a comunicação entre eles por eventos, escreva o teste de verificação e gere a documentação dos módulos. Depois tente usar uma classe interna de outro módulo e veja o teste falhar.

- [ ] Sei o que define um monólito modular
- [ ] Sei verificar fronteiras e comunicar módulos por eventos com o Spring Modulith
- [ ] Sei por que ele é um bom ponto de partida
- [ ] Sei por que o problema de um monólito é a falta de fronteiras, e não o deploy único
- [ ] Sei o que o registro de publicação garante (pelo menos uma vez) e por que o consumidor precisa ser idempotente
- [ ] Sei o que o `verify()` não cobre (banco, SQL, joins) e como complementar

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-02 — Core service as a modular monolith](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-02-core-service-as-a-modular-monolith.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (4.2 já disponível), Spring Modulith 2.1 para o Boot 4.1 (2.2 para o Boot 4.2)

---

[← 20.4 Hexagonal, Onion e Clean Architecture](04-hexagonal-onion-e-clean-architecture.md) · [← Índice](README.md) · [20.6 Microsserviços →](06-microsservicos.md)

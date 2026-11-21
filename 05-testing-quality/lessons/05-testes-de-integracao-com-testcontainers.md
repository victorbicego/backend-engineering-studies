# 5.5 Testes de integração com Testcontainers

O Testcontainers é uma biblioteca que sobe dependências reais em containers Docker durante os testes: PostgreSQL, Kafka, Redis, RabbitMQ, Keycloak, LocalStack (que simula serviços da AWS) e muitas outras. O teste roda contra a mesma tecnologia de produção, e o container é descartado no fim.

## Por que não usar um banco em memória (H2)

Durante anos, testes de integração usaram o H2 "em modo de compatibilidade" com o PostgreSQL. Isso dá uma falsa sensação de segurança, porque o H2 não é o PostgreSQL:

- SQL específico (`ON CONFLICT`, `FOR UPDATE SKIP LOCKED`, funções de janela, `generate_series`) não existe ou se comporta diferente;
- tipos (`jsonb`, `timestamptz`, `numeric` com escala, arrays) são simulados ou não existem;
- locks, níveis de isolamento e detecção de deadlock (tópico 7) são diferentes;
- constraints, índices parciais e migrações do Flyway escritas para o PostgreSQL falham ou passam por motivos errados.

O resultado são testes que passam e código que falha em produção, ou código que precisa ser escrito "para funcionar nos dois bancos". Com Docker disponível na máquina e no CI, não há mais motivo para isso.

```java
@SpringBootTest
@Testcontainers
class FaturaRepositoryIT {

    @Container @ServiceConnection          // Spring Boot 3.1+: configura a conexão automaticamente
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

    @Autowired FaturaRepository repo;

    @Test
    void busca_faturas_vencidas_do_cliente_ordenadas_por_vencimento() {
        repo.saveAll(List.of(
            umaFatura().doCliente(42).vencendoEm("2026-09-10").build(),
            umaFatura().doCliente(42).vencendoEm("2026-08-10").build(),
            umaFatura().doCliente(7).vencendoEm("2026-08-01").build()));

        var vencidas = repo.vencidasDoCliente(42L, LocalDate.of(2026, 10, 1));

        assertThat(vencidas).extracting(Fatura::vencimento)
            .containsExactly(LocalDate.of(2026, 8, 10), LocalDate.of(2026, 9, 10));
    }
}
```

O `@ServiceConnection` substitui a configuração manual de URL, usuário e senha: o Spring Boot lê do container e configura o `DataSource`. Use **a mesma versão** da imagem que roda em produção, e não `latest`: uma atualização silenciosa do banco no meio da suíte gera falhas difíceis de explicar.

## Deixando a suíte rápida

O custo do Testcontainers é tempo: subir um PostgreSQL leva alguns segundos, e o contexto do Spring mais alguns. Para a suíte não ficar lenta:

- **Reutilize o mesmo container** em toda a suíte: declare-o numa classe base ou numa configuração compartilhada (`@TestConfiguration` com um `@Bean` anotado com `@ServiceConnection`), em vez de um container por classe de teste. O container sobe uma vez e serve a todos.
- **Reutilize o contexto do Spring:** o Spring guarda em cache os contextos de teste e reaproveita entre classes com a **mesma configuração**. Cada combinação diferente de `@MockitoBean`, propriedades ou perfis cria um contexto novo, com outra inicialização completa. Padronize as configurações de teste.
- **Use test slices** quando não precisa da aplicação inteira: `@DataJpaTest` (só a camada JPA; por padrão, cada teste roda numa transação que é desfeita no fim), `@WebMvcTest` (só controllers), `@JsonTest`. Atenção: `@DataJpaTest` tenta trocar o banco por um em memória; com Testcontainers, use `@AutoConfigureTestDatabase(replace = NONE)` ou o `@ServiceConnection`.
- **Limpe os dados** entre testes (truncar tabelas é mais rápido que recriar o container) ou use dados com IDs únicos por teste, para que os testes não dependam uns dos outros.
- Em desenvolvimento local, o **modo de reutilização** do Testcontainers mantém o container vivo entre execuções da suíte.

## Transação no teste: cuidado

Testes anotados com `@Transactional` desfazem tudo no fim, o que é prático para limpeza. Mas eles também escondem problemas: o código roda dentro de uma transação que nunca faz commit, então constraints adiadas, `@TransactionalEventListener` e comportamento de lazy loading fora da transação (aula 6.5) não acontecem como em produção. Para testar fluxos completos, prefira não envolver o teste numa transação e limpar os dados explicitamente.

## No CI

Os runners do GitHub Actions já têm Docker, e é assim que o CI deste projeto roda os testes. Em ambientes sem Docker, o Testcontainers Cloud ou um daemon remoto resolvem. Se um teste falha só no CI, a causa mais comum é a diferença de recursos (o container demora mais para subir) ou de fuso horário.

**Exercício:** troque o H2 por Testcontainers num serviço, com um container compartilhado por toda a suíte. Meça o tempo da suíte antes e depois, e liste os bugs ou diferenças de comportamento que apareceram ao usar o banco real.

- [ ] Sei por que H2 não substitui o banco real em testes
- [ ] Sei configurar Testcontainers com `@ServiceConnection`
- [ ] Sei reutilizar containers e contexto do Spring para acelerar a suíte
- [ ] Sei quando usar test slices em vez de `@SpringBootTest`
- [ ] Sei os riscos de testes envolvidos numa transação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-24 — Fast, shared integration test setup](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-24-fast-shared-integration-test-setup.md)

---

[← 5.4 Test doubles](04-test-doubles.md) · [← Índice](README.md) · [5.6 Testes de contrato →](06-testes-de-contrato.md)

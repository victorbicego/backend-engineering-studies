# 5.4 Test doubles

*Test double* é o nome genérico (como "dublê" de cinema) para qualquer objeto que substitui uma dependência real num teste. Usá-los bem é o que separa testes rápidos e robustos de testes que quebram a cada refatoração. O erro mais comum não é usar pouco, é usar demais.

## Os tipos

| Tipo | O que é | Exemplo |
| --- | --- | --- |
| Dummy | Objeto passado só para completar a assinatura; nunca é usado de fato | Um `Notificador` que ninguém chama num teste de cálculo |
| Stub | Devolve respostas prontas | Um provedor de câmbio que sempre devolve 1,08 |
| Mock | Verifica se foi chamado, e como | Verificar que o notificador foi chamado uma vez |
| Fake | Implementação simplificada e funcional | Um repositório em memória com um `HashMap` |
| Spy | Objeto real com partes observadas ou substituídas | Raramente necessário |

Stubs fornecem **entradas** para o código testado; mocks verificam **saídas** (chamadas feitas para fora). No Mockito, a mesma ferramenta faz os dois papéis (`when(...).thenReturn(...)` é stub, `verify(...)` é mock), o que causa confusão, mas a distinção ajuda a pensar: verifique chamadas só quando a chamada é o resultado que importa.

## Onde usar dublês

Regra prática: use mocks e stubs apenas nas **fronteiras** do sistema que você não controla ou que são caras: APIs externas, envio de e-mail e SMS, o relógio, geradores de números aleatórios. Não mocke os seus próprios objetos de domínio (use os reais), e evite mockar o repositório quando um banco real em container é viável (aula 5.5).

Por que não mockar o domínio e o repositório? Porque o mock passa a afirmar como o código colabora internamente, e qualquer refatoração quebra o teste (aula 5.1). E, no caso do repositório, o mock esconde exatamente o risco real: a consulta SQL, o mapeamento, as constraints.

O sinal de excesso de mocks é o teste que só verifica chamadas:

```java
// Frágil: testa COMO o código faz, e quebra em qualquer refatoração
@Test
void registra_pagamento() {
    service.registrar(pagamento);
    verify(repo).buscarFatura(42L);
    verify(fatura).marcarComoPaga(any());
    verify(repo).salvar(fatura);
}

// Robusto: testa O QUE acontece, com um fake ou o banco real
@Test
void pagamento_integral_quita_a_fatura() {
    var fatura = repo.salvar(umaFatura().comValor("100.00").build());
    service.registrar(new Pagamento(fatura.id(), Dinheiro.euros("100.00")));
    assertThat(repo.buscar(fatura.id()).status()).isEqualTo(StatusFatura.PAGA);
}
```

O primeiro teste passaria mesmo se a fatura fosse marcada como paga com o valor errado, e quebraria se você trocasse `buscarFatura` por outro método equivalente. O segundo verifica o que o negócio quer: a fatura ficou paga.

Verificar chamadas faz sentido quando a chamada **é** o comportamento esperado, como "envia exatamente uma notificação ao devedor" ou "não chama o provedor de pagamento quando a validação falha".

## Fakes: o meio-termo

Um fake é uma implementação de verdade, só que simples: um repositório em memória, um provedor de SMS que guarda as mensagens numa lista, um relógio controlável. Fakes deixam os testes rápidos sem acoplar ao "como". O custo é mantê-los coerentes com a implementação real; por isso, combine-os com alguns testes de integração da implementação real. Na arquitetura hexagonal (aula 20.4), fakes das portas são a forma natural de testar os casos de uso.

## O relógio

Regras de data são onipresentes em cobrança (vencimento, atraso, juros, prazos). Código que chama `LocalDate.now()` diretamente é impossível de testar de forma confiável: o resultado muda a cada dia, e os testes passam ou falham conforme a data. Injete um `Clock`:

```java
@Service
class VencimentoService {
    private static final ZoneId FUSO_DO_CONTRATO = ZoneId.of("Europe/Berlin");
    private final Clock clock;
    VencimentoService(Clock clock) { this.clock = clock; }
    boolean vencida(Fatura f) {
        return f.vencimento().isBefore(LocalDate.now(clock.withZone(FUSO_DO_CONTRATO)));
    }
}
// Em produção: @Bean Clock clock() { return Clock.systemUTC(); }
// No teste:
var clock = Clock.fixed(Instant.parse("2026-10-07T10:00:00Z"), ZoneOffset.UTC);
```

Para testes de integração que precisam "avançar o tempo" (passar 7 dias para o próximo lembrete), crie um relógio de teste mutável, com um método `avancar(Duration)`, e registre-o como bean no contexto de teste.

**Qual fuso?** O `Clock` guarda e entrega **instantes**; o fuso só entra quando você converte para uma data. Em cobrança, o dia em que uma fatura vence ou uma dívida prescreve depende do fuso do **contrato** (o fuso de negócio), não do fuso do servidor. Por isso o exemplo mantém o relógio em UTC e declara o fuso do contrato na regra (`clock.withZone(...)`). Um teste com o relógio fixo em `2026-10-07T23:30:00Z` mostra a diferença: em Berlim, aquele instante já é dia 8. O fuso nunca deve vir do padrão da máquina: um teste que passa no seu notebook e falha no CI (configurado em UTC) é um bug de fuso esperando para acontecer em produção.

## Mockito na prática

O Mockito (5.x; a 5.24 é a atual em nov/2026) é a ferramenta de mocks mais usada no ecossistema Spring. O essencial cabe num teste:

```java
@ExtendWith(MockitoExtension.class)               // strict stubs ligado por padrão
class LembreteServiceTest {

    @Mock Notificador notificador;
    @Mock ProvedorCambio cambio;
    @Captor ArgumentCaptor<Mensagem> mensagem;

    @Test
    void divida_em_dolar_gera_lembrete_convertido_para_euros() {
        when(cambio.taxa("USD", "EUR")).thenReturn(new BigDecimal("0.92"));   // stub: entrada
        var service = new LembreteService(notificador, cambio);

        service.lembrar(umaDivida().comValor("100.00").build(), "USD");

        verify(notificador).enviar(mensagem.capture());                         // mock: saída
        assertThat(mensagem.getValue().texto()).contains("92.00");
    }

    @Test
    void divida_zerada_nao_notifica_ninguem() {
        new LembreteService(notificador, cambio).lembrar(umaDivida().comValor("0.00").build(), "EUR");

        verifyNoInteractions(notificador);                                      // equivale a verify(..., never())
    }
}
```

Pontos que costumam aparecer em entrevista e em incidentes:

- **Strict stubs:** com `MockitoExtension`, um `when(...)` que o teste não usa falha com `UnnecessaryStubbingException`. É útil: stub sobrando é sinal de teste desatualizado.
- **`ArgumentCaptor`** captura o argumento da chamada para você verificar o conteúdo com AssertJ, em vez de depender de `eq(...)` com objetos grandes.
- **BDDMockito** (`given(...).willReturn(...)`, `then(...).should()`) é apenas outro vocabulário para o mesmo mecanismo; escolha um estilo e mantenha.
- **Classes `final`, records e `mockStatic`:** desde o Mockito 5.0 o *inline mock maker* é o padrão, então dá para mockar classes finais e métodos estáticos. Mas `mockStatic` é um sinal de design: se você precisa dele para `LocalDate.now()`, injete um `Clock`.
- **Aviso de agente no JDK 21 ou superior:** o inline mock maker instala um agente Java na própria JVM, e a partir do JDK 21 isso gera um aviso (o JDK avisa que a instalação dinâmica será proibida no futuro). A documentação do Mockito (seção "Explicitly setting up instrumentation for inline mocking") recomenda passar o `mockito-core` como `-javaagent` na JVM de teste. No Maven:

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId><artifactId>maven-dependency-plugin</artifactId>
  <executions><execution><goals><goal>properties</goal></goals></execution></executions>
</plugin>
<plugin>
  <groupId>org.apache.maven.plugins</groupId><artifactId>maven-surefire-plugin</artifactId>
  <configuration><argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine></configuration>
</plugin>
```

O `@{argLine}` precisa existir (por exemplo, uma propriedade `<argLine></argLine>` vazia no `pom.xml`); sem isso o Surefire usa o texto literal e a JVM de teste cai.

## Mocks no Spring

`@MockitoBean` e `@MockitoSpyBean` (pacote `org.springframework.test.context.bean.override.mockito`) trocam um bean do contexto por um mock ou por um spy. Chegaram no Spring Framework 6.2 / Spring Boot 3.4; no Spring Boot 4.0 os antigos `@MockBean` e `@SpyBean` foram **removidos**, então no projeto (Boot 4.1) eles são os únicos disponíveis. Eles só podem ser usados em campos da classe de teste, não em classes `@Configuration`. Outro detalhe do Boot 4: o `MockitoTestExecutionListener` foi removido, e se `@Mock` e `@Captor` num teste Spring "não funcionam", o caminho é usar a `MockitoExtension`.

`@MockitoBean` é prático, mas cada combinação diferente de beans mockados cria um **novo contexto do Spring**, o que deixa a suíte lenta (aula 5.5). Prefira mockar no nível das fronteiras externas, sempre os mesmos beans, para que os contextos sejam reaproveitados.

**Exercício:** encontre um teste do seu projeto que só verifica chamadas de mock e reescreva-o para verificar o resultado, usando um fake ou o banco real. Depois encontre todos os `LocalDate.now()` e `Instant.now()` no código de domínio e substitua por um `Clock` injetado.

- [ ] Sei a diferença entre dummy, stub, mock, fake e spy
- [ ] Mocko apenas fronteiras externas, e sei por que não mockar domínio e repositório
- [ ] Sei quando verificar chamadas faz sentido
- [ ] Injeto `Clock` para testar regras de data, inclusive avançando o tempo, e sei qual fuso usar na regra
- [ ] Escrevo testes com Mockito (`MockitoExtension`, strict stubs, `ArgumentCaptor`) e conheço o aviso de agente no JDK 21+
- [ ] Uso `@MockitoBean` e sei que `@MockBean` não existe mais no Spring Boot 4

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-23 — Injected clock everywhere](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-23-injected-clock-everywhere.md)

**Versões verificadas em nov/2026:** Java 25, Mockito 5.24, JUnit 6.1, Spring Boot 4.1 (Spring Framework 7; `@MockitoBean` e `@MockitoSpyBean`, com `@MockBean` e `@SpyBean` removidos no 4.0)

---

[← 5.3 Bons testes unitários](03-bons-testes-unitarios.md) · [← Índice](README.md) · [5.5 Testes de integração com Testcontainers →](05-testes-de-integracao-com-testcontainers.md)

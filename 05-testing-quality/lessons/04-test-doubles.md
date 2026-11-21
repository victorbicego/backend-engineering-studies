# 5.4 Test doubles

*Test double* é o nome genérico (como "dublê" de cinema) para qualquer objeto que substitui uma dependência real num teste. Usá-los bem é o que separa testes rápidos e robustos de testes que quebram a cada refatoração. O erro mais comum não é usar pouco, é usar demais.

## Os tipos

| Tipo | O que é | Exemplo |
| --- | --- | --- |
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
    private final Clock clock;
    VencimentoService(Clock clock) { this.clock = clock; }
    boolean vencida(Fatura f) { return f.vencimento().isBefore(LocalDate.now(clock)); }
}
// Em produção: @Bean Clock clock() { return Clock.system(ZoneId.of("Europe/Berlin")); }
// No teste:
var clock = Clock.fixed(Instant.parse("2026-10-07T10:00:00Z"), ZoneId.of("Europe/Berlin"));
```

Para testes de integração que precisam "avançar o tempo" (passar 7 dias para o próximo lembrete), crie um relógio de teste mutável, com um método `avancar(Duration)`, e registre-o como bean no contexto de teste. O fuso horário também deve vir do `Clock`, nunca do padrão da máquina: um teste que passa em Berlim e falha no CI (configurado em UTC) é um bug de fuso esperando para acontecer em produção.

## Mocks no Spring

`@MockitoBean` (que substituiu o antigo `@MockBean`) troca um bean do contexto por um mock. É prático, mas cada combinação diferente de beans mockados cria um **novo contexto do Spring**, o que deixa a suíte lenta (aula 5.5). Prefira mockar no nível das fronteiras externas, sempre os mesmos beans, para que os contextos sejam reaproveitados.

**Exercício:** encontre um teste do seu projeto que só verifica chamadas de mock e reescreva-o para verificar o resultado, usando um fake ou o banco real. Depois encontre todos os `LocalDate.now()` e `Instant.now()` no código de domínio e substitua por um `Clock` injetado.

- [ ] Sei a diferença entre stub, mock, fake e spy
- [ ] Mocko apenas fronteiras externas, e sei por que não mockar domínio e repositório
- [ ] Sei quando verificar chamadas faz sentido
- [ ] Injeto `Clock` para testar regras de data, inclusive avançando o tempo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-23 — Injected clock everywhere](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-23-injected-clock-everywhere.md)

---

[← 5.3 Bons testes unitários](03-bons-testes-unitarios.md) · [← Índice](README.md) · [5.5 Testes de integração com Testcontainers →](05-testes-de-integracao-com-testcontainers.md)

# 5.3 Bons testes unitários

Um bom teste unitário é curto, rápido, determinístico e lê como uma especificação: só pelo nome e pelo corpo, quem nunca viu o código entende qual regra está sendo verificada. Esta aula reúne as práticas que levam a isso.

## JUnit 6 em poucas linhas

Todos os testes deste tópico usam o **JUnit 6** (o projeto usa a 6.1.3), com os mesmos pacotes `org.junit.jupiter.api` que você conhece do JUnit 5, então quase todo código de JUnit 5 compila sem mudanças. O que mudou:

- exige **Java 17 ou superior**;
- **Platform, Jupiter e Vintage passam a ter um único número de versão** (antes eram três, como 1.11 / 5.11 / 5.11), o que simplifica o BOM;
- o **Vintage** (motor que roda testes JUnit 4) está depreciado: serve só para migrar aos poucos, e o JUnit 4 não é mais um alvo;
- a API usa anotações de nulidade do **JSpecify**;
- a série 6.1 trouxe extensões nativas `@DefaultLocale` e `@DefaultTimeZone` (úteis contra testes que dependem do fuso da máquina), exclusão configurável do `@TempDir` e um novo executor para execução paralela.

Uma observação: o Spring Boot 4.1 gerencia por padrão uma versão 6.0.x do JUnit (e o Mockito 5.23 nesta linha); para usar a 6.1 basta sobrescrever a propriedade `junit-jupiter.version` no `pom.xml`. Os testes das próximas aulas assumem o Spring Boot 4.1 e o Java 25.

## Teste comportamento, não implementação

Teste o **comportamento observável** (o que entra e o que sai, o estado final, os efeitos visíveis), não a implementação (quais métodos internos foram chamados, em que ordem, com quais objetos intermediários). Um teste de comportamento continua válido quando você refatora; um teste de implementação quebra a cada mudança, mesmo quando nada está errado (aula 5.1).

**E métodos privados?** Não teste diretamente. Eles são detalhes de implementação, exercitados pelos métodos públicos. Se um método privado é tão complexo que você sente necessidade de testá-lo sozinho, ele provavelmente é uma responsabilidade separada: extraia para uma classe própria (aula 4.1) e teste essa classe.

## Estrutura e nomes

Siga a estrutura **Arrange-Act-Assert** (preparar, executar, verificar), verifique **um comportamento** por teste (que pode exigir mais de uma asserção) e escreva nomes que descrevem o cenário e o resultado esperado. Quando um teste falha, o nome sozinho deve dizer o que quebrou.

```java
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class AcordoTest {

    @Test
    void acordo_em_12_parcelas_aplica_juros_de_1_porcento_ao_mes() {
        // Arrange
        var divida = umaDivida().comValor("1200.00").build();
        // Act
        var acordo = Acordo.propor(divida, 12);
        // Assert
        assertThat(acordo.valorParcela()).isEqualByComparingTo("106.62");
        assertThat(acordo.parcelas()).hasSize(12);
    }

    @ParameterizedTest(name = "{0} dias de atraso -> atrasada = {1}")
    @CsvSource({"0, false", "30, false", "31, true", "90, true"})
    void divida_e_considerada_atrasada_apos_30_dias(int dias, boolean esperado) {
        var divida = umaDivida().vencidaHa(dias).build();
        assertThat(divida.estaAtrasada(HOJE)).isEqualTo(esperado);
    }

    @Test
    void nao_permite_acordo_com_mais_de_24_parcelas() {
        var divida = umaDivida().build();
        assertThatThrownBy(() -> Acordo.propor(divida, 25))
            .isInstanceOf(ParcelasDemaisException.class)
            .hasMessageContaining("24");
    }
}
```

Os **testes parametrizados** são ideais para regras com limites: o teste acima verifica exatamente os valores na fronteira (30 e 31 dias), que é onde os bugs costumam estar (é também onde o mutation testing encontra falhas, aula 5.7). Use o atributo `name` para que cada caso apareça com um nome legível no relatório. Para casos mais ricos que uma linha de CSV (objetos, listas), use `@MethodSource`, que aponta para um método estático devolvendo um `Stream<Arguments>`.

Repare no `estaAtrasada(HOJE)`: a regra **recebe a data de hoje** em vez de chamar `LocalDate.now()`, e o teste usa uma data fixa. Assim o resultado é o mesmo em qualquer dia e em qualquer fuso (em produção, quem chama passa `LocalDate.now(clock)`, aula 5.4).

O JUnit tem mais três recursos que valem o uso:

- `@DisplayNameGeneration(ReplaceUnderscores.class)`, usado acima, mostra `acordo em 12 parcelas aplica juros...` no relatório sem precisar de `@DisplayName` em cada método. Use `@DisplayName` quando quiser acentos ou pontuação, e escolha um padrão para o time.
- `@Nested` agrupa testes de um mesmo cenário numa classe interna, com `@BeforeEach` próprio, e o relatório fica em árvore.
- `assertAll(...)` (ou o `SoftAssertions` do AssertJ) executa **todas** as verificações e relata todas as falhas de uma vez, em vez de parar na primeira.

```java
@Nested
class AcordoEmTresParcelas {
    @Test
    void parcelas_somam_o_total() {
        var acordo = Acordo.propor(umaDivida().comValor("100.00").build(), 3);
        assertAll(
            () -> assertThat(acordo.parcelas()).hasSize(3),
            () -> assertThat(acordo.somaParcelas()).isEqualByComparingTo("100.00"));
    }
}
```

## Builders de teste

O **builder de teste** (`umaDivida()`) cria um objeto válido com valores padrão e deixa você declarar apenas o que importa para aquele teste. Assim o teste mostra o que é relevante (o valor, os dias de atraso), e uma mudança no construtor da entidade quebra um único lugar, em vez de cinquenta testes.

```java
class DividaBuilder {
    static final LocalDate HOJE = LocalDate.of(2026, 10, 7);   // "hoje" fixo, compartilhado pelos testes

    private long clienteId = 1L;
    private Dinheiro valor = Dinheiro.euros("100.00");
    private LocalDate vencimento = HOJE.plusDays(30);

    static DividaBuilder umaDivida() { return new DividaBuilder(); }
    DividaBuilder doCliente(long id) { this.clienteId = id; return this; }
    DividaBuilder comValor(String v) { this.valor = Dinheiro.euros(v); return this; }
    DividaBuilder comValor(BigDecimal v) { this.valor = Dinheiro.euros(v); return this; }
    DividaBuilder vencidaHa(int dias) { this.vencimento = HOJE.minusDays(dias); return this; }
    DividaBuilder vencendoEm(LocalDate data) { this.vencimento = data; return this; }
    Divida build() { return new Divida(clienteId, valor, vencimento); }
}
```

Os métodos têm sobrecargas (`String` e `BigDecimal`, dias relativos ao `HOJE` ou uma data exata) para que o teste escolha a forma mais legível. As próximas aulas reutilizam esse formato, inclusive no `umaFatura()`. Os valores padrão devem ser **válidos e neutros**: se o teste não diz nada sobre o valor, o valor padrão não deve influenciar o resultado.

## Boas práticas

- **AssertJ** para asserções legíveis e mensagens de erro claras. Para `BigDecimal`, use `isEqualByComparingTo`, que ignora a escala (`10.5` e `10.50`), em vez de `isEqualTo`.
- **Valores literais nas asserções**, em vez de recalcular o resultado com a mesma lógica do código. Se o teste calcula `1200 * 1.01 / 12` do mesmo jeito que o código, um erro na fórmula aparece nos dois e o teste passa. O valor esperado deve vir do negócio (uma planilha, um exemplo validado).
- **Nenhuma lógica** (`if`, laços) dentro dos testes: um teste com lógica também precisaria de testes.
- **Testes independentes** entre si e da ordem de execução. Nada de estado estático compartilhado.
- **Determinísticos:** sem `LocalDate.now()` no código testado (a regra recebe a data ou um `Clock`), sem `Random` sem semente, sem dependência de fuso horário da máquina (aula 5.4).
- **Rápidos:** um teste unitário roda em milissegundos. Se precisa do Spring ou de um container, é um teste de integração (e tudo bem, mas é outra categoria).

## Como saber se um teste é bom

Faça o teste falhar de propósito (mude o valor esperado ou introduza um bug no código) e leia a mensagem de erro. Ela deve dizer, sem abrir o código, o que estava errado. Um teste que nunca foi visto falhando pode não estar testando nada; por isso o TDD (aula 5.10) começa pelo vermelho.

**Exercício:** crie um builder de teste para a principal entidade do seu domínio e reescreva 5 testes existentes usando-o, com nomes no formato "cenário e resultado esperado".

- [ ] Escrevo nomes de teste que descrevem cenário e resultado
- [ ] Uso builders de teste e testes parametrizados nos limites das regras
- [ ] Sei o que mudou no JUnit 6 e uso `@Nested`, `@MethodSource` e `assertAll`
- [ ] Testo comportamento, não implementação, e sei o que fazer com métodos privados complexos
- [ ] Uso valores esperados literais, vindos do negócio

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-22 — Test data builders](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-22-test-data-builders.md)

**Versões verificadas em nov/2026:** Java 25, JUnit 6.1 (6.1.3), AssertJ 3.27, Spring Boot 4.1 (gerencia JUnit 6.0.x por padrão)

---

[← 5.2 Pirâmide e outras formas](02-piramide-e-outras-formas.md) · [← Índice](README.md) · [5.4 Test doubles →](04-test-doubles.md)

# 5.7 Mutation testing

O mutation testing responde à pergunta que a cobertura não responde: **os testes detectariam um bug aqui?** A ferramenta **PIT** altera o código de propósito, criando "mutantes": troca `>` por `>=`, inverte uma condição, remove uma chamada, troca o valor de retorno por `null` ou zero. Para cada mutante, roda os testes. Se algum teste falha, o mutante foi "morto" (bom). Se todos passam, o mutante "sobreviveu": existe um comportamento que nenhum teste verifica.

A ideia por trás: cada mutante simula um bug pequeno e realista, do tipo que uma pessoa realmente comete (um `>` no lugar de `>=`, um sinal trocado, uma linha esquecida). Se os testes não percebem esses bugs artificiais, também não perceberiam os reais.

```java
// Código original
boolean elegivelParaDesconto(Divida d) { return d.diasAtraso() > 90; }

// Mutante gerado pelo PIT
boolean elegivelParaDesconto(Divida d) { return d.diasAtraso() >= 90; }

// Se nenhum teste usa exatamente 90 dias, o mutante sobrevive:
// o limite da regra de negócio não está testado.
```

Repare que esse código pode ter 100% de cobertura com um único teste usando 120 dias. A cobertura diz que a linha rodou; o mutation testing diz que o limite (90 ou 91?) não está garantido por nada.

## Os mutadores mais úteis

| Mutador | O que faz | O que um sobrevivente revela |
| --- | --- | --- |
| Limites condicionais | `>` vira `>=`, `<` vira `<=` | O valor exato do limite não é testado |
| Negação de condição | `==` vira `!=`, `if (x)` vira `if (!x)` | Um ramo inteiro não é verificado |
| Matemáticos | `+` vira `-`, `*` vira `/` | O resultado do cálculo não é conferido |
| Chamada void removida | Remove `notificador.enviar(...)` | Um efeito colateral não é verificado |
| Retornos (`EMPTY_RETURNS`, `FALSE_RETURNS`, `TRUE_RETURNS`, `NULL_RETURNS`, `PRIMITIVE_RETURNS`) | Devolve lista vazia, `false`, `true`, `null` ou `0` | O retorno não é verificado com precisão |

Nas versões antigas do PIT esses cinco eram um só mutador ("valores de retorno", `RETURN_VALS`); hoje são separados e fazem parte do conjunto padrão (`DEFAULTS`). A lista completa de mutadores, e os grupos mais fortes (`STRONGER`, `ALL`), estão na documentação do PIT.

## Configuração

```xml
<plugin>
  <groupId>org.pitest</groupId>
  <artifactId>pitest-maven</artifactId>
  <version>1.30.2</version>                       <!-- sempre fixe a versão: sem ela o build deixa de ser reprodutível -->
  <configuration>
    <targetClasses><param>com.exemplo.cobranca.dominio.*</param></targetClasses>
    <avoidCallsTo><avoidCallsTo>org.slf4j</avoidCallsTo></avoidCallsTo>          <!-- não muta chamadas de log -->
    <excludedClasses><param>com.exemplo.cobranca.dominio.*Dto</param></excludedClasses>
    <mutationThreshold>80</mutationThreshold>     <!-- exemplo: falha o build abaixo de 80% de mutantes mortos; ajuste ao histórico do módulo -->
    <timestampedReports>false</timestampedReports>
  </configuration>
  <dependencies>
    <dependency><groupId>org.pitest</groupId><artifactId>pitest-junit5-plugin</artifactId><version>1.2.3</version></dependency>
  </dependencies>
</plugin>
<!-- mvn test-compile org.pitest:pitest-maven:mutationCoverage -->
```

A configuração funciona com o JUnit 6: o plugin continua se chamando `pitest-junit5-plugin` (ele roda qualquer motor da JUnit Platform, o Jupiter 6 inclusive). A 1.2.3 exige o PIT 1.19.4 ou superior; a combinação PIT 1.30.2, plugin 1.2.3, JUnit 6.1.3 e Java 25 foi verificada para esta aula. Use `avoidCallsTo` para o caso do "log sem importância" (mutar `log.info(...)` só gera sobreviventes inúteis), e `excludedClasses`/`excludedMethods` para o que não vale a análise.

O relatório HTML (`index.html`) mostra o código linha a linha, com os mutantes mortos em verde e os sobreviventes em vermelho, e descreve cada mutação. Por padrão, ele vai para `target/pit-reports/<data-e-hora>/`; com `timestampedReports` em `false`, sempre para `target/pit-reports/`.

## Interpretando os sobreviventes

Nem todo sobrevivente é um teste faltando. Ao analisar cada um, classifique:

- **Teste faltando:** o caso mais comum, e o valor da ferramenta. Escreva o teste (normalmente um caso de limite).
- **Código morto ou redundante:** o mutante sobrevive porque o código não faz diferença (uma verificação repetida, um ramo impossível). Remova o código.
- **Mutante equivalente:** a mutação não muda o comportamento. Por exemplo, `i < lista.size()` virando `i != lista.size()` num laço que sempre incrementa de 1 em 1. Não há teste possível; ignore.
- **Comportamento sem importância:** uma mensagem de log, por exemplo. Normalmente não vale um teste; exclua essas chamadas (`avoidCallsTo`) ou classes e métodos (`excludedClasses`, `excludedMethods`) da análise.

Por isso, um limite de 100% é irreal. Não existe um percentual "certo" universal: meça o módulo hoje, defina o limiar a partir desse histórico (um pouco abaixo do valor atual) e suba aos poucos, à medida que os sobreviventes viram testes. O que importa é a tendência, e não deixar a nota cair.

## Custo e onde usar

O PIT é lento, porque roda os testes muitas vezes: cada mutante exige rodar os testes que cobrem aquela linha (o PIT é esperto e roda só esses, não a suíte inteira, mas ainda são milhares de execuções). Por isso:

- Aplique a módulos de **regras de negócio** (domínio), não ao projeto inteiro. Mutar controllers e configuração gera ruído e custa caro.
- Use testes unitários rápidos como alvo; testes que sobem o Spring ou containers deixam a análise impraticável.
- Rode **periodicamente** (um job noturno ou semanal) ou de forma **incremental**, só no código alterado: o PIT tem análise incremental (que reaproveita resultados anteriores) e integrações que analisam só as linhas mudadas num pull request.

Mutantes sobreviventes em limites de comparação costumam revelar bugs reais de regra: ao escrever o teste para "exatamente 90 dias", muitas vezes o time descobre que ninguém sabia qual era o comportamento correto.

**Exercício:** rode o PIT no módulo de domínio de um serviço seu. Analise os 10 primeiros mutantes sobreviventes, classifique cada um (teste faltando, código morto, mutante equivalente) e escreva os testes que faltam.

- [ ] Sei explicar mutation testing e por que ele mede melhor que cobertura
- [ ] Sei rodar o PIT e interpretar o relatório
- [ ] Sei transformar um mutante sobrevivente num teste novo
- [ ] Sei reconhecer mutantes equivalentes e código morto
- [ ] Sei limitar o custo do PIT (escopo, execução periódica ou incremental)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-25 — Mutation testing on the domain](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-25-mutation-testing-on-the-domain.md)

**Versões verificadas em nov/2026:** Java 25, PIT 1.30.2 (`pitest-maven`), `pitest-junit5-plugin` 1.2.3 (também para JUnit 6.1)

---

[← 5.6 Testes de contrato](06-testes-de-contrato.md) · [← Índice](README.md) · [5.8 Testes de arquitetura com ArchUnit →](08-testes-de-arquitetura-com-archunit.md)

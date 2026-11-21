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
| Valores de retorno | Devolve `null`, `0`, `false`, lista vazia | O retorno não é verificado com precisão |

## Configuração

```xml
<plugin>
  <groupId>org.pitest</groupId>
  <artifactId>pitest-maven</artifactId>
  <configuration>
    <targetClasses><param>com.exemplo.cobranca.dominio.*</param></targetClasses>
    <mutationThreshold>80</mutationThreshold>   <!-- falha o build abaixo de 80% de mutantes mortos -->
  </configuration>
  <dependencies>
    <dependency><groupId>org.pitest</groupId><artifactId>pitest-junit5-plugin</artifactId><version>1.2.1</version></dependency>
  </dependencies>
</plugin>
<!-- mvn test-compile org.pitest:pitest-maven:mutationCoverage -->
```

O relatório HTML (em `target/pit-reports`) mostra o código linha a linha, com os mutantes mortos em verde e os sobreviventes em vermelho, e descreve cada mutação.

## Interpretando os sobreviventes

Nem todo sobrevivente é um teste faltando. Ao analisar cada um, classifique:

- **Teste faltando:** o caso mais comum, e o valor da ferramenta. Escreva o teste (normalmente um caso de limite).
- **Código morto ou redundante:** o mutante sobrevive porque o código não faz diferença (uma verificação repetida, um ramo impossível). Remova o código.
- **Mutante equivalente:** a mutação não muda o comportamento. Por exemplo, `i < lista.size()` virando `i != lista.size()` num laço que sempre incrementa de 1 em 1. Não há teste possível; ignore.
- **Comportamento sem importância:** uma mensagem de log, por exemplo. Normalmente não vale um teste; exclua essas classes ou métodos da análise.

Por isso, um limite de 100% é irreal. Valores entre 70% e 85% no código de domínio já indicam uma suíte forte.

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

---

[← 5.6 Testes de contrato](06-testes-de-contrato.md) · [← Índice](README.md) · [5.8 Testes de arquitetura com ArchUnit →](08-testes-de-arquitetura-com-archunit.md)

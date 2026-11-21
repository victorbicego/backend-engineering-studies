# 5.10 TDD

TDD (test-driven development) é um ciclo curto, de minutos:

1. **Vermelho:** escreva um teste pequeno para o próximo comportamento e veja-o falhar (isso prova que o teste testa alguma coisa).
2. **Verde:** escreva o mínimo de código para o teste passar, mesmo que seja ingênuo.
3. **Refatorar:** melhore o design do código e dos testes, com os testes protegendo.

O teste escrito antes funciona como o primeiro cliente do código, e por isso guia o design: código difícil de testar costuma ser código com dependências escondidas ou responsabilidades demais. Quando o teste exige montar dez objetos para chamar um método, o problema não está no teste.

## Por que "o mínimo" e por que ver falhar

O passo verde pede o código mais simples possível, mesmo um `return` fixo. Parece bobo, mas tem dois objetivos: forçar o próximo teste a ser escrito (se o código ingênuo passa, falta um caso), e evitar escrever código que nenhum teste exige. O resultado é que cada linha de produção existe por causa de um teste, e a cobertura (e a resistência a mutantes, aula 5.7) sai naturalmente alta.

Ver o teste falhar antes protege contra o teste que sempre passa: uma asserção esquecida, um teste que não roda por causa do nome do método, um mock que devolve o valor esperado por acaso.

Um exemplo curto de como o ciclo evolui:

```java
// Ciclo 1 - vermelho: dívida sem atraso não tem multa
@Test void sem_atraso_sem_multa() { assertThat(multa("1000.00", 0)).isEqualByComparingTo("0.00"); }
// verde: return Dinheiro.ZERO;

// Ciclo 2 - vermelho: com atraso, multa de 2%
@Test void com_atraso_multa_de_2_porcento() { assertThat(multa("1000.00", 5)).isEqualByComparingTo("20.00"); }
// verde: return dias > 0 ? valor.multiplicar("0.02") : Dinheiro.ZERO;

// Ciclo 3 - vermelho: a multa tem um teto de 50 euros
@Test void multa_limitada_a_50_euros() { assertThat(multa("10000.00", 5)).isEqualByComparingTo("50.00"); }
// verde: aplicar o mínimo entre 2% e 50; refatorar: extrair constantes com nomes do negócio
```

## O passo mais esquecido

O passo de refatorar é o que mais se pula, e é onde o design melhora. Sem ele, o TDD produz código que passa nos testes mas é uma sequência de `if`s acumulados. Refatore também os testes: extraia builders (aula 5.3), elimine duplicação, melhore os nomes.

## Duas escolas

- **De dentro para fora (clássica):** começa pelas regras do domínio e vai montando as camadas de cima. Combina com a escola clássica de testes (aula 5.2) e produz poucos mocks.
- **De fora para dentro (Londres, "outside-in"):** começa por um teste de aceitação do caso de uso (por exemplo, a requisição HTTP), e vai descendo, usando mocks para as colaborações ainda não implementadas. Ajuda a descobrir as interfaces necessárias, mas gera mais testes acoplados à implementação.

Na prática, muitas pessoas combinam: um teste de aceitação de fora para guiar o objetivo, e TDD clássico para o domínio.

## Onde rende e onde não rende

TDD rende mais em regras de negócio complexas e na **correção de bugs**: comece sempre com um teste que reproduz o bug; ele falha, você corrige, ele passa, e o bug nunca volta sem ser detectado. Rende menos em código exploratório (quando você ainda não sabe o que quer) e em código de pura integração. Não precisa ser religioso: o importante é ter testes bons, escritos antes ou logo depois.

Para código exploratório, uma prática comum é o **spike**: escreva um protótipo descartável para aprender (como a API externa responde, qual biblioteca funciona), jogue fora e reescreva com testes quando souber o que quer.

**TDD deixa o desenvolvimento mais lento?** No início de uma funcionalidade, um pouco. Mas o tempo gasto depurando e corrigindo regressões cai bastante, e os testes já estão prontos no fim, em vez de virarem "dívida" que nunca é paga. O ganho é maior quanto mais tempo o código vive e quanto mais complexa é a regra.

**Exercício:** implemente com TDD estrito a regra de cálculo de encargos de uma dívida (juros diários, multa com teto, desconto por pagamento antecipado, isenção para valores abaixo de 10 euros), fazendo um commit a cada ciclo verde. Depois revise o histórico e veja como o design surgiu.

- [ ] Sei executar o ciclo vermelho-verde-refatorar
- [ ] Começo toda correção de bug com um teste que reproduz o problema
- [ ] Sei quando TDD rende mais e quando rende menos
- [ ] Sei a diferença entre TDD de dentro para fora e de fora para dentro
- [ ] Não pulo o passo de refatorar

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-28 — Fees and interest, test first](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-28-fees-and-interest-test-first.md)

---

[← 5.9 Outros tipos de teste](09-outros-tipos-de-teste.md) · [← Índice](README.md) · [5.11 Testando APIs, clientes HTTP e mensageria →](11-testando-apis-clientes-http-e-mensageria.md)

# 5.1 Para que servem os testes

Testes automatizados não existem para "ter testes" nem para bater uma meta de cobertura. Eles existem para que o time consiga **mudar o código com confiança e rapidez**. Um sistema sem bons testes congela: cada mudança vira um risco, as pessoas evitam mexer no código, e os bugs aparecem em produção. Com essa finalidade em mente, fica mais fácil julgar se um teste é bom.

## As quatro qualidades de um bom teste

Um bom conjunto de testes tem quatro qualidades (a classificação é de Vladimir Khorikov, no livro *Unit Testing: Principles, Practices, and Patterns*):

1. **Protege contra regressões:** detecta quando algo que funcionava deixa de funcionar. Quanto mais código real (e mais importante) o teste exercita, mais ele protege.
2. **Resiste a refatorações:** não quebra quando você muda a estrutura do código sem mudar o comportamento. Testes que quebram a cada refatoração geram **falsos alarmes** e fazem o time parar de confiar neles; depois de alguns, as pessoas passam a "consertar o teste" sem pensar, e ele deixa de proteger qualquer coisa.
3. **Dá feedback rápido:** quanto mais rápido roda, mais vezes é rodado. Uma suíte de 40 minutos é rodada uma vez por dia; uma de 2 minutos, a cada mudança.
4. **É fácil de manter:** fácil de ler, de entender o que falhou e de atualizar.

Nenhum teste maximiza as quatro ao mesmo tempo. Um teste ponta a ponta protege muito contra regressões e resiste a refatorações, mas é lento e difícil de manter; um teste unitário com muitos mocks é rápido, mas quebra a cada refatoração. A estratégia é **equilibrar os tipos** de teste (aula 5.2).

A segunda qualidade é a mais subestimada. A causa principal de testes frágeis é testar **como** o código faz (quais métodos internos chama, em que ordem) em vez de **o que** ele produz (aula 5.3 e 5.4).

## Falsos positivos e falsos negativos

- **Falso negativo:** o teste passa, mas existe um bug. Acontece quando o teste não verifica o comportamento que quebrou. Ataca a proteção contra regressões.
- **Falso positivo (falso alarme):** o teste falha, mas o comportamento está correto; só a implementação mudou. Ataca a confiança na suíte.

Os dois são caros. Um time que convive com testes intermitentes (*flaky*: falham às vezes sem motivo) aprende a ignorar falhas, e então os falsos negativos passam despercebidos também.

## Cobertura de código

**Cobertura** mede apenas quais linhas (ou ramos) foram executadas pelos testes, não se o comportamento foi verificado. Um teste sem nenhuma asserção pode dar 100% de cobertura:

```java
@Test
void cobre_tudo_e_nao_testa_nada() {
    calculadora.calcularJuros(umaDivida());   // nenhuma asserção: cobertura alta, valor zero
}
```

Use a cobertura para encontrar código **não testado**, especialmente em regras de negócio, nunca como meta. Metas de cobertura ("80% ou o build falha") geram exatamente esse tipo de teste, além de testes para getters e código trivial. Cobertura **baixa** é um sinal claro de problema; cobertura **alta** não prova nada. Para medir a qualidade real dos testes, use mutation testing (aula 5.7).

**E o quality gate do SonarQube, que exige cobertura no código novo?** Ele é útil como lembrete de que código novo precisa de testes, e é por isso que este projeto o usa. Mas o critério de qualidade continua sendo a revisão do teste no code review: o que ele verifica, e se quebraria com um bug real.

## O que testar primeiro

Com tempo limitado, priorize o código em que um bug custa mais caro e que muda com mais frequência: regras de negócio (cálculos de juros, alocação de pagamentos, transições de estado), consultas complexas, integrações críticas e correções de bugs (todo bug corrigido merece um teste que o reproduz, aula 5.10). Código trivial (getters, mapeamentos óbvios, configuração) raramente vale um teste próprio; ele é exercitado pelos testes de nível mais alto.

**Exercício:** escolha 10 testes do seu projeto e avalie cada um nas quatro qualidades (de 1 a 5). Identifique o pior e reescreva-o.

- [ ] Sei as quatro qualidades de um bom teste
- [ ] Sei por que a resistência a refatorações é tão importante
- [ ] Sei a diferença entre falso positivo e falso negativo
- [ ] Sei por que cobertura alta não significa código bem testado

---

[← Índice](README.md) · [5.2 Pirâmide e outras formas →](02-piramide-e-outras-formas.md)

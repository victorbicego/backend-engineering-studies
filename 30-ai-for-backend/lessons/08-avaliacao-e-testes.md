# 30.8 Avaliação e testes

Como as respostas variam e podem estar erradas de formas sutis, "testei com três exemplos e parecia bom" não é suficiente. Funcionalidades com IA precisam de **avaliação sistemática** (evals), que é o equivalente dos testes de regressão para esse tipo de código.

O processo:

1. **Monte um conjunto de avaliação:** de dezenas a centenas de exemplos reais (anonimizados) com a resposta esperada, rotulados por quem conhece o negócio (os operadores, no caso da classificação). Inclua casos difíceis, ambíguos, em alemão e em outros idiomas, e tentativas de manipulação.
2. **Defina métricas:** acurácia geral, e por classe, com **precisão** (das mensagens que o modelo chamou de contestação, quantas eram) e **recall** (das contestações reais, quantas ele achou), olhando a matriz de confusão para ver quais classes se misturam (errar uma contestação é mais grave que errar um "outro"); para RAG, se a resposta está correta, se usa só as fontes e se cita certo.
3. **Rode a avaliação a cada mudança** de instrução, de modelo, de parâmetros ou de chunking, e compare com a versão anterior. Uma mudança "pequena" na instrução pode piorar casos que funcionavam.
4. **Monitore em produção:** amostras revisadas por pessoas, taxa de correções feitas pelos operadores, e novos casos de erro voltando para o conjunto de avaliação.

Para respostas abertas (um resumo, uma resposta de RAG), onde não dá para comparar com igualdade, usa-se um **modelo como avaliador** (LLM-as-judge), com critérios explícitos ("a resposta usa apenas informações dos trechos?"), calibrado contra avaliações humanas numa amostra.

```java
// Testes unitários: o modelo fica atrás de uma interface própria (uma porta, tópico 20)
// e é substituído por um fake. Assim a lógica ao redor é testada sem custo e sem variação.
public interface ModeloDeClassificacao {
    Classificacao classificar(String mensagem);
}

@Test
void baixa_confianca_vai_para_revisao_humana() {
    ModeloDeClassificacao fake = mensagem -> new Classificacao(Intencao.JA_PAGO, 0.4, "incerto");
    var filas = new FilasEmMemoria();
    var triagem = new TriagemDeMensagens(fake, filas);

    triagem.processar(umaMensagem("Acho que já paguei, não tenho certeza"));

    assertThat(filas.revisaoHumana()).hasSize(1);
    assertThat(filas.prioritaria()).isEmpty();
}

@Test
void modelo_indisponivel_nao_perde_a_mensagem() {
    ModeloDeClassificacao fora = mensagem -> { throw new ModeloIndisponivelException(); };
    var filas = new FilasEmMemoria();

    new TriagemDeMensagens(fora, filas).processar(umaMensagem("Kann ich in Raten zahlen?"));

    assertThat(filas.geral()).hasSize(1);                     // fallback definido com o negócio
}

// Avaliação: roda contra o modelo real, separada da suíte rápida (custa tempo e dinheiro)
@Tag("avaliacao")
@Test
void classificador_mantem_a_qualidade_minima() {
    var casos = conjunto("avaliacao/respostas-devedores-v4.jsonl");   // 300 exemplos rotulados
    Map<Intencao, Double> recallPorClasse = casos.stream()
        .collect(Collectors.groupingBy(CasoAvaliacao::esperada,
                 Collectors.averagingDouble(c -> classificador.classificar(c.mensagem()).intencao() == c.esperada() ? 1 : 0)));

    assertThat(recallPorClasse.get(Intencao.CONTESTACAO)).isGreaterThanOrEqualTo(0.95);   // erro caro: exigência maior
    assertThat(recallPorClasse.values()).allSatisfy(taxa -> assertThat(taxa).isGreaterThanOrEqualTo(0.85));
}
```

O teste acima mede só o recall por classe (acerto entre os casos em que aquela classe era a esperada); para a precisão, agrupe também pela classe prevista.

Guarde os resultados de cada execução (versão da instrução, modelo, métricas por classe) para comparar ao longo do tempo. Existem ferramentas dedicadas a isso (por exemplo, os avaliadores do Spring AI, como o `RelevancyEvaluator` e o `FactCheckingEvaluator`, ou ferramentas externas como o promptfoo; confira o que a sua versão oferece), mas um teste JUnit marcado e um relatório simples já resolvem muito.

**Armadilhas da avaliação:**

- **Variância.** Com poucas dezenas de exemplos numa classe, um limiar como 0,95 oscila de uma execução para outra (um exemplo a mais ou a menos muda a taxa). Rode cada caso algumas vezes, olhe o intervalo de confiança em vez de um número só e aumente a classe crítica antes de transformá-la em critério que reprova o build.
- **Separação entre desenvolvimento e teste.** Se você ajusta a instrução olhando sempre o mesmo conjunto, acaba otimizando para ele (*overfitting*). Separe um conjunto de ajuste de um conjunto de teste que você só roda para validar, e não deixe os exemplos do prompt (few-shot) aparecerem no conjunto.
- **Vieses do modelo-avaliador.** Um LLM-as-judge tende a preferir respostas mais longas, a primeira posição numa comparação e textos parecidos com os que ele mesmo produz. Use critérios explícitos, embaralhe a ordem e confira uma amostra com pessoas.

**Por que não bastam alguns testes manuais?** Porque o comportamento é probabilístico e muda com qualquer ajuste na instrução, no modelo ou nos dados. Uma mudança que melhora três exemplos que você testou à mão pode piorar outros vinte que você não viu. Um conjunto de avaliação fixo, rodado a cada mudança, é o equivalente da suíte de testes de regressão (aula 5.1), com uma diferença: o resultado é uma taxa de acerto, e não aprovado ou reprovado.

**De onde vêm os exemplos?** De casos reais (anonimizados, aula 13.10), incluindo os difíceis e os que deram errado em produção. Cada erro encontrado em produção vira um exemplo novo no conjunto, como um bug vira um teste (aula 5.10).

**Exercício:** monte o conjunto de avaliação do classificador com pelo menos 100 exemplos fictícios (inclusive 10 tentativas de manipulação), rode-o, mude a instrução de três formas diferentes e registre o efeito de cada mudança nas métricas por classe. Troque também o modelo por um menor e compare qualidade e custo.

- [ ] Tenho um conjunto de avaliação rotulado para cada funcionalidade com IA
- [ ] Rodo a avaliação a cada mudança de instrução ou de modelo
- [ ] Separo testes unitários com fakes das avaliações com o modelo real
- [ ] Transformo erros de produção em novos exemplos do conjunto de avaliação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-06 — Evaluation set in CI](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-06-evaluation-set-in-ci.md)

---

[← 30.7 RAG: respostas a partir dos seus documentos](07-rag-respostas-a-partir-dos-seus-documentos.md) · [← Índice](README.md) · [30.9 Custo, latência e operação em produção →](09-custo-latencia-e-operacao-em-producao.md)

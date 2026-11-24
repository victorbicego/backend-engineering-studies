# 30.7 RAG: respostas a partir dos seus documentos

O modelo não conhece os documentos da sua empresa: políticas de cada credor, regras de cobrança, manuais internos. Colocar tudo no contexto a cada pergunta é caro e, com muitos documentos, impossível. O **RAG** (retrieval-augmented generation) resolve assim:

1. **Indexação** (antes): os documentos são divididos em trechos (**chunking**); cada trecho vira um **embedding** (um vetor de números que representa o significado do texto), guardado num banco vetorial junto com metadados (credor, fonte, data).
2. **Recuperação** (a cada pergunta): a pergunta também vira um embedding, e o banco devolve os trechos mais parecidos em significado (busca por similaridade), filtrados pelos metadados.
3. **Geração:** os trechos recuperados entram no contexto, com a instrução de responder **apenas com base neles** e de **citar a fonte**.

O **pgvector**, extensão do PostgreSQL (tópico 13), resolve o banco vetorial sem um sistema novo para a maioria dos casos.

```java
// 1. Indexação: dividir em trechos, com metadados para filtrar e citar
void indexarPolitica(String texto, String credorId, String fonte) {
    var documento = new Document(texto, Map.of("credor", credorId, "fonte", fonte));
    // simples: corta por tokens; em produção, prefira cortar por seção ou parágrafo
    List<Document> trechos = new TokenTextSplitter().apply(List.of(documento));
    vectorStore.add(trechos);                                   // gera os embeddings e grava no pgvector
}

// 2 e 3. Recuperação e geração, limitadas às políticas do credor da dívida
String responder(String pergunta, String credorId) {
    var filtro = new FilterExpressionBuilder().eq("credor", credorId).build();   // sem concatenar strings
    return chat.prompt()
        .system("""
            Responda apenas com base nos trechos de política fornecidos.
            Se a resposta não estiver neles, diga que não encontrou e sugira consultar o supervisor.
            Cite a fonte de cada afirmação.""")
        .advisors(QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(SearchRequest.builder()
                .topK(4)
                .filterExpression(filtro)                           // credorId vem do sistema, nunca do usuário
                .build())
            .build())
        .user(pergunta)
        .call()
        .content();
}
```

O que determina a qualidade de um RAG (a ordem varia de sistema para sistema; meça onde o seu erra):

- **Qualidade e atualidade dos documentos:** documentos desatualizados ou contraditórios geram respostas erradas com citação.
- **Chunking:** trechos pequenos demais perdem contexto; grandes demais diluem a relevância. Respeitar a estrutura (seções, parágrafos) costuma funcionar melhor que cortar por tamanho fixo.
- **Recuperação:** combinar busca vetorial com busca por palavras-chave (busca híbrida) e reordenar os resultados (reranking) melhora muito para termos exatos, como nomes de credores e números de contrato.
- **Filtros de metadados** e **controle de acesso:** o operador só pode receber trechos de documentos que tem permissão de ver. O filtro precisa vir do sistema, não da pergunta. Isolamento e índices vetoriais fazem parte do OWASP Top 10 for LLM Applications (edição 2025, item *Vector and Embedding Weaknesses*, aula 30.10).
- **Reindexação** quando os documentos mudam (eventos ou CDC, tópico 13), e remoção de versões antigas.

**pgvector na prática.** Alguns detalhes decidem qualidade e latência:

- **Índice:** HNSW (melhor recall e latência, mais memória e build mais lento) ou IVFFlat (mais leve, exige dados já carregados para treinar). Sem índice, a busca é exata e lenta em volumes grandes.
- **Métrica de distância:** use a que o modelo de embeddings recomenda (em geral cosseno) e crie o índice com o mesmo operador da consulta, senão ele não é usado.
- **Dimensão:** segundo a documentação do pgvector, colunas `vector` guardam até 16.000 dimensões, mas HNSW e IVFFlat indexam até 2.000; `halfvec` indexa até 4.000.
- **Filtro + índice aproximado:** com um filtro seletivo (`credor == X`), o índice pode devolver menos de `topK` resultados, porque filtra depois de buscar. O pgvector a partir da 0.8 tem *iterative scans* para isso; ou use um índice/partição por credor quando o filtro for fixo.
- **Modelo de embeddings:** trocar de modelo muda o espaço vetorial e exige reindexar tudo. Guarde no metadado qual modelo (e versão) gerou cada vetor.

**Por que o RAG às vezes responde errado mesmo com os documentos certos?** As causas mais comuns estão na recuperação, não no modelo: pedaços (*chunks*) cortados no meio de uma regra, busca que traz trechos parecidos mas não relevantes, ou documentos desatualizados misturados com os atuais. Avalie a recuperação separadamente da resposta (os trechos certos foram encontrados?), e combine busca vetorial com busca por palavras-chave quando os termos exatos importam (números de cláusulas, nomes de produtos).

**E a autorização?** O RAG não pode devolver trechos de documentos que o usuário não teria permissão de ler. Filtre por permissão **na busca**, antes de enviar ao modelo; pedir ao modelo para "não mostrar" o que não deveria não é proteção.

**Exercício:** monte um RAG no projeto integrador com pgvector e políticas fictícias de três credores. Escreva 20 perguntas com a resposta e a fonte esperadas, e meça quantas o sistema acerta e cita corretamente. Depois mude o tamanho dos trechos e o `topK` e compare.

- [ ] Sei explicar indexação, recuperação e geração
- [ ] Sei usar pgvector com filtros de metadados e controle de acesso
- [ ] Conheço as escolhas do pgvector que afetam qualidade e latência (índice, métrica, dimensão, filtro com índice aproximado, modelo de embeddings)
- [ ] Sei os fatores que mais afetam a qualidade de um RAG
- [ ] Avalio a recuperação separadamente da resposta
- [ ] Aplico a autorização na busca, antes do modelo

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-05 — RAG over creditor policies with pgvector](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-05-rag-over-creditor-policies-with-pgvector.md)

**Versões verificadas em nov/2026:** Spring AI 2.1.0, PostgreSQL 18/19, pgvector 0.8.x (iterative scans desde a 0.8.0).

---

[← 30.6 Tool calling e agentes no backend](06-tool-calling-e-agentes-no-backend.md) · [← Índice](README.md) · [30.8 Avaliação e testes →](08-avaliacao-e-testes.md)

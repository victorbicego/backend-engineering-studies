# 30.13 Projeto: assistente para operadores de cobrança

O projeto integra todas as aulas num módulo do projeto integrador. Ele é também um ótimo exemplo para o seu portfólio e para as histórias de entrevista (tópico 28): mostra que você sabe usar IA com critérios de engenharia, não só fazer uma demonstração.

**Funcionalidades:**

1. **Classificação de mensagens recebidas** (aula 30.5): assíncrona, por fila; prioriza a fila dos operadores; baixa confiança vai para revisão.
2. **Resumo do histórico do devedor** para o operador antes de uma ligação (aula 30.11, encadeamento com uma etapa de verificação): dados pseudonimizados, com links para os registros originais.
3. **Perguntas sobre políticas dos credores** com RAG (aula 30.7), com citação das fontes e filtro pelo credor da dívida.
4. **Sugestão de proposta de acordo** com tool calling (aula 30.6): o modelo consulta e simula; o operador revisa e confirma.

**Requisitos de engenharia:**

```text
Qualidade:      conjunto de avaliação por funcionalidade, rodando no CI (job separado); métricas por classe
Segurança:      autorização nas ferramentas; confirmação humana; testes de prompt injection
Privacidade:    pseudonimização antes de cada chamada; logs sem dados pessoais; ficha para o jurídico
Resiliência:    timeouts, retry, circuit breaker, fallback para cada funcionalidade
Observabilidade: latência, erros, tokens e custo por funcionalidade num painel do Grafana
Custo:          orçamento mensal com alerta; modelo escolhido pela avaliação (o menor que atende)
Arquitetura:    um ADR (tópico 24) para cada decisão importante: fornecedor, modelo, RAG, onde ficam os dados
```

**Entregáveis:** o código com testes; os conjuntos de avaliação e os resultados; os ADRs; o painel de custo e qualidade; e um artigo técnico (tópico 26) contando as decisões e o que você aprendeu, especialmente o que não funcionou na primeira tentativa.

**Por que implementar em etapas?** Porque cada funcionalidade tem riscos diferentes, e medir uma de cada vez mostra o que realmente funciona. Comece pelas de menor risco, e só avance para as que sugerem ações depois de ter avaliação, métricas e feedback dos operadores funcionando. A ordem da lista acima (e dos tickets do tópico) segue esse princípio: a **classificação** vem primeiro porque é a mais fácil de avaliar (cada mensagem tem uma resposta certa, e um erro só muda a prioridade na fila) e cria a base de avaliação e de métricas que as outras reutilizam; o **resumo**, que o operador lê e confere, vem logo depois; e a **sugestão de acordo**, que propõe uma ação, fica por último. Em todas, o operador continua sendo quem decide e quem responde pela decisão.

**Exercício:** implemente as quatro funcionalidades em etapas, uma por vez, cada uma com a sua avaliação antes de passar para a próxima. Ao final, faça uma apresentação de 15 minutos do projeto (aula 26.10) como se fosse para a liderança de engenharia da sua empresa.

- [ ] Construí uma funcionalidade com IA com avaliação, segurança, observabilidade e controle de custo
- [ ] Registrei as decisões em ADRs
- [ ] Consigo apresentar o projeto e as suas decisões em entrevistas
- [ ] Começo pela funcionalidade de menor risco e mantenho o operador como quem decide

---

[← 30.12 Escolher modelo, fornecedor e abordagem](12-escolher-modelo-fornecedor-e-abordagem.md) · [← Índice](README.md)

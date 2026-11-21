# 30. IA para engenheiros backend

O objetivo tem duas partes: usar assistentes e agentes de IA no trabalho de engenharia com método e qualidade (aulas 30.1 a 30.4), e construir funcionalidades com modelos de linguagem num backend Java de forma segura, mensurável e com custo controlado (aulas 30.5 a 30.13).

**Quando estudar:** a primeira parte pode começar já, junto com a Fase 1, aplicando nos estudos e no trabalho. A segunda parte depende dos tópicos de Spring, bancos, resiliência, observabilidade e segurança, por isso faz mais sentido depois da Fase 3.

**Um aviso importante:** esta é a área que mais muda. Modelos, preços, limites e APIs (inclusive o Spring AI) mudam em meses. Os conceitos das aulas são estáveis; os nomes de classes e de parâmetros, confirme sempre na documentação da versão que você estiver usando.

**Recursos:** documentação do Spring AI e do LangChain4j; guias de prompt engineering dos fornecedores de modelos (Anthropic, OpenAI, Google); OWASP Top 10 for LLM Applications; o livro *AI Engineering* (Chip Huyen).

**Entregável:** um módulo de IA no projeto integrador (aula 30.13), com avaliação automatizada, observabilidade de custo e as proteções de segurança, e um arquivo de instruções para assistentes de código no repositório de estudos.

## Mini-aulas

- [30.1 O que um engenheiro precisa saber sobre LLMs](01-o-que-um-engenheiro-precisa-saber-sobre-llms.md)
- [30.2 Escrever boas instruções](02-escrever-boas-instrucoes.md)
- [30.3 Configurar assistentes para o projeto](03-configurar-assistentes-para-o-projeto.md)
- [30.4 Trabalhar com agentes de código](04-trabalhar-com-agentes-de-codigo.md)
- [30.5 Chamando modelos a partir do Spring](05-chamando-modelos-a-partir-do-spring.md)
- [30.6 Tool calling e agentes no backend](06-tool-calling-e-agentes-no-backend.md)
- [30.7 RAG: respostas a partir dos seus documentos](07-rag-respostas-a-partir-dos-seus-documentos.md)
- [30.8 Avaliação e testes](08-avaliacao-e-testes.md)
- [30.9 Custo, latência e operação em produção](09-custo-latencia-e-operacao-em-producao.md)
- [30.10 Segurança, privacidade e regulação](10-seguranca-privacidade-e-regulacao.md)
- [30.11 Padrões de workflows e agentes](11-padroes-de-workflows-e-agentes.md)
- [30.12 Escolher modelo, fornecedor e abordagem](12-escolher-modelo-fornecedor-e-abordagem.md)
- [30.13 Projeto: assistente para operadores de cobrança](13-projeto-assistente-para-operadores-de-cobranca.md)

## Tickets do projeto neste tópico

| Depois da aula | Ticket |
|---|---|
| 30.3 | [P6-02 — Instruction file for coding assistants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-02-instruction-file-for-coding-assistants.md) |
| 30.5 | [P6-03 — Classify incoming debtor emails](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-03-classify-incoming-debtor-emails.md) |
| 30.6 | [P6-04 — Assistant for agents with tool calling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-04-assistant-for-agents-with-tool-calling.md) |
| 30.7 | [P6-05 — RAG over creditor policies with pgvector](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-05-rag-over-creditor-policies-with-pgvector.md) |
| 30.8 | [P6-06 — Evaluation set in CI](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-06-evaluation-set-in-ci.md) |
| 30.9 | [P6-07 — AI cost, latency and budgets per creditor](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-07-ai-cost-latency-and-budgets-per-creditor.md) |
| 30.10 | [P6-08 — Prompt-injection defences and PII redaction](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-08-prompt-injection-defences-and-pii-redaction.md) |
| 30.11 | [P6-09 — Routing and verified summaries](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-09-routing-and-verified-summaries.md) |
| 30.12 | [P6-10 — Model and provider decision](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-10-model-and-provider-decision.md) |

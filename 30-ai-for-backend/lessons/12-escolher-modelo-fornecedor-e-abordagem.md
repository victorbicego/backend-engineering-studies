# 30.12 Escolher modelo, fornecedor e abordagem

Antes de escolher um modelo, escolha a **abordagem**. Da mais simples à mais trabalhosa:

| Abordagem | Quando usar | Custo e esforço |
| --- | --- | --- |
| Não usar IA | Regras claras e estáveis: validação, cálculo, roteamento por campos conhecidos | O menor; previsível e auditável |
| Uma boa instrução, com exemplos | A maioria das tarefas de classificação, extração e redação | Baixo |
| RAG | A resposta depende de documentos da empresa que mudam | Médio: indexação, qualidade dos documentos |
| Ferramentas | A resposta depende de dados atuais ou de ações nos sistemas | Médio: segurança e autorização |
| Fine-tuning | Formato, estilo ou tarefa muito específica, em grande volume, quando instruções e exemplos não bastam | Alto: dados rotulados, treino, manutenção a cada modelo novo |
| Modelo clássico de machine learning | Classificação simples com muitos dados históricos rotulados | Treinar e manter, mas inferência barata e rápida |

Um erro comum é usar um LLM onde uma regra bastava ("se o campo status é PAGO, ...") ou fazer fine-tuning para dar conhecimento ao modelo (para conhecimento, RAG é quase sempre melhor; fine-tuning muda comportamento, não ensina fatos de forma confiável).

**Critérios para escolher modelo e fornecedor:**

- **Qualidade no seu conjunto de avaliação** (aula 30.8), não em rankings públicos genéricos.
- **Custo e latência** com o seu volume real (aula 30.9).
- **Residência e proteção de dados:** onde os dados são processados (regiões da União Europeia, como Frankfurt, nos grandes provedores de nuvem que oferecem modelos de vários fornecedores, como Amazon Bedrock, Azure e Google Vertex AI), contrato de processamento, garantia de não uso para treino, retenção dos dados pelo fornecedor (aula 30.10). Cuidado: a região do **endpoint** não garante a região do **processamento**. Vários provedores oferecem perfis de inferência entre regiões ou globais (que mandam a requisição para onde houver capacidade, inclusive fora da UE) para aumentar a disponibilidade; confira o perfil configurado e a cláusula de residência no contrato. Para quem precisa de soberania de dados, há também fornecedores europeus (como a Mistral) e modelos abertos rodando na própria infraestrutura (aula 30.1).
- **Recursos necessários:** saída estruturada, ferramentas, cache de prompt, processamento em lote, tamanho de contexto.
- **Ciclo de vida:** com que frequência o fornecedor descontinua versões, e com quanto aviso.
- **Modelos de pesos abertos** hospedados na própria infraestrutura (com Ollama em desenvolvimento, ou servidores de inferência como o vLLM em produção): controle total sobre os dados, mas é preciso operar GPUs, e a qualidade costuma ser menor que a dos maiores modelos comerciais. Fazem sentido para dados muito sensíveis ou volumes muito altos de tarefas simples.

Para não ficar preso a um fornecedor: use uma camada de abstração (o Spring AI, ou a sua própria porta, como no teste da aula 30.8); mantenha instruções e conjuntos de avaliação versionados; e rode a avaliação com dois fornecedores de vez em quando, para saber o custo real de uma troca. Instruções nem sempre se transferem bem entre modelos, por isso a avaliação é o que torna a troca segura.

**IA em entrevistas de system design.** Perguntas como "projete um assistente de atendimento com IA" ou "como você classificaria milhões de mensagens por dia?" estão ficando comuns. Use o método do tópico 23 e acrescente o que diferencia um sênior: a escolha da abordagem (por que não só regras, por que RAG e não fine-tuning), como medir a qualidade, os custos por volume, a latência, as proteções contra prompt injection e o tratamento de dados pessoais.

**Preciso de IA para isso?** É a primeira pergunta. Uma regra simples, uma expressão regular, uma busca no banco ou um modelo clássico de classificação costumam ser mais baratos, rápidos, previsíveis e fáceis de explicar a um auditor. Use um LLM quando a tarefa envolver linguagem natural variada ou julgamento difícil de codificar, e quando um erro ocasional for aceitável e tratável.

**E a dependência do fornecedor?** Isole a chamada atrás de uma interface (aula 20.4), mantenha as instruções e o conjunto de avaliação no seu repositório, e você consegue trocar de modelo medindo o efeito, em vez de depender de um fornecedor específico.

**Exercício:** para três funcionalidades possíveis no seu trabalho, escolha a abordagem da tabela e justifique em um parágrafo cada. Para uma delas, compare dois modelos (um maior e um menor, ou um comercial e um de pesos abertos via Ollama) no seu conjunto de avaliação, e escreva um ADR com a escolha, considerando qualidade, custo, latência e proteção de dados.

- [ ] Escolho a abordagem antes do modelo, inclusive "não usar IA"
- [ ] Sei os critérios para escolher modelo e fornecedor, incluindo residência de dados
- [ ] Sei responder a perguntas de system design que envolvem IA
- [ ] Pergunto primeiro se a tarefa precisa mesmo de um LLM

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-10 — Model and provider decision](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-10-model-and-provider-decision.md)

---

[← 30.11 Padrões de workflows e agentes](11-padroes-de-workflows-e-agentes.md) · [← Índice](README.md) · [30.13 Projeto: assistente para operadores de cobrança →](13-projeto-assistente-para-operadores-de-cobranca.md)

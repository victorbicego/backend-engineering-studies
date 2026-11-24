# 30.1 O que um engenheiro precisa saber sobre LLMs

Você não precisa saber treinar modelos, mas precisa entender o comportamento deles para usá-los bem e prever onde falham.

- **Tokens:** os modelos processam texto em pedaços (tokens), aproximadamente 3 a 4 caracteres em inglês, e um pouco mais por palavra em português e alemão. O custo e os limites são medidos em tokens, de entrada e de saída (a saída costuma custar várias vezes mais).
- **Janela de contexto:** o máximo de tokens que o modelo considera de uma vez (instruções, histórico, documentos e resposta). Tudo o que não está no contexto, o modelo não sabe. Ele **não tem memória** entre chamadas: o "histórico de conversa" é a aplicação reenviando as mensagens anteriores.
- **Geração probabilística:** o modelo escolhe o próximo token por probabilidade. Onde a API expõe, a **temperatura** controla a aleatoriedade: baixa para tarefas que precisam de consistência (classificar, extrair dados), mais alta para tarefas criativas. Mesmo com temperatura baixa, as respostas podem variar. **Nem todo modelo aceita o parâmetro:** segundo a documentação da Anthropic, `temperature`, `top_p` e `top_k` foram removidos na API version 2026-10-21 (enviar qualquer um devolve HTTP 400), e muitos modelos de raciocínio fixam ou rejeitam esses valores. Nesses casos, a consistência vem de instrução precisa, exemplos, saída estruturada e avaliação (aulas 30.2 e 30.8).
- **Modelos de raciocínio:** vários modelos atuais "pensam" antes de responder, com um esforço de raciocínio configurável (ver a documentação do fornecedor). Isso melhora tarefas difíceis, mas os tokens de raciocínio costumam ser **cobrados como saída** e somam latência. Para classificar ou extrair, o menor esforço (ou um modelo sem raciocínio) costuma bastar; ligue o raciocínio só onde a avaliação mostrar ganho (aula 30.9).
- **Alucinação:** o modelo gera textos plausíveis, inclusive fatos, métodos de API e números que não existem, com total confiança. Toda arquitetura com IA precisa assumir que isso vai acontecer.
- **Conhecimento com data de corte:** o modelo não conhece o que aconteceu depois do treinamento, nem os dados da sua empresa. Para isso existem RAG (aula 30.7) e ferramentas (aula 30.6).
- **Tamanhos de modelo:** modelos maiores raciocinam melhor e custam mais e são mais lentos; modelos menores são rápidos e baratos e resolvem bem tarefas simples (classificação, extração). Escolher o menor modelo que atende é uma decisão de engenharia (aula 30.9).

```text
O que a aplicação realmente envia ao modelo a cada chamada:
  [instruções do sistema]   "Você classifica respostas de devedores. Responda só com JSON..."
  [contexto]                documentos recuperados, dados do devedor, histórico relevante
  [histórico]               mensagens anteriores da conversa (se houver)
  [mensagem atual]          "Recebi a carta, mas já paguei semana passada"
E recebe de volta: tokens gerados, um por vez (que podem chegar em streaming).
```

**Por que temperatura 0 (nos modelos que a aceitam) não garante a mesma resposta?** Porque, além da amostragem, há fontes de variação na própria execução (cálculos em paralelo no hardware, lotes de requisições processados juntos, atualizações do modelo pelo fornecedor). Projete o sistema para tolerar variação: validar a saída, medir a qualidade num conjunto de exemplos (aula 30.8) e nunca depender de uma resposta exatamente igual.

**Uma janela de contexto maior resolve tudo?** Não. Mais contexto custa mais (você paga por cada token enviado em cada chamada), aumenta a latência, e a qualidade cai quando a informação relevante está perdida no meio de muito texto irrelevante. Enviar o contexto certo e enxuto costuma dar resultados melhores que enviar tudo.

**Exercício:** com um modelo que exponha a temperatura (por exemplo, um modelo local com o Ollama), envie a mesma pergunta 10 vezes com temperatura 0 e 10 vezes com temperatura 1, e compare a variação. Com um modelo que não a aceite, registre o erro ou o aviso do fornecedor e meça a variação das 10 respostas com a instrução padrão. Depois pergunte sobre uma API Java que não existe e observe a resposta. Calcule o custo de 1.000 chamadas com o tamanho médio das suas mensagens, pelos preços publicados.

- [ ] Sei o que são tokens, janela de contexto e temperatura, e que nem todo modelo aceita temperatura
- [ ] Sei que modelos de raciocínio mudam custo (tokens de raciocínio), latência e parâmetros
- [ ] Entendo por que o modelo não tem memória entre chamadas
- [ ] Assumo alucinação como comportamento esperado ao projetar
- [ ] Sei por que mais contexto não significa resultados melhores

**Versões verificadas em nov/2026:** API da Anthropic version 2026-10-21 (sem `temperature`, `top_p` e `top_k`); preços, modelos e parâmetros mudam em meses, confirme na documentação do fornecedor.

---

[← Índice](README.md) · [30.2 Escrever boas instruções →](02-escrever-boas-instrucoes.md)

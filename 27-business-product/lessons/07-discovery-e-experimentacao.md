# 27.7 Discovery e experimentação

Nem toda ideia funciona, e descobrir isso cedo é muito mais barato do que depois de meses de desenvolvimento. Práticas de produto que um engenheiro sênior deve conhecer e apoiar:

- **MVP (produto mínimo viável):** a menor versão que testa a **hipótese principal**. Se a hipótese é "devedores pagam mais se receberem um link de pagamento no SMS", o MVP pode ser um link para uma página simples, para 5% dos devedores, sem toda a integração final.
- **Testes A/B:** duas versões para grupos **aleatórios**, comparando uma métrica definida antes. Exigem uma amostra grande o suficiente para que a diferença não seja acaso (calculadoras de tamanho de amostra ajudam) e cuidado para não "espiar" o resultado e parar o teste cedo.
- **Feature flags** para liberar para um grupo, medir, e só depois liberar para todos (tópico 18).
- **Decisões baseadas em dados**, não na opinião de quem tem o cargo mais alto (às vezes chamada de "HiPPO", a opinião da pessoa mais bem paga da sala).

```text
Cartão de hipótese:
  Acreditamos que:   enviar um link de pagamento direto no primeiro SMS de cobrança
  Para:              devedores com dívidas abaixo de 200 euros
  Vai resultar em:   aumento na taxa de pagamento em até 7 dias
  Saberemos que deu certo quando:  a taxa subir de 20% (base atual) para pelo menos 23% (+3 pontos
                     percentuais), com significância estatística, num teste A/B de 4 semanas
                     (cerca de 2.950 devedores por grupo; ver o cálculo abaixo)
  Riscos:            reclamações de phishing (medir); conformidade das mensagens (validar com jurídico)
```

**Como chegar no tamanho da amostra?** Ele depende de quatro números: a taxa-base (20%), o menor efeito que vale detectar (+3 p.p., ou seja, 23%), o nível de significância (α = 5%) e o poder do teste (80%, a chance de detectar o efeito se ele existir). Com a fórmula padrão para comparar duas proporções, ou uma calculadora de tamanho de amostra, o resultado é de cerca de **2.900 a 3.000 devedores por grupo** (A e B). Detectar um efeito menor exige muito mais gente, e metade do efeito exige cerca de 4 vezes a amostra. Se a sua carteira nova tem 1.500 devedores por mês, o teste de 4 semanas do cartão não responde nada: ajuste a hipótese, a duração ou o efeito mínimo.

Armadilhas comuns de testes A/B:

- **Sample ratio mismatch (SRM):** se você planejou 50% / 50% e saíram 52% / 48%, a atribuição aos grupos tem um bug (um filtro, um erro numa das versões) e o resultado não é confiável; confira a proporção antes de olhar a métrica.
- **Efeito de novidade:** o ganho dos primeiros dias pode sumir quando a novidade passa; testes de duração muito curta enganam.
- **Métricas de proteção (*guardrails*):** acompanhe reclamações e contestações junto com a taxa de pagamento (aula 27.2); um teste que "vence" gerando reclamações não venceu.

**E quando a amostra é pequena?** Em B2B e cobrança isso é comum (poucos credores, poucos casos por carteira). Alternativas: comparar **antes e depois** com série temporal e controle da sazonalidade (mais fraco), testes **sequenciais** (que permitem decidir mais cedo com rigor estatístico), testar em **todos os casos de poucos credores** e comparar com outros, e **pesquisa qualitativa** (conversar com devedores e com o atendimento). Muitas vezes, 5 conversas respondem mais que um teste inconclusivo.

**Discovery vem antes do teste.** Marty Cagan resume os riscos de um produto em quatro: **valor** (alguém vai querer?), **usabilidade** (conseguem usar?), **viabilidade para o negócio** (funciona para a empresa e para a lei?) e **factibilidade** (conseguimos construir?). Você, como engenheiro, é a principal voz sobre a factibilidade, e deve participar do discovery para dizer cedo "isso é fácil", "isso é impossível com os dados que temos" ou "isso dá para simular à mão antes de programar". Técnicas baratas: entrevistas com usuários e credores, protótipos clicáveis e o *wizard of Oz* (o usuário vê um sistema, mas uma pessoa executa o processo por trás). E "MVP" não significa produto ruim: significa o **menor experimento** que responde à pergunta, com qualidade suficiente para a resposta ser confiável.

Engenheiros seniores contribuem sugerindo **formas mais baratas** de testar uma hipótese ("dá para testar isso com um link e uma feature flag em uma semana, em vez de três meses"), garantindo que a **instrumentação** para medir exista desde o primeiro dia, e lembrando dos riscos técnicos e regulatórios.

**Por que não "espiar" o teste A/B?** Porque, olhando o resultado todos os dias e parando assim que a diferença parece significativa, a chance de encontrar uma diferença que é só acaso aumenta muito. Defina antes a duração e o tamanho da amostra, e decida só no fim. Ferramentas de experimentação com métodos sequenciais permitem acompanhar com segurança; olhar um gráfico e decidir na hora, não.

**Experimentos em cobrança têm cuidados próprios:** tratar devedores de forma diferente pode ter implicações jurídicas e de reputação. Valide o desenho com o jurídico, e nunca use um grupo de controle que receba um tratamento pior do que o permitido ou do que o cliente contratou.

**Exercício:** escreva o cartão de hipótese e o desenho do experimento (grupos, métrica, tamanho de amostra, duração) para uma ideia de produto do seu domínio, e a versão mínima que permitiria testá-la em até duas semanas.

- [ ] Sei desenhar um MVP para testar uma hipótese
- [ ] Sei os cuidados básicos de um teste A/B
- [ ] Sei calcular (ou estimar com uma calculadora) o tamanho de amostra e reconheço quando a amostra é pequena demais
- [ ] Conheço as armadilhas de A/B (SRM, efeito de novidade, guardrails) e as alternativas quando N é pequeno
- [ ] Conheço os quatro riscos de produto (valor, usabilidade, viabilidade, factibilidade)
- [ ] Garanto a instrumentação para medir resultados
- [ ] Sei os cuidados jurídicos e éticos de experimentos com devedores

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-07 — Experiment: payment link in the first SMS](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-07-experiment-payment-link-in-the-first-sms.md)

---

[← 27.6 Construir ou comprar](06-construir-ou-comprar.md) · [← Índice](README.md) · [27.8 FinOps básico →](08-finops-basico.md)

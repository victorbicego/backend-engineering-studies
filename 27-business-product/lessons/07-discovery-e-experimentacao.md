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
  Saberemos que deu certo quando:  a taxa subir pelo menos 3 pontos percentuais,
                     com significância estatística, num teste A/B de 4 semanas
  Riscos:            reclamações de phishing (medir); conformidade das mensagens (validar com jurídico)
```

Engenheiros seniores contribuem sugerindo **formas mais baratas** de testar uma hipótese ("dá para testar isso com um link e uma feature flag em uma semana, em vez de três meses"), garantindo que a **instrumentação** para medir exista desde o primeiro dia, e lembrando dos riscos técnicos e regulatórios.

**Por que não "espiar" o teste A/B?** Porque, olhando o resultado todos os dias e parando assim que a diferença parece significativa, a chance de encontrar uma diferença que é só acaso aumenta muito. Defina antes a duração e o tamanho da amostra, e decida só no fim. Ferramentas de experimentação com métodos sequenciais permitem acompanhar com segurança; olhar um gráfico e decidir na hora, não.

**Experimentos em cobrança têm cuidados próprios:** tratar devedores de forma diferente pode ter implicações jurídicas e de reputação. Valide o desenho com o jurídico, e nunca use um grupo de controle que receba um tratamento pior do que o permitido ou do que o cliente contratou.

**Exercício:** escreva o cartão de hipótese e o desenho do experimento (grupos, métrica, tamanho de amostra, duração) para uma ideia de produto do seu domínio, e a versão mínima que permitiria testá-la em até duas semanas.

- [ ] Sei desenhar um MVP para testar uma hipótese
- [ ] Sei os cuidados básicos de um teste A/B
- [ ] Garanto a instrumentação para medir resultados
- [ ] Sei os cuidados jurídicos e éticos de experimentos com devedores

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-07 — Experiment: payment link in the first SMS](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-07-experiment-payment-link-in-the-first-sms.md)

---

[← 27.6 Construir ou comprar](06-construir-ou-comprar.md) · [← Índice](README.md) · [27.8 FinOps básico →](08-finops-basico.md)

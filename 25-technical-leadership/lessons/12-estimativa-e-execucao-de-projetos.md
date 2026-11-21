# 25.12 Estimativa e execução de projetos

Como tech lead, você responde não só por **como** construir, mas por **quando** fica pronto e pelo que fazer quando o plano muda. Projetos de software atrasam por motivos previsíveis: escopo mal entendido, dependências de outros times descobertas tarde, trabalho "invisível" (migração de dados, testes, deploy, documentação) esquecido na estimativa, e riscos que todo mundo via e ninguém tratou.

**Estimar com honestidade sobre a incerteza:**

- **Quebre o trabalho** em partes pequenas o suficiente para estimar (dias, não meses). O que não dá para quebrar ainda é um sinal de que falta entendimento: faça uma investigação curta (um spike, com prazo fixo) antes de estimar.
- **Estime em faixas, não em pontos:** "entre 4 e 7 semanas, mais provável 5" comunica a incerteza; "5 semanas" vira um compromisso que ninguém fez de verdade.
- **Inclua o trabalho invisível:** testes, revisão, migração de dados, observabilidade, documentação, deploy gradual, coordenação com outros times, férias e plantão.
- **Use dados históricos** quando existirem: quanto tempo levaram iniciativas parecidas, e quanto as estimativas anteriores erraram.
- **Reestime à medida que aprende:** a incerteza diminui conforme o trabalho avança; comunique a faixa atualizada.

**Executar com visibilidade:**

1. **Marcos com valor entregue** a cada uma ou duas semanas, e não uma única entrega no final (tópicos 18 e 22).
2. **Ataque o risco primeiro:** comece pela parte mais incerta (a integração com o parceiro, a migração de dados), não pela mais fácil. Descobrir um problema na semana 2 é muito melhor que na semana 9.
3. **Registro de riscos** vivo: cada risco com probabilidade, impacto, um responsável e o plano de mitigação.
4. **Dependências de outros times** combinadas por escrito, com datas, e acompanhadas.
5. **Status semanal** curto e honesto (tópico 26), com um indicador claro: no prazo, em risco ou atrasado.

**Quando o projeto atrasa** (e muitos atrasam), avise **cedo**, com opções, e não apenas com o problema. As alavancas são sempre as mesmas: reduzir escopo (a opção mais eficaz), mover a data, ou mudar a abordagem. Adicionar pessoas a um projeto atrasado costuma atrasá-lo ainda mais no curto prazo (a Lei de Brooks), por causa do tempo de integração e de coordenação.

**Por que reduzir escopo é a alavanca mais eficaz?** Porque é a única que não depende de trabalhar mais rápido. Quase todo projeto tem partes essenciais e partes "desejáveis"; entregar as essenciais na data e o resto depois costuma ser melhor para o negócio do que tudo atrasado. Para isso, é preciso saber desde o início qual é o núcleo mínimo que gera valor, e ordenar o trabalho para que ele fique pronto primeiro.

**E a pressão por uma data fixa antes de entender o trabalho?** Dê uma faixa larga e diga o que reduziria a incerteza ("com uma semana de investigação da integração, consigo uma estimativa bem mais precisa"). Uma data dada sem base vira compromisso, e o custo de quebrá-lo depois é muito maior que o desconforto de não dar uma data exata agora.

```text
Status semanal (projeto de migração de acordos) — EM RISCO
Previsão: entre 15/12 e 22/12 (antes: 08/12)
Motivo: o credor X usa um formato de contrato antigo que não estava no levantamento inicial;
        a conversão exige cerca de 1 semana a mais.
Opções:
  A) Manter 08/12 sem o credor X (que continua no legado até janeiro). Recomendado.
  B) Mover a data para 22/12 com todos os credores.
Preciso de: decisão entre A e B até quinta, com o product manager.
Riscos abertos: 2 (detalhes no registro de riscos: [link])
```

**Exercício:** para a próxima iniciativa do seu time, faça a quebra do trabalho, a estimativa em faixa (incluindo o trabalho invisível), o registro de riscos e o plano de marcos, atacando o maior risco primeiro. Compare, no final, a estimativa com o tempo real, e anote o que não foi previsto.

- [ ] Estimo em faixas, incluindo o trabalho invisível, e reestimo ao aprender
- [ ] Ataco os maiores riscos primeiro e mantenho um registro de riscos
- [ ] Comunico atrasos cedo, com opções e uma recomendação
- [ ] Sei identificar o núcleo mínimo de um projeto e ordená-lo primeiro

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-01 — Milestones, estimate and risk register for phase 6](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-01-milestones-estimate-and-risk-register-for-phase-6.md)

---

[← 25.11 Assistentes de IA no trabalho de engenharia](11-assistentes-de-ia-no-trabalho-de-engenharia.md) · [← Índice](README.md) · [25.13 Contratar e integrar pessoas →](13-contratar-e-integrar-pessoas.md)

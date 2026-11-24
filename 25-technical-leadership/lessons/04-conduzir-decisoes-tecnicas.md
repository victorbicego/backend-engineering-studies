# 25.4 Conduzir decisões técnicas

Muitos times passam semanas discutindo o mesmo assunto sem decidir, ou decidem sem que ninguém saiba exatamente o quê. Conduzir decisões é uma das habilidades mais valiosas de um sênior. Os passos:

1. **Deixe claro qual é a pergunta.** "Qual broker de mensagens usar para os eventos de pagamento?" é uma pergunta; "melhorar a arquitetura de eventos" não é.
2. **Liste as opções**, incluindo "não fazer nada".
3. **Defina os critérios** antes de avaliar as opções (custo, risco, prazo, atributos de qualidade, conhecimento do time). Critérios definidos depois tendem a justificar a opção preferida.
4. **Defina quem decide e até quando.**
5. **Registre a decisão e o motivo** (ADR, tópico 24) e comunique a todos os interessados.

Modelos como **RACI** ou **DACI** ajudam a explicitar papéis:

| Papel (DACI) | Quem é | No exemplo do broker |
| --- | --- | --- |
| Driver | Conduz o processo, junta as informações, organiza a discussão | Você |
| Approver | Toma a decisão final (uma pessoa) | O arquiteto da área |
| Contributors | Dão informações e opiniões | Times de pagamentos, faturamento e plataforma |
| Informed | São avisados da decisão | Toda a engenharia |

Qual modelo usar? Os três mais citados resolvem problemas diferentes:

| Modelo | Papéis | Quando usar |
|---|---|---|
| **RACI** | *Responsible* (executa), *Accountable* (responde pelo resultado), *Consulted*, *Informed* | dividir responsabilidades de **execução** de um projeto ou processo, mais do que de uma decisão |
| **DACI** | *Driver*, *Approver*, *Contributors*, *Informed* (a tabela acima) | decisões técnicas pontuais, com um responsável claro por decidir |
| **Advice process** | quem vai executar (ou é mais afetado) decide, depois de **pedir conselho** a quem tem experiência e a quem será afetado | times autônomos e decisões locais; funciona com confiança e com registro (ADR), e é a base da governança leve da aula 24.8 |

**E a decisão que nunca chega?** Toda decisão precisa de um prazo (*timebox*) combinado no início: "decidimos até sexta-feira, com a informação que tivermos". Se o prazo chegar e faltar informação essencial, o approver decide entre adiar com uma data nova e o que precisa ser descoberto até lá, ou escolher a opção mais reversível. Uma discussão sem prazo é uma decisão de não decidir, com o custo escondido de todo mundo esperando.

Jeff Bezos popularizou a distinção entre **decisões de mão dupla** (reversíveis, baratas de desfazer: decida rápido, com pouca cerimônia, e ajuste depois) e **de mão única** (irreversíveis ou muito caras de desfazer: invista mais tempo, mais análise e mais pessoas). Tratar toda decisão como de mão única deixa o time lento; tratar uma de mão única como de mão dupla é perigoso.

**Por que só um approver?** Porque decisões por consenso total, num grupo grande, tendem a não acontecer ou a ficar com a opção que ninguém rejeita fortemente, que raramente é a melhor. Muitas pessoas contribuem; uma decide, e assume a responsabilidade. Isso também facilita o "disagree and commit" (aula 25.3): fica claro quando a discussão terminou.

**E se a pessoa que decide escolher a opção que eu acho errada?** Registre a sua posição e os riscos no ADR (sem drama), apoie a execução, e combine o que faria a decisão ser revista. Se o risco se materializar, o registro mostra que ele foi considerado, e a revisão acontece com dados, não com "eu avisei".

**Exercício:** escolha uma discussão técnica que está parada no seu time. Escreva a pergunta, as opções, os critérios, o DACI e o prazo numa página, e conduza a decisão até o ADR.

- [ ] Sei estruturar uma decisão com pergunta, opções, critérios, responsável e prazo
- [ ] Sei diferenciar decisões reversíveis de irreversíveis
- [ ] Sei por que uma única pessoa decide, mesmo com muitos contribuindo
- [ ] Sei quando usar RACI, DACI ou advice process, e como colocar um prazo numa decisão

---

[← 25.3 Liderar sem autoridade](03-liderar-sem-autoridade.md) · [← Índice](README.md) · [25.5 Code review como ferramenta de ensino →](05-code-review-como-ferramenta-de-ensino.md)

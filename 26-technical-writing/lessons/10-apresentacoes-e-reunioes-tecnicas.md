# 26.10 Apresentações e reuniões técnicas

Quanto mais sênior você fica, mais as suas ideias precisam ser defendidas em voz alta: demos, revisões de design, reuniões de planejamento, apresentações para a liderança. Os mesmos princípios da escrita valem aqui (leitor, conclusão primeiro, números concretos), com alguns cuidados próprios.

**Apresentações.** Uma estrutura que funciona para quase tudo, de uma demo de 5 minutos a uma proposta de arquitetura de 30:

1. **A mensagem em uma frase**, logo no início: "proponho migrar os eventos de pagamento para o padrão Outbox, porque perdemos eventos em quedas e isso já gerou dois incidentes".
2. **Contexto e problema**, com números.
3. **A proposta ou o resultado**, com um diagrama simples (um por slide, pouco texto).
4. **Alternativas e riscos**, de forma honesta: aumenta a credibilidade.
5. **O pedido:** a decisão, o apoio ou o feedback que você precisa, e o próximo passo.

Regras práticas: uma ideia por slide; slides com pouco texto (você fala, o slide mostra); números grandes e legíveis; uma demo ao vivo só se tiver um plano B gravado; e **ensaie em voz alta** pelo menos duas vezes, cronometrando. Prepare as três perguntas mais difíceis que podem fazer, com as respostas.

**Conduzir uma reunião técnica** (uma revisão de design, uma discussão de incidente, uma decisão):

- **Objetivo e pauta enviados antes**, com o material para ler (de preferência um documento curto, tópico 24). Uma reunião sem objetivo claro raramente termina numa decisão. Uma alternativa a slides, para decisões importantes, é a **leitura silenciosa**: nos primeiros 10 a 20 minutos todos leem o documento (um texto narrativo de poucas páginas, o chamado *6-pager*), e só depois vem a discussão. Para uma RFC, a **pré-leitura** feita por cada revisor antes da reunião cumpre o mesmo papel.
- **Comece pelo objetivo** ("ao final, queremos decidir entre A e B") e controle o tempo.
- **Inclua todo mundo:** pergunte diretamente a quem ainda não falou ("Ana, como isso afeta o time de faturas?"). Pessoas mais quietas frequentemente têm a informação que falta.
- **Traga a discussão de volta** quando ela se desviar: "é um ponto importante; vamos anotá-lo e tratar separadamente".
- **Termine com decisões, responsáveis e prazos**, e envie um resumo por escrito no mesmo dia (aula 26.7).

**Participar bem** também é uma habilidade: chegue tendo lido o material; faça perguntas que esclarecem antes de discordar; seja breve; e, quando discordar, traga um motivo concreto e uma alternativa (tópico 25).

**E se fizerem uma pergunta que eu não sei responder?** Diga que não sabe, explique como descobriria, e combine quando vai responder ("não tenho esse número agora; levanto e mando no canal até amanhã"). Inventar uma resposta é muito pior: perde a credibilidade de tudo o que você disse antes. E perguntas difíceis costumam ser um sinal de interesse, não de rejeição.

```text
Roteiro de uma demo de sprint (5 minutos):
  0:00  O problema do usuário, em uma frase: "operadores levavam 4 minutos para achar o histórico do devedor"
  0:30  A solução, mostrada funcionando (gravada como plano B)
  3:00  O resultado em números: "agora leva 20 segundos; 30% dos operadores já usam"
  3:30  O que vem a seguir e o que precisamos de outros times
  4:00  Perguntas
```

Uma nota sobre a Alemanha: apresentações e reuniões costumam ser objetivas, preparadas e baseadas em dados; perguntas difíceis e críticas diretas fazem parte do processo e não são sinal de rejeição (tópico 25).

**Exercício:** prepare e faça uma apresentação de 10 minutos sobre algo que você implementou (pode ser do projeto integrador), na estrutura acima, para o seu time ou numa reunião interna. Grave o ensaio, assista, e anote três pontos para melhorar. Na próxima reunião de decisão que você conduzir, envie a pauta antes e o resumo depois.

- [ ] Estruturo apresentações com a mensagem principal no início e um pedido claro no fim
- [ ] Ensaio em voz alta e preparo as perguntas difíceis
- [ ] Conduzo reuniões com objetivo, pauta, decisões e resumo escrito (e conheço a alternativa da leitura silenciosa)
- [ ] Sei responder com honestidade a uma pergunta que não sei

---

[← 26.9 Escrita pública](09-escrita-publica.md) · [← Índice](README.md) · [26.11 Explicar para quem não é técnico, e falar em outro idioma →](11-explicar-para-quem-nao-e-tecnico-e-falar-em-outro-idioma.md)

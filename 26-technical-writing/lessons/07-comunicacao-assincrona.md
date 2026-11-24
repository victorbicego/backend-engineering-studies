# 26.7 Comunicação assíncrona

Mensagens que podem ser respondidas sem uma reunião economizam o tempo de todo mundo e funcionam entre fusos e agendas diferentes. Boas práticas:

- **Mensagem completa de uma vez:** contexto, pergunta e o que você já tentou. Nunca apenas "oi, tudo bem?" esperando resposta para então fazer a pergunta.
- **Pedido explícito e prazo:** "preciso da sua opinião entre a opção A e a B até quinta, para fechar o planejamento".
- **Links em vez de explicações longas:** para o ticket, o documento, o dashboard.
- **Decisões registradas por escrito:** depois de uma conversa ou reunião, um resumo curto no canal certo ("decidimos X, porque Y; próximos passos: Z, com A até sexta").
- **Status updates** regulares e no mesmo formato, para que a gestão e os outros times saibam o andamento sem precisar perguntar.

**Quando é melhor uma conversa síncrona?** Quando o assunto é delicado (um feedback difícil, um conflito), quando há muita incerteza e idas e vindas rápidas ajudam a explorar, ou quando a discussão escrita já passou de três rodadas sem convergir. Nesses casos, uma conversa curta resolve, e o resultado volta a ser registrado por escrito.

```text
Pergunta incompleta:  "Oi, alguém sabe do serviço de faturas?"

Pergunta completa:    "Estou investigando por que o endpoint GET /faturas/{id} retorna 500 para
                       faturas criadas antes de 2020 (exemplo: id 12345, trace: [link]).
                       O erro é um NullPointerException no mapeamento do campo 'moeda', que parece
                       vazio nos registros antigos. Alguém sabe se esses registros deveriam ter
                       moeda padrão EUR? Preciso decidir até amanhã se corrijo no código ou nos dados."

Status update semanal (um único formato, que reúne os campos da aula 25.12: semáforo, previsão, feito, próximo, riscos e decisões pedidas):
  Migração de acordos — semana 41 — EM RISCO   (semáforo: no prazo / em risco / atrasado)
  Previsão:   entre 15/12 e 22/12 (antes: 08/12)
  Feito:      consultas de acordos 100% no serviço novo; reconciliação sem divergências há 7 dias
  Próximo:    começar a migrar a criação de acordos (10% do tráfego na semana 42)
  Riscos:     o credor X usa um formato de contrato antigo; a conversão exige cerca de 1 semana a mais
              (reunião com eles na terça); detalhes no registro de riscos: [link]
  Preciso de: decisão até quinta, com o product manager: A) manter 08/12 sem o credor X (recomendado)
              ou B) mover para 22/12 com todos; e aprovação do time de plataforma para o novo tópico Kafka ([link])
```

No dia a dia, dois tipos de texto aparecem mais que qualquer documento, e vale tratá-los com o mesmo cuidado:

- **Descrição de pull request:** o *porquê* (o problema e o ticket), o *o quê* (a abordagem, em poucas linhas), como foi testado e o que o revisor deve olhar com atenção (um risco, uma decisão discutível). Um PR pequeno com uma boa descrição é revisado mais rápido e melhor.
- **Mensagem de commit:** uma primeira linha curta no imperativo que diz o que muda, uma linha em branco e um corpo que explica o *porquê*. O padrão **Conventional Commits** (`feat:`, `fix:`, `refactor:`, `docs:`, com `!` para mudança incompatível) ajuda a gerar changelogs e versões automaticamente, se o time o adotar.

```text
fix: impede cobrança duplicada em retry do cliente

O endpoint de pagamento não tinha idempotência: um timeout seguido de retry gerava duas cobranças
(2 incidentes no trimestre). Passa a exigir o header Idempotency-Key e grava a chave na mesma
transação do pagamento. Closes PAY-123.
```

**Combinados de equipe também fazem parte da escrita assíncrona:** o tempo de resposta esperado em cada canal (uma menção urgente em minutos; uma pergunta no canal do time em algumas horas; um e-mail em um dia útil), os horários de cada fuso (evite pedir resposta "para hoje" a quem já terminou o dia, e prefira prazos com data e fuso explícitos, como "quinta, 12h CET") e qual canal serve para quê (incidentes, decisões, conversa solta). Sem esses combinados, a ausência de resposta vira ansiedade.

**Exercício:** durante duas semanas, escreva todas as suas perguntas técnicas no formato completo, envie um status update semanal sobre o seu principal projeto e escreva as descrições de PR e as mensagens de commit no formato acima. Observe se o número de reuniões e de idas e voltas diminuiu.

- [ ] Escrevo mensagens completas com contexto, pedido e prazo
- [ ] Registro decisões por escrito
- [ ] Envio status updates curtos e regulares
- [ ] Escrevo descrições de PR e mensagens de commit que explicam o porquê
- [ ] Combino expectativas de resposta, fusos e canais com o time
- [ ] Sei quando trocar a conversa escrita por uma síncrona

---

[← 26.6 Postmortems sem culpados](06-postmortems-sem-culpados.md) · [← Índice](README.md) · [26.8 Escrever em inglês e em alemão →](08-escrever-em-ingles-e-em-alemao.md)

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

Status update semanal:
  Migração de acordos — semana 41
  Feito:      consultas de acordos 100% no serviço novo; reconciliação sem divergências há 7 dias
  Próximo:    começar a migrar a criação de acordos (10% do tráfego na semana 42)
  Riscos:     a integração com o credor X ainda depende do legado; reunião com eles na terça
  Preciso de: aprovação do time de plataforma para o novo tópico Kafka (pedido em [link])
```

**Exercício:** durante duas semanas, escreva todas as suas perguntas técnicas no formato completo e envie um status update semanal sobre o seu principal projeto. Observe se o número de reuniões e de idas e voltas diminuiu.

- [ ] Escrevo mensagens completas com contexto, pedido e prazo
- [ ] Registro decisões por escrito
- [ ] Envio status updates curtos e regulares
- [ ] Sei quando trocar a conversa escrita por uma síncrona

---

[← 26.6 Postmortems sem culpados](06-postmortems-sem-culpados.md) · [← Índice](README.md) · [26.8 Escrever em inglês e em alemão →](08-escrever-em-ingles-e-em-alemao.md)

# 26.6 Postmortems sem culpados

Um postmortem transforma um incidente em aprendizado para a organização. A estrutura (com um exemplo completo no tópico 17):

1. **Resumo:** o que aconteceu, impacto e duração, em três linhas.
2. **Impacto e severidade:** usuários afetados, transações, valor, SLO consumido, consequências para clientes, e o nível de severidade do incidente (por exemplo, SEV1 a SEV3) segundo a escala da empresa.
3. **Linha do tempo**, com horários: início, detecção, escalonamento, mitigação, resolução. Dela saem as métricas do incidente: **tempo de detecção** (início → alerta) e **tempo de mitigação** (alerta → impacto contido).
4. **Causas contribuintes:** raramente há uma causa só. Normalmente há a falha técnica direta, mais as defesas que não funcionaram (o teste que não cobria o caso, o alerta que não disparou, o rollback que demorou).
5. **O que funcionou bem** e **o que atrapalhou.**
6. **Ações**, cada uma com responsável, prazo e um ticket, priorizadas e classificadas: **prevenir** (o problema não acontece), **detectar** (percebemos mais rápido) ou **mitigar** (o estrago é menor). Um postmortem só com ações de "prevenir" costuma esquecer as outras duas.

**Sem culpados** significa focar em **por que o sistema permitiu o erro**, e não em quem errou. Pessoas cometem erros; um bom sistema torna os erros difíceis de cometer e fáceis de detectar e reverter.

```text
Com culpados (evite):  "O João fez o deploy sem rodar o teste de migração."
Sem culpados:          "O deploy foi feito sem o teste de migração porque o pipeline não o exige,
                        e a documentação de deploy não o menciona. Ação: tornar o teste de
                        migração uma etapa obrigatória do pipeline."
```

"Sem culpados" não significa sem responsabilidade: as ações têm donos e prazos. Significa que as pessoas podem relatar erros e problemas abertamente, sem medo, e por isso a organização aprende. E acompanhe as ações: um postmortem com ações que nunca são feitas vira teatro.

**Como encontrar as causas?** Monte primeiro a **linha do tempo** e, para cada ponto de decisão ou falha, pergunte "o que tornou isso possível?" e "o que nos impediu de ver ou de reverter?", sempre buscando respostas no sistema, não nas pessoas. Isso é um "por quê?" **ramificado**: cada resposta pode ter vários porquês, e o resultado é um conjunto de **fatores contribuintes**, não uma cadeia. Os "cinco porquês" lineares (um porquê após o outro) são populares, mas têm uma crítica conhecida na comunidade de segurança de sistemas (por exemplo, de John Allspaw e Sidney Dekker): a cadeia única tende a parar numa "causa raiz" conveniente, muitas vezes uma pessoa ou um passo isolado, e a esconder o que mais contribuiu. Use-os, no máximo, como ponto de partida para cada ramo.

Depois do texto, faça uma **reunião de revisão** curta (de 30 a 60 minutos) com quem participou do incidente e os times afetados: o documento já deve estar lido, e a reunião serve para corrigir a linha do tempo, completar os fatores e combinar as ações.

**Comunicação externa.** Enquanto o incidente acontece, quem está de fora (credores, devedores) precisa saber o que está afetado e quando haverá a próxima atualização: uma página de status ou um e-mail curto, com horário, impacto, o que estamos fazendo e quando falaremos de novo, sem especular sobre a causa. Para fornecedores de bancos e de outras empresas reguladas, o contrato muitas vezes exige **notificação de incidente** em prazos curtos, e as regras europeias de resiliência digital (DORA, aula 32.8) preveem notificação inicial, intermediária e final de incidentes graves para a autoridade, feitas pela entidade financeira, com o fornecedor obrigado a colaborar; os prazos exatos dependem da classificação do incidente e do contrato, então confirme-os com o compliance. O postmortem interno alimenta essas comunicações, mas elas têm outro leitor e outro tom (exemplo na aula 26.11).

**E quando alguém realmente agiu com negligência?** É muito mais raro do que parece, e é um assunto de gestão de pessoas, tratado em particular, e não no postmortem. O postmortem continua perguntando por que o sistema permitiu que uma única ação causasse aquele estrago. Misturar as duas coisas faz as pessoas esconderem erros, e a organização para de aprender.

**Exercício:** escreva o postmortem de um incidente real que você viveu (ou do game day do tópico 12), com todas as seções, linha do tempo com as métricas de detecção e de mitigação, fatores contribuintes encontrados com o "por quê?" ramificado, e ações classificadas (prevenir, detectar, mitigar) com responsável e prazo.

- [ ] Sei escrever um postmortem completo e sem culpados
- [ ] Sei encontrar fatores contribuintes no sistema, não nas pessoas, e conheço a crítica aos cinco porquês
- [ ] Sei classificar ações em prevenir, detectar e mitigar
- [ ] Sei o que comunicar a clientes durante um incidente e que há notificações regulatórias a confirmar com o compliance
- [ ] Sei separar o aprendizado do postmortem de questões de gestão individual

**Versões verificadas em nov/2026:** DORA (Reg. UE 2022/2554) em aplicação desde 17/01/2025; prazos de notificação a confirmar com o compliance

---

[← 26.5 RFCs e decisões por escrito](05-rfcs-e-decisoes-por-escrito.md) · [← Índice](README.md) · [26.7 Comunicação assíncrona →](07-comunicacao-assincrona.md)

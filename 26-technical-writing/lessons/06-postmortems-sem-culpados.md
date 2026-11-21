# 26.6 Postmortems sem culpados

Um postmortem transforma um incidente em aprendizado para a organização. A estrutura (com um exemplo completo no tópico 17):

1. **Resumo:** o que aconteceu, impacto e duração, em três linhas.
2. **Impacto:** usuários afetados, transações, valor, SLO consumido, consequências para clientes.
3. **Linha do tempo**, com horários: início, detecção, escalonamento, mitigação, resolução.
4. **Causas contribuintes:** raramente há uma causa só. Normalmente há a falha técnica direta, mais as defesas que não funcionaram (o teste que não cobria o caso, o alerta que não disparou, o rollback que demorou).
5. **O que funcionou bem** e **o que atrapalhou.**
6. **Ações**, cada uma com responsável, prazo e um ticket, priorizadas.

**Sem culpados** significa focar em **por que o sistema permitiu o erro**, e não em quem errou. Pessoas cometem erros; um bom sistema torna os erros difíceis de cometer e fáceis de detectar e reverter.

```text
Com culpados (evite):  "O João fez o deploy sem rodar o teste de migração."
Sem culpados:          "O deploy foi feito sem o teste de migração porque o pipeline não o exige,
                        e a documentação de deploy não o menciona. Ação: tornar o teste de
                        migração uma etapa obrigatória do pipeline."
```

"Sem culpados" não significa sem responsabilidade: as ações têm donos e prazos. Significa que as pessoas podem relatar erros e problemas abertamente, sem medo, e por isso a organização aprende. Uma técnica útil para encontrar as causas é perguntar "por quê?" várias vezes (os cinco porquês), sempre buscando causas no sistema, não nas pessoas. E acompanhe as ações: um postmortem com ações que nunca são feitas vira teatro.

**E quando alguém realmente agiu com negligência?** É muito mais raro do que parece, e é um assunto de gestão de pessoas, tratado em particular, e não no postmortem. O postmortem continua perguntando por que o sistema permitiu que uma única ação causasse aquele estrago. Misturar as duas coisas faz as pessoas esconderem erros, e a organização para de aprender.

**Exercício:** escreva o postmortem de um incidente real que você viveu (ou do game day do tópico 12), com todas as seções, causas contribuintes encontradas com os cinco porquês, e ações com responsável e prazo.

- [ ] Sei escrever um postmortem completo e sem culpados
- [ ] Sei encontrar causas contribuintes no sistema, não nas pessoas
- [ ] Sei separar o aprendizado do postmortem de questões de gestão individual

---

[← 26.5 RFCs e decisões por escrito](05-rfcs-e-decisoes-por-escrito.md) · [← Índice](README.md) · [26.7 Comunicação assíncrona →](07-comunicacao-assincrona.md)

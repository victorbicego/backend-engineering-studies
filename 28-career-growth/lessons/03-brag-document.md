# 28.3 Brag document

Um **brag document** (o termo foi popularizado por Julia Evans) é um documento pessoal onde você registra, regularmente, o que fez e o impacto disso. Ninguém se lembra do que você fez há dez meses, e nem você mesmo, especialmente o trabalho menos visível (ajudar colegas, apagar incêndios, melhorar processos).

Seções úteis:

- **Metas** do período (as combinadas com o gestor).
- **Projetos e entregas**, com o **seu papel** e o **resultado** (de preferência com números).
- **Design e documentação** (design docs, ADRs, RFCs que você conduziu).
- **Mentoria e ajuda** a outras pessoas.
- **Melhorias de processo**, de qualidade, de operação.
- **Incidentes** em que você atuou e o que melhorou depois.
- **Aprendizado** (o que estudou, o que aplicou).
- **Feedbacks recebidos** (mensagens de agradecimento, elogios em reuniões).

Cada item com **evidência**: o link para o pull request, o documento, o dashboard, a mensagem.

```markdown
## Semana 41 (outubro de 2026)
- Conduzi o ADR 007 (Outbox no serviço de pagamentos), revisado com o time de plataforma e aprovado.
  Impacto: elimina a perda de eventos que causou 2 incidentes no trimestre anterior. [ADR] [PR]
- Pareei com a Ana na investigação de N+1 no endpoint de acordos: p99 de 1,8 s para 220 ms. [dashboard]
- Revisei 9 PRs; sugeri o padrão de idempotency key no PR do time de faturas (adotado). [PR]
- Mentoria quinzenal com o Lucas (tema: system design).
```

**Isso não é vaidade?** Não. É memória organizada, e é justo com você mesmo: na avaliação, a lembrança de todo mundo (inclusive a sua) favorece as últimas semanas e o trabalho mais visível. O trabalho de destravar outras pessoas, prevenir incidentes e melhorar processos some se não for registrado, e é o tipo de trabalho que mais pesa nos níveis sênior e staff, desde que seja visível e combinado com o gestor (aula 25.9).

**Cuidado com o que registrar:** como o documento pode ser compartilhado e usado em entrevistas fora da empresa, mantenha só o que pode ser dito (nada de dados de clientes, segredos ou detalhes de segurança).

Na época da avaliação ou de um processo seletivo, o brag document vira em minutos o texto da sua autoavaliação, a lista de evidências para a matriz de carreira (aula 28.1) e as histórias para as entrevistas comportamentais (aula 28.7). Compartilhe-o com o seu gestor antes do ciclo de avaliação: ajuda muito quem vai defender o seu caso.

**Exercício:** crie o seu brag document hoje, preenchendo o máximo que lembrar dos últimos seis meses (use o histórico do Git, dos tickets e das mensagens para recuperar), e coloque um lembrete semanal de 10 minutos para mantê-lo atualizado.

- [ ] Tenho um brag document com evidências
- [ ] Atualizo o brag document toda semana
- [ ] Mantenho o brag document sem informações confidenciais

---

[← 28.2 Promoção é reconhecimento](02-promocao-e-reconhecimento.md) · [← Índice](README.md) · [28.4 Conversas com o gestor →](04-conversas-com-o-gestor.md)

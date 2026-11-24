# 26.11 Explicar para quem não é técnico, e falar em outro idioma

Uma das habilidades mais valorizadas em seniores e staff é explicar temas técnicos para pessoas de negócio, de produto, do jurídico e da liderança, de forma que elas consigam **tomar uma decisão**. O erro comum é explicar **como** funciona, quando a pessoa precisa saber **o que muda para ela**.

Técnicas:

- **Comece pelo impacto** no negócio (dinheiro, risco, prazo, clientes), não pela tecnologia.
- **Use analogias** do mundo da pessoa, e diga onde a analogia deixa de valer.
- **Troque jargão por consequência:** em vez de "o banco está sem índice e faz seq scan", diga "a consulta lê a tabela inteira toda vez, por isso a tela fica lenta quando há muitos devedores".
- **Dê opções com trade-offs**, e uma recomendação: "podemos fazer rápido com risco X, ou em três semanas sem esse risco; recomendo a segunda, porque...".
- **Confirme o entendimento** com uma pergunta aberta ("o que você acha que essa opção muda para o atendimento?"), em vez de "ficou claro?".

```text
Para um engenheiro:
"O dual write entre o PostgreSQL e o Kafka não é atômico; em falhas entre o commit e o envio,
perdemos eventos. Proponho o Outbox com polling."

Para a gerente de produto:
"Hoje, quando um servidor reinicia no momento errado, alguns pagamentos ficam registrados mas o
sistema de faturas não fica sabendo. Foi o que aconteceu nos dois incidentes do trimestre. A
correção leva cerca de duas semanas de uma pessoa e elimina esse tipo de falha. Durante esse tempo,
a funcionalidade de descontos atrasa uma semana. Recomendo fazer agora, antes do pico de fim de ano."
```

**Explicar de forma simples não é simplificar demais?** O objetivo não é esconder a complexidade, é mostrar só a parte que importa para a decisão daquela pessoa. Se ela precisar de mais detalhes, vai perguntar. O que não pode acontecer é omitir um risco relevante para deixar a explicação mais limpa: riscos e custos sempre entram, em linguagem do negócio.

**Resumo executivo de uma página.** É o texto que a liderança mais pede de um staff: uma página que se lê em dois minutos e permite decidir. Estrutura: a **recomendação ou decisão pedida** na primeira linha; o **problema e o impacto** em números; as **opções** com custo, prazo e risco; a **recomendação** com o motivo; e o **próximo passo** com prazo. Detalhes técnicos ficam em anexo.

```text
Resumo executivo: migração do cálculo de encargos
Decisão pedida: aprovar 6 semanas de 2 pessoas para refatorar o cálculo de encargos, até sexta.
Problema: funcionalidades nessa área levam 18 dias, contra 9 nas demais; 4 incidentes no semestre.
Opções: (A) refatorar agora: 6 semanas, adia descontos em 1 semana; (B) adiar um trimestre: sem custo
        agora, mas 3 iniciativas do roadmap ficam mais lentas e o risco de incidentes continua.
Recomendação: A, porque destrava 3 iniciativas e reduz incidentes.
Próximo passo: com a aprovação, começamos na segunda; primeira entrega em 2 semanas.
Anexo: design doc [link]
```

**Comunicar um incidente a um credor** (cliente, auditor ou regulador) segue a lógica do BLUF, mas com mais cuidado: fatos confirmados, sem especular sobre a causa nem culpar terceiros, com o próximo horário de atualização. Prazos e conteúdo de notificações formais dependem do contrato e da regulação (aula 26.6): quem aprova o texto é o compliance ou o jurídico.

```text
Assunto: Incidente no processamento de pagamentos — 14/10, 14h20 a 15h05 (atualização 1)
Entre 14h20 e 15h05 (CET), cerca de 1.200 pagamentos de devedores da sua carteira foram registrados
com atraso. Nenhum pagamento foi perdido ou cobrado em duplicidade, e nenhum dado pessoal foi exposto
(até agora, com base na análise em andamento). O serviço voltou ao normal às 15h05. Estamos
reprocessando os registros atrasados, previsto até 17h00. Próxima atualização: hoje às 17h00.
Um relatório com a análise da causa será enviado em até 5 dias úteis. Contato: [nome, telefone].
```

**Falar em inglês e em alemão.** Em Berlim você provavelmente vai fazer entrevistas em inglês e trabalhar com reuniões nas duas línguas; se estiver de olho em vagas na Suíça (por exemplo, em Zurique), vale somar o alemão padrão e, no dia a dia, o suíço-alemão. Algumas práticas:

- **Prepare as frases-chave** das situações que se repetem: apresentar-se em 1 minuto, explicar o seu sistema atual em 2 minutos, discordar com educação, pedir um momento para pensar ("let me think about that for a second", "lassen Sie mich kurz nachdenken"), pedir para repetir.
- **Pratique em voz alta** as histórias STAR (tópico 28) e as explicações de system design (tópico 23) nas duas línguas, gravando-se.
- **Fale mais devagar** do que parece necessário e use frases curtas: clareza vale mais que vocabulário sofisticado.
- **Sotaque não é problema**; clareza e estrutura são o que conta. Em entrevistas, o entrevistador avalia o seu raciocínio, não a sua pronúncia.
- **Na Suíça de língua alemã**, o dia a dia falado é em suíço-alemão, mas no trabalho as pessoas costumam mudar para o alemão padrão quando necessário. Ouvir podcasts e rádio suíços por algumas semanas antes de entrevistas ajuda a se acostumar.

**Exercício:** escolha uma decisão técnica recente do seu time e explique-a em 2 minutos para alguém que não é técnico (pode ser alguém da família), no formato do exemplo, e peça que a pessoa repita o que entendeu. Escreva também o resumo executivo de uma página dessa decisão. Depois grave a sua apresentação pessoal de 1 minuto e a explicação do seu sistema atual em 2 minutos, em inglês e em alemão, e assista para ajustar. a sua apresentação pessoal de 1 minuto e a explicação do seu sistema atual em 2 minutos, em inglês e em alemão, e assista para ajustar.

- [ ] Explico temas técnicos pelo impacto, com opções e uma recomendação
- [ ] Tenho frases-chave e histórias treinadas em inglês e em alemão
- [ ] Pratico falar devagar e com estrutura
- [ ] Simplifico a explicação sem omitir riscos relevantes
- [ ] Sei escrever um resumo executivo de uma página
- [ ] Sei estruturar a comunicação de um incidente a um credor (fatos, impacto, próxima atualização)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-05 — Recorded 10-minute project presentation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-05-recorded-10-minute-project-presentation.md)

---

[← 26.10 Apresentações e reuniões técnicas](10-apresentacoes-e-reunioes-tecnicas.md) · [← Índice](README.md)

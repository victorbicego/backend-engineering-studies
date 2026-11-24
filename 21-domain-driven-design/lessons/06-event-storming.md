# 21.6 Event Storming

O **Event Storming**, criado por Alberto Brandolini, é uma técnica de oficina para descobrir e entender um domínio rapidamente, reunindo desenvolvedores e especialistas de negócio na mesma sala (ou num quadro online como o Miro). É barato, rápido e revela conhecimento que nenhum documento contém.

O roteiro do formato **big picture**:

1. **Eventos (laranja):** todos escrevem, em post-its, fatos relevantes do domínio, **no passado**: "Dívida registrada", "Primeiro lembrete enviado", "Devedor contatado", "Acordo proposto", "Acordo aceito", "Parcela paga", "Acordo quebrado", "Dívida encaminhada ao jurídico", "Dívida quitada".
2. **Linha do tempo:** organizar os eventos da esquerda para a direita, em ordem.
3. **Pontos quentes (rosa ou lilás, em losango, conforme a convenção do seu grupo):** marcar dúvidas, conflitos e problemas ("ninguém sabe o que acontece se o devedor pagar um valor parcial").
4. **Atores e sistemas externos:** quem ou o que provoca cada evento (o devedor, o operador, o provedor de pagamento, o credor).
5. **Eventos pivôs (pivotal events):** eventos que marcam uma virada no processo, como "Acordo aceito" ou "Dívida encaminhada ao jurídico". Uma barra vertical antes e depois dele separa as fases, e costuma ser a ponte mais direta para as fronteiras.
6. **Fronteiras:** encontrar onde os eventos se agrupam naturalmente e onde a linguagem muda.

Nos formatos mais detalhados (**process level** e **design level**), aparecem também **comandos** (azul: "Propor acordo"), **políticas** (lilás: "sempre que uma parcela atrasar 10 dias, enviar lembrete"), **modelos de leitura** (verde: a informação que alguém precisa para decidir) e, por fim, os **agregados** (amarelo grande) que recebem os comandos e geram os eventos.

**Legenda de cores.** A convenção usual (de Brandolini): laranja = evento; azul = comando; amarelo pequeno = ator; amarelo grande = agregado; lilás = política; verde = modelo de leitura; rosa = sistema externo (e, para muitos grupos, também o ponto quente em losango). As variações entre livros e ferramentas são comuns, então **monte sempre uma legenda visível** no quadro, com post-its reais, antes de começar.

Os agrupamentos naturais de eventos, as mudanças de linguagem e os pontos onde "um time entrega para outro" indicam as **fronteiras dos bounded contexts**. E os pontos quentes viram uma lista de perguntas para o negócio e de riscos para o projeto.

**Por que começar pelos eventos, e não pelas entidades?** Porque eventos são fáceis de entender para todo mundo ("o que acontece no processo?") e não exigem conhecimento técnico. Começar pelas entidades leva a discussões sobre dados e tabelas, que afastam as pessoas de negócio e reproduzem o sistema atual em vez de entender o processo. As entidades aparecem depois, naturalmente, como quem gera e protege os eventos.

**Mini-roteiro de facilitação:** reserve de duas a quatro horas; chame de 6 a 12 pessoas (negócio e tecnologia); dê a todos canetas e post-its e **comece em silêncio** (cada um escreve os eventos que conhece, sem discutir, por uns 15 a 20 minutos); depois organize a linha do tempo em grupo; peça a quem tem dúvida que marque um ponto quente em vez de resolver na hora. Num quadro remoto (Miro e similares), defina de antemão a legenda e o espaço de cada fase, e use chamada de vídeo com todos ao mesmo tempo.

**Dicas para a sessão:** convide as pessoas que realmente fazem o trabalho (não só gestores); deixe as discussões acontecerem, porque os desacordos são exatamente o conhecimento escondido; fotografe ou guarde o quadro; e transforme os pontos quentes em perguntas com responsável.

**Exercício:** conduza um Event Storming big picture do ciclo completo de uma cobrança, do registro da dívida ao encerramento, **reunindo pelo menos duas pessoas de negócio** (o Event Storming só funciona com o conhecimento de quem faz o trabalho; o que você montar sozinho é só uma hipótese para validar). Marque os eventos pivôs, identifique os bounded contexts e liste os pontos quentes.

- [ ] Sei conduzir um Event Storming big picture
- [ ] Sei usar o resultado para encontrar bounded contexts e riscos
- [ ] Sei por que começar pelos eventos facilita a participação do negócio
- [ ] Sei usar eventos pivôs e uma legenda de cores visível

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-07 — Event Storming and context map](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-07-event-storming-and-context-map.md)

---

[← 21.5 Context mapping](05-context-mapping.md) · [← Índice](README.md) · [21.7 DDD tático →](07-ddd-tatico.md)

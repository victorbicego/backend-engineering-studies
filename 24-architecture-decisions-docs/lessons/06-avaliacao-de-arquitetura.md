# 24.6 Avaliação de arquitetura

Para avaliar se uma arquitetura atende ao que importa, antes que os problemas apareçam em produção, use **cenários de atributos de qualidade**. No modelo clássico do SEI (Bass, Clements e Kazman), um cenário bem escrito tem seis partes: **fonte** do estímulo (quem ou o que o origina), **estímulo**, **artefato** (a parte do sistema atingida), **ambiente** (em que condição o sistema está), **resposta** esperada e **medida** da resposta.

```text
Cenário de disponibilidade:
  Fonte:     o provedor de SMS (sistema externo)
  Estímulo:  fica fora do ar por 2 horas
  Artefato:  serviço de notificações
  Ambiente:  operação normal, horário de pico de lembretes
  Resposta:  e-mails continuam sendo enviados; SMS são enfileirados e enviados quando o provedor volta;
             nenhuma intervenção manual
  Medida:    zero lembretes perdidos; atraso máximo de 2 h 15 min para os SMS

Cenário de modificabilidade:
  Fonte:     o negócio (product manager)
  Estímulo:  pede um novo canal de contato (WhatsApp)
  Artefato:  serviço de notificações e régua de cobrança
  Ambiente:  desenvolvimento, com o time habitual
  Resposta:  o canal é adicionado sem alterar a régua nem os outros canais
  Medida:    até 2 semanas de trabalho de uma pessoa

Cenário de desempenho:
  Fonte:     milhares de devedores acessando o portal
  Estímulo:  3.000 consultas de saldo por segundo após o envio em massa de lembretes
  Artefato:  API de consulta de dívidas e o banco de leitura
  Ambiente:  operação normal, com 3 instâncias da API
  Resposta:  todas as consultas são atendidas sem erro
  Medida:    p99 abaixo de 300 ms; taxa de erro abaixo de 0,1%

Cenário de segurança:
  Fonte:     um usuário autenticado, mal-intencionado
  Estímulo:  tenta ler a dívida de outro devedor trocando o id na URL
  Artefato:  API de consulta de dívidas
  Ambiente:  operação normal
  Resposta:  a requisição é negada (403), registrada no log de auditoria, e dispara um alerta após 5 tentativas
  Medida:    0 dívidas de terceiros expostas; alerta em até 1 minuto
```

Percorra os cenários mais importantes contra o desenho e identifique:

- **Riscos:** onde o cenário falha ou não é atendido com segurança.
- **Não riscos:** decisões que foram analisadas e que atendem ao cenário com folga; registrá-las evita que alguém as rediscuta.
- **Pontos sensíveis:** decisões das quais o cenário depende fortemente ("a disponibilidade depende do tamanho da fila e da retenção do Kafka").
- **Trade-offs:** decisões que favorecem um atributo e prejudicam outro.

O método **ATAM** (Architecture Tradeoff Analysis Method), do SEI, formaliza esse processo para avaliações grandes. Um dos passos mais úteis dele é a **árvore de utilidade** (*utility tree*): você parte dos atributos de qualidade (disponibilidade, desempenho, segurança...), desdobra cada um em cenários concretos e classifica cada cenário por **importância para o negócio** e **dificuldade de atender** (alta, média, baixa). Os cenários de importância e dificuldade altas são os que você analisa primeiro. Uma versão leve, numa reunião de duas a três horas com as pessoas certas (arquiteto, desenvolvedores, operação, alguém de negócio), já revela a maior parte dos problemas.

**Por que cenários, e não perguntas gerais?** "O sistema é disponível?" não tem resposta útil. "Se o provedor de SMS cair por 2 horas no pico, perdemos lembretes?" tem: dá para seguir o caminho no desenho, encontrar o ponto exato onde algo falha e estimar o efeito. Cenários concretos transformam uma discussão de opiniões numa análise que todos conseguem acompanhar e verificar.

**Exercício:** escreva seis cenários de atributos de qualidade (dois de disponibilidade, dois de desempenho, um de modificabilidade e um de segurança) para o projeto integrador e avalie o desenho atual contra cada um, listando riscos, pontos sensíveis e trade-offs.

- [ ] Sei escrever cenários de atributos de qualidade
- [ ] Sei identificar riscos, não riscos, pontos sensíveis e trade-offs
- [ ] Sei priorizar cenários com uma árvore de utilidade (importância × dificuldade)
- [ ] Sei conduzir uma revisão de arquitetura leve
- [ ] Sei transformar perguntas gerais sobre qualidade em cenários verificáveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-24 — Architecture evaluation with quality scenarios](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-24-architecture-evaluation-with-quality-scenarios.md)

---

[← 24.5 RFCs e design docs](05-rfcs-e-design-docs.md) · [← Índice](README.md) · [24.7 Fitness functions →](07-fitness-functions.md)

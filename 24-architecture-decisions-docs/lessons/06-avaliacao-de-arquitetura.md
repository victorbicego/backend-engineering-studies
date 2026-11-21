# 24.6 Avaliação de arquitetura

Para avaliar se uma arquitetura atende ao que importa, antes que os problemas apareçam em produção, use **cenários de atributos de qualidade**. Um cenário bem escrito tem: uma fonte, um estímulo, o ambiente, a resposta esperada e uma medida.

```text
Cenário de disponibilidade:
  Estímulo:  o provedor de SMS fica fora do ar por 2 horas
  Ambiente:  operação normal, horário de pico de lembretes
  Resposta:  e-mails continuam sendo enviados; SMS são enfileirados e enviados quando o provedor volta;
             nenhuma intervenção manual
  Medida:    zero lembretes perdidos; atraso máximo de 2 h 15 min para os SMS

Cenário de modificabilidade:
  Estímulo:  o negócio pede um novo canal de contato (WhatsApp)
  Resposta:  o canal é adicionado sem alterar a régua nem os outros canais
  Medida:    até 2 semanas de trabalho de uma pessoa
```

Percorra os cenários mais importantes contra o desenho e identifique:

- **Riscos:** onde o cenário falha ou não é atendido com segurança.
- **Pontos sensíveis:** decisões das quais o cenário depende fortemente ("a disponibilidade depende do tamanho da fila e da retenção do Kafka").
- **Trade-offs:** decisões que favorecem um atributo e prejudicam outro.

O método **ATAM** (Architecture Tradeoff Analysis Method), do SEI, formaliza esse processo para avaliações grandes. Uma versão leve, numa reunião de duas a três horas com as pessoas certas (arquiteto, desenvolvedores, operação, alguém de negócio), já revela a maior parte dos problemas.

**Por que cenários, e não perguntas gerais?** "O sistema é disponível?" não tem resposta útil. "Se o provedor de SMS cair por 2 horas no pico, perdemos lembretes?" tem: dá para seguir o caminho no desenho, encontrar o ponto exato onde algo falha e estimar o efeito. Cenários concretos transformam uma discussão de opiniões numa análise que todos conseguem acompanhar e verificar.

**Exercício:** escreva seis cenários de atributos de qualidade (dois de disponibilidade, dois de desempenho, um de modificabilidade e um de segurança) para o projeto integrador e avalie o desenho atual contra cada um, listando riscos, pontos sensíveis e trade-offs.

- [ ] Sei escrever cenários de atributos de qualidade
- [ ] Sei identificar riscos, pontos sensíveis e trade-offs
- [ ] Sei conduzir uma revisão de arquitetura leve
- [ ] Sei transformar perguntas gerais sobre qualidade em cenários verificáveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-24 — Architecture evaluation with quality scenarios](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-24-architecture-evaluation-with-quality-scenarios.md)

---

[← 24.5 RFCs e design docs](05-rfcs-e-design-docs.md) · [← Índice](README.md) · [24.7 Fitness functions →](07-fitness-functions.md)

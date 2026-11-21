# 24.2 ADRs

Um **Architecture Decision Record** (ADR), formato popularizado por Michael Nygard, é um documento curto (uma ou duas páginas) por decisão, guardado **no repositório, junto do código**, numerado e **imutável**: quando uma decisão muda, cria-se um novo ADR que **substitui** o anterior (e o anterior é marcado como "substituído pelo ADR 012"), mantendo o histórico do raciocínio.

```markdown
# ADR 007: Usar o padrão Outbox para publicar eventos

Status: Aceito (2026-10-07)
Decisores: time de pagamentos; revisado com o time de plataforma

## Contexto
O serviço de pagamentos grava no PostgreSQL e publica eventos no Kafka.
Hoje as duas operações são independentes; em quedas do serviço, perdemos eventos
(2 incidentes no último trimestre, com 340 pagamentos não refletidos nas faturas).

## Critérios
Nenhum evento perdido; atraso de publicação abaixo de 5 s; baixo custo operacional.

## Opções consideradas
1. Publicar após o commit, com retry — ainda perde eventos se o processo cair entre o commit e o envio.
2. Outbox com job de polling — simples; atraso de 1 a 2 s; carga extra pequena no banco.
3. Outbox com Debezium (CDC) — sem polling e com menor atraso, mas exige operar o Kafka Connect.
4. Transação distribuída (2PC) — descartada: não suportada pelo Kafka nesse cenário e com riscos de bloqueio.

## Decisão
Opção 2.

## Consequências
+ Nenhum evento perdido; garantia de pelo menos uma entrega.
- Consumidores precisam ser idempotentes (já são, ver ADR 004).
- A tabela de outbox exige limpeza periódica (job diário).
Reavaliar a opção 3 se o volume passar de 500 eventos/s ou se o atraso de 2 s se tornar um problema.
```

O valor de um ADR está principalmente nas **alternativas** e nas **consequências**: é isso que impede o time de rediscutir a mesma decisão a cada seis meses, e o que permite a uma pessoa nova entender o sistema sem depender da memória de quem estava lá. Ferramentas como o **adr-tools** ou o **Log4brains** ajudam a criar, numerar e publicar ADRs; mas uma pasta `docs/adr/` com arquivos Markdown já resolve.

**Por que imutável?** Porque o valor do histórico está em saber o que se pensava em cada momento. Se o ADR fosse editado a cada mudança, o raciocínio original se perderia, e não daria para entender por que o sistema tem partes feitas do jeito antigo. Corrigir erros de digitação ou acrescentar um link, tudo bem; mudar a decisão exige um ADR novo.

**Quem escreve e quando?** Normalmente quem conduziu a decisão, logo depois (ou durante: um ADR "proposto" pode ser a base da discussão). Escrever meses depois perde justamente os detalhes das alternativas. E o ADR não substitui a conversa: ele registra o resultado de uma, revisado no pull request por quem participou.

**Exercício:** escreva cinco ADRs para decisões já tomadas no projeto integrador (por exemplo: monólito modular primeiro, Kafka em vez de RabbitMQ, PostgreSQL, Outbox, Keycloak), todos com alternativas, consequências e condições de revisão. Depois escreva um sexto que substitui um dos anteriores.

- [ ] Sei escrever um ADR completo
- [ ] Sei substituir um ADR mantendo o histórico
- [ ] Sei por que ADRs são imutáveis e quando escrevê-los

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-20 — ADRs for the important decisions](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-20-adrs-for-the-important-decisions.md)

---

[← 24.1 Decisões arquiteturais](01-decisoes-arquiteturais.md) · [← Índice](README.md) · [24.3 Modelo C4 →](03-modelo-c4.md)

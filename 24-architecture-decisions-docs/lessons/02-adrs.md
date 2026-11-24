# 24.2 ADRs

Um **Architecture Decision Record** (ADR), formato popularizado por Michael Nygard em 2011, é um documento curto (uma ou duas páginas) por decisão, guardado **no repositório, junto do código**, numerado e **imutável**: quando uma decisão muda, cria-se um novo ADR que **substitui** o anterior (e o anterior é marcado como "substituído pelo ADR 012"), mantendo o histórico do raciocínio. O template original de Nygard é enxuto (título, status, contexto, decisão e consequências); o exemplo abaixo usa a variante **MADR** (*Markdown Architectural Decision Records*), que acrescenta critérios, opções consideradas e decisores. Os dois servem; o importante é o time escolher um e usá-lo sempre.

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
4. Transação distribuída (2PC) — descartada: o Kafka não participa de transações XA com o PostgreSQL, e o 2PC traz riscos de bloqueio.

## Decisão
Opção 2.

## Consequências
+ Nenhum evento perdido; garantia de pelo menos uma entrega.
- Consumidores precisam ser idempotentes (já são, ver ADR 004).
- A tabela de outbox exige limpeza periódica (job diário).
- Com várias instâncias lendo a outbox, o polling usa `FOR UPDATE SKIP LOCKED` para não publicar o mesmo evento duas vezes, e a ordem é garantida só por agregado (chave de partição = id do acordo).
Reavaliar a opção 3 se o volume passar de 500 eventos/s ou se o atraso de 2 s se tornar um problema.
```

O valor de um ADR está principalmente nas **alternativas** e nas **consequências**: é isso que impede o time de rediscutir a mesma decisão a cada seis meses, e o que permite a uma pessoa nova entender o sistema sem depender da memória de quem estava lá. Ferramentas como o **adr-tools** ou o **Log4brains** ajudam a criar, numerar e publicar ADRs; mas uma pasta `docs/adr/` com arquivos Markdown já resolve.

**Status e ciclo de vida:** *proposto* → *aceito* → (eventualmente) *rejeitado*, *obsoleto* ou *substituído pelo ADR N*. O status é a única parte que se edita no ADR antigo, justamente para apontar para o que o substituiu.

**Onde guardar?** Por padrão, em `docs/adr/` no repositório do serviço, junto do código que a decisão afeta. Decisões que valem para vários serviços (formato de eventos, autenticação entre serviços) ficam num repositório central de ADRs, ou numa pasta de ADRs transversais, referenciada pelos repositórios dos serviços. Se você usa Structurizr (aula 24.3), a DSL tem a diretiva `!adrs` para publicar os ADRs junto aos diagramas. A numeração é única dentro de cada local.

**Por que imutável?** Porque o valor do histórico está em saber o que se pensava em cada momento. Se o ADR fosse editado a cada mudança, o raciocínio original se perderia, e não daria para entender por que o sistema tem partes feitas do jeito antigo. Corrigir erros de digitação ou acrescentar um link, tudo bem; mudar a decisão exige um ADR novo.

**Quem escreve e quando?** Normalmente quem conduziu a decisão, logo depois (ou durante: um ADR "proposto" pode ser a base da discussão). Escrever meses depois perde justamente os detalhes das alternativas. E o ADR não substitui a conversa: ele registra o resultado de uma, revisado no pull request por quem participou.

**Exercício:** escreva cinco ADRs para decisões já tomadas no projeto integrador (por exemplo: monólito modular primeiro, Kafka em vez de RabbitMQ, PostgreSQL, Outbox, Keycloak), todos com alternativas, consequências e condições de revisão. Depois escreva um sexto que substitui um dos anteriores.

- [ ] Sei escrever um ADR completo
- [ ] Sei substituir um ADR mantendo o histórico
- [ ] Sei por que ADRs são imutáveis, qual o ciclo de status e onde guardá-los
- [ ] Sei quando escrevê-los

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-20 — ADRs for the important decisions](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-20-adrs-for-the-important-decisions.md)

---

[← 24.1 Decisões arquiteturais](01-decisoes-arquiteturais.md) · [← Índice](README.md) · [24.3 Modelo C4 →](03-modelo-c4.md)

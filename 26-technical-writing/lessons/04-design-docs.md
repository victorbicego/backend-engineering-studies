# 26.4 Design docs

Uma estrutura que funciona para a maioria das propostas técnicas:

```markdown
# Design: idempotência nas APIs de pagamento

Autor: ... | Revisores: ... | Status: em revisão | Prazo para comentários: 14/10

## Resumo (3 a 5 linhas)
Propomos idempotency keys obrigatórias em todas as operações de escrita das APIs de pagamento,
para eliminar cobranças duplicadas causadas por retries (2 incidentes no trimestre).

## Contexto e problema
O que acontece hoje, com números. Por que agora.

## Objetivos
- Nenhuma cobrança duplicada causada por retry de cliente ou de rede
- Latência adicional abaixo de 5 ms no p99
## Não objetivos
- Deduplicar pagamentos feitos manualmente pelo backoffice (tratado em outro projeto)

## Proposta
Como funciona, com um diagrama de sequência. Modelo de dados. Mudanças nas APIs.

## Alternativas consideradas
1. Deduplicação pelo conteúdo da requisição: descartada porque dois pagamentos legítimos podem ser idênticos.
2. ...

## Riscos e perguntas em aberto
- Clientes antigos sem o header: período de transição de 3 meses, com o header opcional e métricas.

## Plano
Etapas, rollout gradual, rollback, métricas de sucesso.

## Impacto
Outros times (o que precisam mudar e quando), operação, custo, segurança.
```

As seções mais importantes e mais esquecidas:

- **Não objetivos:** o que a proposta deliberadamente **não** resolve. Evitam que a discussão se espalhe e que expectativas erradas surjam.
- **Alternativas consideradas:** um design doc sem alternativas parece uma decisão já tomada, e convida os revisores a proporem justamente as alternativas que você já descartou.
- **Plano de rollback:** mostra que você pensou no que pode dar errado.

Tamanho: o suficiente para decidir com segurança, normalmente de 2 a 6 páginas. Detalhes de implementação ficam em anexos ou no próprio código.

**Quando o design doc deve ser escrito?** Depois de uma investigação inicial (o suficiente para conhecer as opções), e antes de começar a implementação de verdade. Um protótipo pequeno pode, e muitas vezes deve, vir antes, para testar a hipótese mais arriscada; o documento então traz os resultados como evidência. Escrever o documento depois de tudo pronto transforma a revisão numa formalidade, porque mudar a essa altura é caro.

**Exercício:** escreva um design doc completo, com todas as seções acima, para uma mudança real do seu time ou para uma funcionalidade nova do projeto integrador. Peça a duas pessoas que revisem e anote quantas perguntas já estavam respondidas no documento.

- [ ] Sei escrever um design doc com todas as seções
- [ ] Sempre incluo alternativas, não objetivos e rollback
- [ ] Sei em que momento do projeto escrever o design doc

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-03 — Design doc for the financial core](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-03-design-doc-for-the-financial-core.md)

---

[← 26.3 Clareza](03-clareza.md) · [← Índice](README.md) · [26.5 RFCs e decisões por escrito →](05-rfcs-e-decisoes-por-escrito.md)

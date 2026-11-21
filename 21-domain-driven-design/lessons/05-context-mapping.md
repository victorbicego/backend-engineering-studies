# 21.5 Context mapping

O **context map** mostra como os bounded contexts se relacionam. Ele revela também as relações de poder e de dependência entre os times, o que é tão importante quanto a parte técnica.

Um contexto é **upstream** (fornecedor) quando os outros dependem dele, e **downstream** (consumidor) quando depende de outro. Os padrões de relação:

| Padrão | Significado | Quando faz sentido |
| --- | --- | --- |
| Partnership | Dois times coordenam a evolução juntos, com sucesso ou fracasso compartilhados | Contextos muito ligados, times próximos |
| Customer-supplier | O fornecedor (upstream) leva em conta as necessidades do cliente (downstream) no planejamento | Relação saudável entre times da mesma empresa |
| Conformist | O downstream aceita o modelo do upstream como ele é, sem influência | Quando o upstream não vai mudar (um sistema grande, um fornecedor) e o modelo dele é aceitável |
| Anti-corruption layer | O downstream traduz o modelo do upstream para se proteger dele | Quando o modelo do upstream é ruim, legado ou instável |
| Open host service | O upstream oferece uma API pública, estável e documentada para vários consumidores | Um contexto usado por muitos outros |
| Published language | Um formato bem documentado e compartilhado (um schema de eventos, um padrão do setor) | Integrações entre muitos participantes |
| Shared kernel | Uma pequena parte do modelo é compartilhada e mantida em conjunto | Raramente; exige muita coordenação |
| Separate ways | Os contextos não se integram; cada um resolve sozinho | Quando integrar custa mais do que duplicar |

```text
                 ┌──────────────┐  Open host service + published language (eventos)
                 │   Cobrança   │──────────────────────────────┐
                 │   (core)     │                              ▼
                 └──────┬───────┘                      ┌──────────────┐
     Customer-supplier  │                              │ Notificações │ (conformist)
                        ▼                              └──────────────┘
                 ┌──────────────┐  Anti-corruption layer   ┌──────────────────┐
                 │  Pagamentos  │◄─────────────────────────│ Sistema legado   │
                 └──────────────┘                          │ de contabilidade │
                                                           └──────────────────┘
```

Desenhar o mapa real de uma empresa costuma revelar problemas: contextos acoplados demais, integrações sem nenhuma proteção contra modelos ruins, times totalmente dependentes de outros sem nenhum acordo de prioridade. O repositório **ddd-crew** no GitHub tem modelos gratuitos para context maps e outros canvases de DDD.

**Por que o mapa é também sobre poder?** Porque a relação técnica depende de quem pode influenciar quem. Se o time de contabilidade não tem prioridade para atender pedidos de outros times, uma relação "customer-supplier" no papel é, na prática, "conformist" ou exige uma anti-corruption layer. Desenhar a relação real (e não a desejada) evita planejar algo que depende de uma colaboração que não vai acontecer.

**Conformist é ruim?** Não necessariamente. Adotar o modelo de um sistema maior quando ele é razoável economiza toda a tradução. O problema é ser conformista com um modelo ruim, que passa a contaminar o seu domínio (os códigos e conceitos estranhos do legado espalhados pelo seu código). Aí a anti-corruption layer paga o seu custo (aula 8.8).

**Exercício:** desenhe o context map do sistema da sua empresa (ou do projeto integrador) com os padrões de relação entre os contextos. Marque os três pontos mais problemáticos e proponha o padrão adequado para cada um.

- [ ] Sei os padrões de context mapping e quando cada um faz sentido
- [ ] Consigo desenhar o context map de um sistema real
- [ ] Desenho as relações reais entre os times, e não as desejadas

---

[← 21.4 Bounded contexts](04-bounded-contexts.md) · [← Índice](README.md) · [21.6 Event Storming →](06-event-storming.md)

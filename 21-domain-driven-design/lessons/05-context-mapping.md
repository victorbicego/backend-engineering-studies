# 21.5 Context mapping

O **context map** mostra como os bounded contexts se relacionam. Ele revela também as relações de poder e de dependência entre os times, o que é tão importante quanto a parte técnica.

Um contexto é **upstream** (fornecedor) quando os outros dependem dele, e **downstream** (consumidor) quando depende de outro. Os padrões de relação:

| Padrão | Lado | Significado | Quando faz sentido |
| --- | --- | --- | --- |
| Partnership | Os dois | Dois times coordenam a evolução juntos, com sucesso ou fracasso compartilhados | Contextos muito ligados, times próximos |
| Customer-supplier | Upstream = fornecedor, downstream = cliente | O fornecedor (upstream) leva em conta as necessidades do cliente (downstream) no planejamento | Relação saudável entre times da mesma empresa |
| Conformist | Downstream | O downstream aceita o modelo do upstream como ele é, sem influência | Quando o upstream não vai mudar (um sistema grande, um fornecedor) e o modelo dele é aceitável |
| Anti-corruption layer | Downstream | O downstream traduz o modelo do upstream para se proteger dele | Quando o modelo do upstream é ruim, legado ou instável |
| Open host service | Upstream | O upstream oferece uma API pública, estável e documentada para vários consumidores | Um contexto usado por muitos outros |
| Published language | Upstream | Um formato bem documentado e compartilhado (um schema de eventos, um padrão do setor) | Integrações entre muitos participantes |
| Shared kernel | Os dois | Uma pequena parte do modelo é compartilhada e mantida em conjunto | Raramente; exige muita coordenação |
| Separate ways | Nenhum | Os contextos não se integram; cada um resolve sozinho | Quando integrar custa mais do que duplicar |
| Big ball of mud | O contexto em si | Não é uma relação, e sim um rótulo para um sistema (em geral legado) sem fronteiras claras, com modelos misturados | Marque-o no mapa, desenhe uma fronteira em volta e **não deixe a bagunça vazar**: proteja os vizinhos com uma anti-corruption layer |

```text
                 ┌──────────────┐  Open host service + published language (eventos)
                 │   Cobrança   │──────────────────────────────┐
                 │  (core) [U]  │                              ▼ [D]
                 └──────┬───────┘                      ┌──────────────┐
     Customer-supplier  │                              │ Notificações │ (conformist)
                        ▼ [D]                          └──────────────┘
                 ┌──────────────┐  Anti-corruption layer   ┌──────────────────┐
                 │  Pagamentos  │◄─────────────────────────│ Sistema legado   │
                 │              │ [D]                  [U] │ de contabilidade │
                 └──────────────┘                          └──────────────────┘
```

(U = upstream, D = downstream.) Em "Customer-supplier", Cobrança é o fornecedor (U) e Pagamentos o cliente (D); no caso da anti-corruption layer, o legado é o upstream, e é o Pagamentos, no lado downstream, que se protege traduzindo o modelo dele.

Desenhar o mapa real de uma empresa costuma revelar problemas: contextos acoplados demais, integrações sem nenhuma proteção contra modelos ruins, times totalmente dependentes de outros sem nenhum acordo de prioridade. O repositório **ddd-crew** no GitHub tem modelos gratuitos para context maps e outros canvases de DDD.

**Por que o mapa é também sobre poder?** Porque a relação técnica depende de quem pode influenciar quem. Se o time de contabilidade não tem prioridade para atender pedidos de outros times, uma relação "customer-supplier" no papel é, na prática, "conformist" ou exige uma anti-corruption layer. Desenhar a relação real (e não a desejada) evita planejar algo que depende de uma colaboração que não vai acontecer.

**Conformist é ruim?** Não necessariamente. Adotar o modelo de um sistema maior quando ele é razoável economiza toda a tradução. O problema é ser conformista com um modelo ruim, que passa a contaminar o seu domínio (os códigos e conceitos estranhos do legado espalhados pelo seu código). Aí a anti-corruption layer paga o seu custo (aula 8.8 para parceiros e fornecedores externos; aula 22.4 para sistemas legados).

**Exercício:** desenhe o context map do sistema da sua empresa (ou do projeto integrador) com os padrões de relação entre os contextos. Marque os três pontos mais problemáticos e proponha o padrão adequado para cada um.

- [ ] Sei os padrões de context mapping e quando cada um faz sentido
- [ ] Consigo desenhar o context map de um sistema real
- [ ] Desenho as relações reais entre os times, e não as desejadas

---

[← 21.4 Bounded contexts](04-bounded-contexts.md) · [← Índice](README.md) · [21.6 Event Storming →](06-event-storming.md)

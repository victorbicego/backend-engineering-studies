# Lacunas: lista curta para decidir

A seção 4 do [REVIEW.md](REVIEW.md) lista dezenas de lacunas. Várias já foram resolvidas **ampliando aulas existentes** durante as correções (sponsor e projetos de staff em 25.6 e 25.9; incidentes, severidade e plantão em 17.9 e 25.10; estimativa em 25.12; entrevista estruturada em 25.13; advice process em 25.4; Flyway em 7.8; diagnóstico de locks em 7.5; replication slots, failover e autovacuum em 7.9; PITR em 7.10; retry budget e hedging em 12.3; regras do BGB em 32.7; trilha imutável em 32.8; LGPD, PSD2 e DORA em 19.10; OAuth 2.1 em 19.3).

Sobram as dez abaixo, ordenadas pelo impacto para entrevistas e trabalho de nível sênior/staff. Cada uma viraria **uma aula nova no fim do tópico** (sem renumerar as existentes) e, depois, **um roteiro de podcast** a mais.

| # | Lacuna | Aula proposta | Por que importa |
|---|---|---|---|
| 1 | Mais designs de referência para entrevista (rate limiter distribuído, pagamentos com idempotência e conciliação, notificações multicanal, URL shortener), resumidos | 23.8 | O tópico de maior peso nas entrevistas tem um único design completo |
| 2 | Estratégia técnica e visão (diagnóstico, política e ações; documento de estratégia e de visão) | 25.14 | É o entregável característico do nível staff, e nenhuma aula o ensina |
| 3 | Medir times: DORA, SPACE, DevEx e a lei de Goodhart | 25.15 | "Como você sabe se o time está melhorando?" é pergunta certa em entrevista de tech lead |
| 4 | Interrupção e cancelamento cooperativo (`InterruptedException`, restaurar a interrupção, `Future.cancel`, desligamento gracioso) | 3.11 | Erro clássico em código concorrente e pergunta frequente |
| 5 | Domain events × integration events (e DDD com event sourcing) | 21.x (nova, no fim) | Pergunta clássica de DDD sênior e fonte de acoplamento entre serviços |
| 6 | Modernização de plataforma: Java 8/11 → 25, Spring Boot 2 → 4, `javax` → `jakarta`, OpenRewrite | 22.x (nova, no fim) | É o legado que um dev Java/Spring realmente encontra no trabalho |
| 7 | JSONB × colunas relacionais, `INSERT ... ON CONFLICT` e `MERGE`, idempotência por restrição | 7.11 | "Quando usar JSONB?" e "como fazer upsert idempotente?" aparecem em toda entrevista de backend |
| 8 | Propagação de contexto entre threads (MDC, `SecurityContext`, Micrometer Context Propagation, `TaskDecorator`) | 3.12 | Logs sem trace e autorização perdida em código assíncrono são bugs reais e recorrentes |
| 9 | OKRs, roadmap por resultados e North Star | 27.10 | Staff precisa traduzir trabalho técnico para os objetivos da empresa |
| 10 | Perguntas de entrevista por tópico (6 a 8 perguntas com resposta curta) | seção nova em cada `README.md` de tópico (não é aula) | Os READMEs têm a seção "Interview questions" vazia |

**Sugestão:** comece pelas 1, 2 e 3 (as que mais pesam para staff); a 10 pode ser feita aos poucos, ao estudar cada tópico.

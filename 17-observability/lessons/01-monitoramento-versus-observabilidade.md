# 17.1 Monitoramento versus observabilidade

**Monitoramento** responde a perguntas que você já sabia que ia fazer: "a CPU passou de 80%?", "a taxa de erros passou de 1%?", "o serviço está no ar?". São dashboards e alertas definidos de antemão, ótimos para problemas conhecidos.

**Observabilidade** é a capacidade de responder a perguntas **novas** sobre o sistema, sem precisar mudar o código ou fazer um deploy: "por que só os devedores de um credor específico estão com pagamentos lentos desde as 14h, e só pelo app?". Isso exige telemetria **rica em contexto** (qual credor, qual canal, qual versão, qual endpoint, qual Pod) e a capacidade de **cruzar** logs, métricas e traces da mesma requisição.

Em sistemas distribuídos, a maioria dos incidentes é do tipo que ninguém previu: a combinação de uma versão nova, um cliente específico e uma dependência degradada. Por isso a observabilidade importa mais do que uma coleção de dashboards prontos.

**Então dashboards não servem?** Servem, e muito, para o que é conhecido: a saúde geral de cada serviço (aula 17.4), os SLOs (aula 17.7) e os alertas. O que não funciona é tentar prever todos os problemas com um painel para cada um. Os painéis dizem **que** algo está errado; a observabilidade permite descobrir **por quê**, mesmo quando é algo que ninguém tinha imaginado.

**Contexto custa.** Telemetria rica (muitos atributos por evento) é exatamente o que permite fatiar por credor, canal e versão, mas cada atributo tem custo de armazenamento e, nas métricas, de cardinalidade (aula 17.3). Por isso, detalhes de alta cardinalidade (ID do acordo, ID do devedor) vão em logs e traces, não em labels de métricas.

Os três sinais principais, e o que cada um responde melhor:

| Sinal | Responde | Custo |
| --- | --- | --- |
| Métricas | "Está tudo bem? Quanto, com que frequência, qual tendência?" | Baixo; agregadas |
| Traces | "Onde esta requisição gastou o tempo, passando por quais serviços?" | Médio; normalmente amostrados |
| Logs | "O que exatamente aconteceu nesta requisição, com quais detalhes?" | Alto em volume |

Um quarto sinal tem ganhado espaço: os **profiles** contínuos (aula 17.10), que mostram qual código consome CPU e memória. E os **eventos** de mudança (deploys, alterações de feature flags, mudanças de configuração) merecem estar nos mesmos gráficos: a pergunta "o que mudou?" resolve uma grande parte dos incidentes.

**Exercício:** pense no último incidente ou bug de produção que você investigou. Liste quais perguntas você precisou responder e se as ferramentas disponíveis respondiam a cada uma diretamente, ou se foi preciso adicionar logs e fazer um novo deploy.

- [ ] Sei explicar a diferença entre monitoramento e observabilidade
- [ ] Sei o que cada sinal responde melhor
- [ ] Sei onde colocar dados de alta cardinalidade (logs e traces, não métricas)
- [ ] Mostro deploys e mudanças de configuração junto com as métricas

---

[← Índice](README.md) · [17.2 Logs estruturados →](02-logs-estruturados.md)

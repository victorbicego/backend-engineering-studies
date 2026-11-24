# 17.10 Profiling contínuo

Métricas dizem **que** a CPU subiu; traces dizem **qual requisição** ficou lenta. O **profiling contínuo** diz **qual linha de código** está consumindo o recurso. Ele coleta amostras de CPU, alocação de memória e espera por locks de todas as instâncias em produção, o tempo todo, com custo baixo (para amostragem de CPU, em geral entre 1% e 2%; profiles de wall clock e de alocação, com taxas altas de amostragem, custam mais, então meça no seu serviço antes de ligar tudo), e permite ver flame graphs de qualquer período e de qualquer serviço.

Perguntas que ele responde e que as métricas não respondem:

- "Por que a CPU subiu 30% depois do deploy de ontem?" → compare os flame graphs de antes e depois do deploy (diff).
- "O que está gerando tanto lixo para o GC?" → profile de alocação.
- "Por que este endpoint ficou lento só em produção?" → profile de wall clock filtrado pelo endpoint (algumas ferramentas ligam profiles a traces).
- "Quanto custa, em CPU, a serialização JSON no serviço inteiro?" → somar os quadros de um pacote.

Ferramentas: **Grafana Pyroscope** (open source, integrado ao Grafana), o **JFR** rodando continuamente com as gravações enviadas para análise, e os profilers de fornecedores de APM. Para Java, o **async-profiler** (tópico 2) é a base de várias delas.

**Viés de safepoint.** Profilers que só conseguem amostrar a pilha quando a thread chega a um *safepoint* (aula 2.2) mostram um retrato distorcido: os métodos aparecem perto dos pontos onde a JVM pode parar, não onde o tempo é realmente gasto. O async-profiler evita esse viés, e por isso é a base de tantas ferramentas. O JFR do **Java 25** se aproximou dele, com três novidades descritas na aula 2.5: a amostragem cooperativa (JEP 518), o *CPU-time profiling* (JEP 509, ainda experimental e só em Linux) e o *method timing and tracing* (JEP 520). Para profiling contínuo com o JFR, vale configurar uma gravação contínua leve e exportar periodicamente.

**Virtual threads exigem atenção.** Um profile de CPU continua útil, mas um profile de wall clock por thread fica confuso com milhares de virtual threads de vida curta; agrupe por *carrier thread* ou pelo endpoint, e use os eventos do JFR específicos de virtual threads (`jdk.VirtualThreadPinned`) para encontrar bloqueios (aula 3.7).

**E o OpenTelemetry?** O OpenTelemetry tem um sinal de **profiles**, para ligar flame graphs a traces e métricas no mesmo padrão, mas em 2026 ele ainda está **em desenvolvimento** (aula 17.5). Hoje, a ligação entre profile e trace depende da ferramenta (o Pyroscope, por exemplo, liga um span aos profiles do mesmo intervalo).

**Como ler um flame graph?** Cada retângulo é um método; a largura é a proporção das amostras em que ele estava na pilha (o tempo de CPU ou as alocações que ele e os métodos chamados por ele consumiram); a altura é a profundidade da pilha. Procure os retângulos **largos**, especialmente os do topo (onde o trabalho realmente acontece). A ordem horizontal é alfabética, não temporal.

**Por que o custo é tão baixo?** O profiler não instrumenta cada método: ele tira "fotografias" das pilhas das threads algumas dezenas de vezes por segundo. Com milhares de amostras por minuto, o resultado é estatisticamente preciso sem desacelerar a aplicação, ao contrário de profilers que medem cada chamada.

**Exercício:** adicione o Pyroscope ao projeto integrador. Faça uma mudança que piore a performance de propósito (por exemplo, criar um `ObjectMapper` novo a cada requisição) e encontre a causa comparando os flame graphs de antes e depois.

- [ ] Sei o que o profiling contínuo responde que métricas e traces não respondem
- [ ] Sei comparar flame graphs entre versões
- [ ] Sei ler um flame graph
- [ ] Sei o que é o viés de safepoint e o que o JFR do Java 25 mudou
- [ ] Sei que o sinal de profiles do OpenTelemetry ainda não é estável

**Versões verificadas em nov/2026:** Java 25 (JFR: JEP 509, 518 e 520), Grafana Pyroscope, async-profiler 4, OpenTelemetry (profiles em desenvolvimento)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-28 — Continuous profiling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-28-continuous-profiling.md)

---

[← 17.9 Gestão de incidentes](09-gestao-de-incidentes.md) · [← Índice](README.md)

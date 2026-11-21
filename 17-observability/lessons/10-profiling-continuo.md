# 17.10 Profiling contínuo

Métricas dizem **que** a CPU subiu; traces dizem **qual requisição** ficou lenta. O **profiling contínuo** diz **qual linha de código** está consumindo o recurso. Ele coleta amostras de CPU, alocação de memória e espera por locks de todas as instâncias em produção, o tempo todo, com custo baixo (em geral entre 1% e 2%), e permite ver flame graphs de qualquer período e de qualquer serviço.

Perguntas que ele responde e que as métricas não respondem:

- "Por que a CPU subiu 30% depois do deploy de ontem?" → compare os flame graphs de antes e depois do deploy (diff).
- "O que está gerando tanto lixo para o GC?" → profile de alocação.
- "Por que este endpoint ficou lento só em produção?" → profile de wall clock filtrado pelo endpoint (algumas ferramentas ligam profiles a traces).
- "Quanto custa, em CPU, a serialização JSON no serviço inteiro?" → somar os quadros de um pacote.

Ferramentas: **Grafana Pyroscope** (open source, integrado ao Grafana), o **JFR** rodando continuamente com as gravações enviadas para análise, e os profilers de fornecedores de APM. Para Java, o **async-profiler** (tópico 2) é a base de várias delas.

**Como ler um flame graph?** Cada retângulo é um método; a largura é a proporção das amostras em que ele estava na pilha (o tempo de CPU ou as alocações que ele e os métodos chamados por ele consumiram); a altura é a profundidade da pilha. Procure os retângulos **largos**, especialmente os do topo (onde o trabalho realmente acontece). A ordem horizontal é alfabética, não temporal.

**Por que o custo é tão baixo?** O profiler não instrumenta cada método: ele tira "fotografias" das pilhas das threads algumas dezenas de vezes por segundo. Com milhares de amostras por minuto, o resultado é estatisticamente preciso sem desacelerar a aplicação, ao contrário de profilers que medem cada chamada.

**Exercício:** adicione o Pyroscope ao projeto integrador. Faça uma mudança que piore a performance de propósito (por exemplo, criar um `ObjectMapper` novo a cada requisição) e encontre a causa comparando os flame graphs de antes e depois.

- [ ] Sei o que o profiling contínuo responde que métricas e traces não respondem
- [ ] Sei comparar flame graphs entre versões
- [ ] Sei ler um flame graph

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-28 — Continuous profiling](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-28-continuous-profiling.md)

---

[← 17.9 Gestão de incidentes](09-gestao-de-incidentes.md) · [← Índice](README.md)

# 18.1 Integração contínua

Integração contínua (CI) é a prática de integrar o código de todo o time no ramo principal **várias vezes por dia**, com build e testes automáticos a cada push. O nome vem do problema que ela resolve: quando cada pessoa trabalha isolada por semanas, a integração no final é longa, dolorosa e cheia de conflitos e bugs que ninguém consegue atribuir a uma mudança específica.

As regras práticas:

1. **Integre pelo menos uma vez por dia** no ramo principal.
2. **Todo push dispara build e testes** automaticamente.
3. **O build deve ser rápido**: menos de 10 minutos é uma boa meta. Feedback lento faz as pessoas acumularem mudanças e o ciclo se perde.
4. **Build quebrado no ramo principal é prioridade** do time inteiro, acima de qualquer funcionalidade: corrija ou reverta em minutos.
5. **Ninguém faz merge sem o pipeline verde.**

**Por que integrar com tanta frequência, se dá mais trabalho?** Porque o custo de integrar cresce mais que proporcionalmente com o tempo longe do ramo principal: dois dias de mudanças se integram em minutos; duas semanas, em dias, com conflitos que ninguém consegue resolver sem reler tudo. Integrar pouco e sempre transforma um grande problema ocasional em muitos problemas minúsculos.

**CI não é a ferramenta, é a prática.** Ter o GitHub Actions rodando testes num branch que fica três semanas aberto não é integração contínua: o código não está sendo integrado.

Se o pipeline é lento, ataque as causas mais comuns:

| Causa | Solução |
| --- | --- |
| Baixar dependências a cada build | Cache de dependências (Maven, Gradle) entre execuções |
| Testes em sequência | Testes em paralelo (Surefire com `forkCount`, Gradle com `maxParallelForks`); dividir a suíte entre vários jobs |
| Um container do Testcontainers por classe | Um container compartilhado por toda a suíte (tópico 5) |
| Contexto do Spring recriado muitas vezes | Configurações de teste uniformes para reaproveitar o contexto em cache |
| Monorepo testando tudo | Rodar só o que mudou e o que depende disso |
| Testes lentos e instáveis (flaky) | Medir, isolar e corrigir; um teste instável destrói a confiança no pipeline |

**Testes instáveis merecem atenção especial.** Um teste que falha às vezes sem motivo ensina o time a apertar "rodar de novo" sem olhar, e o dia em que a falha for real ninguém vai perceber (aula 5.1). Quando um teste instável aparece, coloque-o em quarentena (fora do caminho que bloqueia o merge, mas ainda rodando e reportando) e corrija com prioridade. As causas mais comuns: dependência de horário (aula 5.4), ordem de execução, esperas fixas em código assíncrono (aula 5.11) e estado compartilhado entre testes.

**Exercício:** meça o tempo de cada etapa do pipeline de um serviço do seu trabalho (ou do projeto integrador). Aplique as três otimizações de maior impacto e registre o tempo antes e depois.

- [ ] Sei as práticas que definem integração contínua
- [ ] Sei acelerar um pipeline lento
- [ ] Trato build quebrado como prioridade
- [ ] Coloco testes instáveis em quarentena e corrijo com prioridade

---

[← Índice](README.md) · [18.2 Estratégias de branch →](02-estrategias-de-branch.md)

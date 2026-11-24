# 20.9 Lei de Conway

A Lei de Conway diz que organizações que desenham sistemas acabam produzindo sistemas cuja estrutura **copia a estrutura de comunicação da organização**. Se três times trabalham num sistema, ele tende a ter três grandes partes; se dois times quase não conversam, a integração entre as partes deles será fraca e problemática; se uma equipe central aprova todas as mudanças de banco, o banco vira um gargalo compartilhado.

Consequências práticas:

- **Arquitetura e organização dos times precisam ser pensadas juntas.** Uma divisão em serviços que não corresponde à divisão dos times gera coordenação constante, e a arquitetura tende a voltar a refletir a organização.
- A **manobra de Conway inversa** muda deliberadamente a estrutura dos times para obter a arquitetura desejada: se queremos um serviço de pagamentos independente, criamos um time dono de pagamentos.
- **Carga cognitiva:** um time só consegue ser dono de um pedaço de sistema que cabe na sua capacidade de entender e operar.

O livro *Team Topologies* (Matthew Skelton e Manuel Pais) organiza isso em quatro tipos de time e três modos de interação:

| Tipo de time | Papel |
| --- | --- |
| Stream-aligned | Alinhado a um fluxo de valor do negócio (acordos, portal do devedor); entrega de ponta a ponta. A maioria dos times |
| Plataforma | Fornece serviços internos como produto (CI/CD, Kubernetes, observabilidade), para reduzir a carga dos outros times |
| Enabling | Especialistas que ajudam outros times a adquirir uma capacidade (segurança, testes), por um tempo |
| Complicated subsystem | Cuida de uma parte que exige conhecimento muito especializado (um motor de cálculo de risco) |

Modos de interação: **colaboração** (trabalhar juntos por um período), **X-as-a-Service** (consumir algo pronto, com pouca coordenação) e **facilitação** (um time ajuda o outro a aprender).

**Por que isso acontece?** Porque cada fronteira entre times é uma fronteira de comunicação: dentro de um time, as pessoas conversam o tempo todo e mudam juntas o que precisam; entre times, cada mudança exige alinhamento, prioridades diferentes e espera. O sistema "aprende" a ter interfaces estáveis onde a comunicação é cara (entre times) e acoplamento forte onde ela é barata (dentro do time). Uma fronteira de serviço que corta um time ao meio, ou um serviço dividido entre três times, briga com essa força o tempo todo.

Um staff engineer que propõe uma mudança de arquitetura ignorando a estrutura dos times provavelmente vai falhar, por melhor que seja o desenho técnico.

**A ponte com o DDD.** É a mesma ideia da aula 21.4: um bounded context tem um único time responsável. Na prática, **contexto ≈ time ≈ módulo ou serviço**. Quando essas três fronteiras coincidem, a comunicação e o código mudam juntos; quando não coincidem (um contexto dividido entre times, ou um time dono de vários contextos sem relação), a Lei de Conway cobra a diferença.

**Exercício:** desenhe o mapa dos times da sua área e dos sistemas que cada um mantém. Identifique onde a arquitetura reflete a organização, onde a contradiz (sistemas compartilhados por vários times, times que dependem constantemente de outros) e proponha uma mudança, técnica ou organizacional.

- [ ] Sei explicar a Lei de Conway e a manobra inversa
- [ ] Conheço os tipos de time e os modos de interação do Team Topologies
- [ ] Considero a estrutura dos times ao propor arquitetura
- [ ] Sei explicar por que as fronteiras entre times viram fronteiras no sistema
- [ ] Sei relacionar bounded context, time e módulo/serviço

---

[← 20.8 Serverless](08-serverless.md) · [← Índice](README.md) · [20.10 Granularidade de serviços →](10-granularidade-de-servicos.md)

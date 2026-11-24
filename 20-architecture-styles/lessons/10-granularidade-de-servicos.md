# 20.10 Granularidade de serviços

Definir o tamanho certo de um serviço é uma das decisões mais difíceis. O livro *Software Architecture: The Hard Parts* organiza a decisão em forças opostas.

**Forças para separar (desintegradores):**

- **Escopo e função** diferentes e pouco relacionados.
- **Volatilidade:** partes que mudam com frequências muito diferentes (as regras de cálculo mudam toda semana; o cadastro quase nunca).
- **Escala e throughput** muito diferentes.
- **Tolerância a falhas:** isolar uma parte instável ou crítica.
- **Segurança:** isolar dados sensíveis (pagamentos, dados bancários) com controles mais rígidos.
- **Extensibilidade:** um ponto onde novas variações são adicionadas com frequência.

**Forças para juntar (integradores):**

- **Transações ACID** necessárias entre as partes.
- **Fluxos de trabalho** com muita comunicação síncrona entre elas.
- **Dados compartilhados** que as duas partes leem e escrevem.
- **Código compartilhado** que muda junto.

A **carga cognitiva** do time (aula 20.9) atravessa as duas listas: um serviço maior do que o time consegue entender e operar é motivo para separar, e muitos serviços minúsculos nas costas de um time pequeno são motivo para juntar.

A pergunta prática para cada fronteira proposta: **se separar, quantas chamadas de rede, quanta coordenação de deploy e quanta consistência eventual isso cria? E o que se ganha em troca?** Se duas partes sempre mudam juntas e são implantadas juntas, provavelmente são um só serviço, mesmo que pareçam conceitualmente diferentes.

**Granular demais ou de menos?** Serviços grandes demais voltam a ter os problemas do monólito sem fronteiras: vários times no mesmo código, deploys disputados. Serviços pequenos demais ("nanosserviços") multiplicam chamadas de rede, deploys coordenados e consistência eventual para resolver problemas que uma chamada de método resolveria. Na dúvida, comece maior (com módulos internos bem separados, aula 20.5): juntar serviços que deveriam ser um só é bem mais difícil que extrair um módulo bem delimitado. Entre o monólito e os microsserviços existe um meio-termo maduro, a **service-based architecture** (Mark Richards): poucos serviços de **granularidade grossa** (em geral de 4 a 12, orientação do autor), implantados separadamente, muitas vezes ainda com um banco compartilhado, cada um com módulos internos bem separados. Para muitos times, é a resposta certa a "nem monólito, nem microsserviços".

```text
Candidato: separar "cálculo de encargos" de "acordos"?
  Separar:   cálculo muda toda semana (volatilidade); pode ser reutilizado por outros produtos
  Juntar:    toda proposta de acordo precisa do cálculo, de forma síncrona e consistente;
             os dados da dívida são lidos pelos dois
  Decisão:   manter juntos como módulos separados no mesmo serviço (fronteira interna clara),
             e reavaliar se outro produto realmente passar a usar o cálculo.
```

**Exercício:** escolha duas fronteiras de serviço do seu trabalho (ou do projeto integrador) e analise cada uma pelas forças de separação e de junção, chegando a uma recomendação escrita no formato do exemplo acima.

- [ ] Sei usar as forças de separação e de junção para decidir
- [ ] Sei reconhecer serviços que deveriam ser um só
- [ ] Sei por que, na dúvida, começar com serviços maiores e módulos bem separados
- [ ] Sei apresentar a service-based architecture como alternativa intermediária e considerar a carga cognitiva do time

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-05 — Service granularity review](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-05-service-granularity-review.md)

---

[← 20.9 Lei de Conway](09-lei-de-conway.md) · [← Índice](README.md)

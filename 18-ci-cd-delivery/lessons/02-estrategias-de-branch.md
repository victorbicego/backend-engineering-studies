# 18.2 Estratégias de branch

**GitFlow** usa ramos de longa duração (`develop`, `release/*`, `hotfix/*`) além do `main`. Faz sentido para software com versões instaladas pelos clientes e várias versões mantidas ao mesmo tempo. Para serviços web com deploy contínuo, gera merges grandes e lentos, conflitos frequentes e atraso entre escrever o código e vê-lo em produção.

**Trunk-based development** usa ramos curtos (de horas a um ou dois dias) que voltam rápido ao ramo principal, sempre pronto para ir a produção. Funcionalidades incompletas ficam no código, mas escondidas atrás de **feature flags** (aula 18.5). As pesquisas do programa DORA associam trunk-based development a times de alto desempenho.

**Mas código incompleto em produção não é perigoso?** Desligado atrás de uma flag, ele não é executado. O risco que se elimina (merges enormes, integração tardia, bugs que só aparecem quando tudo se junta) é maior que o risco que se cria (uma flag mal configurada). E, com testes cobrindo os dois estados da flag, o risco que sobra é pequeno.

Para que isso funcione, os **pull requests precisam ser pequenos**:

| Pull request pequeno (até cerca de 200 a 400 linhas) | Pull request grande (2.000 linhas) |
| --- | --- |
| Revisado em minutos, com atenção | Revisado em dias, superficialmente ("LGTM") |
| Risco baixo e fácil de reverter | Risco alto e difícil de isolar o problema |
| Conflitos raros | Conflitos frequentes |

Técnicas para dividir trabalho grande: entregar primeiro a refatoração preparatória, depois a funcionalidade; entregar camada por camada (o contrato da API e o modelo, depois a lógica, depois a integração), tudo atrás de uma flag; e usar branch by abstraction (tópico 22) para substituições internas.

**E a revisão de código, num fluxo tão rápido?** Pull requests pequenos são justamente o que permite uma revisão de verdade. Combine um tempo de resposta esperado para revisões (por exemplo, no mesmo dia), revisões focadas no que a automação não verifica (design, regras de negócio, riscos), e pair ou mob programming para mudanças em que a revisão síncrona funciona melhor.

**Exercício:** analise os últimos 20 pull requests do seu time: tamanho, tempo até o primeiro review e tempo até o merge. Divida a próxima funcionalidade que você for implementar em pelo menos quatro pull requests independentes, cada um podendo ir a produção.

- [ ] Sei os trade-offs entre GitFlow e trunk-based
- [ ] Trabalho com pull requests pequenos
- [ ] Sei dividir uma funcionalidade grande em entregas pequenas
- [ ] Sei por que código incompleto atrás de uma flag é mais seguro que um branch longo

---

[← 18.1 Integração contínua](01-integracao-continua.md) · [← Índice](README.md) · [18.3 Anatomia de um pipeline →](03-anatomia-de-um-pipeline.md)

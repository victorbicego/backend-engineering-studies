# 5.2 Pirâmide e outras formas

Diferentes tipos de teste custam e protegem de formas diferentes. Os modelos "pirâmide" e "troféu" são formas de decidir **quanto** de cada tipo escrever. Eles discordam em detalhes, mas concordam no essencial: a maior parte da confiança deve vir de testes rápidos e confiáveis, e testes lentos e frágeis devem ser poucos.

## Pirâmide e troféu

A **pirâmide de testes** clássica (popularizada por Mike Cohn) sugere muitos testes unitários (rápidos e isolados), menos testes de integração (componentes reais juntos) e poucos testes ponta a ponta (lentos e frágeis).

O **troféu de testes** (de Kent C. Dodds) sugere dar mais peso aos testes de integração, porque eles dão mais confiança por teste e resistem melhor a refatorações: testam o comportamento como o usuário (ou o cliente da API) o vê, sem depender da estrutura interna.

Uma ressalva sobre o troféu: ele nasceu no mundo front-end, e suas camadas são outras (análise estática e tipos na base, depois unitário, integração e ponta a ponta). "Integração" ali significa "vários componentes juntos, com poucos mocks", que não é o mesmo que a "integração" da tabela mais abaixo (código de verdade falando com banco, Kafka ou HTTP). Ao importar o desenho para o backend, traduza os termos.

Os dois têm razão em contextos diferentes. Em serviços backend com muita regra de negócio, testes unitários do domínio são baratos e valiosos. Em serviços com pouca regra e muita integração (um serviço que recebe uma requisição, consulta o banco e devolve), os testes de integração são os que realmente encontram bugs.

## Honeycomb e ice-cream cone

O **honeycomb** (favo de mel), descrito pelo Spotify para microsserviços, leva o raciocínio do troféu ao extremo: poucos testes de detalhes de implementação (num microsserviço pequeno, a complexidade está nas interações, não na lógica interna), **muitos testes de integração** do serviço isolado (com o banco real e os vizinhos simulados) e poucos testes "integrados" que sobem vários serviços juntos. Os contratos entre serviços (aula 5.6) entram para cobrir o que os testes integrados cobririam, sem o custo deles.

O **ice-cream cone** (casquinha de sorvete) é o antipadrão: poucos testes unitários, alguns de integração e uma montanha de testes ponta a ponta ou manuais no topo. Suítes assim são lentas, intermitentes e caras; o time perde a confiança nelas e volta a testar à mão. Se a sua forma parece uma casquinha, o caminho é puxar a cobertura para baixo, um fluxo por vez.

## O que significa "unitário"

Existem duas escolas, e muita confusão vem daí:

- **Escola clássica (Detroit):** a "unidade" é um **comportamento**, que pode envolver várias classes do domínio trabalhando juntas. Só dependências externas e compartilhadas (banco, rede, relógio) são substituídas.
- **Escola de Londres (mockist):** a "unidade" é **uma classe**, e todas as suas dependências são mockadas.

A escola clássica produz testes mais resistentes a refatorações, porque mudar como as classes do domínio colaboram não quebra os testes. É a abordagem recomendada nestas aulas (aula 5.4).

## Um equilíbrio para serviços backend

| Tipo | O que testa | Ferramentas | Quantidade |
| --- | --- | --- | --- |
| Unitário | Regras de domínio puras: cálculos, validações, transições de estado | JUnit, AssertJ | Muitos |
| Integração | Repositórios com o banco real, consumidores Kafka, endpoints com a aplicação inteira | Testcontainers, `@SpringBootTest`, MockMvc | Vários |
| Contrato | Compatibilidade entre serviços | Pact, Spring Cloud Contract | Um por integração |
| Arquitetura | Regras de dependência entre camadas e módulos | ArchUnit, Spring Modulith | Poucos, abrangentes |
| Ponta a ponta | Os 3 a 5 fluxos mais críticos do negócio | Testes de API num ambiente completo | Poucos |

Os testes ponta a ponta são poucos não porque sejam inúteis, mas porque são lentos, dependem de muitos componentes ao mesmo tempo (e por isso falham por motivos alheios ao que testam) e, quando falham, não dizem onde está o problema. Eles verificam que as peças estão ligadas corretamente; as regras em si são testadas mais abaixo.

## A pergunta que guia a escolha

**Qual é o teste mais barato que me dá confiança suficiente nesta mudança?**

- Um cálculo de juros com muitos casos precisa de testes unitários detalhados: são instantâneos e cobrem todos os limites.
- Uma consulta complexa precisa de um teste de integração com o banco real. Um mock do repositório não testaria nada: o risco está justamente no SQL.
- Um endpoint novo precisa de um teste da camada web (status, validação, formato de erro) e de um teste de integração do fluxo principal.
- A integração com outro serviço precisa de um contrato.

## O tempo da suíte importa

Uma suíte lenta muda o comportamento do time: as pessoas rodam menos, juntam mudanças maiores antes de testar e descobrem problemas mais tarde. Acompanhe o tempo de cada grupo de testes e trate uma suíte que cresce de 3 para 15 minutos como um problema (aula 5.5 e aula 18.1). Separar testes unitários e de integração em fases diferentes do build permite rodar os rápidos a cada mudança e os lentos antes do push.

**Exercício:** conte quantos testes de cada tipo existem num serviço do seu trabalho e meça quanto tempo cada grupo leva. Escreva em meia página se o equilíbrio está bom e o que você mudaria.

- [ ] Sei explicar a pirâmide, o troféu e o honeycomb, e quando cada um faz mais sentido
- [ ] Reconheço o ice-cream cone como antipadrão
- [ ] Sei a diferença entre as escolas clássica e de Londres
- [ ] Sei definir o equilíbrio de tipos de teste para um serviço
- [ ] Sei escolher o teste mais barato que dá confiança suficiente

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-21 — Quality gate with SonarQube Cloud as a required check](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-21-quality-gate-with-sonarqube-cloud-as-a-required-check.md)

---

[← 5.1 Para que servem os testes](01-para-que-servem-os-testes.md) · [← Índice](README.md) · [5.3 Bons testes unitários →](03-bons-testes-unitarios.md)

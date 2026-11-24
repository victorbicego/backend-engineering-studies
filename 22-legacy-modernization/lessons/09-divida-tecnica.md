# 22.9 Dívida técnica

Dívida técnica é o custo futuro de atalhos tomados no presente: como uma dívida financeira, ela cobra "juros" (cada mudança naquela área fica mais lenta e arriscada) até ser paga. A metáfora é de Ward Cunningham, que a usou originalmente para o código que não reflete mais o que o time entende do problema (e não para "código sujo de propósito"); no uso comum, virou "atalho".

O **quadrante de Martin Fowler** classifica a dívida em dois eixos (deliberada × inadvertida, imprudente × prudente):

|  | Imprudente | Prudente |
| --- | --- | --- |
| **Deliberada** | "Não temos tempo para design" | "Vamos lançar agora e lidar com as consequências depois", consciente e com plano |
| **Inadvertida** | "O que é arquitetura em camadas?" | "Agora sabemos como deveríamos ter feito" (aprendizado natural) |

Nem toda dívida precisa ser paga. Dívida em código que **ninguém mexe** quase não cobra juros. A dívida que importa é a que está no caminho do que o negócio quer fazer a seguir.

**Dívida técnica não é sinônimo de código ruim.** Muitas vezes é uma decisão consciente e correta (o quadrante prudente e deliberado): lançar antes, aprender com os usuários, e melhorar depois. O problema não é ter dívida, é não saber que ela existe, não saber quanto ela custa, e nunca pagá-la.

**Como convencer a gestão?** Traduzindo para custos e riscos que ela já acompanha: "cada mudança no cálculo de juros leva 3 semanas em vez de 3 dias, e o roadmap tem 5 mudanças desse tipo neste semestre"; "os dois últimos incidentes com cobranças erradas vieram desse módulo". "O código está feio" não convence ninguém (tópico 27).

Para priorizar:

1. **Registre** os itens num lugar visível (um quadro, issues com uma etiqueta), com a área afetada e o problema.
2. **Estime o custo atual** de cada um: horas perdidas por mês, incidentes causados, lentidão para entregar funcionalidades naquela área, riscos de segurança ou regulatórios.
3. **Cruze com o roadmap:** a área vai receber muitas mudanças nos próximos meses?
4. **Pague junto com o trabalho de produto** sempre que possível ("para lançar o novo tipo de acordo, primeiro refatoramos o cálculo"), e reserve uma parte da capacidade do time (uma heurística comum, sem fonte rigorosa, é 15% a 20%; ajuste ao seu caso) para o resto.

Quando a dívida é de arquitetura (acoplamento entre módulos, fronteiras erradas), ela tem tratamento próprio: veja a aula 24.9.

**Exercício:** monte o registro de dívida técnica do seu time com pelo menos 10 itens, com custo estimado e relação com o roadmap. Escolha os três de maior retorno e escreva a proposta para a gestão (tópico 27).

- [ ] Sei classificar dívida técnica
- [ ] Sei estimar o custo de uma dívida para priorizá-la
- [ ] Sei combinar o pagamento da dívida com o trabalho de produto
- [ ] Sei apresentar dívida técnica em termos de custo e risco para o negócio

---

[← 22.8 Decomposição de monólitos](08-decomposicao-de-monolitos.md) · [← Índice](README.md) · [22.10 Gerenciar uma migração longa →](10-gerenciar-uma-migracao-longa.md)

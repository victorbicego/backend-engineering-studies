# 24.9 Dívida técnica arquitetural

A dívida **arquitetural** costuma ser a mais cara: acoplamentos entre serviços, bancos compartilhados, fronteiras de módulos erradas, tecnologia obsoleta no núcleo, falta de isolamento de falhas. Ela raramente é visível para a gestão, porque não aparece como bug: aparece como **lentidão para entregar**, **incidentes recorrentes**, **custos altos** e **dificuldade de contratar** para tecnologias antigas.

**Por que ela costuma ser a mais cara?** Porque afeta tudo o que passa por ela, e porque corrigi-la exige coordenar vários times e mover dados (tópico 22). Uma dívida de código fica numa classe; uma dívida arquitetural (um banco compartilhado, uma fronteira errada) aparece em cada funcionalidade nova, em cada deploy coordenado, em cada incidente que cruza serviços. E ela cresce: cada nova funcionalidade construída sobre a fronteira errada a deixa mais cara de corrigir.

## Juros, principal e o quadrante

Na metáfora de Ward Cunningham, a dívida tem um **principal** (o esforço para corrigir) e **juros** (o custo extra que você paga a cada mudança que passa por ela). Essa distinção decide quase tudo: uma dívida com principal alto e juros baixos (um módulo feio, mas estável, que ninguém altera há dois anos) **não precisa ser paga**, porque os juros são praticamente zero. Já uma dívida no caminho de toda funcionalidade nova cobra juros todo mês, e é ali que pagar compensa.

Martin Fowler propõe um quadrante para a **origem** da dívida, útil para conversas sem culpa:

| | Imprudente | Prudente |
|---|---|---|
| **Deliberada** | "não temos tempo para design" | "lançamos agora e pagamos depois, sabendo o custo" |
| **Inadvertida** | "o que é separar camadas?" | "agora sabemos como deveríamos ter feito" |

A dívida prudente e deliberada é uma ferramenta legítima, como um empréstimo para lançar antes da concorrência, **desde que registrada** e com plano de pagamento. A prudente e inadvertida é inevitável: o time aprende sobre o domínio enquanto constrói, e a arquitetura certa só fica clara depois.

## Torná-la visível e tratável

1. **Registre** cada item num registro de dívida arquitetural, com a área afetada e o problema. O registro é um **documento vivo** (um arquivo em `docs/divida/` ou um quadro), que muda à medida que os itens evoluem; por isso, ele não pode ser um ADR, que é imutável depois de aceito (aula 24.2). Escreva um ADR quando a **decisão de pagar** for tomada: ele registra o porquê e a abordagem escolhida.
2. **Meça o impacto** com dados: o tempo médio de entrega de funcionalidades naquela área comparado com as outras; incidentes relacionados nos últimos meses; custo de infraestrutura; risco de segurança ou regulatório; esforço extra relatado pelos times. A **análise de hotspots** do histórico do Git ajuda a separar juros de principal: arquivos com muitas mudanças **e** alta complexidade são onde os juros estão sendo pagos, e arquivos que mudam sempre juntos, apesar de estarem em módulos diferentes (*co-change*), revelam fronteiras erradas. Ferramentas como o CodeScene automatizam isso; um `git log --format= --name-only | sort | uniq -c | sort -rn` já dá uma primeira lista.
3. **Proponha a solução com custo**: esforço estimado, riscos, e como ela seria feita de forma incremental (tópico 22).
4. **Conecte ao roadmap:** mostre quais iniciativas de produto a correção destrava ou acelera.
5. **Apresente em termos de negócio** (aula 27.5): risco, custo e velocidade, não "o código está ruim".

```text
Item: o serviço de cobrança e o de faturamento compartilham o mesmo banco
  Impacto medido:  14 incidentes no ano causados por mudanças de schema de um time que quebraram o outro;
                   deploys coordenados entre os dois times (lead time médio de 9 dias, contra 2 nas outras áreas)
  Proposta:        separar os dados em 3 etapas reversíveis (tópico 22), cerca de 6 semanas de 2 pessoas
  Destrava:        o novo produto de parcelamento previsto para o 2º trimestre, que depende de mudanças nos dois
```

**Exercício:** escolha o maior problema arquitetural do sistema em que você trabalha e escreva uma ficha no formato acima, com dados reais de impacto. Use-a para uma conversa com o seu gestor ou com o product manager.

- [ ] Sei registrar e medir dívida arquitetural
- [ ] Sei apresentá-la em termos de negócio, ligada ao roadmap
- [ ] Sei explicar por que a dívida arquitetural cresce com cada funcionalidade nova
- [ ] Sei separar juros de principal, e quando **não** pagar uma dívida
- [ ] Sei por que o registro de dívida é vivo e o ADR registra só a decisão de pagar

---

[← 24.8 Governança leve](08-governanca-leve.md) · [← Índice](README.md)

# 24.9 Dívida técnica arquitetural

A dívida **arquitetural** é a mais cara de todas: acoplamentos entre serviços, bancos compartilhados, fronteiras de módulos erradas, tecnologia obsoleta no núcleo, falta de isolamento de falhas. Ela raramente é visível para a gestão, porque não aparece como bug: aparece como **lentidão para entregar**, **incidentes recorrentes**, **custos altos** e **dificuldade de contratar** para tecnologias antigas.

**Por que ela é a mais cara?** Porque afeta tudo o que passa por ela, e porque corrigi-la exige coordenar vários times e mover dados (tópico 22). Uma dívida de código fica numa classe; uma dívida arquitetural (um banco compartilhado, uma fronteira errada) aparece em cada funcionalidade nova, em cada deploy coordenado, em cada incidente que cruza serviços. E ela cresce: cada nova funcionalidade construída sobre a fronteira errada a deixa mais cara de corrigir.

Para torná-la visível e tratável:

1. **Registre** cada item num registro de dívida arquitetural (pode ser uma seção dos ADRs ou um quadro), com a área afetada e o problema.
2. **Meça o impacto** com dados: o tempo médio de entrega de funcionalidades naquela área comparado com as outras; incidentes relacionados nos últimos meses; custo de infraestrutura; risco de segurança ou regulatório; esforço extra relatado pelos times.
3. **Proponha a solução com custo**: esforço estimado, riscos, e como ela seria feita de forma incremental (tópico 22).
4. **Conecte ao roadmap:** mostre quais iniciativas de produto a correção destrava ou acelera.
5. **Apresente em termos de negócio** (tópico 27): risco, custo e velocidade, não "o código está ruim".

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

---

[← 24.8 Governança leve](08-governanca-leve.md) · [← Índice](README.md)

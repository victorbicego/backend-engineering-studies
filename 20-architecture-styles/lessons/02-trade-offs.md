# 20.2 Trade-offs

Atributos de qualidade competem entre si:

| Ganhar em... | Normalmente custa... |
| --- | --- |
| Consistência forte | Disponibilidade e latência (tópico 10) |
| Segurança extra (mais verificações, mais etapas) | Usabilidade e desempenho |
| Flexibilidade (configurável, genérico) | Simplicidade |
| Distribuição (microsserviços) | Facilidade de operar, de depurar e de manter consistência |
| Desempenho extremo (cache, desnormalização) | Consistência e manutenibilidade |
| Disponibilidade multi-região | Custo e complexidade |

Mark Richards e Neal Ford resumem isso como a **primeira lei da arquitetura de software: tudo é um trade-off**. Se você acha que encontrou uma solução sem nenhum custo, provavelmente ainda não identificou qual é o custo. E a segunda lei: **o porquê é mais importante que o como**.

**Como saber o custo escondido?** Algumas perguntas ajudam: o que acontece quando isso falhar? Quem vai operar isso às três da manhã? Como isso vai ser testado? O que fica mais difícil de mudar depois? Quanto isso custa por mês daqui a dois anos, com o dobro do volume? Se nenhuma resposta incomoda, provavelmente a análise ainda não foi longe o bastante.

Na prática:

1. Escolha os **3 ou 4 atributos mais importantes** para aquele sistema (não dá para otimizar tudo).
2. Avalie as opções por esses atributos.
3. Aceite **conscientemente** o custo nos outros.
4. **Registre por escrito** a decisão e o motivo (tópico 24). O "porquê" de uma escolha é a primeira coisa que se perde quando as pessoas mudam de time.

Uma forma útil de comparar opções é uma tabela com os atributos priorizados nas linhas e as opções nas colunas, mas cuidado com somar notas: a decisão continua sendo de julgamento, e a tabela serve para tornar o raciocínio visível, não para substituí-lo.

**E quando dois atributos importantes conflitam?** É normal, e a decisão precisa vir de quem conhece o negócio: "preferimos que o portal fique alguns minutos fora a correr o risco de cobrar em duplicidade" é uma escolha de negócio (consistência sobre disponibilidade), que a engenharia deve explicitar e não tomar sozinha. O papel técnico é mostrar as opções e o custo real de cada uma, com números quando possível.

**Exercício:** escolha uma decisão de arquitetura recente do seu trabalho e escreva, em meia página, quais atributos ela favoreceu, quais ela prejudicou, e se o custo foi uma escolha consciente ou uma surpresa.

- [ ] Consigo explicar o custo de cada escolha que faço
- [ ] Priorizo poucos atributos de qualidade por sistema
- [ ] Levo conflitos entre atributos importantes para quem decide pelo negócio

---

[← 20.1 O que é arquitetura](01-o-que-e-arquitetura.md) · [← Índice](README.md) · [20.3 Arquitetura em camadas →](03-arquitetura-em-camadas.md)

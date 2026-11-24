# 22.1 Por que grandes reescritas fracassam

A proposta "vamos reescrever do zero, direito desta vez" é tentadora, e quase sempre dá errado. Os motivos:

- **Conhecimento escondido no código:** o sistema antigo contém anos de regras, exceções e correções de bugs que ninguém documentou. Elas só aparecem quando o sistema novo erra em produção ("o credor X sempre teve uma regra especial de juros para dívidas de antes de 2015").
- **O alvo se move:** o negócio não para enquanto você reescreve. O sistema antigo continua recebendo mudanças, e o novo precisa alcançá-lo, numa corrida que pode não ter fim.
- **Nenhum valor até o fim:** durante um ou dois anos, a empresa investe sem ver resultado. O projeto perde apoio, orçamento e pessoas no meio do caminho.
- **A virada é um salto enorme:** trocar tudo de uma vez é o tipo de mudança mais arriscado que existe, e voltar atrás é quase impossível.
- **O segundo sistema:** a tendência de colocar no sistema novo todas as ideias e generalizações que não couberam no antigo, deixando-o maior e mais complexo. É o "efeito do segundo sistema", descrito por Fred Brooks em *The Mythical Man-Month*.

O argumento ficou clássico no artigo *Things You Should Never Do, Part I*, de Joel Spolsky (2000), que chamou a reescrita total de um dos piores erros estratégicos que uma empresa de software pode cometer.

A alternativa é a **modernização incremental**: substituir o sistema em partes pequenas, cada uma entregue, medida, com valor visível e reversível. Durante a transição, o antigo e o novo convivem, e o antigo vai encolhendo até ser desligado. As próximas aulas são as técnicas que tornam isso possível.

**Reescrever nunca é a resposta?** Há casos em que é: um sistema pequeno, bem entendido, com testes que descrevem o comportamento; uma tecnologia que deixou de ter suporte e não permite mudança gradual; ou uma parte isolada que pode ser trocada de uma vez, com um plano de volta. Mesmo nesses casos, a pergunta é "dá para fazer em partes?", e quase sempre dá.

**"Legado" não é xingamento.** Um sistema legado normalmente é um sistema que deu certo: está em produção há anos, sustentando o negócio. O objetivo da modernização é reduzir o custo e o risco de mudá-lo, preservando o que ele faz bem, e não provar que quem o escreveu estava errado.

**Exercício:** se você conhece um sistema legado na sua empresa, escreva meia página respondendo: por que reescrevê-lo do zero seria arriscado? Quais regras escondidas você sabe (ou suspeita) que existem nele?

- [ ] Sei argumentar contra uma reescrita total com motivos concretos
- [ ] Sei o que é modernização incremental
- [ ] Sei reconhecer os poucos casos em que reescrever faz sentido

---

[← Índice](README.md) · [22.2 Entender antes de mudar →](02-entender-antes-de-mudar.md)

# 27.5 Dívida técnica como risco de negócio

A gestão não prioriza "código feio" nem "tecnologia antiga"; prioriza **risco, custo e velocidade**. A tradução é parte do seu trabalho:

| Em vez de | Diga |
| --- | --- |
| "O código de acordos está uma bagunça" | "Funcionalidades na área de acordos levam o dobro do tempo das outras áreas (média de 18 dias contra 9), e 3 das próximas 5 iniciativas mexem nela" |
| "Precisamos atualizar o Spring Boot" | "A versão atual deixa de receber correções de segurança em março; a partir daí, qualquer vulnerabilidade nova fica sem correção, o que é um risco de auditoria para os nossos credores do setor bancário" |
| "Os testes são ruins" | "Tivemos 4 incidentes no trimestre causados por regressões, com cerca de 2 horas de indisponibilidade cada, afetando cerca de X pagamentos" |
| "O banco compartilhado é um problema" | "Cada mudança de schema exige coordenar dois times, o que adiciona em média 1 semana a cada entrega dessas áreas" |

**E se eu não tiver os dados?** Comece a coletá-los agora: tempo de entrega por área (do histórico de tickets e do Git), incidentes por área (dos postmortems), tempo gasto em correções. Mesmo estimativas honestas do time ("na última funcionalidade, metade do tempo foi contornando o módulo X") são melhores que adjetivos. Na próxima conversa de planejamento, você terá números.

Algumas estratégias que funcionam:

- **Combine o pagamento da dívida com entregas de produto:** "para lançar o novo tipo de acordo, primeiro refatoramos o módulo de cálculo, o que também acelera as próximas três funcionalidades". É mais fácil aprovar e entrega valor visível.
- **Reserve uma parte da capacidade** do time para dívida e melhorias (muitos times usam de 15% a 20%), combinada com a gestão, em vez de negociar item por item.
- **Mostre o progresso** com as mesmas métricas que justificaram o investimento (o lead time da área caiu de 18 para 11 dias), para ganhar confiança para os próximos.

**Exercício:** pegue os três maiores itens de dívida técnica do seu time e reescreva cada um em linguagem de negócio, no formato da tabela, com dados reais. Use-os na próxima conversa de planejamento.

- [ ] Sei traduzir dívida técnica em risco, custo e velocidade
- [ ] Sei combinar dívida técnica com entregas de produto
- [ ] Sei começar a coletar dados quando ainda não os tenho

---

[← 27.4 Priorização](04-priorizacao.md) · [← Índice](README.md) · [27.6 Construir ou comprar →](06-construir-ou-comprar.md)

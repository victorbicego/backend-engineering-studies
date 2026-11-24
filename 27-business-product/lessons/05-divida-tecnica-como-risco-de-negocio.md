# 27.5 Dívida técnica como risco de negócio

A gestão não prioriza "código feio" nem "tecnologia antiga"; prioriza **risco, custo e velocidade**. A tradução é parte do seu trabalho:

| Em vez de | Diga |
| --- | --- |
| "O código de acordos está uma bagunça" | "Funcionalidades na área de acordos levam o dobro do tempo das outras áreas (média de 18 dias contra 9), e 3 das próximas 5 iniciativas mexem nela" |
| "Precisamos atualizar o Spring Boot" | "A linha do Spring Boot que usamos (4.0) deixa de receber correções de segurança gratuitas em dezembro de 2026; a partir daí, qualquer vulnerabilidade nova fica sem correção, o que é um risco de auditoria para os nossos credores do setor bancário. Migrar para a 4.1 leva cerca de X semanas; a alternativa é um contrato de suporte comercial" |
| "Os testes são ruins" | "Tivemos 4 incidentes no trimestre causados por regressões, com cerca de 2 horas de indisponibilidade cada, afetando cerca de X pagamentos" |
| "O banco compartilhado é um problema" | "Cada mudança de schema exige coordenar dois times, o que adiciona em média 1 semana a cada entrega dessas áreas" |

**De onde vem a data?** Da página de suporte do projeto (spring.io/projects/spring-boot, aba "Support"), que lista, para cada versão minor, o fim do suporte open source (em geral, pelo menos 12 meses a partir do lançamento, segundo a política publicada) e o fim do suporte comercial, vendido à parte. Consulte-a e cite a data real; confirme sempre na fonte, porque as datas podem ser ajustadas. O mesmo vale para Java, Kubernetes e bibliotecas: toda tecnologia tem um calendário de fim de suporte, e "deixa de receber correção em [data]" é o argumento mais forte para a dívida de atualização. A dívida arquitetural, mais difícil de datar, está na aula 24.9.

**Que tipo de dívida é essa?** O quadrante de Martin Fowler ajuda a conversar: a dívida pode ser **deliberada ou inadvertida** e **prudente ou imprudente**. "Entregamos assim para cumprir o prazo e pagamos depois" é dívida deliberada e prudente, e pode ser uma boa decisão; "não sabíamos que isso era um problema" é inadvertida. Misturar os dois tipos faz a gestão desconfiar de todo pedido.

**E se eu não tiver os dados?** Comece a coletá-los agora: tempo de entrega por área (do histórico de tickets e do Git), incidentes por área (dos postmortems), tempo gasto em correções. Mesmo estimativas honestas do time ("na última funcionalidade, metade do tempo foi contornando o módulo X") são melhores que adjetivos. Na próxima conversa de planejamento, você terá números.

Algumas estratégias que funcionam:

- **Combine o pagamento da dívida com entregas de produto:** "para lançar o novo tipo de acordo, primeiro refatoramos o módulo de cálculo, o que também acelera as próximas três funcionalidades". É mais fácil aprovar e entrega valor visível.
- **Reserve uma parte da capacidade** do time para dívida e melhorias (muitos times usam de 15% a 20%; é uma heurística de mercado, não uma regra medida: ajuste ao seu contexto), combinada com a gestão, em vez de negociar item por item.
- **Mostre o progresso** com as mesmas métricas que justificaram o investimento (o lead time da área caiu de 18 para 11 dias), para ganhar confiança para os próximos.

**Exercício:** pegue os três maiores itens de dívida técnica do seu time e reescreva cada um em linguagem de negócio, no formato da tabela, com dados reais. Use-os na próxima conversa de planejamento.

- [ ] Sei traduzir dívida técnica em risco, custo e velocidade
- [ ] Sei combinar dívida técnica com entregas de produto
- [ ] Sei começar a coletar dados quando ainda não os tenho
- [ ] Sei descobrir a data real de fim de suporte de uma tecnologia e usá-la como argumento
- [ ] Sei distinguir dívida deliberada de inadvertida (quadrante de Fowler)

**Versões verificadas em nov/2026:** Spring Boot 4.0 (suporte open source até dez/2026), 4.1 (até jul/2027); 3.5 já encerrado (jun/2026)

---

[← 27.4 Priorização](04-priorizacao.md) · [← Índice](README.md) · [27.6 Construir ou comprar →](06-construir-ou-comprar.md)

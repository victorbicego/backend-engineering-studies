# 27.2 Métricas de negócio e de produto

Métricas gerais que aparecem em quase toda empresa: receita, margem, custo de aquisição de clientes, retenção (churn), conversão, satisfação (NPS). Num negócio de cobrança, métricas típicas incluem:

| Métrica | O que mede |
| --- | --- |
| Taxa de recuperação | Quanto do valor em aberto é efetivamente recuperado |
| Tempo até o pagamento | Quantos dias, em média, entre o início da cobrança e o pagamento |
| Custo por caso | Quanto custa trabalhar um caso até o encerramento |
| Taxa de acordos cumpridos | Quantos acordos chegam até a última parcela |
| Resolução sem contato humano | Quantos casos se resolvem só pelos canais digitais |
| Contatos por caso | Quantas cartas, SMS e ligações são necessárias, em média |
| Reclamações | Indicador de qualidade e de risco regulatório e de reputação |
| RPC (*right party contact*) | Quantos contatos chegam à pessoa certa (e não a número errado ou terceiros) |
| PTP (*promise to pay*) e promessas cumpridas | Quantos contatos viram promessa de pagamento, e quantas promessas são de fato pagas |
| *Cost to collect* | Custo total da cobrança dividido pelo valor recuperado |
| *Roll rate* | Proporção de casos que passam de uma faixa de atraso para a seguinte (ex.: 30 → 60 dias) |
| *Liquidation rate* | Quanto da carteira foi liquidado num período (pago ou encerrado) |

**Cuidado com a definição.** "Taxa de recuperação" tem mais de uma versão: **bruta** ou **líquida** de custos, e calculada **por carteira** (tudo o que existe hoje) ou **por safra** (as dívidas que entraram num mesmo mês, acompanhadas ao longo do tempo). Os números não são comparáveis entre si; combine com o product manager qual definição o time usa e escreva-a junto do gráfico.

Métricas se dividem em **entrada** (o que o time controla, como contatos feitos ou tempo de resposta) e **saída** (o resultado, como valor recuperado), e muitas empresas escolhem uma **North Star**, a métrica única que melhor resume o valor entregue (por exemplo, valor recuperado com baixa taxa de reclamações). Frameworks como HEART (felicidade, engajamento, adoção, retenção, tarefa concluída) e AARRR (aquisição, ativação, retenção, receita, indicação) ajudam a escolher métricas de produto.

**Toda métrica de volume precisa de uma métrica de proteção** (*guardrail*): reclamações, contestações, cancelamentos de acordo. Pela lei de Goodhart, quando uma medida vira meta, ela deixa de ser boa medida: se o time otimiza só "recuperação" ou "contatos por caso", o caminho mais curto é a cobrança agressiva, exatamente o risco regulatório que a tabela lista em "Reclamações".

Pergunte ao seu product manager **quais métricas o seu time deve mover neste trimestre**, e acompanhe-as junto com as métricas técnicas. Quando uma entrega técnica afeta uma métrica de negócio, você tem a melhor evidência possível para a sua promoção e para os próximos investimentos:

```text
Evidência fraca:  "Implementei o novo fluxo de pagamento por débito direto."
Evidência forte:  "O novo fluxo de débito direto aumentou de 18% para 23% a proporção de acordos
                   com pagamento automático, e a taxa de acordos cumpridos subiu 6 pontos
                   percentuais nesses casos (dados de 3 meses, comparação com um grupo controle
                   sorteado aleatoriamente)."
```

O "sorteado" importa: se quem escolheu débito direto foi o devedor, os "casos com débito direto" já eram os que mais pagariam (**viés de seleção**), e o ganho de 6 pontos não seria efeito da sua entrega. Só a atribuição aleatória (ou uma análise cuidadosa que a substitua) permite afirmar causa.

Para conseguir evidências assim, é preciso **instrumentar** desde o início: eventos de negócio e métricas que permitam medir o efeito de cada entrega (tópico 17).

**Por que "grupo controle"?** Porque as métricas de negócio mudam por muitos motivos ao mesmo tempo (época do ano, perfil dos credores, economia). Comparar "antes e depois" pode atribuir à sua entrega um efeito que veio de outra coisa. Comparar com um grupo que não recebeu a mudança, no mesmo período (com uma feature flag, aula 18.5), isola o efeito (como dimensionar e ler esse experimento é o assunto da aula 27.7). Quando isso não for possível, seja honesto sobre a incerteza ("a taxa subiu no período, mas houve também uma campanha do credor").

**Exercício:** descubra as três métricas de negócio mais importantes para o seu time e onde elas são acompanhadas. Escolha uma entrega recente sua e tente medir o efeito dela numa dessas métricas; se não for possível, anote qual instrumentação faltou.

- [ ] Sei as métricas que o meu time deve mover
- [ ] Ligo minhas entregas a métricas de negócio
- [ ] Instrumento as entregas para conseguir medir o efeito
- [ ] Sei por que comparar com um grupo controle, e não só antes e depois
- [ ] Conheço os KPIs de cobrança (RPC, PTP, cost to collect, roll rate) e sei que "taxa de recuperação" precisa de definição
- [ ] Acompanho cada métrica de volume junto com uma métrica de proteção (guardrail)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-06 — Business metrics of the platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-06-business-metrics-of-the-platform.md)

---

[← 27.1 Como a empresa ganha dinheiro](01-como-a-empresa-ganha-dinheiro.md) · [← Índice](README.md) · [27.3 Custo de engenharia →](03-custo-de-engenharia.md)

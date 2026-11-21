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

Pergunte ao seu product manager **quais métricas o seu time deve mover neste trimestre**, e acompanhe-as junto com as métricas técnicas. Quando uma entrega técnica afeta uma métrica de negócio, você tem a melhor evidência possível para a sua promoção e para os próximos investimentos:

```text
Evidência fraca:  "Implementei o novo fluxo de pagamento por débito direto."
Evidência forte:  "O novo fluxo de débito direto aumentou de 18% para 23% a proporção de acordos
                   com pagamento automático, e a taxa de acordos cumpridos subiu 6 pontos
                   percentuais nesses casos (dados de 3 meses, comparação com o grupo controle)."
```

Para conseguir evidências assim, é preciso **instrumentar** desde o início: eventos de negócio e métricas que permitam medir o efeito de cada entrega (tópico 17).

**Por que "grupo controle"?** Porque as métricas de negócio mudam por muitos motivos ao mesmo tempo (época do ano, perfil dos credores, economia). Comparar "antes e depois" pode atribuir à sua entrega um efeito que veio de outra coisa. Comparar com um grupo que não recebeu a mudança, no mesmo período (com uma feature flag, aula 18.5), isola o efeito. Quando isso não for possível, seja honesto sobre a incerteza ("a taxa subiu no período, mas houve também uma campanha do credor").

**Exercício:** descubra as três métricas de negócio mais importantes para o seu time e onde elas são acompanhadas. Escolha uma entrega recente sua e tente medir o efeito dela numa dessas métricas; se não for possível, anote qual instrumentação faltou.

- [ ] Sei as métricas que o meu time deve mover
- [ ] Ligo minhas entregas a métricas de negócio
- [ ] Instrumento as entregas para conseguir medir o efeito
- [ ] Sei por que comparar com um grupo controle, e não só antes e depois

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-06 — Business metrics of the platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-06-business-metrics-of-the-platform.md)

---

[← 27.1 Como a empresa ganha dinheiro](01-como-a-empresa-ganha-dinheiro.md) · [← Índice](README.md) · [27.3 Custo de engenharia →](03-custo-de-engenharia.md)

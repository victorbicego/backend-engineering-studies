# 27.3 Custo de engenharia

Três custos que um sênior deve saber estimar, pelo menos em ordem de grandeza:

- **Infraestrutura:** quanto um serviço custa por mês e por transação (computação, banco, transferência de dados, logs e observabilidade, ferramentas pagas). As tags de custo e o Cost Explorer da nuvem (tópico 15) dão esses números.
- **Pessoas:** o tempo do time. Uma estimativa grosseira do custo de um desenvolvedor por mês (salário com encargos e custos indiretos; peça uma referência ao gestor) permite comparar opções: "construir isso internamente custa cerca de 4 meses de 2 pessoas; o serviço pronto custa X por ano".
- **Oportunidade:** o que **deixamos de fazer** enquanto fazemos isto. Frequentemente é o maior custo, e o mais esquecido. Seis semanas de refatoração significam seis semanas sem a funcionalidade que o negócio estava esperando.

Com esses números, uma proposta técnica vira uma proposta de negócio:

```text
Sem números:  "Precisamos refatorar o módulo de acordos, o código está muito difícil de manter."

Com números:  "A refatoração do módulo de acordos leva cerca de 6 semanas de 2 pessoas.
               Hoje, funcionalidades nessa área levam em média 18 dias, contra 9 nas demais,
               e 3 das 5 próximas iniciativas do roadmap mexem nela. Estimamos recuperar o
               investimento em cerca de 4 meses e reduzir os incidentes da área (4 no semestre)."
```

**Como chegar nos "4 meses"?** Pela fórmula do *payback*: `payback = custo da mudança ÷ benefício mensal`. No exemplo (números ilustrativos): a mudança custa 12 pessoa-semanas (6 semanas × 2 pessoas), cerca de 3 pessoa-meses. Se o lead time cai de 18 para 11 dias e o time entrega 2 funcionalidades por mês nessa área, o ganho é de cerca de 14 dias de trabalho de uma pessoa por mês, mais os incidentes evitados (4 no semestre, cerca de 2 horas de indisponibilidade e de trabalho de resposta cada). Convertendo tudo em pessoa-mês, o benefício mensal fica em torno de 0,75 pessoa-mês, e 3 ÷ 0,75 = 4 meses. A conta é aproximada, mas qualquer pessoa pode contestar cada premissa, e é isso que a torna útil.

**Quanto custa uma pessoa?** Use o **custo total do empregador**, não o salário líquido nem o bruto: na Alemanha, os encargos patronais e os custos indiretos (equipamento, escritório, benefícios) costumam acrescentar algo na faixa de 20% a 30% ou mais sobre o salário bruto (regra de bolso; não é medida). Peça ao gestor ou ao financeiro a faixa de custo por pessoa-mês usada internamente; ela quase sempre existe.

Custo por transação também ajuda decisões de produto: "cada carta impressa custa X; cada SMS, Y; cada e-mail, praticamente zero. Mudar a ordem da régua para começar pelo digital reduz o custo por caso em Z".

**Não é estranho calcular quanto custa o meu tempo?** Pode parecer, mas é o que torna comparações justas. "Vamos construir nosso próprio sistema de feature flags, é só um mês" parece barato até se somar o mês de duas pessoas, mais a manutenção dos anos seguintes, e comparar com uma assinatura (aula 27.6). Não precisa de precisão: a ordem de grandeza já muda muitas decisões.

**Exercício:** calcule o custo mensal de infraestrutura de um serviço do seu time e o custo por transação. Depois escreva uma proposta técnica real (uma refatoração, uma melhoria de plataforma) no formato "com números" acima.

- [ ] Sei estimar o custo mensal e por transação de um serviço
- [ ] Considero custo de pessoas e de oportunidade nas propostas
- [ ] Uso o custo de pessoas em ordem de grandeza para comparar opções
- [ ] Sei calcular o payback de uma proposta técnica (custo da mudança ÷ benefício mensal)

---

[← 27.2 Métricas de negócio e de produto](02-metricas-de-negocio-e-de-produto.md) · [← Índice](README.md) · [27.4 Priorização →](04-priorizacao.md)

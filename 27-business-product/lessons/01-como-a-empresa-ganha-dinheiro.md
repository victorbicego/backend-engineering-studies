# 27.1 Como a empresa ganha dinheiro

Você precisa conseguir responder, em poucas frases:

- **Quem são os clientes que pagam?** Numa empresa de cobrança, normalmente os credores (bancos, telecom, varejo, e-commerce, empresas de energia), e não os devedores.
- **Como a receita é gerada?** Comissão sobre o valor recuperado, taxa por caso, assinatura de serviços, compra de carteiras de dívidas, serviços de pagamento.
- **Quais são os principais custos?** Pessoas (atendimento, jurídico, engenharia), canais de contato (cartas, SMS), parceiros, infraestrutura.
- **O que diferencia a empresa** dos concorrentes? Taxa de recuperação, experiência do devedor, integração com os credores, preço, conformidade.

Depois, localize o **seu sistema** nesse mapa: ele gera receita diretamente (o portal de pagamento do devedor), reduz custo (automação da régua de contato), reduz risco (conformidade, auditoria) ou é infraestrutura de suporte? Essa resposta muda a forma como você deve argumentar por investimentos nele.

**Por que um engenheiro precisa saber disso?** Porque decisões técnicas são decisões de investimento. Saber que o portal do devedor gera receita diretamente justifica investir em disponibilidade e experiência; saber que um relatório interno é usado uma vez por mês justifica a solução mais simples possível. Sem esse mapa, o time tende a investir onde é tecnicamente interessante, e não onde importa para o negócio. E argumentos técnicos ligados ao negócio são os que convencem a gestão (aula 27.5).

**E se a resposta não for óbvia?** É comum, e vale perguntar. Product managers e gestores normalmente gostam de engenheiros curiosos sobre o negócio, e a conversa costuma revelar prioridades que nunca chegaram ao time por escrito.

**Quem assume o risco muda tudo.** Os modelos de receita acima têm perfis de risco e de regulação bem diferentes (a tabela é uma simplificação; quem confirma o enquadramento é o jurídico, aula 27.9):

| Modelo | Quem assume o risco da dívida | Regulação típica (a confirmar com o jurídico) |
| --- | --- | --- |
| Cobrança por comissão | O credor: se nada é recuperado, a empresa recebe pouco ou nada | Registro e deveres de informação das empresas de cobrança (RDG) |
| Compra de carteira | A empresa: paga um preço pela carteira e fica com o risco de balanço | A dívida passa a ser dela; entram regras de crédito, contabilidade e proteção de dados |
| Serviços de pagamento (SaaS ou processamento) | Quem processa responde por falhas e fraudes, não pela inadimplência | Supervisão de serviços de pagamento (ZAG/PSD2) e requisitos de segurança |

Conheça também o básico de **unit economics**: a **margem de contribuição** (receita de um caso menos os custos variáveis dele: contato, parceiros, comissões de terceiros, infraestrutura) diz se crescer em volume dá lucro ou só trabalho, e a leitura mínima de um **P&L** (receita, custos diretos, custos fixos, resultado) mostra onde a engenharia pesa. CAC e LTV só fazem sentido onde há aquisição de clientes (por exemplo, a venda para novos credores).

Fontes para aprender: relatórios anuais e apresentações a investidores da empresa ou do grupo controlador (frequentemente públicos); conversas com product managers, com pessoas de vendas, de operações e de atendimento; sessões de onboarding das áreas de negócio; e acompanhar um dia de trabalho de quem usa o sistema que você constrói.

```text
Modelo de uma página: "o meu sistema no negócio"
  Empresa ganha dinheiro com:   comissão de X% (hipotético; pergunte o valor real) sobre o valor recuperado para cada credor
  Meu sistema:                  portal de autoatendimento do devedor (pagamentos e acordos)
  Contribui para:               receita (mais pagamentos), custo (menos atendimento humano)
  Métricas que ele move:        % de casos resolvidos sem contato humano; conversão em pagamento
  Se ele parar 1 hora:          cerca de X pagamentos não feitos; aumento de ligações para o atendimento
```

**Exercício:** preencha o modelo acima para o sistema em que você trabalha, validando os números com o seu product manager ou gestor.

- [ ] Sei explicar o modelo de negócio da minha empresa em um parágrafo
- [ ] Sei onde o meu sistema se encaixa nele e quais métricas ele move
- [ ] Sei por que entender o modelo de negócio muda as decisões técnicas
- [ ] Sei diferenciar quem assume o risco em comissão, compra de carteira e serviços de pagamento
- [ ] Sei o que é margem de contribuição (unit economics)

---

[← Índice](README.md) · [27.2 Métricas de negócio e de produto →](02-metricas-de-negocio-e-de-produto.md)

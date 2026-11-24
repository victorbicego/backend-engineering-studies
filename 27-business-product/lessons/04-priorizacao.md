# 27.4 Priorização

Há sempre mais ideias do que capacidade. Frameworks ajudam a comparar demandas de forma explícita:

- **Valor versus esforço:** o mais simples. Comece pelo alto valor e baixo esforço; questione o baixo valor e alto esforço.
- **RICE:** (alcance × impacto × confiança) ÷ esforço. Obriga a explicitar as suposições, inclusive o quanto você confia na estimativa.
- **Custo do atraso (cost of delay):** quanto se perde por semana sem a entrega. O **WSJF** (*weighted shortest job first*; custo do atraso ÷ duração) prioriza o que gera mais valor por unidade de tempo. A ideia vem de Reinertsen; no SAFe, o custo do atraso soma valor para o usuário ou negócio, criticidade no tempo e redução de risco ou habilitação de outras entregas.
- **Outros que você vai encontrar:** ICE (impacto × confiança × facilidade, mais rápido e mais grosseiro que o RICE), MoSCoW (must, should, could, won't) e Kano (o que é obrigatório, o que é proporcional e o que encanta).

```text
RICE (exemplo simplificado; números hipotéticos)
Todas as linhas usam a mesma unidade de alcance (casos/mês) e o mesmo período.
                                     Alcance   Impacto  Confiança  Esforço   Pontuação
                                     (casos/   (0,25-3)  (%)       (pessoa-
                                      mês)                          mês)
Pagamento por link no SMS            40.000    2         80%       2         32.000
Novo relatório para credores          6.000    0,5       80%       1          2.400
  (60 credores; só ~6.000 casos/mês mudam de tratamento por causa do relatório)
Refatorar cálculo de encargos        não cabe em "alcance": ver custo do atraso abaixo
```

Repare no relatório: se a linha dissesse "60" (credores) ao lado de "40.000" (casos), o relatório pareceria cerca de 500 vezes menos valioso só por causa da unidade. Em RICE, **toda linha usa a mesma unidade e o mesmo período**; converta o que for preciso e escreva a suposição ao lado.

Para o item técnico, use o custo do atraso. Suponha que a refatoração destrava 3 iniciativas, cada uma valendo cerca de 2.000 euros por semana; atrasá-la custa 3 × 2.000 = 6.000 euros por semana, e ela dura 6 semanas:

```text
WSJF = custo do atraso por semana ÷ duração em semanas
Pagamento por link no SMS            5.000 € / 4 semanas = 1.250
Refatorar cálculo de encargos        6.000 € / 6 semanas = 1.000
Novo relatório para credores           600 € / 4 semanas =   150
```

A ordem fica SMS, refatoração, relatório, e a refatoração deixa de perder para o relatório "por falta de alcance". Cuidado para não contar duas vezes: se as 3 iniciativas destravadas também estão na lista, o valor delas não pode entrar de novo.

O custo do atraso tem **perfis**. O mais comum é linear (cada semana perde um valor parecido). Mas há itens de **data fixa**, como uma obrigação regulatória com prazo (aula 27.9): até o prazo o custo do atraso é quase zero, e depois dele é multa, perda de cliente ou de licença. Esses itens entram no roadmap pela data, não pela pontuação.

Os números do RICE e do WSJF não são precisos; o valor está em tornar as suposições visíveis e discutíveis. Itens técnicos (dívida, plataforma) muitas vezes não se encaixam bem em "alcance" e são melhor avaliados pelo **custo do atraso** ou pelo que **destravam**.

Priorização conversa com **OKRs** (objetivos e resultados-chave do trimestre: uma iniciativa que não move nenhum resultado-chave precisa de justificativa) e com o formato de roadmap **Now–Next–Later**, que agrupa o trabalho pelo grau de certeza em vez de prometer datas para tudo.

Para o trabalho técnico entrar no roadmap, apresente-o **no mesmo formato** que o product manager usa para as funcionalidades, com valor, custo e risco explícitos. Itens técnicos sem valor explícito sempre perdem para funcionalidades, porque ninguém consegue compará-los.

**Os números do RICE podem ser manipulados?** Podem, e é por isso que o valor está na discussão, não na pontuação. Quando alguém dá impacto 3 a uma ideia, a pergunta "por que 3 e não 1?" expõe suposições que antes ficavam implícitas. Use os frameworks para estruturar a conversa e torná-la transparente, não para substituir o julgamento.

**Exercício:** pegue as cinco próximas iniciativas do backlog do seu time, incluindo pelo menos uma técnica, e priorize-as com RICE e com custo do atraso. Compare a ordem resultante com a ordem atual do backlog e discuta as diferenças com o product manager.

- [ ] Sei usar valor versus esforço, RICE e custo do atraso (WSJF), mantendo a mesma unidade em todas as linhas
- [ ] Sei tratar itens de data fixa (como prazos regulatórios) fora da pontuação
- [ ] Apresento trabalho técnico no formato de priorização do produto
- [ ] Uso frameworks de priorização para expor suposições, não para substituir julgamento

---

[← 27.3 Custo de engenharia](03-custo-de-engenharia.md) · [← Índice](README.md) · [27.5 Dívida técnica como risco de negócio →](05-divida-tecnica-como-risco-de-negocio.md)

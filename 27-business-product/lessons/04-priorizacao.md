# 27.4 Priorização

Há sempre mais ideias do que capacidade. Frameworks ajudam a comparar demandas de forma explícita:

- **Valor versus esforço:** o mais simples. Comece pelo alto valor e baixo esforço; questione o baixo valor e alto esforço.
- **RICE:** (alcance × impacto × confiança) ÷ esforço. Obriga a explicitar as suposições, inclusive o quanto você confia na estimativa.
- **Custo do atraso (cost of delay):** quanto se perde por semana sem a entrega. O **WSJF** (custo do atraso ÷ duração) prioriza o que gera mais valor por unidade de tempo.

```text
RICE (exemplo simplificado)
                                     Alcance   Impacto  Confiança  Esforço   Pontuação
                                     (casos/   (0,25-3)  (%)       (pessoa-
                                      mês)                          mês)
Pagamento por link no SMS            40.000    2         80%       2         32.000
Novo relatório para credores         60 credores 1       100%      1         60
Refatorar cálculo de encargos        (destrava 3 iniciativas; avaliar pelo custo do atraso)
```

Os números do RICE não são precisos; o valor está em tornar as suposições visíveis e discutíveis. Itens técnicos (dívida, plataforma) muitas vezes não se encaixam bem em "alcance" e são melhor avaliados pelo **custo do atraso** ou pelo que **destravam**.

Para o trabalho técnico entrar no roadmap, apresente-o **no mesmo formato** que o product manager usa para as funcionalidades, com valor, custo e risco explícitos. Itens técnicos sem valor explícito sempre perdem para funcionalidades, porque ninguém consegue compará-los.

**Os números do RICE podem ser manipulados?** Podem, e é por isso que o valor está na discussão, não na pontuação. Quando alguém dá impacto 3 a uma ideia, a pergunta "por que 3 e não 1?" expõe suposições que antes ficavam implícitas. Use os frameworks para estruturar a conversa e torná-la transparente, não para substituir o julgamento.

**Exercício:** pegue as cinco próximas iniciativas do backlog do seu time, incluindo pelo menos uma técnica, e priorize-as com RICE e com custo do atraso. Compare a ordem resultante com a ordem atual do backlog e discuta as diferenças com o product manager.

- [ ] Sei usar valor versus esforço, RICE e custo do atraso
- [ ] Apresento trabalho técnico no formato de priorização do produto
- [ ] Uso frameworks de priorização para expor suposições, não para substituir julgamento

---

[← 27.3 Custo de engenharia](03-custo-de-engenharia.md) · [← Índice](README.md) · [27.5 Dívida técnica como risco de negócio →](05-divida-tecnica-como-risco-de-negocio.md)

# 26.2 A conclusão primeiro

Leitores ocupados leem o começo e passam os olhos pelo resto, se tanto. Por isso, coloque a **conclusão, a recomendação ou o pedido** logo no primeiro parágrafo, e use o restante para sustentar. É o estilo **BLUF** (bottom line up front), usado em comunicação militar e executiva.

A **pirâmide de Minto**, de Barbara Minto (consultora da McKinsey), organiza o texto assim: no topo, a ideia principal; abaixo, os poucos argumentos que a sustentam (normalmente três); abaixo de cada argumento, os dados e as evidências.

```text
Antes (ordem cronológica, conclusão escondida):
"Nas últimas semanas analisamos o consumo de memória do serviço de faturas. Primeiro olhamos os
GC logs e vimos pausas longas. Depois testamos aumentar o heap, o que não resolveu. Então
testamos o ZGC em staging durante uma semana, e observamos que... (a recomendação aparece no
sexto parágrafo)"

Depois (BLUF):
"Recomendo migrar o serviço de faturas para o ZGC: reduz o p99 de 900 ms para 120 ms, com custo
extra marginal de infraestrutura (CPU +4%). Preciso da aprovação até sexta para entrar no próximo release.

Por que funciona: (1) as pausas de GC explicam 85% das requisições lentas; (2) o ZGC reduz as
pausas a menos de 1 ms, como mostrou o teste de uma semana em staging; (3) o uso de CPU subiu só 4%.
Riscos e plano de rollback: abaixo."
```

O assunto de e-mails e mensagens segue a mesma lógica: "Decisão necessária até sexta: ZGC no serviço de faturas" diz muito mais que "Análise de GC".

Para abrir um resumo mais longo, uma moldura útil é a **SCQA** (situação, complicação, pergunta, resposta), também associada a Minto: a **situação** é o que o leitor já sabe e aceita ("o serviço de faturas atende o fim de mês"); a **complicação** é o que mudou ("o p99 passou de 900 ms e gerou duas reclamações de credores"); a **pergunta** que isso levanta ("o que fazemos?"); e a **resposta** é a sua conclusão, no estilo BLUF. Em textos curtos basta a resposta; em documentos para quem não conhece o contexto, as duas primeiras frases situam o leitor antes dela.

**Começar pela conclusão não parece arrogante?** Não, é respeito pelo tempo do leitor. A conclusão no topo não elimina o raciocínio; só muda a ordem. Quem quiser verificar encontra os argumentos e os dados logo abaixo; quem só precisa da decisão pode parar no primeiro parágrafo. E, se você não consegue escrever a conclusão numa frase, isso é sinal de que a análise ainda não terminou.

**Exercício:** reescreva no estilo BLUF três mensagens ou documentos recentes seus. Para cada um, a primeira frase deve conter a conclusão ou o pedido, e a segunda, o prazo ou a consequência.

- [ ] Começo documentos pela conclusão ou pelo pedido
- [ ] Sei organizar argumentos com a pirâmide de Minto e abrir um resumo com SCQA
- [ ] Uso a dificuldade de escrever a conclusão como sinal de análise incompleta

---

[← 26.1 Escrever para o leitor](01-escrever-para-o-leitor.md) · [← Índice](README.md) · [26.3 Clareza →](03-clareza.md)

# 26.3 Clareza

Regras práticas que melhoram qualquer texto técnico:

- **Frases curtas;** um assunto por parágrafo.
- **Voz ativa e sujeito claro:** "o serviço de pagamentos rejeita a requisição", não "a requisição é rejeitada" (rejeitada por quem?).
- **Números concretos em vez de adjetivos:** "o build leva 38 minutos" em vez de "o build é muito lento"; "2 incidentes no trimestre, afetando 340 pagamentos" em vez de "alguns problemas".
- **Termos definidos e consistentes:** se você chamou de "acordo", não alterne com "parcelamento" e "plano" (a linguagem ubíqua, tópico 21, vale também para documentos).
- **A forma certa para cada conteúdo:** listas para itens paralelos; tabelas para comparações; diagramas para estruturas, fluxos e sequências; prosa para raciocínio e argumentação.
- **Corte o que não ajuda** o leitor a entender ou a decidir. A pergunta de revisão: "se eu remover esta frase, o leitor sente falta?".
- **Evite palavras vagas** ("basicamente", "simplesmente", "etc.", "de alguma forma") e jargão desnecessário.

```text
Antes:
"Basicamente, foi identificado que existem alguns problemas de performance que podem
potencialmente impactar a experiência dos usuários de forma significativa em determinados cenários."

Depois:
"A tela de acordos leva 4,2 s para carregar (p95) para devedores com mais de 20 dívidas.
Isso atinge 8% dos acessos e é a principal causa de abandono no portal."
```

Revise sempre pelo menos uma vez, de preferência no dia seguinte, e leia em voz alta as partes mais importantes: frases confusas ficam evidentes.

**Texto curto não perde precisão?** O objetivo é cortar palavras que não carregam informação, não informações. "O build é muito lento" é curto e impreciso; "o build leva 38 minutos" é ainda mais curto e preciso. Números, nomes concretos e exemplos quase sempre deixam o texto mais curto **e** mais preciso ao mesmo tempo.

**Exercício:** pegue um documento técnico de 2 a 3 páginas (seu ou do time) e reduza-o à metade sem perder nenhuma informação necessária, aplicando as regras acima. Anote quais regras mais cortaram texto.

- [ ] Uso números concretos em vez de adjetivos
- [ ] Escolho a forma certa (lista, tabela, diagrama, prosa) para cada conteúdo
- [ ] Reviso cortando o que não ajuda o leitor
- [ ] Sei cortar palavras sem cortar informação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-02 — Professional README](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-02-professional-readme.md)

---

[← 26.2 A conclusão primeiro](02-a-conclusao-primeiro.md) · [← Índice](README.md) · [26.4 Design docs →](04-design-docs.md)

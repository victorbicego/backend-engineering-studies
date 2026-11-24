# 28.7 Entrevista comportamental

Perguntas como "conte de uma vez em que..." avaliam como você **realmente age**, a partir de experiências passadas. Responda com o método **STAR**:

- **Situação:** o contexto, de forma breve (uma ou duas frases).
- **Tarefa:** o seu objetivo ou responsabilidade naquela situação.
- **Ação:** o que **você** fez, com detalhes. É a parte mais longa e a mais importante.
- **Resultado:** o que aconteceu, **com números** quando possível, e o que você aprendeu.

```text
Pergunta: "Conte de uma vez em que você discordou de uma decisão técnica."

S: No time de pagamentos, propuseram usar um lock distribuído no Redis para evitar
   processamento duplicado de cobranças, num serviço com 3 instâncias.
T: Eu era o revisor técnico do design e tinha preocupações com a segurança da solução.
A: Em vez de só comentar no documento, montei um teste que simulava uma pausa de GC
   e mostrei dois processos com o lock ao mesmo tempo. Conversei com o autor antes da
   reunião de revisão, propus reivindicar cada cobrança no PostgreSQL, que já usávamos (FOR UPDATE SKIP LOCKED
   na fila de cobranças, com chave de idempotência para tornar a operação segura em
   reprocessamentos), e me ofereci para parear na implementação.
R: O time adotou a alternativa; zero cobranças duplicadas nos 8 meses seguintes, e uma
   dependência a menos (o Redis) no fluxo crítico. Aprendi que mostrar o problema com
   um teste convence muito mais que argumentos.
```

Prepare **pelo menos 8 histórias** que cubram os temas mais comuns: conflito com um colega; uma falha ou um erro seu; liderança de uma iniciativa; uma decisão difícil com pouca informação; um incidente em produção; mentoria; influência sem autoridade; entrega sob pressão de prazo. Se tiver tempo, some dois temas opcionais: discordância com o gestor e uma mudança de direção no meio do projeto. Uma boa história serve para várias perguntas.

Dicas: use "**eu**" para o que você fez, e não "nós" (o entrevistador precisa entender o **seu** papel); seja honesto nas histórias de falha e foque no que aprendeu e mudou; tenha as histórias anotadas, mas não decoradas palavra por palavra; e treine em voz alta, em inglês (e em alemão, se a vaga exigir). Em Berlim, muitos processos acontecem em inglês (aula 28.6).

**Por que os entrevistadores aprofundam tanto?** Porque histórias preparadas costumam ser genéricas, e as perguntas de aprofundamento ("o que você faria diferente?", "como o seu colega reagiu?", "qual foi a alternativa descartada?") separam quem viveu a situação de quem a ensaiou. Prepare para cada história os detalhes de bastidor: as alternativas, as dificuldades, o que deu errado no caminho.

**Histórias de outra empresa:** conte com os detalhes técnicos e de decisão, mas sem nomes de clientes, números confidenciais ou informações internas. Aproximações ("um dos maiores credores", "cerca de 40% menos incidentes") preservam o valor da história.

**Exercício:** escreva 8 histórias STAR a partir do seu brag document, cobrindo os oito primeiros temas acima, com números nos resultados. Treine cada uma em voz alta em inglês, cronometrando (o ideal é de 2 a 3 minutos por história), e peça a alguém para fazer perguntas de aprofundamento.

- [ ] Tenho pelo menos 8 histórias STAR, uma por tema principal, com números
- [ ] Pratiquei as histórias em voz alta, em inglês (e em alemão, se a vaga exigir)
- [ ] Preparo os detalhes de bastidor de cada história para as perguntas de aprofundamento

---

[← 28.6 O processo seletivo para sênior e staff em Berlim](06-o-processo-seletivo-para-senior-e-staff-em-berlim.md) · [← Índice](README.md) · [28.8 Mercado e salários em Berlim →](08-mercado-e-salarios-em-berlim.md)

# 25.5 Code review como ferramenta de ensino

O code review é um dos principais canais de influência técnica no dia a dia, e uma das formas mais eficientes de elevar o nível do time. Boas práticas:

- **Revise primeiro o design e a abordagem** (o problema certo está sendo resolvido? a estrutura faz sentido?); detalhes depois. Se a abordagem estiver errada, não perca tempo comentando nomes de variáveis.
- **Deixe claro o peso de cada comentário** com prefixos: "bloqueante:", "sugestão:", "nit:" (detalhe pequeno), "pergunta:". Sem isso, pessoas menos experientes tratam tudo como obrigatório. A convenção **Conventional Comments** padroniza esses rótulos (`issue`, `suggestion`, `nitpick`, `question`, `praise`, com o modificador `(blocking)` ou `(non-blocking)`); adotar uma convenção conhecida evita que cada revisor invente a sua.
- **Explique o porquê** e, quando possível, aponte uma referência (um ADR, um artigo, um exemplo no código). A pessoa aprende e não apenas corrige.
- **Faça perguntas** em vez de dar ordens, especialmente quando não tem certeza: "o que acontece aqui se a chamada ao provedor der timeout?".
- **Elogie de forma específica** o que está bom.
- **Revise rápido:** pull requests esperando dias atrasam o time inteiro e incentivam PRs grandes. As práticas de engenharia publicadas pelo Google recomendam responder em até um dia útil, e aprovar "com ressalvas" quando os comentários restantes são pequenos e o autor é de confiança, em vez de exigir mais uma rodada.
- **Distribua a carga:** um arquivo `CODEOWNERS` indica quem precisa revisar cada parte do código, mas, se sempre as mesmas duas pessoas revisam tudo, elas viram o gargalo do time. Use rodízio e revisões em par para espalhar o conhecimento.
- **Converse quando a discussão crescer:** depois de duas ou três idas e voltas, uma conversa de 10 minutos resolve mais que vinte comentários.
- **Automatize** estilo, formatação e verificações simples (tópico 18), para que a revisão humana foque no que importa.

**E quando eu sou revisado por alguém mais sênior?** As mesmas regras ajudam ao contrário: descreva no pull request o problema, a abordagem e o que você quer que seja olhado com atenção; mantenha os PRs pequenos (aula 18.2); e trate os comentários como conversa, não como ordens. Discordar de um comentário bloqueante com argumentos é bem-vindo; aceitar tudo sem entender é que é um problema.

**Como revisar código de alguém muito mais experiente?** Do mesmo jeito: perguntas são sempre válidas ("não entendi por que este lock é necessário aqui"), e muitas vezes revelam algo que precisa de um comentário no código ou de documentação. Revisar não é só apontar erros; é também garantir que mais de uma pessoa entende o código.

```text
Comentário fraco:   "Isso está errado."
Comentário melhor:  "bloqueante: se o provedor responder depois do nosso timeout, este retry pode
                     cobrar duas vezes, porque a chamada não envia a chave de idempotência.
                     Sugestão: passar cobranca.referencia() como Idempotency-Key (ver aula 8.3).
                     Posso parear com você nisso se ajudar."
Comentário nit:     "nit: 'valorTotal' em vez de 'vt' deixaria mais claro. Não precisa mudar neste PR."
```

**E o código gerado por IA?** Um pull request escrito com ajuda de um assistente continua sendo responsabilidade de quem o abriu, e a revisão segue as mesmas regras, com atenção redobrada a três pontos: código que parece plausível mas não foi entendido pelo autor (peça que ele explique as partes não triviais), dependências e APIs que não existem ou não são as que o projeto usa, e testes que só confirmam o que o código já faz. A aula 25.11 trata disso em mais detalhe.

**Exercício:** nos seus próximos 20 code reviews, use os prefixos e escreva o porquê de cada comentário bloqueante. Peça a duas pessoas que você revisa um feedback sincero sobre as suas revisões.

- [ ] Separo comentários bloqueantes de sugestões
- [ ] Meus reviews explicam o porquê e começam pelo design
- [ ] Reviso rápido e sei quando trocar comentários por uma conversa
- [ ] Sei preparar um PR para ser revisado e revisar alguém mais experiente
- [ ] Sei revisar código gerado com ajuda de IA

---

[← 25.4 Conduzir decisões técnicas](04-conduzir-decisoes-tecnicas.md) · [← Índice](README.md) · [25.6 Mentoria e sponsorship →](06-mentoria-e-sponsorship.md)

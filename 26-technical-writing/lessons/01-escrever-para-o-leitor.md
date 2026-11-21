# 26.1 Escrever para o leitor

Antes de escrever a primeira linha, responda três perguntas:

1. **Quem vai ler?** Devs do seu time, outro time, a gestão, o negócio, auditores?
2. **O que essa pessoa já sabe?** O que precisa ser explicado, e o que seria cansativo ou condescendente explicar?
3. **O que ela precisa fazer depois de ler?** Aprovar, opinar, implementar, ficar informada, tomar uma decisão de orçamento?

O mesmo assunto rende documentos completamente diferentes conforme o leitor:

| Leitor | O que ele precisa sobre a migração do banco de acordos |
| --- | --- |
| Time de desenvolvimento | Etapas técnicas, mudanças no código, como testar, riscos de dados |
| Outros times | O que muda para eles, quando, e o que precisam fazer |
| Gestão de engenharia | Esforço, prazo, riscos, dependências, o que deixa de ser feito |
| Negócio | Benefício (velocidade, estabilidade), janela de risco, impacto para clientes |

Um erro comum de engenheiros é escrever para si mesmos: o documento segue a ordem em que o autor pensou ou trabalhou, cheio de detalhes que importam para ele e sem as informações que o leitor precisa. Um teste simples: entregue o rascunho a alguém do público-alvo e pergunte "o que você entendeu que precisa fazer?".

**E quando o documento tem vários públicos?** Comece com um resumo que sirva a todos (o que muda, quando e o que se pede), e organize o resto em seções que cada leitor possa encontrar e ler só a sua parte ("Impacto para outros times", "Detalhes técnicos"). Um documento que tenta falar com todos ao mesmo tempo em cada parágrafo não serve bem a ninguém.

**Por que escrever bem importa tanto para um engenheiro?** Porque, a partir de sênior, boa parte do impacto passa por documentos: propostas, decisões, postmortems, planos. Uma ótima ideia mal escrita não é aprovada, ou é implementada de um jeito diferente do pretendido. Escrever é uma ferramenta de engenharia como qualquer outra.

**Exercício:** pegue um documento técnico que você escreveu recentemente e reescreva a primeira página para dois leitores diferentes (por exemplo, o time e a gestão). Compare o que entrou e o que saiu em cada versão.

- [ ] Defino leitor e objetivo antes de escrever
- [ ] Sei adaptar o mesmo assunto a públicos diferentes
- [ ] Sei organizar um documento com vários públicos

---

[← Índice](README.md) · [26.2 A conclusão primeiro →](02-a-conclusao-primeiro.md)

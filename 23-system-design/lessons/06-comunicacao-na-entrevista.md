# 23.6 Comunicação na entrevista

O entrevistador avalia o **raciocínio** e a **comunicação**, não se você chegou a um desenho "certo" (normalmente não existe um só). O que faz diferença:

- **Pensar em voz alta** e explicar cada escolha. Silêncio longo não mostra nada.
- **Explicitar trade-offs:** "escolhi X, abrindo mão de Y, porque o requisito Z é mais importante aqui". É a frase mais valiosa de uma entrevista de system design.
- **Começar simples e evoluir:** primeiro um desenho que funciona, depois os refinamentos. Desenhar uma arquitetura enorme logo de início mostra o contrário de julgamento.
- **Usar as estimativas:** "como são cerca de 150 escritas por segundo no pico, um único PostgreSQL atende com folga; não precisamos de sharding agora".
- **Checar com o entrevistador:** "faz sentido aprofundar nesta parte ou prefere outra?". Ele muitas vezes tem uma direção em mente.
- **Admitir o que não sabe** e raciocinar a partir do que sabe: "não lembro os limites exatos do DynamoDB, mas o raciocínio seria...".
- **Gerenciar o tempo:** não passar 20 minutos nos requisitos nem chegar ao fim sem falar de falhas.
- **Desenhar com clareza:** caixas com nomes, setas com o que passa (síncrono ou assíncrono), e atualizar o desenho à medida que ele evolui.

Para **nível staff**, espera-se mais: discutir a **evolução ao longo do tempo** (o que fazer agora e o que fazer quando crescer); **custo**; **operação** (como monitorar, como fazer deploy, o que acontece de madrugada); como **migrar do sistema atual**; e o **impacto nos times** (quem seria dono de cada parte). Também é comum uma rodada de "deep dive" num sistema real que você construiu: prepare-se para explicar decisões, alternativas e o que faria diferente.

**Como preparar o deep dive de um sistema real?** Escolha um sistema em que você teve papel importante e prepare: o problema e os requisitos; o desenho e as alternativas consideradas; as decisões difíceis e por que foram tomadas; o que deu errado e o que você aprendeu; o que faria diferente hoje; e o impacto (números, se possível). Cuidado com informações confidenciais da empresa: fale de desenhos e decisões, troque nomes de clientes e números sensíveis por aproximações, e não mostre código interno.

**Exercício:** grave-se (em vídeo ou só áudio) resolvendo um problema de system design em 45 minutos, sozinho, falando em voz alta. Assista depois e avalie: você começou pelos requisitos? Explicitou trade-offs? Usou as estimativas? Gerenciou o tempo?

- [ ] Pratico explicando trade-offs em voz alta
- [ ] Sei usar estimativas para justificar decisões
- [ ] Sei o que muda numa entrevista de nível staff
- [ ] Preparo o deep dive de um sistema real sem expor informações confidenciais

---

[← 23.5 Requisitos não funcionais na prática](05-requisitos-nao-funcionais-na-pratica.md) · [← Índice](README.md) · [23.7 Exemplo completo: sistema de lembretes de cobrança →](07-exemplo-completo-sistema-de-lembretes-de-cobranca.md)

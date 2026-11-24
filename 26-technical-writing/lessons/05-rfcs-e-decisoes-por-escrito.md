# 26.5 RFCs e decisões por escrito

Uma **RFC** (request for comments) é um design doc aberto para a organização comentar antes da decisão. Para o processo funcionar (tópico 24):

- **Revisores definidos:** os times afetados, alguém com visão de arquitetura, e quem vai operar.
- **Prazo para comentários** (normalmente de uma a duas semanas), escrito no topo do documento.
- **Responda a cada comentário:** concordando e ajustando o documento, explicando por que não, ou marcando como pergunta em aberto. Comentários sem resposta transmitem que a opinião não importa.
- **Quando houver discordância forte,** explicite as opções no próprio documento e indique quem decide.
- **Registre a decisão final** (num ADR) e atualize o status da RFC.

Decidir por escrito tem vantagens reais: inclui pessoas de outros fusos e as mais introvertidas, que raramente falam em reuniões grandes; obriga o autor a ser claro e completo; deixa um histórico consultável; e permite que mais pessoas contribuam sem que todos precisem estar na mesma sala. É especialmente valorizado em empresas internacionais de Berlim.

**E se ninguém comentar?** Silêncio não é aprovação **se não houver um prazo combinado**. Procure os revisores mais importantes diretamente ("Lena, preciso da sua opinião sobre a seção de impacto até quinta"). Com o prazo escrito no topo do documento, pode-se usar o **consenso tácito** (*lazy consensus*, termo vindo de projetos open source): "sem objeções até o prazo, a proposta segue". O prazo explícito transforma o silêncio numa decisão consciente, em vez de uma surpresa depois. O consenso tácito **não vale** para mudanças de segurança, de dados pessoais ou financeiros, ou irreversíveis: nesses casos, peça aprovação explícita de quem responde pelo tema (segurança, DPO, dono dos dados).

**Onde fazer a revisão por escrito?** Um **pull request** num repositório de documentos (Markdown) dá histórico, revisão linha a linha e aprovação formal, ótimo para quem vive no Git; o **Google Docs** (ou similar) facilita comentários de pessoas não técnicas e a edição em conjunto; o **Confluence** (ou wiki) é bom para descoberta e para manter documentos vivos, mas o fluxo de comentários e de aprovação é mais fraco. Escolha uma ferramenta por organização e deixe o status e o prazo visíveis.

```text
Resposta a um comentário (exemplo):
Comentário: "Por que não usar o Redis para guardar as chaves de idempotência? Seria mais rápido."
Resposta:   "Boa pergunta. Consideramos (seção 'Alternativas', item 3). O problema é que a chave
            precisa ser gravada na mesma transação do pagamento, para que uma queda no meio não
            deixe os dois inconsistentes; com o Redis, isso não é possível. A latência extra no
            PostgreSQL ficou em 2 ms no p99 nos testes, dentro do objetivo. Deixei isso mais
            explícito no texto."
```

**Exercício:** conduza uma RFC até a decisão: publique, defina revisores e prazo, responda a todos os comentários no formato do exemplo e registre a decisão final num ADR.

- [ ] Sei conduzir uma RFC com prazo, revisores e decisão
- [ ] Sei responder a comentários de forma construtiva
- [ ] Sei lidar com uma RFC sem comentários, e quando o consenso tácito não se aplica

---

[← 26.4 Design docs](04-design-docs.md) · [← Índice](README.md) · [26.6 Postmortems sem culpados →](06-postmortems-sem-culpados.md)

# 21.10 DDD e microsserviços

Bounded contexts são a melhor fonte de fronteiras para microsserviços e módulos, porque cortam o sistema onde o modelo e a linguagem mudam, e onde a comunicação entre as partes é naturalmente menor. Regras práticas:

- **Um serviço não deve conter partes de vários contextos:** isso gera acoplamento interno e modelos misturados.
- **Um contexto grande pode ser implementado por alguns serviços**, desde que pertençam ao mesmo time e façam sentido juntos.
- **Os dados de um contexto só são acessados por meio dele** (API ou eventos), nunca diretamente no banco por outro contexto.
- **Agregados nunca são divididos entre serviços:** um agregado é uma unidade de consistência transacional.

Na integração entre contextos, use **eventos de domínio** com uma **published language** (um schema documentado e versionado) e, onde o modelo do outro lado é ruim, instável ou legado, uma **anti-corruption layer** que traduz para o seu modelo.

**Por que agregados nunca são divididos entre serviços?** Porque o agregado existe para garantir invariantes de forma imediata, numa única transação (aula 21.8). Dividido entre dois serviços, a invariante passaria a depender de uma transação distribuída (aula 10.10) ou passaria a ser só eventual, o que contradiz o motivo de o agregado existir.

O caminho recomendado: comece com **módulos num monólito modular** seguindo os bounded contexts (tópico 20). Descobrir que uma fronteira estava errada é muito mais barato de corrigir entre módulos do que entre serviços. Extraia serviços só quando houver um motivo concreto: escala, autonomia de um time separado, ciclo de deploy diferente, isolamento de segurança.

**Exercício:** a partir do Event Storming e do context map dos exercícios anteriores, defina os módulos do monólito modular do projeto integrador, quais eventos atravessam cada fronteira, e qual módulo seria o primeiro candidato a virar um serviço separado, e por quê.

- [ ] Sei derivar fronteiras de serviços a partir de bounded contexts
- [ ] Sei integrar contextos protegendo o meu modelo
- [ ] Sei por que começar com módulos antes de serviços
- [ ] Sei por que um agregado não pode ser dividido entre serviços

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-10 — Module boundaries and next extraction candidate](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-10-module-boundaries-and-next-extraction-candidate.md)

---

[← 21.9 Modelo rico versus anêmico](09-modelo-rico-versus-anemico.md) · [← Índice](README.md)

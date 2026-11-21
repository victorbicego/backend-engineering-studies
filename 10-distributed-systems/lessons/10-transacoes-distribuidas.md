# 10.10 Transações distribuídas

Dentro de um banco, uma transação garante tudo ou nada. Quando a operação envolve dois bancos, ou um banco e um broker, ou vários serviços, essa garantia não existe mais de graça. Esta aula mostra a solução clássica (2PC), por que ela é evitada, e o que se usa no lugar.

## Two-phase commit

O **two-phase commit (2PC)** coordena uma transação entre vários bancos ou serviços:

1. **Fase de preparação:** o coordenador pergunta a todos os participantes "você consegue confirmar?". Cada um grava tudo de forma durável, bloqueia os recursos e responde sim ou não.
2. **Fase de confirmação:** se todos disseram sim, o coordenador manda confirmar; se algum disse não, manda desfazer.

O ponto-chave é o "sim" da primeira fase: ao responder sim, o participante **promete** que vai conseguir confirmar, aconteça o que acontecer, e por isso precisa manter os locks até receber a decisão. Ele perde o direito de desistir sozinho.

Os problemas: se o coordenador cai entre as duas fases, os participantes ficam **bloqueados**, segurando locks, sem saber se devem confirmar ou desfazer, até o coordenador voltar. Todos os participantes precisam estar disponíveis ao mesmo tempo, então a disponibilidade do conjunto é menor que a de cada parte. A latência soma as idas e voltas. E a maioria das tecnologias modernas (Kafka, APIs HTTP, muitos bancos NoSQL) não participa de 2PC. Por isso ele quase não é usado entre microsserviços.

**Onde o 2PC ainda aparece?** Dentro de bancos distribuídos (que coordenam as suas próprias partições, com consenso para não depender de um coordenador único), e em ambientes corporativos com XA entre um banco e um broker JMS. No PostgreSQL, existe o `PREPARE TRANSACTION`, e transações preparadas esquecidas seguram locks e impedem o VACUUM (aula 7.9) até alguém resolvê-las manualmente.

## As alternativas práticas

As alternativas práticas, normalmente combinadas:

1. **Fronteiras bem escolhidas:** mantenha dentro de um único serviço e de um único banco os dados que precisam de consistência forte entre si (o agregado do DDD, tópico 21). A melhor transação distribuída é a que não precisa existir.
2. **Outbox** para publicar eventos de forma confiável junto com a transação local (tópico 9).
3. **Sagas** com compensação para processos que atravessam serviços (tópico 9).
4. **Idempotência** em todas as operações, para que retries sejam seguros.
5. **Conciliação** periódica para detectar e corrigir divergências que escaparem de tudo isso.

O que se troca: o 2PC oferece atomicidade e isolamento ao custo de disponibilidade e acoplamento; a combinação acima oferece disponibilidade e independência ao custo de **consistência eventual** e de mais trabalho de desenho (estados intermediários, compensações, monitoramento). Para a maioria dos processos de negócio, a segunda troca é a melhor, porque o próprio negócio já funciona assim: um pagamento leva tempo para aparecer no extrato, e a conciliação bancária existe há décadas.

**Se dois serviços precisam de uma transação atômica o tempo todo, a fronteira está errada?** Muitas vezes, sim. Dados que mudam sempre juntos e precisam ser consistentes a cada instante provavelmente pertencem ao mesmo serviço (tópicos 20 e 21). Separar serviços por camadas técnicas, ou cedo demais, gera exatamente essa necessidade.

**E a conciliação, não é admitir que o resto falha?** É reconhecer que, em sistemas reais, alguma coisa sempre escapa: um bug, uma intervenção manual, um parceiro que muda o comportamento. A conciliação é a rede de segurança que transforma divergências silenciosas em itens visíveis e corrigíveis (aula 8.8).

**Exercício:** pegue um processo do seu domínio que atravessa três serviços (por exemplo, registrar um pagamento que atualiza a fatura, o saldo do devedor e a contabilidade). Desenhe duas soluções, uma com 2PC e outra com Outbox, eventos idempotentes e conciliação, e compare o comportamento quando cada serviço está fora do ar.

- [ ] Sei explicar o 2PC e por que ele é evitado entre microsserviços
- [ ] Sei as alternativas e como elas se combinam
- [ ] Sei por que a necessidade constante de transações distribuídas indica fronteiras erradas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-23 — Design doc: consistency of the payment flow](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-23-design-doc-consistency-of-the-payment-flow.md)

---

[← 10.9 Locks distribuídos, leases e fencing](09-locks-distribuidos-leases-e-fencing.md) · [← Índice](README.md)

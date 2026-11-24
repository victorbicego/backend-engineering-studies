# 10.10 Transações distribuídas

Dentro de um banco, uma transação garante tudo ou nada. Quando a operação envolve dois bancos, ou um banco e um broker, ou vários serviços, essa garantia não existe mais de graça. Esta aula mostra a solução clássica (2PC), por que ela é evitada, e o que se usa no lugar.

## Two-phase commit

O **two-phase commit (2PC)** coordena uma transação entre vários bancos ou serviços:

1. **Fase de preparação:** o coordenador pergunta a todos os participantes "você consegue confirmar?". Cada um grava tudo de forma durável, bloqueia os recursos e responde sim ou não.
2. **Fase de confirmação:** se todos disseram sim, o coordenador manda confirmar; se algum disse não, manda desfazer.

O ponto-chave é o "sim" da primeira fase: ao responder sim, o participante **promete** que vai conseguir confirmar, aconteça o que acontecer, e por isso precisa manter os locks até receber a decisão. Ele perde o direito de desistir sozinho.

Os problemas: se o coordenador cai entre as duas fases, os participantes ficam **bloqueados**, segurando locks, sem saber se devem confirmar ou desfazer, até o coordenador voltar. Todos os participantes precisam estar disponíveis ao mesmo tempo, então a disponibilidade do conjunto é menor que a de cada parte. A latência soma as idas e voltas. E a maioria das tecnologias modernas (Kafka, APIs HTTP, muitos bancos NoSQL) não participa de 2PC. Por isso ele quase não é usado entre microsserviços.

**Onde o 2PC ainda aparece?** Dentro de bancos distribuídos (que coordenam as suas próprias partições, com consenso para não depender de um coordenador único), e em ambientes corporativos com XA entre um banco e um broker JMS. No Java, o padrão é o **XA/JTA**, com gerenciadores de transação como Narayana e Atomikos; o Spring oferece integração com JTA, mas o suporte e a configuração variam entre versões do Spring Boot, então confira a documentação da versão que você usa antes de apostar nisso. No PostgreSQL, existe o `PREPARE TRANSACTION`, desligado por padrão (`max_prepared_transactions` vem com 0); transações preparadas esquecidas seguram locks e impedem o VACUUM (aula 7.9) até alguém resolvê-las manualmente. As transações do Kafka (aula 9.4) **não** são XA: só valem dentro do Kafka.

E um contraexemplo de 2PC bem feito: o Spanner (e o Percolator, do Google) usa 2PC **entre grupos de réplicas** em que cada participante é ele mesmo um grupo Paxos (aula 10.8). O coordenador "não cai" de verdade, porque é replicado, e o problema do bloqueio quase desaparece, ao custo de uma infraestrutura que você não monta em casa.

## As alternativas práticas

As alternativas práticas, normalmente combinadas:

1. **Fronteiras bem escolhidas:** mantenha dentro de um único serviço e de um único banco os dados que precisam de consistência forte entre si (o agregado do DDD, tópico 21). A melhor transação distribuída é a que não precisa existir.
2. **Outbox** para publicar eventos de forma confiável junto com a transação local (aula 9.5).
3. **Sagas** com compensação para processos que atravessam serviços (aula 9.9).
4. **Idempotência** em todas as operações, para que retries sejam seguros.
5. **Conciliação** periódica para detectar e corrigir divergências que escaparem de tudo isso.

O que se troca: o 2PC oferece atomicidade e isolamento ao custo de disponibilidade e acoplamento; a combinação acima oferece disponibilidade e independência ao custo de **consistência eventual** e de mais trabalho de desenho (estados intermediários, compensações, monitoramento). Para a maioria dos processos de negócio, a segunda troca é a melhor, porque o próprio negócio já funciona assim: um pagamento leva tempo para aparecer no extrato, e a conciliação bancária existe há décadas.

**Se dois serviços precisam de uma transação atômica o tempo todo, a fronteira está errada?** Muitas vezes, sim. Dados que mudam sempre juntos e precisam ser consistentes a cada instante provavelmente pertencem ao mesmo serviço (tópicos 20 e 21). Separar serviços por camadas técnicas, ou cedo demais, gera exatamente essa necessidade.

**E a conciliação, não é admitir que o resto falha?** É reconhecer que, em sistemas reais, alguma coisa sempre escapa: um bug, uma intervenção manual, um parceiro que muda o comportamento. A conciliação é a rede de segurança que transforma divergências silenciosas em itens visíveis e corrigíveis (aula 8.8).

## O que a saga não te dá

A saga troca o 2PC por outras fragilidades, e vale conhecê-las (detalhes na aula 9.9):

- **Falta de isolamento:** enquanto a saga roda, os passos já feitos são visíveis para os outros. Alguém pode ler um acordo "pendente", ou gastar um saldo que depois será devolvido pela compensação. As contramedidas são desenhar estados intermediários explícitos (`PENDENTE`, em vez de `ATIVO`), um *semantic lock* (marcar o registro como "em processamento" para recusar outras alterações) e versões para detectar leituras velhas.
- **Três tipos de passo:** *compensáveis* (podem ser desfeitos), o *pivô* (o ponto sem volta) e os *retentáveis* (depois do pivô, só seguem em frente, com retries). Ordenar os passos por esses tipos é a parte principal do desenho.
- **A compensação também falha:** ela precisa ser idempotente e retentável até dar certo; se nem assim der, o caso cai numa fila de intervenção manual.
- **Execução durável:** ferramentas como o Temporal e o AWS Step Functions guardam o progresso do fluxo e o retomam depois de falhas, o que tira de você a máquina de estados, mas não o desenho das compensações.

**Exercício:** pegue um processo do seu domínio que atravessa três serviços (por exemplo, registrar um pagamento que atualiza a fatura, o saldo do devedor e a contabilidade). Desenhe duas soluções, uma com 2PC e outra com Outbox, eventos idempotentes e conciliação, e compare o comportamento quando cada serviço está fora do ar.

- [ ] Sei explicar o 2PC e por que ele é evitado entre microsserviços
- [ ] Sei as alternativas e como elas se combinam
- [ ] Sei o que a saga não oferece (isolamento) e como mitigar
- [ ] Sei por que a necessidade constante de transações distribuídas indica fronteiras erradas

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-23 — Design doc: consistency of the payment flow](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-23-design-doc-consistency-of-the-payment-flow.md)

**Versões verificadas em nov/2026:** PostgreSQL 19 (`max_prepared_transactions` com padrão 0), Apache Kafka 4.4 (transações do Kafka não são XA)

---

[← 10.9 Locks distribuídos, leases e fencing](09-locks-distribuidos-leases-e-fencing.md) · [← Índice](README.md)

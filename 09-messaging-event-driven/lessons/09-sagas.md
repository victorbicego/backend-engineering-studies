# 9.9 Sagas

Um processo de negócio que atravessa vários serviços não pode usar uma única transação de banco (tópico 10 explica por que transações distribuídas são evitadas). A **saga** divide o processo numa sequência de transações locais, uma por serviço. Cada passo tem uma **ação de compensação** que desfaz o seu efeito, caso um passo posterior falhe.

A troca é clara: perde-se o isolamento (estados intermediários ficam visíveis para outros processos) e a atomicidade automática, em troca de serviços independentes, sem locks entre eles. A consistência passa a ser responsabilidade do desenho do processo.

## Um exemplo

Criar um acordo de pagamento com débito automático.

| Passo | Serviço | Ação | Compensação |
| --- | --- | --- | --- |
| 1 | Acordos | Criar o acordo como `PENDENTE` | Cancelar o acordo |
| 2 | Dívidas | Suspender a régua de cobrança da dívida | Reativar a régua |
| 3 | Pagamentos | Registrar o mandato de débito SEPA (**pivô**) | Revogar o mandato |
| 4 | Acordos | Ativar o acordo | (retentável: só pode seguir em frente) |

Se o passo 3 falhar (o serviço de pagamentos recusa o mandato, por exemplo porque o devedor já atingiu o limite de mandatos ativos), as compensações dos passos 2 e 1 rodam em ordem inversa. Repare no que **não** é uma falha do passo 3: um IBAN com formato inválido. Isso se valida **antes** de começar a saga, na entrada do pedido; não faz sentido criar um acordo e suspender a régua para só então descobrir um erro que dava para pegar na primeira tela. Falhe cedo, antes de qualquer efeito.

**Por que a ordem dos passos importa?** Coloque primeiro os passos fáceis de compensar e por último os que não podem ser desfeitos (ou que têm efeitos visíveis para fora, como enviar uma confirmação ao devedor). Na classificação de Chris Richardson, os passos se dividem em três tipos: **compensáveis** (vêm antes e podem ser desfeitos), o **pivô** (o ponto de decisão: se ele tiver sucesso, a saga vai até o fim) e os **retentáveis** (vêm depois do pivô e não podem falhar de forma definitiva, só ser repetidos até dar certo). No exemplo, o pivô é o passo 3: com o mandato registrado, ativar o acordo é uma questão de tentar de novo até conseguir, e a saga nunca mais volta.

## Coreografia e orquestração

- **Coreografia:** não há coordenador. Cada serviço reage a eventos e publica os seus ("acordo criado" → o serviço de dívidas suspende a régua e publica "régua suspensa" → e assim por diante). Bom para fluxos curtos e simples. Em fluxos longos, ninguém enxerga o processo inteiro, e entender ou alterar o fluxo fica difícil.
- **Orquestração:** um orquestrador (normalmente o serviço dono do processo) envia comandos para cada passo e decide o que fazer com cada resposta, inclusive as compensações. O fluxo fica explícito num só lugar, fácil de acompanhar e monitorar. Ferramentas: uma máquina de estados própria persistida no banco, Temporal, ou AWS Step Functions.

**O orquestrador não vira um ponto central de acoplamento?** Ele conhece o processo, e é isso que se quer: o processo "criar acordo" tem um dono. Os serviços participantes continuam independentes, cada um expondo comandos e publicando resultados; eles não conhecem o processo. O risco aparece quando o orquestrador começa a conter regras que pertencem aos participantes.

**O orquestrador também precisa do Outbox.** Gravar o estado da saga no banco e enviar o próximo comando pelo Kafka são duas escritas em sistemas diferentes, o mesmo dual write da aula 9.5: se o processo cair entre elas, a saga fica parada (estado gravado, comando nunca enviado) ou avança sem registro. O orquestrador grava o novo estado e o comando na tabela de outbox **na mesma transação**, e o relay publica. Do outro lado, cada participante deduplica os comandos recebidos (a *inbox* da aula 9.6). Com isso, a tabela de estado da saga funciona também como **log da saga**: o histórico de cada instância, passo a passo, para auditoria e depuração.

**Máquina de estados própria ou Temporal?** Para uma ou duas sagas, uma tabela com o estado de cada instância (o passo atual, o que já foi feito, quando tentar de novo) e um processo que avança as instâncias funcionam bem e não trazem infraestrutura nova. Ferramentas como o Temporal compensam quando há muitos fluxos longos, com esperas de dias ("se a primeira parcela não for paga em 10 dias, quebre o acordo"), retries e timeouts por passo: elas resolvem a persistência e a retomada do fluxo para você.

## Pontos de atenção

Compensação **não é rollback**. O efeito aconteceu e pode ter sido visto (o devedor pode ter recebido um e-mail de "acordo em criação"). Desenhe estados intermediários explícitos (`PENDENTE`, `CANCELADO_POR_FALHA`) e mensagens adequadas. Compensações também podem falhar e precisam ser idempotentes e repetidas até dar certo.

Outros cuidados:

- **Isolamento:** enquanto a saga está no meio, outro processo pode ver e agir sobre os estados intermediários (um operador tenta registrar outro acordo para a mesma dívida enquanto o primeiro está `PENDENTE`). As contramedidas mais usadas: **travas semânticas** (os estados intermediários como regras de negócio que impedem ações conflitantes enquanto o estado é `PENDENTE`); **atualizações comutativas** (operações que dão o mesmo resultado em qualquer ordem, como somar e subtrair do saldo, em vez de sobrescrevê-lo); **reler o valor** antes de agir, para detectar que ele mudou desde o início da saga; e a **visão pessimista** (reordenar os passos para que os mais arriscados de expor venham por último).
- **Comandos idempotentes:** o orquestrador pode reenviar um comando (porque não recebeu a resposta). Cada participante precisa tratar o comando repetido (aula 9.6), usando o ID da saga como chave.
- **Timeouts:** um participante que nunca responde deixa a saga parada para sempre. Cada passo precisa de um prazo, depois do qual a saga tenta de novo ou compensa.
- **Compensação de uma ação que nem aconteceu:** se o comando do passo 3 deu timeout, o orquestrador não sabe se o mandato foi registrado. A compensação "revogar o mandato" precisa funcionar mesmo que o mandato não exista.
- **Observabilidade:** cada instância de saga precisa ser consultável (em que passo está, o que falhou), e sagas paradas ou em compensação devem gerar alertas.

**Por que não uma transação distribuída (2PC)?** Com o *two-phase commit* (aula 10.10), todos os participantes bloqueiam os recursos até o coordenador decidir, e uma falha do coordenador deixa todos travados. Além disso, Kafka e a maioria das APIs externas não participam de 2PC. A saga troca o isolamento e a atomicidade automática por serviços que nunca ficam bloqueados esperando os outros.

**Exercício:** implemente a saga acima com orquestração, usando uma tabela de estado da saga, Outbox para os comandos e comandos pelo Kafka. Escreva testes para a falha em cada passo, verificando que as compensações certas rodaram e que o estado final é consistente.

- [ ] Sei desenhar uma saga com compensações
- [ ] Sei escolher entre coreografia e orquestração
- [ ] Sei por que compensação não é rollback
- [ ] Sei ordenar os passos, classificá-los (compensáveis, pivô, retentáveis) e validar a entrada antes de começar
- [ ] Sei por que o orquestrador também precisa de Outbox e os participantes de deduplicação
- [ ] Sei lidar com a falta de isolamento usando travas semânticas e outras contramedidas
- [ ] Sei explicar por que sagas são preferidas a 2PC entre serviços

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-21 — Payment plan saga with compensation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-21-payment-plan-saga-with-compensation.md)

---

[← 9.8 Design de eventos](08-design-de-eventos.md) · [← Índice](README.md) · [9.10 Event sourcing e CQRS →](10-event-sourcing-e-cqrs.md)

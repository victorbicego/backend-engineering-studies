# 9.9 Sagas

Um processo de negócio que atravessa vários serviços não pode usar uma única transação de banco (tópico 10 explica por que transações distribuídas são evitadas). A **saga** divide o processo numa sequência de transações locais, uma por serviço. Cada passo tem uma **ação de compensação** que desfaz o seu efeito, caso um passo posterior falhe.

A troca é clara: perde-se o isolamento (estados intermediários ficam visíveis para outros processos) e a atomicidade automática, em troca de serviços independentes, sem locks entre eles. A consistência passa a ser responsabilidade do desenho do processo.

## Um exemplo

Criar um acordo de pagamento com débito automático.

| Passo | Serviço | Ação | Compensação |
| --- | --- | --- | --- |
| 1 | Acordos | Criar o acordo como `PENDENTE` | Cancelar o acordo |
| 2 | Dívidas | Suspender a régua de cobrança da dívida | Reativar a régua |
| 3 | Pagamentos | Registrar o mandato de débito SEPA | Revogar o mandato |
| 4 | Acordos | Ativar o acordo | (último passo, sem compensação) |

Se o passo 3 falhar (IBAN inválido), as compensações dos passos 2 e 1 rodam em ordem inversa.

**Por que a ordem dos passos importa?** Coloque primeiro os passos fáceis de compensar e por último os que não podem ser desfeitos (ou que têm efeitos visíveis para fora, como enviar uma confirmação ao devedor). Um passo que não pode ser compensado e não pode falhar depois dele é chamado de *pivô*: depois dele, a saga só pode seguir em frente (com retries), nunca voltar.

## Coreografia e orquestração

- **Coreografia:** não há coordenador. Cada serviço reage a eventos e publica os seus ("acordo criado" → o serviço de dívidas suspende a régua e publica "régua suspensa" → e assim por diante). Bom para fluxos curtos e simples. Em fluxos longos, ninguém enxerga o processo inteiro, e entender ou alterar o fluxo fica difícil.
- **Orquestração:** um orquestrador (normalmente o serviço dono do processo) envia comandos para cada passo e decide o que fazer com cada resposta, inclusive as compensações. O fluxo fica explícito num só lugar, fácil de acompanhar e monitorar. Ferramentas: uma máquina de estados própria persistida no banco, Temporal, ou AWS Step Functions.

**O orquestrador não vira um ponto central de acoplamento?** Ele conhece o processo, e é isso que se quer: o processo "criar acordo" tem um dono. Os serviços participantes continuam independentes, cada um expondo comandos e publicando resultados; eles não conhecem o processo. O risco aparece quando o orquestrador começa a conter regras que pertencem aos participantes.

**Máquina de estados própria ou Temporal?** Para uma ou duas sagas, uma tabela com o estado de cada instância (o passo atual, o que já foi feito, quando tentar de novo) e um processo que avança as instâncias funcionam bem e não trazem infraestrutura nova. Ferramentas como o Temporal compensam quando há muitos fluxos longos, com esperas de dias ("se a primeira parcela não for paga em 10 dias, quebre o acordo"), retries e timeouts por passo: elas resolvem a persistência e a retomada do fluxo para você.

## Pontos de atenção

Compensação **não é rollback**. O efeito aconteceu e pode ter sido visto (o devedor pode ter recebido um e-mail de "acordo em criação"). Desenhe estados intermediários explícitos (`PENDENTE`, `CANCELADO_POR_FALHA`) e mensagens adequadas. Compensações também podem falhar e precisam ser idempotentes e repetidas até dar certo.

Outros cuidados:

- **Isolamento:** enquanto a saga está no meio, outro processo pode ver e agir sobre os estados intermediários (um operador tenta registrar outro acordo para a mesma dívida enquanto o primeiro está `PENDENTE`). Use os estados intermediários como "travas semânticas": regras de negócio que impedem ações conflitantes enquanto o estado é `PENDENTE`.
- **Comandos idempotentes:** o orquestrador pode reenviar um comando (porque não recebeu a resposta). Cada participante precisa tratar o comando repetido (aula 9.6), usando o ID da saga como chave.
- **Timeouts:** um participante que nunca responde deixa a saga parada para sempre. Cada passo precisa de um prazo, depois do qual a saga tenta de novo ou compensa.
- **Compensação de uma ação que nem aconteceu:** se o comando do passo 3 deu timeout, o orquestrador não sabe se o mandato foi registrado. A compensação "revogar o mandato" precisa funcionar mesmo que o mandato não exista.
- **Observabilidade:** cada instância de saga precisa ser consultável (em que passo está, o que falhou), e sagas paradas ou em compensação devem gerar alertas.

**Exercício:** implemente a saga acima com orquestração, usando uma tabela de estado da saga e comandos pelo Kafka. Escreva testes para a falha em cada passo, verificando que as compensações certas rodaram e que o estado final é consistente.

- [ ] Sei desenhar uma saga com compensações
- [ ] Sei escolher entre coreografia e orquestração
- [ ] Sei por que compensação não é rollback
- [ ] Sei ordenar os passos e identificar o passo pivô
- [ ] Sei lidar com a falta de isolamento usando estados intermediários

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-21 — Payment plan saga with compensation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-21-payment-plan-saga-with-compensation.md)

---

[← 9.8 Design de eventos](08-design-de-eventos.md) · [← Índice](README.md) · [9.10 Event sourcing e CQRS →](10-event-sourcing-e-cqrs.md)

# 20.8 Serverless

Serverless significa usar funções (AWS Lambda) e serviços totalmente gerenciados (filas, bancos, armazenamento) que escalam automaticamente, cobram por uso e podem escalar a zero, sem servidores para gerenciar.

Encaixa bem em:

- **Cargas irregulares ou esporádicas:** um processamento que roda algumas vezes por dia, ou picos imprevisíveis.
- **Processamento de eventos:** um arquivo chegou ao S3 (converter, validar, extrair dados); uma mensagem chegou a uma fila; uma mudança no DynamoDB.
- **Integrações e "cola" entre sistemas:** receber um webhook, transformar e repassar.
- **Tarefas agendadas** simples.

Encaixa mal em:

- **Latência baixa e previsível:** cold starts, especialmente em Java (o SnapStart ajuda; tópico 15).
- **Processos longos:** cada invocação tem limite de 15 minutos. Em dez/2025 a AWS anunciou as *Lambda durable functions*, que usam checkpoints para suspender e retomar uma execução por até um ano (verifique a documentação atual para runtimes suportados e preços), o que muda o argumento para workflows longos.
- **Tráfego alto e constante:** pagar por execução fica mais caro do que containers sempre ligados.
- **Lógica complexa espalhada em dezenas de funções:** difícil de testar localmente, de entender e de depurar; o "monólito distribuído" em versão serverless.
- **Conexões com bancos relacionais:** milhares de funções simultâneas podem esgotar as conexões (o RDS Proxy ajuda).

Muitas arquiteturas são **híbridas**: serviços em containers para o núcleo com tráfego constante (as APIs principais, o processamento de pagamentos), e funções para integrações, processamento de arquivos e eventos periféricos.

**"Sem servidores" significa sem operação?** Não. Não há máquinas para atualizar, mas continua havendo configuração (permissões, timeouts, concorrência máxima, filas de erro), observabilidade, custos a acompanhar e limites a conhecer. E o acoplamento com o provedor é forte: funções escritas para o Lambda, gatilhos do S3 e regras do EventBridge não se movem facilmente para outra nuvem. Mantenha a lógica de negócio em código comum, chamada pela função, para que ela possa ser testada localmente e reaproveitada.

**Entrega pelo menos uma vez: idempotência e fila de erros.** Gatilhos como S3, SQS e EventBridge entregam **pelo menos uma vez**, e invocações assíncronas são reexecutadas em caso de erro. A mesma função pode receber o mesmo arquivo ou a mesma mensagem duas vezes, então o processamento precisa ser **idempotente** (aula 9.6). Configure uma **fila de mensagens mortas** (DLQ) para o que falhar de forma definitiva: na fila SQS de origem (política de redrive) ou, nas invocações assíncronas, no destino de falha da função. Quanto à concorrência: a *reserved concurrency* limita quantas instâncias da função rodam ao mesmo tempo (protege o RDS e outros downstreams, junto com o RDS Proxy), e a *provisioned concurrency* mantém instâncias já inicializadas para evitar cold start, ao custo de pagar por elas mesmo ociosas.

**Exercício:** implemente no projeto integrador uma função Lambda que é disparada quando um arquivo de retorno bancário chega ao S3, valida o formato, extrai os pagamentos e publica cada um numa fila SQS para o serviço principal processar. Trate o reenvio do mesmo arquivo (idempotência por nome ou hash do arquivo), configure uma DLQ e limite a concorrência. Compare o custo estimado com o de um container dedicado para esse processamento.

- [ ] Sei quando serverless é uma boa escolha e quando não é
- [ ] Sei combinar serverless com serviços em containers
- [ ] Mantenho a lógica de negócio separada do código específico da função
- [ ] Sei que os gatilhos entregam pelo menos uma vez, e uso idempotência, DLQ e limite de concorrência

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-04 — Bank statement intake with S3 and Lambda](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-04-bank-statement-intake-with-s3-and-lambda.md)

**Versões verificadas em nov/2026:** AWS Lambda com runtime Java 25 (disponível desde nov/2025), limite de 15 minutos por invocação, Lambda durable functions (anunciadas em dez/2025)

---

[← 20.7 Arquitetura orientada a eventos](07-arquitetura-orientada-a-eventos.md) · [← Índice](README.md) · [20.9 Lei de Conway →](09-lei-de-conway.md)

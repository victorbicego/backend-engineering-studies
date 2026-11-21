# 20.8 Serverless

Serverless significa usar funções (AWS Lambda) e serviços totalmente gerenciados (filas, bancos, armazenamento) que escalam automaticamente, cobram por uso e podem escalar a zero, sem servidores para gerenciar.

Encaixa bem em:

- **Cargas irregulares ou esporádicas:** um processamento que roda algumas vezes por dia, ou picos imprevisíveis.
- **Processamento de eventos:** um arquivo chegou ao S3 (converter, validar, extrair dados); uma mensagem chegou a uma fila; uma mudança no DynamoDB.
- **Integrações e "cola" entre sistemas:** receber um webhook, transformar e repassar.
- **Tarefas agendadas** simples.

Encaixa mal em:

- **Latência baixa e previsível:** cold starts, especialmente em Java (o SnapStart ajuda; tópico 15).
- **Processos longos:** limite de 15 minutos por execução.
- **Tráfego alto e constante:** pagar por execução fica mais caro do que containers sempre ligados.
- **Lógica complexa espalhada em dezenas de funções:** difícil de testar localmente, de entender e de depurar; o "monólito distribuído" em versão serverless.
- **Conexões com bancos relacionais:** milhares de funções simultâneas podem esgotar as conexões (o RDS Proxy ajuda).

Muitas arquiteturas são **híbridas**: serviços em containers para o núcleo com tráfego constante (as APIs principais, o processamento de pagamentos), e funções para integrações, processamento de arquivos e eventos periféricos.

**"Sem servidores" significa sem operação?** Não. Não há máquinas para atualizar, mas continua havendo configuração (permissões, timeouts, concorrência máxima, filas de erro), observabilidade, custos a acompanhar e limites a conhecer. E o acoplamento com o provedor é forte: funções escritas para o Lambda, gatilhos do S3 e regras do EventBridge não se movem facilmente para outra nuvem. Mantenha a lógica de negócio em código comum, chamada pela função, para que ela possa ser testada localmente e reaproveitada.

**Exercício:** implemente no projeto integrador uma função Lambda que é disparada quando um arquivo de retorno bancário chega ao S3, valida o formato, extrai os pagamentos e publica cada um numa fila SQS para o serviço principal processar. Compare o custo estimado com o de um container dedicado para esse processamento.

- [ ] Sei quando serverless é uma boa escolha e quando não é
- [ ] Sei combinar serverless com serviços em containers
- [ ] Mantenho a lógica de negócio separada do código específico da função

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-04 — Bank statement intake with S3 and Lambda](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-04-bank-statement-intake-with-s3-and-lambda.md)

---

[← 20.7 Arquitetura orientada a eventos](07-arquitetura-orientada-a-eventos.md) · [← Índice](README.md) · [20.9 Lei de Conway →](09-lei-de-conway.md)

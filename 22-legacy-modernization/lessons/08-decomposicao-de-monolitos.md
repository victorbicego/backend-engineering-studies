# 22.8 Decomposição de monólitos

Quando o objetivo é extrair serviços de um monólito:

1. **Identifique as fronteiras com DDD** (tópico 21): Event Storming, bounded contexts, context map.
2. **Modularize primeiro, dentro do monólito:** crie módulos com fronteiras claras (tópico 20), elimine os acessos cruzados às classes internas e às **tabelas** uns dos outros, e faça a comunicação entre módulos por interfaces e eventos. Isso já traz boa parte dos benefícios, e pode ser feito aos poucos, com tudo funcionando.
3. **Escolha o primeiro módulo a extrair:** um com poucas dependências, valor claro e um motivo concreto para ser separado (escala diferente, outro time, ciclo de deploy diferente).
4. **Extraia o código e os dados juntos.**

O ponto 4 é onde muitas extrações falham. Um serviço novo que continua lendo e gravando as tabelas do monólito **não é independente**: qualquer mudança no schema quebra os dois, os deploys continuam acoplados, e a escala do banco continua compartilhada. É um monólito distribuído (tópico 20). Os dados precisam migrar para o banco do novo serviço (aula 22.6), e o monólito passa a acessá-los pela API ou pelos eventos do serviço.

**E as consultas do monólito que faziam join com as tabelas de pagamentos?** Elas são o trabalho mais trabalhoso da extração, e por isso o passo 2 (modularizar e eliminar acessos cruzados às tabelas) vem antes. Cada join precisa virar uma chamada à API do módulo, um evento que alimenta uma cópia local dos dados necessários (aula 13.6), ou ser movido para o lado que é dono dos dados. Descobrir esses acessos cedo, com uma regra de arquitetura (aula 5.8), evita surpresas no meio da extração.

**E as transações que atravessavam o módulo?** Dentro do monólito, "criar o acordo e registrar o pagamento" era uma única transação local do banco, e as chaves estrangeiras garantiam a integridade entre as tabelas. Quando o módulo vira um serviço com banco próprio, nada disso vale mais: a transação deixa de ser local e a FK não pode cruzar bancos. Na prática: as FKs viram **IDs sem restrição** (e a integridade passa a ser verificada por reconciliação e por regras de negócio); a transação vira uma **saga** com compensações (aula 9.9); a publicação dos eventos usa o **Outbox** (aula 9.5); e o resto do sistema passa a conviver com **consistência eventual** (o pagamento aparece no acordo um instante depois). Esse é o custo que mais surpreende quem só planejou "mover o código", e vale decidir, caso a caso, se aquela fronteira não está no lugar errado (quando duas coisas precisam sempre mudar juntas, talvez devam ficar no mesmo serviço).

```text
Passo a passo de uma extração de "pagamentos":
1. Módulo pagamentos isolado no monólito (sem acesso cruzado a classes e tabelas)  ✓
2. Serviço de pagamentos criado; o monólito chama o módulo por uma interface (ainda a implementação local)
3. Dados de pagamentos sincronizados (backfill + CDC) para o banco do serviço; reconciliação até zerar as divergências
4. Implementação da interface trocada por um cliente HTTP do serviço (branch by abstraction + flag), já com os dados dele
5. Escritas passam para o serviço (com saga/Outbox onde havia transação); sincronização reversa para o monólito
6. Tabelas de pagamentos removidas do monólito
```

A ordem importa: se a leitura for roteada para o serviço antes de os dados chegarem a ele, o serviço terá de ler as tabelas do monólito (o acoplamento que o passo 4 da lista acima proíbe) ou responder sem dados.

**Exercício:** escolha um módulo do projeto integrador (ou do seu trabalho) e escreva o plano de extração completo no formato acima, incluindo a migração de dados, os pontos de reversão e as métricas que mostram que cada passo deu certo.

- [ ] Sei por que extrair os dados junto com o código
- [ ] Sei modularizar antes de extrair
- [ ] Sei planejar uma extração em passos reversíveis
- [ ] Sei tratar joins entre tabelas de módulos antes de extrair um serviço
- [ ] Sei o que acontece com as transações e as FKs que atravessavam o módulo (saga, Outbox, IDs)
- [ ] Sei a ordem certa: dados sincronizados antes de rotear a leitura para o serviço

---

[← 22.7 Execução paralela](07-execucao-paralela.md) · [← Índice](README.md) · [22.9 Dívida técnica →](09-divida-tecnica.md)

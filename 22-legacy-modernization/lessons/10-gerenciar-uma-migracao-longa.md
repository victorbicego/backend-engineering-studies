# 22.10 Gerenciar uma migração longa

Modernizações levam meses ou anos, e a maior parte delas não falha por motivos técnicos, mas por perda de apoio, de foco ou de pessoas. O que mantém uma migração viva:

- **Marcos visíveis com valor entregue** a cada etapa, não só "progresso técnico": "o portal de acordos novo já atende 30% dos devedores, com tempo de resposta 4 vezes menor".
- **Métricas de progresso** acompanhadas publicamente: porcentagem do tráfego no sistema novo, funcionalidades migradas, número de integrações que ainda dependem do legado, custo de operação do legado caindo.
- **Comunicação regular** com a gestão e com o negócio, em termos de negócio (riscos reduzidos, velocidade de entrega, custos).
- **Um critério claro de fim**, com uma data planejada para desligar o legado, revisada conforme o progresso.
- **Uma pessoa ou time responsável** pela migração como um todo, com autoridade para decidir.

```text
Painel da migração (atualizado a cada duas semanas)
  Tráfego de consultas de acordos no sistema novo ....... 100%  ✓
  Tráfego de criação de acordos no sistema novo ......... 35%   (meta: 100% em março)
  Integrações de credores ainda no legado ............... 4 de 11
  Divergências na reconciliação (últimos 7 dias) ........ 0
  Custo mensal do legado ................................. -28% desde o início
  Data planejada para desligar o legado .................. 30/06
```

O maior risco é a **migração que para no meio**: os dois sistemas rodando para sempre, o dobro de manutenção, o dobro de conhecimento necessário, e todos os custos de integração entre eles. Isso acontece quando os últimos 20% (as funcionalidades mais difíceis e menos usadas) ficam sem dono e sem prioridade. Planeje o desligamento desde o início e trate-o como uma entrega com data, não como uma consequência natural.

**Como evitar?** Algumas práticas ajudam: começar por funcionalidades de borda (aula 22.3), mas incluir cedo uma **fatia fina e difícil** (um "tracer bullet", de ponta a ponta, que força os problemas reais a aparecerem), e deixar o núcleo mais emaranhado para o final, quando a equipe já domina a técnica, para que o fim não seja só a parte dura; congelar o legado (nada novo é construído nele, só correções), para que ele pare de crescer; e medir o custo de manter os dois sistemas, para que a decisão de terminar tenha números. E, às vezes, a resposta para os últimos 5% é desligar a funcionalidade, depois de confirmar com o negócio que ela não é mais usada (aula 22.2).

**Desligar o legado também é um projeto.** Antes de apertar o botão, confira um checklist de descomissionamento: **retenção e arquivamento** dos dados (obrigações fiscais e legais de guarda, e o direito ao apagamento da GDPR para o que não precisa mais existir: aula 13.10); uma **janela de rollback** (o legado fica desligado, mas restaurável, por um prazo combinado); **acessos e credenciais** revogados; **DNS, filas e jobs agendados** apontando para o legado removidos; e **contratos e licenças** (a data de vencimento deles costuma ser a data-limite real do projeto).

**Exercício:** monte o painel de progresso e o plano de comunicação para a migração do projeto integrador (ou para uma migração real do seu trabalho), com marcos, métricas, critério de fim e data planejada de desligamento.

- [ ] Sei definir marcos e métricas de progresso para uma migração
- [ ] Sei comunicar o progresso em termos de negócio
- [ ] Sei evitar a migração interminável
- [ ] Sei práticas para garantir que a migração chegue ao fim
- [ ] Sei o checklist para desligar o legado (retenção, arquivo, rollback, acessos, contratos)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-18 — Migration plan, dashboard and legacy switch-off](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-18-migration-plan-dashboard-and-legacy-switch-off.md)

---

[← 22.9 Dívida técnica](09-divida-tecnica.md) · [← Índice](README.md)

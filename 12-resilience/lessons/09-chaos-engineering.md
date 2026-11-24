# 12.9 Chaos engineering

Chaos engineering é testar a resiliência **de propósito**, num ambiente controlado, antes que o problema aconteça sozinho às 3 da manhã. Não é "quebrar coisas aleatoriamente": é um método experimental.

Por que provocar falhas de propósito? Porque os mecanismos de resiliência (timeouts, circuit breakers, fallbacks, failovers, alertas) são código e configuração como qualquer outro, e só são exercitados quando algo dá errado. Sem testá-los, você descobre que um timeout não estava configurado ou que um alerta não dispara durante um incidente real, com clientes afetados.

1. **Defina o estado estável** com uma métrica de negócio: por exemplo, "99,5% dos pagamentos concluídos com sucesso em menos de 1 s".
2. **Formule uma hipótese:** "se o Redis ficar indisponível, a taxa continua acima de 99%, com latência abaixo de 2 s".
3. **Injete a falha** com raio de impacto limitado: primeiro em staging, depois numa fração pequena da produção, sempre com um jeito rápido de parar.
4. **Observe** a métrica e o comportamento do sistema.
5. **Corrija** o que a hipótese não previu, e repita.

Falhas comuns de injetar: derrubar um pod ou uma instância; latência ou perda de pacotes na rede; uma dependência devolvendo erros; disco cheio; CPU ou memória saturadas; um relógio defasado.

**Comece pequeno e longe da produção.** Os primeiros experimentos devem ser em testes automatizados (Toxiproxy com Testcontainers, aula 5.5) e em staging. Experimentos em produção só fazem sentido quando o time já confia nos mecanismos, com raio de impacto limitado (um pod, uma fração do tráfego), horário combinado, observação ativa e um "botão de parar". O objetivo é aprender, não causar incidentes.

Ferramentas: **Toxiproxy** (latência e falhas de rede, ótimo em testes automatizados), **Chaos Monkey for Spring Boot** (ataques dentro da aplicação; antes de adotar, confira se a versão suporta o Spring Boot 4), **AWS Fault Injection Service** (FIS), **Chaos Mesh** e **LitmusChaos** no Kubernetes.

**Guardrails automáticos, não só um botão de parar.** Num experimento em produção, a pessoa que deveria apertar o botão pode estar olhando para outro painel. As ferramentas sérias têm **condições de parada**: o AWS FIS, por exemplo, interrompe o experimento sozinho quando um alarme do CloudWatch dispara (taxa de erro acima do SLO, latência p99 acima de um limite). Defina essas condições antes de começar, ligadas aos seus SLOs (aula 17.7).

**Falhas maiores: zona e região.** Derrubar um pod é o começo. Os incidentes que mais doem são a perda de uma **zona de disponibilidade** inteira ou de uma dependência regional. O FIS tem cenários prontos para simular a falha de uma AZ, e um game day de recuperação de desastre testa os RTO e RPO prometidos (aula 15.10) restaurando o sistema em outra região.

**No pipeline.** Os experimentos mais baratos são os que rodam sempre: testes com Toxiproxy no CI (timeout, conexão recusada, latência) garantem que um timeout esquecido ou um retry sem limite seja pego antes do deploy, e não num game day.

Um **game day** é uma sessão planejada em que o time injeta falhas juntos e pratica a resposta a incidentes: quem detecta, como se comunica, onde olha, o que faz. Os achados costumam ser surpreendentes: alertas que não disparam, dashboards que não mostram o que importa, runbooks desatualizados, dependências que ninguém sabia que existiam.

O resultado de um experimento não é "passou" ou "falhou": é uma lista de descobertas, com responsáveis e prazos. Um experimento que confirma a hipótese também é valioso (agora há evidência), e vale repetir periodicamente, porque o sistema muda e a resiliência de hoje pode não existir depois do próximo deploy.

**Exercício:** conduza um game day no projeto integrador: derrube o Kafka, o Redis e o serviço de faturas, um de cada vez. Para cada um, registre a hipótese, o que realmente aconteceu, quanto tempo levou para perceber pelos dashboards e alertas, e as correções necessárias.

- [ ] Sei montar um experimento de chaos com hipótese e métrica
- [ ] Conheço as ferramentas de injeção de falhas
- [ ] Sei conduzir um game day
- [ ] Começo experimentos em testes automatizados e staging, e só depois em produção com raio limitado
- [ ] Defino condições de parada automáticas, ligadas aos SLOs
- [ ] Sei testar a perda de uma zona de disponibilidade e os RTO e RPO

**Versões verificadas em nov/2026:** Toxiproxy 2.x (módulo do Testcontainers 2), AWS FIS, Chaos Mesh 2.x

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-30 — Game day](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-30-game-day.md)

---

[← 12.8 Resilience4j na prática](08-resilience4j-na-pratica.md) · [← Índice](README.md)

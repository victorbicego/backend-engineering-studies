# 23.5 Requisitos não funcionais na prática

**Disponibilidade** costuma ser expressa em "noves":

| Disponibilidade | Indisponibilidade por mês | Por ano |
| --- | --- | --- |
| 99% | cerca de 7 horas | cerca de 3,6 dias |
| 99,9% | cerca de 43 minutos | cerca de 8,8 horas |
| 99,99% | cerca de 4 minutos | cerca de 53 minutos |
| 99,999% | cerca de 26 segundos | cerca de 5 minutos |

Cada nove a mais custa muito mais: redundância em várias zonas, deploys sem indisponibilidade, failover automático, testes de falha, plantão. E as dependências **em série se multiplicam**: se uma requisição depende de três serviços, cada um com 99,9%, a disponibilidade do conjunto é de cerca de 0,999³ ≈ 99,7%. Por isso, reduzir dependências síncronas (com cache, filas e fallbacks) aumenta a disponibilidade. Já a **redundância em paralelo** soma disponibilidade: com `n` réplicas independentes, cada uma com disponibilidade `a`, o conjunto fica `1 − (1 − a)ⁿ`; duas réplicas a 99,9% dão 1 − 0,001² = 99,9999% (na prática, menos, porque as falhas nunca são totalmente independentes: o balanceador, a zona e o deploy são compartilhados).

Esses números viram contrato com o **SLO** (a meta, por exemplo 99,9% de requisições bem-sucedidas num mês), medido por **SLIs** (as métricas que a medem); a indisponibilidade permitida da tabela é o **orçamento de erro** (tópico 17, aula 17.7), que decide o ritmo de mudanças.

**Consistência:** decida **por funcionalidade**. O saldo devedor usado para fechar um acordo e o registro de pagamentos exigem consistência forte; o contador de visualizações e as recomendações aceitam consistência eventual. Cuidado com a palavra "eventual": ela vale para a **leitura** (a consulta ao histórico de contatos pode mostrar um registro com alguns segundos de atraso), não para a **durabilidade**: o histórico de contatos é imutável e de auditoria, e um registro gravado não pode se perder (aula 10.4).

**Latência:** defina por **percentil** (p99 abaixo de 300 ms) e por operação. Lembre que a latência de uma requisição que chama vários serviços em sequência é a **soma** das latências; em paralelo, é a **maior** delas (e o p99 do conjunto é pior que o p99 de cada um).

**Por que o p99 do conjunto é pior?** Se uma página faz 10 chamadas em paralelo, e cada uma tem 1% de chance de estar no seu p99, a chance de pelo menos uma estar é de cerca de 10%. Ou seja, o p99 de cada serviço vira, aproximadamente, o p90 da página. É por isso que a cauda da latência importa tanto em sistemas com muitas chamadas, e por isso técnicas como timeouts curtos, retries com hedge (mandar uma segunda requisição se a primeira demorar) e menos chamadas por requisição fazem diferença.

**Durabilidade:** quais dados não podem ser perdidos de jeito nenhum (pagamentos) e quais podem (métricas aproximadas)? Isso define replicação síncrona, backups, o **RPO** (quanto de dados você aceita perder, medido em tempo) e o **RTO** (em quanto tempo o serviço precisa voltar), aulas 7.10 e 15.10.

**Multi-região** reduz a latência para usuários distantes e sobrevive à perda de uma região inteira, mas traz custo e complexidade enormes (replicação entre regiões, conflitos de escrita, consistência). Na maioria dos casos, uma região com várias zonas e um plano de recuperação de desastres basta.

**Exercício:** para o fluxo "devedor paga uma parcela pelo portal", que depende do portal, do serviço de acordos, do provedor de pagamento e do banco, calcule a disponibilidade máxima esperada com cada componente a 99,9%, e proponha mudanças de desenho que aumentem esse número (por exemplo, calcule o ganho de duas réplicas do serviço de acordos em paralelo).

- [ ] Sei calcular a indisponibilidade permitida por número de noves
- [ ] Sei calcular a disponibilidade de dependências em série e de réplicas em paralelo
- [ ] Sei relacionar disponibilidade com SLO e orçamento de erro, e distinguir RPO de RTO
- [ ] Sei definir consistência, latência e durabilidade por funcionalidade
- [ ] Sei por que a cauda da latência piora com muitas chamadas paralelas

---

[← 23.4 Padrões recorrentes](04-padroes-recorrentes.md) · [← Índice](README.md) · [23.6 Comunicação na entrevista →](06-comunicacao-na-entrevista.md)

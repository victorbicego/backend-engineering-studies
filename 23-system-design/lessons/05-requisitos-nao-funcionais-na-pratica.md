# 23.5 Requisitos não funcionais na prática

**Disponibilidade** costuma ser expressa em "noves":

| Disponibilidade | Indisponibilidade por mês | Por ano |
| --- | --- | --- |
| 99% | cerca de 7 horas | cerca de 3,6 dias |
| 99,9% | cerca de 43 minutos | cerca de 8,8 horas |
| 99,99% | cerca de 4 minutos | cerca de 53 minutos |
| 99,999% | cerca de 26 segundos | cerca de 5 minutos |

Cada nove a mais custa muito mais: redundância em várias zonas, deploys sem indisponibilidade, failover automático, testes de falha, plantão. E as dependências **em série se multiplicam**: se uma requisição depende de três serviços, cada um com 99,9%, a disponibilidade do conjunto é de cerca de 0,999³ ≈ 99,7%. Por isso, reduzir dependências síncronas (com cache, filas e fallbacks) aumenta a disponibilidade.

**Consistência:** decida **por funcionalidade**. O saldo devedor usado para fechar um acordo e o registro de pagamentos exigem consistência forte; o contador de visualizações, as recomendações e o histórico de contatos aceitam consistência eventual.

**Latência:** defina por **percentil** (p99 abaixo de 300 ms) e por operação. Lembre que a latência de uma requisição que chama vários serviços em sequência é a **soma** das latências; em paralelo, é a **maior** delas (e o p99 do conjunto é pior que o p99 de cada um).

**Por que o p99 do conjunto é pior?** Se uma página faz 10 chamadas em paralelo, e cada uma tem 1% de chance de estar no seu p99, a chance de pelo menos uma estar é de cerca de 10%. Ou seja, o p99 de cada serviço vira, aproximadamente, o p90 da página. É por isso que a cauda da latência importa tanto em sistemas com muitas chamadas, e por isso técnicas como timeouts curtos, retries com hedge (mandar uma segunda requisição se a primeira demorar) e menos chamadas por requisição fazem diferença.

**Durabilidade:** quais dados não podem ser perdidos de jeito nenhum (pagamentos) e quais podem (métricas aproximadas)? Isso define replicação síncrona, backups e o RPO (tópico 15).

**Multi-região** reduz a latência para usuários distantes e sobrevive à perda de uma região inteira, mas traz custo e complexidade enormes (replicação entre regiões, conflitos de escrita, consistência). Na maioria dos casos, uma região com várias zonas e um plano de recuperação de desastres basta.

**Exercício:** para o fluxo "devedor paga uma parcela pelo portal", que depende do portal, do serviço de acordos, do provedor de pagamento e do banco, calcule a disponibilidade máxima esperada com cada componente a 99,9%, e proponha mudanças de desenho que aumentem esse número.

- [ ] Sei calcular a indisponibilidade permitida por número de noves
- [ ] Sei calcular a disponibilidade de dependências em série
- [ ] Sei definir consistência, latência e durabilidade por funcionalidade
- [ ] Sei por que a cauda da latência piora com muitas chamadas paralelas

---

[← 23.4 Padrões recorrentes](04-padroes-recorrentes.md) · [← Índice](README.md) · [23.6 Comunicação na entrevista →](06-comunicacao-na-entrevista.md)

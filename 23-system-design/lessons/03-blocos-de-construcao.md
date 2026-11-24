# 23.3 Blocos de construção

Os componentes que aparecem em quase todo desenho, o problema que cada um resolve e onde ele foi estudado neste plano:

| Componente | Resolve | Tópico |
| --- | --- | --- |
| DNS e service discovery | Achar o endereço de um serviço sem fixá-lo no código; apontar o tráfego para outra região ou instância | 14, 15 |
| Load balancer (L4/L7) | Distribuir tráfego entre instâncias; remover instâncias com falha | 14 (Ingress/Gateway API), 15 |
| API gateway | Autenticação, rate limiting e roteamento num ponto único | 8 |
| Cache | Reduzir latência e carga na origem | 11 |
| CDN | Servir conteúdo estático e cacheável de um ponto próximo do usuário, tirando carga da origem | 11, 15 |
| Fila | Distribuir tarefas entre workers; absorver picos | 9 |
| Log de eventos (Kafka) | Eventos para vários consumidores; reprocessamento; ordem por chave | 9 |
| Banco relacional | Dados transacionais com consistência e consultas flexíveis | 7 |
| Banco NoSQL | Escala e latência previsível em padrões de acesso conhecidos | 13 |
| Armazenamento de objetos | Arquivos e grandes volumes baratos | 15 |
| Busca | Texto, relevância e filtros combinados | 13 |
| Workers e agendadores | Processamento em segundo plano e tarefas com horário | 3, 14 |
| Coordenação (leader election, lock distribuído) | Garantir que só uma instância faça um trabalho por vez (com lease e fencing); armazenar configuração crítica com consenso (etcd, ZooKeeper) | 10 |
| Data warehouse | Análises sobre grandes volumes | 13 |

A regra de ouro: para **cada componente** que você coloca no desenho, saiba dizer **por que** ele está lá, qual requisito ele atende, e **o que aconteceria sem ele**. Desenhos com Kafka, Redis, Elasticsearch e três bancos diferentes para um sistema de 10 requisições por segundo mostram falta de julgamento, não conhecimento. Comece simples e adicione componentes quando um requisito ou uma estimativa justificar.

**Por que cada componente precisa de justificativa?** Cada um traz custos: mais um sistema para operar e monitorar, mais um ponto de falha, mais uma fonte de inconsistência (um cache desatualizado, uma réplica com lag, um índice de busca atrasado), mais dinheiro. Um componente só se paga se o problema que ele resolve for real para aqueles requisitos. É a mesma lógica da aula 13.1 aplicada a todo o desenho.

**Exercício:** para o sistema de notificações estimado na aula anterior, desenhe duas versões: a mais simples que atende aos requisitos, e uma "superdimensionada". Para cada componente da segunda que não está na primeira, escreva qual requisito o justificaria.

- [ ] Sei o problema que cada bloco de construção resolve
- [ ] Sei justificar cada componente que coloco num desenho
- [ ] Sei os custos que cada componente adicional traz

---

[← 23.2 Estimativas de guardanapo](02-estimativas-de-guardanapo.md) · [← Índice](README.md) · [23.4 Padrões recorrentes →](04-padroes-recorrentes.md)

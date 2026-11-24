# 15.6 Bancos gerenciados

**RDS** roda PostgreSQL, MySQL, SQL Server e outros, com backups automáticos (com restauração para qualquer segundo dentro do período de retenção, de no máximo 35 dias; a restauração cria uma **nova** instância, não sobrescreve a atual), atualizações e failover gerenciados. Duas funcionalidades que a prova e a vida real confundem muito, e uma delas existe em duas versões:

|  | Multi-AZ (instância, a "clássica") | Multi-AZ DB cluster | Read replica |
| --- | --- | --- | --- |
| Objetivo | Disponibilidade | Disponibilidade e leitura | Escala de leitura |
| Topologia | Primário + 1 standby em outra AZ | Escritor + 2 leitores em 3 AZs | Instância separada |
| Replicação | Síncrona | Semissíncrona (basta um leitor confirmar) | Assíncrona (tem lag) |
| Recebe leituras? | Não (o standby é só reserva) | Sim, os dois leitores | Sim |
| Em caso de falha do primário | Failover automático em cerca de 1 a 2 minutos | Failover automático, tipicamente abaixo de 35 s (documentação do RDS) | Pode ser promovida manualmente |
| Outra região? | Não | Não | Sim, possível |

O **Multi-AZ DB cluster** (disponível para PostgreSQL e MySQL, só em algumas classes de instância) é o que costuma aparecer quando se diz "Multi-AZ com leitura": ele dá failover mais rápido e leituras nos standbys, mas não é o Aurora (outra arquitetura, abaixo).

**Aurora** é a versão da AWS compatível com PostgreSQL e MySQL, com armazenamento distribuído em seis cópias por três AZs, failover mais rápido, até 15 réplicas com pouco lag, e opções como:

- **Aurora Serverless v2** (hoje simplesmente "Aurora serverless"): a capacidade, medida em ACUs, se ajusta à carga e pode chegar a **zero ACU** com pausa e retomada automáticas. O **v1 foi descontinuado em 31/03/2025**; se ouvir falar dele, é material antigo.
- **Aurora Global Database:** replicação entre regiões com latência típica abaixo de 1 segundo (na prática, RPO de cerca de 1 s e RTO abaixo de 1 minuto para o failover, segundo a AWS; aula 15.10).
- **Aurora I/O-Optimized:** configuração sem cobrança por requisição de I/O, em troca de preço maior de instância e de armazenamento. A configuração padrão (Standard) cobra por I/O; vale comparar as duas quando o I/O é uma parte grande da conta.
- **Aurora DSQL:** banco SQL distribuído, serverless, compatível com PostgreSQL, com clusters multi-região **ativo-ativo** (é a resposta da AWS para "SQL com escrita em várias regiões", aulas 13.1 e 13.5). Tem restrições de compatibilidade e de transação, e não está em todas as regiões: avalie com cuidado antes de adotá-lo.
- **Aurora Limitless Database:** escala de escrita horizontal (sharding gerenciado) dentro de uma região, para volumes além de uma única instância escritora.

**Por que o failover do Multi-AZ não é instantâneo?** O RDS precisa detectar a falha, promover a reserva e atualizar o DNS do endpoint para apontar para ela. A aplicação vê erros de conexão durante esse tempo e precisa se reconectar. Três pontos costumam causar mais dano do que o failover em si:

- **Pool de conexões:** as conexões antigas apontam para o primário que caiu. Configure o Hikari com `maxLifetime` menor que o timeout de conexões ociosas da rede, `connectionTimeout` curto e validação de conexões, para que conexões mortas saiam rápido do pool e a aplicação não fique esperando até o timeout do sistema operacional.
- **Cache de DNS da JVM:** a propriedade `networkaddress.cache.ttl` controla por quanto tempo a JVM guarda o IP. Sem Security Manager (desativado de forma permanente a partir do Java 24, JEP 486), o padrão é de 30 segundos; a AWS recomenda um TTL de no máximo 60 s. Em Java 25 o risco de TTL "infinito" que vinha do Security Manager acabou, mas confira se alguma configuração antiga (`java.security`, flags) ainda não o altera.
- **Reconexão inteligente:** o **RDS Proxy** mantém um pool do lado da AWS e acelera o failover (a aplicação reconecta no proxy, não no banco), e o **AWS Advanced JDBC Wrapper** é um driver que envolve o JDBC e traz plugins de failover (detecta a nova instância sem esperar o DNS) e de autenticação IAM/Secrets Manager (aula 15.9).

**Aurora ou RDS?** O Aurora tem failover mais rápido, réplicas com menos lag e armazenamento que cresce sozinho, mas custa mais e, na configuração padrão, cobra por I/O. Para cargas moderadas, o RDS PostgreSQL Multi-AZ (instância ou cluster) costuma bastar.

**DynamoDB:** banco chave-valor e de documentos, totalmente gerenciado, com latência de milissegundos em qualquer escala (tópico 13). Modos de capacidade on-demand (paga por requisição; ótimo para cargas imprevisíveis; a AWS reduziu o preço em 50% em nov/2024) ou provisionada (mais barata para cargas estáveis); índices secundários (GSI); **Global Tables** (replicação multi-região ativo-ativo); **DynamoDB Streams** para reagir a mudanças; e **TTL** para expirar itens automaticamente. Números que você precisa saber (verificado em nov/2026): item de até **400 KB**; cada `Query` ou `Scan` devolve até **1 MB por página**; transações com até **100 itens** (4 MB); backup com **PITR** guarda até **35 dias**, e a restauração cria uma **nova tabela**.

Lembre que o DynamoDB exige a modelagem por padrão de acesso (aula 13.3). Escolher DynamoDB "porque é gerenciado e escala" e depois tentar fazer consultas relacionais com ele é um erro comum e caro.

**ElastiCache** oferece Redis ou Valkey (e Memcached) gerenciados, para cache e estruturas de dados (tópico 11).

**Exercício:** crie um RDS PostgreSQL Multi-AZ numa subnet privada, conecte a aplicação, e force um failover (reboot com failover) durante um teste de carga. Meça quanto tempo a aplicação fica com erros e verifique se ela se reconecta sozinha (configuração do pool e do DNS). Se quiser comparar, repita com um Multi-AZ DB cluster ou com o AWS Advanced JDBC Wrapper.

- [ ] Sei a diferença entre Multi-AZ (instância e cluster) e read replica
- [ ] Sei quando escolher RDS, Aurora (e suas variações: Serverless v2, Global Database, DSQL) ou DynamoDB
- [ ] Sei o que acontece com a aplicação num failover do RDS e como pool, DNS, RDS Proxy e JDBC Wrapper entram
- [ ] Sei por que o cache de DNS da JVM importa num failover
- [ ] Sei os limites principais do DynamoDB (item de 400 KB, página de 1 MB, transação de 100 itens)

**Versões verificadas em nov/2026:** Aurora Serverless v2 (v1 descontinuado em 31/03/2025); Aurora DSQL; Multi-AZ DB cluster com failover tipicamente abaixo de 35 s; DynamoDB (400 KB por item, 100 itens por transação, PITR de até 35 dias); Java 25 (Security Manager desativado, JEP 486, desde o Java 24).

---

[← 15.5 Armazenamento](05-armazenamento.md) · [← Índice](README.md) · [15.7 Integração entre serviços →](07-integracao-entre-servicos.md)

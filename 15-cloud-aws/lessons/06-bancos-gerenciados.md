# 15.6 Bancos gerenciados

**RDS** roda PostgreSQL, MySQL, SQL Server e outros, com backups automáticos (com restauração para qualquer segundo dentro do período de retenção), atualizações e failover gerenciados. Duas funcionalidades que a prova e a vida real confundem muito:

|  | Multi-AZ | Read replica |
| --- | --- | --- |
| Objetivo | Disponibilidade | Escala de leitura |
| Replicação | Síncrona | Assíncrona (tem lag) |
| Recebe leituras? | Na versão clássica, não (é só reserva) | Sim |
| Em caso de falha do primário | Failover automático em cerca de 1 a 2 minutos | Pode ser promovida manualmente |
| Outra região? | Não | Sim, possível |

**Aurora** é a versão da AWS compatível com PostgreSQL e MySQL, com armazenamento distribuído em seis cópias por três AZs, failover mais rápido, até 15 réplicas com pouco lag, e opções como Aurora Serverless (capacidade que se ajusta à carga) e Global Database (replicação entre regiões).

**Por que o failover do Multi-AZ não é instantâneo?** O RDS precisa detectar a falha, promover a reserva e atualizar o DNS do endpoint para apontar para ela. A aplicação vê erros de conexão durante esse tempo e precisa se reconectar: conexões antigas no pool apontam para o primário que caiu, e o DNS pode estar em cache na JVM (a propriedade `networkaddress.cache.ttl` controla isso; o padrão costuma ser curto, mas um security manager ou uma configuração antiga pode deixá-lo infinito).

**Aurora ou RDS?** O Aurora tem failover mais rápido, réplicas com menos lag e armazenamento que cresce sozinho, mas custa mais e tem um modelo de cobrança por I/O em algumas configurações. Para cargas moderadas, o RDS PostgreSQL Multi-AZ costuma bastar.

**DynamoDB:** banco chave-valor e de documentos, totalmente gerenciado, com latência de milissegundos em qualquer escala (tópico 13). Modos de capacidade on-demand (paga por requisição; ótimo para cargas imprevisíveis) ou provisionada (mais barata para cargas estáveis); índices secundários (GSI); **DynamoDB Streams** para reagir a mudanças; e **TTL** para expirar itens automaticamente.

Lembre que o DynamoDB exige a modelagem por padrão de acesso (aula 13.3). Escolher DynamoDB "porque é gerenciado e escala" e depois tentar fazer consultas relacionais com ele é um erro comum e caro.

**ElastiCache** oferece Redis ou Valkey (e Memcached) gerenciados, para cache e estruturas de dados (tópico 11).

**Exercício:** crie um RDS PostgreSQL Multi-AZ numa subnet privada, conecte a aplicação, e force um failover (reboot com failover) durante um teste de carga. Meça quanto tempo a aplicação fica com erros e verifique se ela se reconecta sozinha (configuração do pool e do DNS).

- [ ] Sei a diferença entre Multi-AZ e read replica
- [ ] Sei quando escolher RDS, Aurora ou DynamoDB
- [ ] Sei o que acontece com a aplicação num failover do RDS
- [ ] Sei por que o cache de DNS da JVM importa num failover

---

[← 15.5 Armazenamento](05-armazenamento.md) · [← Índice](README.md) · [15.7 Integração entre serviços →](07-integracao-entre-servicos.md)

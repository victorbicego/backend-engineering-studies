# 13.10 Dados e regulação

O GDPR (DSGVO, na Alemanha) afeta diretamente o design de dados, não apenas os processos jurídicos:

- **Minimização:** guarde só os dados necessários para a finalidade. Cada campo pessoal a mais é risco e obrigação a mais.
- **Retenção:** defina por quanto tempo cada tipo de dado fica guardado e apague automaticamente depois. Particionar por data (tópico 7) torna isso barato.
- **Direito de acesso e de exclusão:** é preciso conseguir exportar ou apagar todos os dados de uma pessoa. Isso exige saber onde estão **todas as cópias**: banco principal, réplicas, caches, índices de busca, modelos de leitura, data warehouse, backups, logs e tópicos do Kafka.
- **Crypto-shredding:** em sistemas com dados imutáveis (eventos, logs, backups), criptografe os dados pessoais de cada pessoa com uma chave própria; apagar a chave torna os dados ilegíveis em todas as cópias.
- **Pseudonimização e anonimização** para ambientes de teste e para analytics: substituir identificadores por códigos ou remover a possibilidade de identificar a pessoa.
- **Registro de acesso** a dados sensíveis (quem consultou o quê e quando).

Por que isso é problema de engenharia? Porque requisitos como "apagar todos os dados de uma pessoa em 30 dias" ou "não guardar dados por mais tempo que o necessário" são impossíveis de cumprir se o sistema não foi desenhado para isso: dados pessoais copiados para logs, eventos, caches e planilhas exportadas não têm como ser encontrados depois. Privacidade desde o design (*privacy by design*) é uma exigência do próprio regulamento.

Dados de cobrança têm regras adicionais: obrigações legais e fiscais de retenção podem exigir guardar dados por anos, o que pode conflitar com um pedido de exclusão. Nesses casos, a área jurídica e a de proteção de dados definem o que prevalece e por quanto tempo, e o sistema precisa suportar, por exemplo, bloquear o uso dos dados sem apagá-los até o fim do prazo legal.

**E os logs?** São uma das maiores fontes de vazamento e de dados pessoais esquecidos: um `log.info("Processando devedor {}", devedor)` com o `toString()` da entidade espalha nome, endereço e IBAN por um sistema de logs com retenção longa e acesso amplo. Registre identificadores, não dados pessoais, e mascare campos sensíveis (tópicos 17 e 19).

**Ambientes de teste com cópia de produção** são outro risco comum: dados reais de devedores num ambiente com controles mais fracos. Use dados sintéticos ou cópias pseudonimizadas.

Este material não substitui a orientação da área jurídica e do encarregado de proteção de dados (DPO): as obrigações exatas dependem do país, do tipo de dado e da finalidade. O papel da engenharia é tornar o sistema capaz de cumprir as regras que eles definem.

**Exercício:** para uma entidade com dados pessoais do seu sistema (o devedor, por exemplo), faça o inventário de todos os lugares onde os dados dela existem, incluindo cópias derivadas, e desenhe o processo técnico de exclusão (ou de bloqueio) em cada um.

- [ ] Sei mapear todas as cópias de um dado pessoal
- [ ] Sei o que é crypto-shredding e quando usar
- [ ] Sei lidar com o conflito entre retenção legal e exclusão
- [ ] Não registro dados pessoais em logs
- [ ] Não uso dados reais de produção em ambientes de teste sem pseudonimização

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-35 — Personal data inventory](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-35-personal-data-inventory.md)
- [P2-36 — Phase 2 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-36-phase-2-wrap-up.md)

---

[← 13.9 OLTP versus OLAP](09-oltp-versus-olap.md) · [← Índice](README.md)

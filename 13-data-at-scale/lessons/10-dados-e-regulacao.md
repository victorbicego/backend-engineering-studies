# 13.10 Dados e regulação

O GDPR (DSGVO, na Alemanha) afeta diretamente o design de dados, não apenas os processos jurídicos:

- **Minimização:** guarde só os dados necessários para a finalidade. Cada campo pessoal a mais é risco e obrigação a mais.
- **Retenção:** defina por quanto tempo cada tipo de dado fica guardado e apague automaticamente depois. Particionar por data (tópico 7) torna isso barato.
- **Direito de acesso e de exclusão:** é preciso conseguir exportar ou apagar todos os dados de uma pessoa. Isso exige saber onde estão **todas as cópias**: banco principal, réplicas, caches, índices de busca, modelos de leitura, data warehouse, backups, logs e tópicos do Kafka.
- **Crypto-shredding:** em sistemas com dados imutáveis (eventos, logs, backups), criptografe os dados pessoais de cada pessoa com uma chave própria; apagar a chave torna os dados ilegíveis em todas as cópias.
- **Pseudonimização e anonimização** para ambientes de teste e para analytics: pseudonimizar é substituir identificadores por códigos; anonimizar é remover de forma irreversível a possibilidade de identificar a pessoa. A diferença é legal: dado **pseudonimizado continua sendo dado pessoal** (GDPR, Art. 4(5) e considerando 26), porque quem tem a tabela de correspondência, ou outros dados cruzados, consegue reidentificar. Ele reduz o risco, mas segue no inventário e sujeito à exclusão. Só o dado **efetivamente anonimizado** sai do escopo, e isso é difícil: agregação, generalização (faixa de valor em vez do valor exato) e k-anonimato (cada combinação de atributos aparece em pelo menos *k* pessoas) ajudam, mas o risco de reidentificação por cruzamento com outros dados precisa ser avaliado.
- **Registro de acesso** a dados sensíveis (quem consultou o quê e quando).

Por que isso é problema de engenharia? Porque requisitos como "apagar todos os dados de uma pessoa em 30 dias" ou "não guardar dados por mais tempo que o necessário" são impossíveis de cumprir se o sistema não foi desenhado para isso: dados pessoais copiados para logs, eventos, caches e planilhas exportadas não têm como ser encontrados depois. Privacidade desde o design (*privacy by design*) é uma exigência do próprio regulamento.

Dados de cobrança têm regras adicionais: obrigações legais e fiscais de retenção podem exigir guardar dados por anos, o que pode conflitar com um pedido de exclusão. Nesses casos, a área jurídica e a de proteção de dados definem o que prevalece e por quanto tempo, e o sistema precisa suportar, por exemplo, bloquear o uso dos dados sem apagá-los até o fim do prazo legal. Um exemplo alemão típico: documentos contábeis e comerciais têm prazos de guarda de vários anos (HGB §257, AO §147, hoje entre 6 e 10 anos conforme o tipo; confirme os valores vigentes com o jurídico), e o prazo de *Verjährung* (prescrição) de uma cobrança, que no BGB é, em regra, de 3 anos (§195) e de 30 anos para créditos já reconhecidos em título (§197), define por quanto tempo ainda faz sentido guardar o histórico para se defender ou cobrar.

**Do requisito ao controle técnico:** a tabela mapeia o que o GDPR pede ao que a engenharia precisa ter. É um mapa para conversar com o jurídico, não uma interpretação da lei.

| Requisito | Artigo | Impacto técnico |
| --- | --- | --- |
| Base legal para tratar o dado (na cobrança, em geral execução do contrato ou interesse legítimo) | 6(1)(b), 6(1)(f) | Registrar a finalidade de cada dado; não reutilizar para outro fim sem nova avaliação |
| Prazo para atender o titular: 1 mês (prorrogável em casos complexos) | 12(3) | Processo de acesso e exclusão automatizado e com prazo medido |
| Direito ao apagamento, com exceções (obrigação legal, defesa de direitos) | 17 e 17(3) | Exclusão em todas as cópias; manter só o que a exceção cobre, com prazo |
| Restrição de tratamento (o "bloquear" desta aula) | 18 | Flag de bloqueio respeitada por todos os consumidores, sem apagar |
| Registro das atividades de tratamento | 30 | Inventário de dados pessoais mantido (exercício desta aula) |
| Notificação de incidente à autoridade em até 72 horas | 33 | Logs de acesso e detecção que permitam saber o que vazou e quando |
| Avaliação de impacto (DPIA) para tratamento de alto risco | 35 | Documentar riscos e controles antes de lançar |

**Apagar de onde não se apaga:** *backups* não permitem apagar uma linha; as estratégias são deixar a cópia expirar pela política de retenção (e documentar o prazo), manter um **registro de exclusões** reaplicado após qualquer restauração, e usar crypto-shredding por titular nos dados mais sensíveis. *Logs* imutáveis pedem que dados pessoais nem entrem neles. Em tópicos do **Kafka**, a retenção infinita guarda tudo para sempre: use retenção limitada, compactação com *tombstones* (mensagem com valor nulo para a chave) quando a chave for o titular, ou crypto-shredding nos eventos. No data lake, formatos como o Iceberg permitem `DELETE` por linha (aula 13.9).

**Fornecedores e nuvem:** enviar dados pessoais para um provedor de nuvem, de e-mail, de SMS ou de IA é uma transferência para um operador: exige contrato de processamento (DPA) e, se o dado sai do Espaço Econômico Europeu, um mecanismo de transferência (cláusulas contratuais padrão ou o EU-US Data Privacy Framework). Veja a aula 15.1.

**E os logs?** São uma das maiores fontes de vazamento e de dados pessoais esquecidos: um `log.info("Processando devedor {}", devedor)` com o `toString()` da entidade espalha nome, endereço e IBAN por um sistema de logs com retenção longa e acesso amplo. Registre identificadores, não dados pessoais, e mascare campos sensíveis (tópicos 17 e 19).

**Ambientes de teste com cópia de produção** são outro risco comum: dados reais de devedores num ambiente com controles mais fracos. Use dados sintéticos ou cópias pseudonimizadas.

Este material não substitui a orientação da área jurídica e do encarregado de proteção de dados (DPO): as obrigações exatas dependem do país, do tipo de dado e da finalidade. O papel da engenharia é tornar o sistema capaz de cumprir as regras que eles definem.

**Exercício:** para uma entidade com dados pessoais do seu sistema (o devedor, por exemplo), faça o inventário de todos os lugares onde os dados dela existem, incluindo cópias derivadas, e desenhe o processo técnico de exclusão (ou de bloqueio) em cada um.

- [ ] Sei mapear todas as cópias de um dado pessoal
- [ ] Sei o que é crypto-shredding e quando usar
- [ ] Sei lidar com o conflito entre retenção legal e exclusão
- [ ] Sei que dado pseudonimizado continua sendo dado pessoal e que só o anonimizado sai do escopo
- [ ] Sei mapear os principais requisitos do GDPR (base legal, prazo de resposta, apagamento e exceções, restrição, registro, incidente em 72 h) a controles técnicos
- [ ] Sei como tratar backups, logs imutáveis e tópicos do Kafka no direito de exclusão
- [ ] Não registro dados pessoais em logs
- [ ] Não uso dados reais de produção em ambientes de teste sem pseudonimização

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-35 — Personal data inventory](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-35-personal-data-inventory.md)
- [P2-36 — Phase 2 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-36-phase-2-wrap-up.md)

**Versões verificadas em nov/2026:** GDPR (Regulamento (UE) 2016/679) conforme os artigos citados; prazos alemães (HGB, AO, BGB) a confirmar com o jurídico; EU-US Data Privacy Framework

---

[← 13.9 OLTP versus OLAP](09-oltp-versus-olap.md) · [← Índice](README.md)

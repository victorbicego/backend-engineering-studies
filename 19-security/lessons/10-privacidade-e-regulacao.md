# 19.10 Privacidade e regulação

O GDPR (DSGVO, na Alemanha) não é só um assunto jurídico; ele define requisitos técnicos:

- **Base legal** para cada tratamento de dados pessoais. Em cobrança, normalmente a execução de contrato, o interesse legítimo e obrigações legais. Usar os dados para outra finalidade exige outra base legal.
- **Minimização:** coletar e guardar só o necessário.
- **Prazos de retenção** definidos e aplicados automaticamente (tópico 13).
- **Direitos dos titulares:** acesso (exportar os dados de uma pessoa), correção, exclusão, portabilidade, restrição do tratamento e oposição. Em cobrança, a exclusão costuma esbarrar em obrigações legais: a dívida, os pagamentos e a correspondência precisam ser guardados pelos prazos contábeis e de prescrição. A resposta técnica, nesses casos, é a **restrição do tratamento**: os dados ficam guardados e bloqueados para qualquer uso além da obrigação legal (nada de contato, nada de relatórios), até o fim do prazo, quando são apagados.
- **Decisões automatizadas (art. 22):** a pessoa tem o direito de não ficar sujeita a uma decisão **baseada exclusivamente** em tratamento automatizado que produza efeitos jurídicos ou a afete de forma significativa. Um *score* que decide sozinho quem vai para a cobrança judicial, ou que recusa um acordo sem intervenção humana, cai aqui: exige base legal específica, transparência sobre a lógica, e o direito de pedir revisão por uma pessoa.
- **Notificação de vazamentos** à autoridade de proteção de dados em até **72 horas** depois de se tomar conhecimento, e às pessoas afetadas quando o risco for alto. Isso exige saber rapidamente o que vazou, de quem e desde quando: logs de auditoria e observabilidade são essenciais.
- **Privacy by design e by default:** proteção de dados pensada desde o design, e as configurações padrão as mais protetoras.
- **Avaliação de impacto (DPIA)** para tratamentos de alto risco.
- **Segurança do tratamento (art. 32):** medidas técnicas adequadas ao risco, como criptografia (aula 19.7), controle de acesso e testes regulares. É o artigo que liga o GDPR ao resto deste tópico.
- **Documentação:** um **registro das atividades de tratamento** (art. 30: que dados, para quê, por quanto tempo, com quem são compartilhados) e um **contrato de operador** (art. 28) com cada fornecedor que trata dados em seu nome (o provedor de nuvem, o serviço de envio de cartas, o fornecedor do LLM, aula 30.10).

Na prática do desenvolvedor:

- Não registrar dados pessoais em logs, métricas ou traces (tópico 17).
- Mascarar ou anonimizar dados em ambientes de teste e em analytics, sabendo a diferença: **pseudonimizar** (trocar o nome por um ID, cifrar o IBAN com uma chave guardada à parte) reduz o risco, mas o dado **continua sendo pessoal** para o GDPR (Considerando 26), porque alguém com a chave ou a tabela de correspondência consegue reidentificar a pessoa. Só a **anonimização** de verdade, irreversível também por cruzamento com outros dados, tira o dado do alcance do GDPR, e ela é bem mais difícil do que parece.
- Registrar **quem acessou** dados sensíveis, quando e para quê (trilha de auditoria de leitura, não só de escrita).
- Saber onde estão todas as cópias de um dado pessoal (tópico 13).
- Envolver a área de proteção de dados (o Datenschutzbeauftragter, encarregado de proteção de dados) em fluxos novos, integrações com parceiros e uso de novos fornecedores, especialmente fora da União Europeia.

Empresas de cobrança e do setor financeiro costumam ter exigências extras de auditoria, retenção e segurança, vindas da regulação do setor e dos contratos com os clientes. Duas regulações europeias aparecem com frequência:

- **PSD2:** quando a plataforma inicia pagamentos ou acessa contas bancárias, entra a **autenticação forte do cliente** (SCA, com dois fatores) e, em geral, a integração com bancos por APIs reguladas (que costumam exigir o perfil FAPI, aula 19.3).
- **DORA** (*Digital Operational Resilience Act*, em vigor desde janeiro de 2025): vale para entidades financeiras reguladas na UE e, indiretamente, para os fornecedores de TIC delas. Exige gestão de risco de TIC, testes de resiliência, **notificação de incidentes graves** em prazos curtos e gestão do risco de terceiros (contratos, planos de saída). Se a plataforma atende bancos ou outras entidades reguladas, os contratos vão trazer essas exigências para o seu time.

**E no Brasil?** A **LGPD** segue a mesma lógica do GDPR, com algumas diferenças de nomes e prazos:

| | GDPR (UE) | LGPD (Brasil) |
|---|---|---|
| Autoridade | autoridades nacionais (na Alemanha, as dos estados e a federal) | ANPD |
| Pessoa responsável internamente | encarregado de proteção de dados (DPO, *Datenschutzbeauftragter*) | encarregado |
| Bases legais | seis | dez, incluindo **proteção do crédito**, diretamente relevante para cobrança |
| Comunicação de incidente à autoridade | até 72 horas | até **três dias úteis** (Resolução CD/ANPD nº 15/2024) |
| Decisões automatizadas | direito de não se sujeitar e de revisão humana (art. 22) | direito de pedir revisão (art. 20) |

Um sistema desenhado para o GDPR cumpre boa parte da LGPD, mas as bases legais, os prazos e a autoridade precisam estar no runbook de cada país em que a plataforma opera.

**Por que a auditoria de leitura importa tanto?** Porque, num vazamento por acesso indevido (um operador consultando devedores sem motivo, uma conta comprometida), a pergunta da autoridade e das pessoas afetadas é "quem viu os meus dados?". Sem registro de leitura, não há como responder, nem como dimensionar o incidente dentro das 72 horas. Esse registro precisa ser protegido contra alteração e guardado pelo prazo definido, e ele mesmo não deve conter os dados pessoais consultados, só a referência a eles.

Este material não substitui a orientação jurídica e do encarregado de proteção de dados; o papel da engenharia é construir sistemas capazes de cumprir as regras que eles definem (aula 13.10).

**Exercício:** implemente no projeto integrador uma trilha de auditoria de **leitura** para os dados de devedores (quem consultou, quando, qual endpoint, qual motivo), sem gravar os dados em si no log de auditoria. Depois escreva o procedimento técnico para atender a um pedido de acesso (exportar todos os dados de um devedor).

- [ ] Conheço as obrigações do GDPR que afetam o código
- [ ] Sei implementar trilhas de auditoria de acesso
- [ ] Sei quando envolver a área de proteção de dados
- [ ] Sei por que a auditoria de leitura é essencial para responder a um vazamento
- [ ] Sei a diferença entre pseudonimização e anonimização
- [ ] Sei o que o art. 22 exige de decisões automatizadas e quando usar a restrição do tratamento em vez da exclusão
- [ ] Conheço os paralelos com a LGPD e quando PSD2 e DORA entram em cena

**Versões verificadas em nov/2026:** GDPR (Regulamento UE 2016/679), LGPD (Lei 13.709/2018) e Resolução CD/ANPD nº 15/2024, DORA (aplicável desde 17/01/2025), PSD2

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-43 — Audit of personal-data reads](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-43-audit-of-personal-data-reads.md)
- [P3-44 — Data export and anonymisation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-44-data-export-and-anonymisation.md)
- [P3-45 — Phase 3 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-45-phase-3-wrap-up.md)

---

[← 19.9 Threat modeling](09-threat-modeling.md) · [← Índice](README.md)

# 19.10 Privacidade e regulação

O GDPR (DSGVO, na Alemanha) não é só um assunto jurídico; ele define requisitos técnicos:

- **Base legal** para cada tratamento de dados pessoais. Em cobrança, normalmente a execução de contrato, o interesse legítimo e obrigações legais. Usar os dados para outra finalidade exige outra base legal.
- **Minimização:** coletar e guardar só o necessário.
- **Prazos de retenção** definidos e aplicados automaticamente (tópico 13).
- **Direitos dos titulares:** acesso (exportar os dados de uma pessoa), correção, e exclusão quando aplicável.
- **Notificação de vazamentos** à autoridade de proteção de dados em até **72 horas** depois de se tomar conhecimento, e às pessoas afetadas quando o risco for alto. Isso exige saber rapidamente o que vazou, de quem e desde quando: logs de auditoria e observabilidade são essenciais.
- **Privacy by design e by default:** proteção de dados pensada desde o design, e as configurações padrão as mais protetoras.
- **Avaliação de impacto (DPIA)** para tratamentos de alto risco.

Na prática do desenvolvedor:

- Não registrar dados pessoais em logs, métricas ou traces (tópico 17).
- Mascarar ou anonimizar dados em ambientes de teste e em analytics.
- Registrar **quem acessou** dados sensíveis, quando e para quê (trilha de auditoria de leitura, não só de escrita).
- Saber onde estão todas as cópias de um dado pessoal (tópico 13).
- Envolver a área de proteção de dados (o Datenschutzbeauftragter, encarregado de proteção de dados) em fluxos novos, integrações com parceiros e uso de novos fornecedores, especialmente fora da União Europeia.

Empresas de cobrança e do setor financeiro costumam ter exigências extras de auditoria, retenção e segurança, vindas da regulação do setor e dos contratos com os clientes.

**Por que a auditoria de leitura importa tanto?** Porque, num vazamento por acesso indevido (um operador consultando devedores sem motivo, uma conta comprometida), a pergunta da autoridade e das pessoas afetadas é "quem viu os meus dados?". Sem registro de leitura, não há como responder, nem como dimensionar o incidente dentro das 72 horas. Esse registro precisa ser protegido contra alteração e guardado pelo prazo definido, e ele mesmo não deve conter os dados pessoais consultados, só a referência a eles.

Este material não substitui a orientação jurídica e do encarregado de proteção de dados; o papel da engenharia é construir sistemas capazes de cumprir as regras que eles definem (aula 13.10).

**Exercício:** implemente no projeto integrador uma trilha de auditoria de **leitura** para os dados de devedores (quem consultou, quando, qual endpoint, qual motivo), sem gravar os dados em si no log de auditoria. Depois escreva o procedimento técnico para atender a um pedido de acesso (exportar todos os dados de um devedor).

- [ ] Conheço as obrigações do GDPR que afetam o código
- [ ] Sei implementar trilhas de auditoria de acesso
- [ ] Sei quando envolver a área de proteção de dados
- [ ] Sei por que a auditoria de leitura é essencial para responder a um vazamento

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-43 — Audit of personal-data reads](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-43-audit-of-personal-data-reads.md)
- [P3-44 — Data export and anonymisation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-44-data-export-and-anonymisation.md)
- [P3-45 — Phase 3 wrap-up](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-45-phase-3-wrap-up.md)

---

[← 19.9 Threat modeling](09-threat-modeling.md) · [← Índice](README.md)

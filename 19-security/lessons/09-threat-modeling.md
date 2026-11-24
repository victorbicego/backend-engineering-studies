# 19.9 Threat modeling

Threat modeling é pensar como um atacante **durante o design**, quando corrigir é barato, em vez de descobrir as falhas em produção. Um processo simples, guiado por quatro perguntas:

1. **O que estamos construindo?** Desenhe um diagrama de fluxo de dados: atores, processos, armazenamentos, fluxos entre eles e as **fronteiras de confiança** (internet → gateway; serviço → banco; sua empresa → parceiro).
2. **O que pode dar errado?** Percorra cada elemento e cada fluxo com o STRIDE.
3. **O que vamos fazer a respeito?** Para cada ameaça: mitigar, aceitar (com justificativa), transferir ou eliminar a funcionalidade. Priorize por risco (probabilidade × impacto).
4. **Fizemos um bom trabalho?** Revise com outras pessoas e de novo quando o design mudar.

**Por que olhar as fronteiras de confiança?** Porque é nelas que os dados mudam de "controlados por nós" para "controlados por outro": entrada da internet, retorno de um parceiro, arquivo enviado por um credor. A maior parte das ameaças está nessas passagens, e é nelas que as validações, a autenticação e a autorização precisam estar.

| STRIDE | Ameaça | Exemplo no domínio de cobrança | Mitigação |
| --- | --- | --- | --- |
| Spoofing | Fingir ser outro | Alguém se passa pelo provedor de pagamento num webhook | Assinatura HMAC dos webhooks, mTLS |
| Tampering | Alterar dados | Alterar o valor de um acordo no trânsito ou no banco | TLS, assinaturas, controle de acesso ao banco, auditoria |
| Repudiation | Negar ter feito algo | Um operador nega ter concedido um desconto | Logs de auditoria imutáveis, com autor e horário |
| Information disclosure | Vazar dados | Um devedor vê os dados de outro (BOLA) | Autorização por dono do recurso, criptografia, minimização |
| Denial of service | Derrubar o serviço | Milhares de requisições ao endpoint de simulação de acordo | Rate limiting, quotas, autoscaling |
| Elevation of privilege | Ganhar permissões indevidas | Um devedor altera o próprio acordo para "cumprido" | Autorização em todas as camadas, DTOs de entrada específicos |

**Quanto tempo isso leva?** Para uma funcionalidade, uma sessão de uma hora com o time, um quadro e a tabela STRIDE já encontra os riscos mais importantes. Não precisa ser um documento enorme nem feito por especialistas: o valor está em pensar sistematicamente "como alguém poderia abusar disso?" antes de escrever o código. Faça de novo quando o design mudar (uma integração nova, um dado novo, um tipo de usuário novo).

**Como priorizar?** "Probabilidade × impacto" é o começo: uma matriz simples (baixo, médio, alto em cada eixo) já separa o que precisa de mitigação antes do lançamento do que pode esperar. Para vulnerabilidades concretas, o CVSS e as fontes da aula 19.8 ajudam. Evite o **DREAD**, um método antigo de pontuação que a própria Microsoft abandonou por ser subjetivo demais: notas diferentes para a mesma ameaça, dependendo de quem pontua.

**E a privacidade?** O STRIDE olha para segurança; o **LINDDUN** é o equivalente para ameaças à **privacidade**: vincular registros de uma pessoa (*Linking*), identificá-la, detectar a sua participação, ler dados que não deveria (*Data disclosure*), falta de transparência (*Unawareness*) e descumprimento de regras (*Non-compliance*). Num sistema de cobrança, cheio de dados pessoais e financeiros, rodar o LINDDUN no mesmo diagrama encontra problemas que o STRIDE não pega, e alimenta a análise de impacto exigida pelo GDPR (aula 19.10).

**Ferramentas:** um quadro branco basta. Para manter o modelo vivo junto com o código, o **OWASP Threat Dragon** desenha o diagrama e registra as ameaças num arquivo versionável, e abordagens de *threat model as code* (como o pytm) geram o diagrama e a lista de ameaças a partir de uma descrição em código, revisada no pull request como qualquer outra mudança.

**Exercício:** faça o threat model do fluxo "devedor paga uma parcela pelo portal" do projeto integrador: diagrama de fluxo de dados com as fronteiras de confiança, tabela STRIDE, e a lista priorizada de mitigações. Transforme as três mais importantes em tarefas.

- [ ] Sei desenhar um diagrama de fluxo com fronteiras de confiança
- [ ] Sei aplicar o STRIDE a um fluxo
- [ ] Sei priorizar e transformar ameaças em tarefas
- [ ] Faço threat modeling como uma sessão curta do time, não um documento enorme
- [ ] Sei priorizar ameaças sem o DREAD e quando usar o LINDDUN para privacidade

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-42 — Threat model of the online payment flow](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-42-threat-model-of-the-online-payment-flow.md)

---

[← 19.8 Cadeia de suprimentos](08-cadeia-de-suprimentos.md) · [← Índice](README.md) · [19.10 Privacidade e regulação →](10-privacidade-e-regulacao.md)

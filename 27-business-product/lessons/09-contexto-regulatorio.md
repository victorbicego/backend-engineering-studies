# 27.9 Contexto regulatório

Em setores regulados, a regulação vira requisito técnico e, muitas vezes, a prioridade número um: não cumpri-la pode significar multas, perda de licença ou de clientes. No setor de cobrança na Alemanha, o contexto inclui, entre outros:

- O **GDPR (DSGVO)** e as regras de proteção de dados (tópicos 13 e 19).
- As regras específicas da atividade de cobrança, incluindo a supervisão e o registro das empresas de cobrança, e as obrigações de **informação ao devedor** (o que precisa constar em cada comunicação, de forma clara).
- Regras sobre **custos e encargos** que podem ser cobrados do devedor.
- Limites e boas práticas de **contato** (horários, frequência, canais).
- **Prazos de prescrição** das dívidas, que afetam o que pode ser cobrado.
- Exigências de **retenção** e de **auditoria**, e os requisitos dos próprios clientes, especialmente bancos e empresas reguladas, que estendem as suas exigências de segurança e conformidade aos fornecedores.

**Onde estão os instrumentos?** A lista acima é genérica de propósito; a tabela abaixo dá nomes, para você saber o que perguntar. Tudo está marcado **"verificar com o jurídico ou o compliance"**: os parágrafos e as datas mudam, e esta aula não é aconselhamento jurídico.

| Norma | Impacto técnico | Quem confirma |
| --- | --- | --- |
| **RDG** (lei dos serviços jurídicos): registro das empresas de cobrança e deveres de informação ao devedor; os custos cobráveis seguem limites legais | Conteúdo obrigatório dos textos de comunicação; cálculo e limite de custos e encargos | Jurídico |
| **BGB**: prescrição regular de 3 anos (§ 195), que começa no fim do ano em que o crédito surgiu e o credor tomou conhecimento (§ 199); juros de mora (§ 288) | Cálculo de prazos e de juros testado (aula 32.7); aviso quando o crédito pode estar prescrito | Jurídico |
| **GDPR (DSGVO)** | Base legal, minimização, retenção, direitos dos titulares (aulas 13.10 e 19.10) | Proteção de dados / DPO |
| **GDPR, art. 22, e o acórdão do TJUE C-634/21 (SCHUFA, dez/2023)**: um *score* de crédito pode ser "decisão automatizada" quando o terceiro se apoia decisivamente nele | Se o motor de estratégia (aula 27.6) decide ou define o tratamento do devedor só por *score*: revisão humana, explicação da lógica, registro | Proteção de dados |
| **EU AI Act**: *scoring* de crédito de pessoas físicas é sistema de alto risco (Anexo III) | Gestão de risco, qualidade dos dados, registro e supervisão humana. Pelo acordo político sobre o "Digital Omnibus" (2026), as obrigações de alto risco do Anexo III seriam adiadas para 02/12/2027; confirme se isso já foi publicado | Jurídico / compliance |
| **DORA** (Reg. UE 2022/2554, desde 17/01/2025), para clientes bancários | Exigências de resiliência, incidentes e saída que descem para o seu contrato (aulas 27.6 e 32.8) | Compliance |
| **Diretiva (UE) 2023/2225 (crédito ao consumidor)**: aplicável desde 20/11/2026; a Alemanha publicou a lei de transposição em maio/2026 (segundo fontes públicas) | Pode alterar contratos de crédito, informação ao consumidor e produtos (como *buy now, pay later*) que geram a dívida cobrada | Jurídico |
| **Pagamentos na Europa e na Suíça** (aula 32.4) | Regras de SEPA, de autenticação e de supervisão dos fluxos de pagamento do devedor | Compliance |

**De onde vêm as regras de contato?** Horários, frequência e canais **não** são, em geral, uma lei única e geral: vêm de três lugares. Da **lei** (por exemplo, o que a comunicação deve conter e o que não pode ser dito); do **contrato com o credor** (muitos credores impõem horários, limites e canais mais restritivos, e a regra pode variar por credor); e da **política interna** da empresa, normalmente mais conservadora que a lei. Ao implementar um limite, descubra qual dos três é a fonte, porque isso define quem pode mudá-lo e quão rápido.

Como essas regras mudam e têm detalhes jurídicos, a fonte da verdade é sempre a área jurídica e de compliance da empresa. O papel do desenvolvedor:

1. **Entender quais regras afetam o seu sistema**, com a ajuda do jurídico e do compliance.
2. **Transformá-las em requisitos testáveis**, que viram regras de domínio com testes automatizados.
3. **Manter trilhas de auditoria** que permitam provar o cumprimento (quem foi contatado, quando, por qual canal, com qual conteúdo).
4. **Envolver o jurídico e o compliance cedo** em funcionalidades novas, não às vésperas do lançamento.

```java
// Uma regra regulatória como regra de domínio testável (os valores vêm da configuração validada pelo jurídico)
public boolean tentarContato(Devedor d, Canal canal, ZonedDateTime momento) {
    var local = momento.withZoneSameInstant(d.fusoHorario());
    var motivo = d.optOut(canal) ? Motivo.OPT_OUT
        : !politica.horarioPermitido(canal, local.toLocalDate(), local.toLocalTime(), d.bundesland())
            ? Motivo.FORA_DO_HORARIO
            : Motivo.PERMITIDO;
    if (motivo == Motivo.PERMITIDO) {
        // semana de calendário (segunda a domingo) no fuso do devedor
        var semana = local.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        // reserva atômica: UPDATE contador_semanal SET n = n + 1 WHERE ... AND n < :max
        // (1 linha afetada = reservado); evita que dois envios concorrentes passem pelo limite
        if (!contadores.reservar(d.id(), canal, semana, politica.maxContatosSemana(canal))) {
            motivo = Motivo.LIMITE_SEMANAL;
        }
    }
    auditoria.registrar(d.id(), canal, momento, motivo); // também registra os bloqueios, com o motivo
    return motivo == Motivo.PERMITIDO;
}
// Testes: fora do horário, em feriado do estado do devedor, com opt-out, no limite semanal, duas tentativas concorrentes...
```

Três detalhes do código que importam. **Feriado depende de data e de estado federado (Bundesland)**: por isso `horarioPermitido` recebe a data e o estado do devedor, e não só hora e dia da semana. **Contar e depois enviar é uma corrida** (*check-then-act*): se duas threads leem "1 contato" ao mesmo tempo, as duas enviam e o limite de 2 vira 3; por isso o limite é **reservado** numa operação atômica (um `UPDATE` condicional sobre uma linha-contador, que o banco serializa), e a reserva é desfeita se o envio falhar. E a **janela** precisa ser uma decisão explícita: "por semana" aqui é a semana de calendário; uma janela móvel de 7 dias (`Duration.ofDays(7)`) é outra regra, mais restritiva, e quem escolhe é o jurídico ou o contrato. Por fim, a trilha de auditoria registra **cada decisão com o motivo**, inclusive os bloqueios, que é o que permite provar o cumprimento (item 3 acima).

Conhecer bem a regulação do domínio é um diferencial grande para um staff engineer ou arquiteto: ele entende por que as coisas são como são, antecipa impactos de mudanças regulatórias e conversa de igual para igual com o jurídico e com o compliance.

**Por que os valores vêm da configuração, e não do código?** Porque as regras mudam (um novo limite de contatos, um feriado regional, uma decisão de tribunal) e às vezes variam por credor ou por país. Com os valores configuráveis, validados e versionados (aula 6.8), uma mudança regulatória vira uma alteração de configuração revisada pelo jurídico, e não um deploy às pressas. A estrutura da regra (verificar horário, opt-out e limite) continua no código, com testes.

**E se o jurídico não souber responder em termos técnicos?** É normal; o trabalho de tradução é seu. Leve exemplos concretos ("um devedor em Munique, num feriado da Baviera, às 19h50, com 2 SMS na semana: podemos enviar?"). Exemplos concretos geram respostas precisas, e viram casos de teste.

**Exercício:** com a ajuda do jurídico ou do compliance da sua empresa, liste as cinco regras regulatórias que mais afetam o sistema em que você trabalha. Para cada uma, verifique se existe uma regra de domínio com testes automatizados que a garanta, e se há trilha de auditoria suficiente para prová-la.

- [ ] Sei quais regras regulatórias afetam o meu sistema
- [ ] Transformo regras regulatórias em requisitos testáveis
- [ ] Envolvo o jurídico e o compliance cedo
- [ ] Sei transformar dúvidas regulatórias em exemplos concretos para o jurídico
- [ ] Sei nomear os principais instrumentos (RDG, BGB, GDPR art. 22, AI Act, DORA) e quem confirma cada um
- [ ] Sei descobrir se uma regra de contato vem da lei, do contrato com o credor ou da política interna

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-09 — Requirement-to-test compliance matrix](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-09-requirement-to-test-compliance-matrix.md)

**Versões verificadas em nov/2026:** DORA (Reg. UE 2022/2554) em aplicação desde 17/01/2025; Diretiva (UE) 2023/2225 aplicável desde 20/11/2026; EU AI Act com prazos de alto risco em revisão (Digital Omnibus: 02/12/2027 para o Anexo III, a confirmar)

---

[← 27.8 FinOps básico](08-finops-basico.md) · [← Índice](README.md)

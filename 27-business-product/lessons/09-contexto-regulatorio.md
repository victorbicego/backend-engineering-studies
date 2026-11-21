# 27.9 Contexto regulatório

Em setores regulados, a regulação vira requisito técnico e, muitas vezes, a prioridade número um: não cumpri-la pode significar multas, perda de licença ou de clientes. No setor de cobrança na Alemanha, o contexto inclui, entre outros:

- O **GDPR (DSGVO)** e as regras de proteção de dados (tópicos 13 e 19).
- As regras específicas da atividade de cobrança, incluindo a supervisão e o registro das empresas de cobrança, e as obrigações de **informação ao devedor** (o que precisa constar em cada comunicação, de forma clara).
- Regras sobre **custos e encargos** que podem ser cobrados do devedor.
- Limites e boas práticas de **contato** (horários, frequência, canais).
- **Prazos de prescrição** das dívidas, que afetam o que pode ser cobrado.
- Exigências de **retenção** e de **auditoria**, e os requisitos dos próprios clientes, especialmente bancos e empresas reguladas, que estendem as suas exigências de segurança e conformidade aos fornecedores.

Como essas regras mudam e têm detalhes jurídicos, a fonte da verdade é sempre a área jurídica e de compliance da empresa. O papel do desenvolvedor:

1. **Entender quais regras afetam o seu sistema**, com a ajuda do jurídico e do compliance.
2. **Transformá-las em requisitos testáveis**, que viram regras de domínio com testes automatizados.
3. **Manter trilhas de auditoria** que permitam provar o cumprimento (quem foi contatado, quando, por qual canal, com qual conteúdo).
4. **Envolver o jurídico e o compliance cedo** em funcionalidades novas, não às vésperas do lançamento.

```java
// Uma regra regulatória como regra de domínio testável (os valores vêm da configuração validada pelo jurídico)
public boolean contatoPermitido(Devedor d, Canal canal, ZonedDateTime momento) {
    var local = momento.withZoneSameInstant(d.fusoHorario());
    return politica.horarioPermitido(canal, local.toLocalTime(), local.getDayOfWeek())
        && !d.optOut(canal)
        && contatosRecentes.contar(d.id(), canal, Duration.ofDays(7)) < politica.maxContatosSemana(canal);
}
// Testes: fora do horário, em feriado, com opt-out, no limite semanal...
```

Conhecer bem a regulação do domínio é um diferencial grande para um staff engineer ou arquiteto: ele entende por que as coisas são como são, antecipa impactos de mudanças regulatórias e conversa de igual para igual com o jurídico e com o compliance.

**Por que os valores vêm da configuração, e não do código?** Porque as regras mudam (um novo limite de contatos, um feriado regional, uma decisão de tribunal) e às vezes variam por credor ou por país. Com os valores configuráveis, validados e versionados (aula 6.8), uma mudança regulatória vira uma alteração de configuração revisada pelo jurídico, e não um deploy às pressas. A estrutura da regra (verificar horário, opt-out e limite) continua no código, com testes.

**E se o jurídico não souber responder em termos técnicos?** É normal; o trabalho de tradução é seu. Leve exemplos concretos ("um devedor em Munique, num feriado da Baviera, às 19h50, com 2 SMS na semana: podemos enviar?"). Exemplos concretos geram respostas precisas, e viram casos de teste.

**Exercício:** com a ajuda do jurídico ou do compliance da sua empresa, liste as cinco regras regulatórias que mais afetam o sistema em que você trabalha. Para cada uma, verifique se existe uma regra de domínio com testes automatizados que a garanta, e se há trilha de auditoria suficiente para prová-la.

- [ ] Sei quais regras regulatórias afetam o meu sistema
- [ ] Transformo regras regulatórias em requisitos testáveis
- [ ] Envolvo o jurídico e o compliance cedo
- [ ] Sei transformar dúvidas regulatórias em exemplos concretos para o jurídico

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P5-09 — Requirement-to-test compliance matrix](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P5-09-requirement-to-test-compliance-matrix.md)

---

[← 27.8 FinOps básico](08-finops-basico.md) · [← Índice](README.md)

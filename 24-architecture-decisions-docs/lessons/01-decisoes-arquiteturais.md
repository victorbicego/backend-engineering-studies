# 24.1 Decisões arquiteturais

Nem toda decisão técnica precisa de registro formal. Registre quando a decisão:

- É **difícil ou cara de reverter** (escolha de banco, de broker de mensagens, de estilo de comunicação entre serviços).
- **Afeta vários times ou serviços** (padrão de autenticação entre serviços, formato de eventos, versionamento de APIs).
- Envolve **trade-offs relevantes**, em que havia alternativas razoáveis.
- Vai gerar a pergunta **"por que fizeram assim?"** daqui a um ou dois anos.
- Responde a um **requisito arquiteturalmente significativo** (ASR, do inglês *architecturally significant requirement*): um requisito de qualidade ou restrição que molda a estrutura do sistema, como "nenhum pagamento pode ser perdido" ou "atender a auditoria da regulação".

Uma ideia útil para calibrar o esforço é a distinção entre decisões **de mão dupla** (reversíveis e baratas de desfazer) e **de mão única** (caras ou impossíveis de desfazer), detalhada na aula 25.4. Só as de mão única, ou as que se encaixam nos critérios acima, merecem um registro formal; para uma decisão reversível e barata (a biblioteca de um utilitário, o nome de um módulo), a descrição do pull request ou da mensagem de commit basta. E decida **no último momento responsável**: quando adiar mais custaria mais do que decidir, não antes, para não travar o time por informações que ainda não existem.

Uma boa decisão, registrada ou não, tem os mesmos elementos:

1. **O problema e o contexto:** o que precisa ser decidido e por quê agora; as restrições (prazo, time, tecnologias existentes, regulação).
2. **Os critérios**, de preferência os atributos de qualidade priorizados (tópico 20).
3. **As opções** consideradas, incluindo "não fazer nada".
4. **A decisão** e o motivo.
5. **As consequências:** o que fica mais fácil, o que fica mais difícil, os riscos aceitos, e o que faria reavaliar a decisão.

O item 5 é o mais esquecido e um dos mais valiosos: registrar **em que condições a decisão deve ser revista** ("reavaliar se o volume passar de 1.000 eventos por segundo") evita que ela seja seguida cegamente depois de o contexto mudar, e também que seja rediscutida sem motivo.

**Por que registrar, se o time lembra?** Porque o time muda. Em dois anos, metade das pessoas saiu ou mudou de área, e a decisão vira um "sempre foi assim" que ninguém se sente seguro para mudar (ou que alguém muda sem saber o problema que ela resolvia). O registro preserva o contexto que não aparece no código: as restrições da época, as alternativas descartadas e os riscos aceitos.

**E decisões erradas?** Elas acontecem, e tudo bem: uma decisão é boa ou ruim em relação às informações disponíveis quando foi tomada. Com o contexto registrado, fica fácil distinguir "a decisão foi ruim" de "o contexto mudou", e a discussão sobre mudá-la vira técnica, e não pessoal.

**Exercício:** liste as dez decisões técnicas mais importantes do sistema em que você trabalha. Para cada uma, verifique se o motivo está registrado em algum lugar, e se alguém do time saberia explicar as alternativas que foram descartadas.

- [ ] Sei identificar quais decisões merecem registro (e quais cabem só no pull request)
- [ ] Sei os elementos de uma boa decisão, incluindo quando revê-la
- [ ] Sei distinguir uma decisão ruim de uma decisão cujo contexto mudou

---

[← Índice](README.md) · [24.2 ADRs →](02-adrs.md)

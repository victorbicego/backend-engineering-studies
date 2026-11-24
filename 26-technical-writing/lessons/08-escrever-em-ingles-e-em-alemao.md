# 26.8 Escrever em inglês e em alemão

Muitas empresas de tecnologia em Berlim usam o inglês para documentação técnica e código; empresas mais tradicionais e as áreas de negócio, jurídica e de proteção de dados costumam usar o alemão. Se você trabalha (ou vai trabalhar) em alemão, provavelmente vai escrever nas duas línguas. Algumas dicas:

- **Mantenha modelos próprios** (design doc, ADR, postmortem, status update, RFC) nos dois idiomas, com as expressões que você usa com frequência já prontas.
- **Use frases simples e diretas:** muitos leitores também não são nativos, e textos simples são mais claros para todos.
- **Mantenha um glossário bilíngue** do domínio (tópico 21). Alguns termos alemães (Mahnung, Forderung, Ratenzahlung, Verjährung, Schuldner, Gläubiger) têm significados jurídicos precisos e às vezes é melhor manter o termo original do que traduzir. Cuidado com palavras do português que cobrem coisas juridicamente distintas, como "acordo":

| Português | Alemão | Equivalente jurídico (confirme com o jurídico) |
| --- | --- | --- |
| Acordo de parcelamento | Ratenzahlungsvereinbarung | O valor devido não muda; muda a forma de pagar (parcelas) |
| Acordo com abatimento | Vergleich | As partes cedem: o credor aceita menos que o total para encerrar a dívida |
| Prorrogação de prazo | Stundung | Adia o vencimento, sem reduzir o valor |
| Lembrete ou notificação de cobrança | Mahnung | Comunicação formal de cobrança; pode ter efeitos jurídicos (como constituir em mora) |

Escolher o termo errado num contrato, num e-mail ao devedor ou num nome de tabela pode mudar o significado jurídico; na dúvida, pergunte e registre a definição no glossário. Aqui, "acordo" no exemplo de status abaixo é o de parcelamento.

Mais dicas:

- **Documentos formais em alemão** esperam mais estrutura, precisão e formalidade (Sie, não du, a menos que a cultura da empresa seja informal). Na dúvida, siga o padrão dos documentos existentes na empresa.
- **Ferramentas de revisão** (corretores gramaticais, tradutores, assistentes de escrita) ajudam com gramática e fluidez; revise você mesmo o conteúdo técnico e os termos do domínio. **Não cole texto confidencial nem dados pessoais** (de devedores, de credores, contratos, trechos de código sensíveis) em serviços públicos: use a versão empresarial aprovada pela sua empresa, ou anonimize antes (aula 25.11).
- **Peça revisão** a um colega nativo nos documentos mais importantes, e anote os erros recorrentes para não repeti-los.

**E o código, em que língua?** Escolha uma língua para os identificadores e mantenha-a (aula 21.2). O mais comum em empresas internacionais é o código em inglês, com os termos do domínio que não têm tradução exata mantidos no original e documentados no glossário (por exemplo, `Mahnung` ou `dunningLetter`, mas sempre o mesmo). Misturar as duas línguas sem critério é o pior caso.

```text
Modelo de status update em alemão (mesmo formato da aula 26.7):
  Migration Ratenzahlungsvereinbarungen – KW 41 – Status: GEFÄHRDET   (Ampel: im Plan / gefährdet / verzögert)
  Prognose:         zwischen 15.12. und 22.12. (vorher: 08.12.)
  Erledigt:         Abfragen laufen zu 100 % über den neuen Service; Abgleich seit 7 Tagen ohne Abweichungen
  Nächste Schritte: Anlage von Ratenzahlungsvereinbarungen schrittweise migrieren (10 % in KW 42)
  Risiken:          Die Anbindung an Gläubiger X hängt noch vom Altsystem ab (ca. 1 Woche Mehraufwand); Termin am Dienstag
  Benötigt:         Entscheidung bis Donnerstag: A) 08.12. ohne Gläubiger X (empfohlen) oder B) 22.12. mit allen;
                    Freigabe des Plattform-Teams für das neue Kafka-Topic
```

**Exercício:** monte os seus modelos de design doc, ADR, postmortem e status update em alemão e em inglês, e um glossário bilíngue com 30 termos do seu domínio.

- [ ] Tenho modelos de documentos nos dois idiomas
- [ ] Mantenho um glossário bilíngue do domínio, com o equivalente jurídico dos termos
- [ ] Não colo dados confidenciais em ferramentas de tradução ou de escrita não aprovadas
- [ ] Sigo uma regra consistente de idioma para o código e os termos do domínio

---

[← 26.7 Comunicação assíncrona](07-comunicacao-assincrona.md) · [← Índice](README.md) · [26.9 Escrita pública →](09-escrita-publica.md)

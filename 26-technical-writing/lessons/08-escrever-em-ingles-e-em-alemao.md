# 26.8 Escrever em inglês e em alemão

Muitas empresas de tecnologia em Berlim usam o inglês para documentação técnica e código; empresas mais tradicionais e as áreas de negócio, jurídica e de proteção de dados costumam usar o alemão. Como você trabalha em alemão, provavelmente vai escrever nas duas línguas. Algumas dicas:

- **Mantenha modelos próprios** (design doc, ADR, postmortem, status update, RFC) nos dois idiomas, com as expressões que você usa com frequência já prontas.
- **Use frases simples e diretas:** muitos leitores também não são nativos, e textos simples são mais claros para todos.
- **Mantenha um glossário bilíngue** do domínio (tópico 21). Alguns termos alemães (Mahnung, Forderung, Ratenzahlung, Verjährung, Schuldner, Gläubiger) têm significados jurídicos precisos e às vezes é melhor manter o termo original do que traduzir.
- **Documentos formais em alemão** esperam mais estrutura, precisão e formalidade (Sie, não du, a menos que a cultura da empresa seja informal). Na dúvida, siga o padrão dos documentos existentes na empresa.
- **Ferramentas de revisão** (corretores gramaticais, tradutores, assistentes de escrita) ajudam com gramática e fluidez; revise você mesmo o conteúdo técnico e os termos do domínio.
- **Peça revisão** a um colega nativo nos documentos mais importantes, e anote os erros recorrentes para não repeti-los.

**E o código, em que língua?** Escolha uma língua para os identificadores e mantenha-a (aula 21.2). O mais comum em empresas internacionais é o código em inglês, com os termos do domínio que não têm tradução exata mantidos no original e documentados no glossário (por exemplo, `Mahnung` ou `dunningLetter`, mas sempre o mesmo). Misturar as duas línguas sem critério é o pior caso.

```text
Modelo de status update em alemão:
  Migration Ratenvereinbarungen – KW 41
  Erledigt:        Abfragen laufen zu 100 % über den neuen Service; Abgleich seit 7 Tagen ohne Abweichungen
  Nächste Schritte: Anlage von Ratenvereinbarungen schrittweise migrieren (10 % in KW 42)
  Risiken:         Die Anbindung an Gläubiger X hängt noch vom Altsystem ab; Termin am Dienstag
  Benötigt:        Freigabe des Plattform-Teams für das neue Kafka-Topic
```

**Exercício:** monte os seus modelos de design doc, ADR, postmortem e status update em alemão e em inglês, e um glossário bilíngue com 30 termos do seu domínio.

- [ ] Tenho modelos de documentos nos dois idiomas
- [ ] Mantenho um glossário bilíngue do domínio
- [ ] Sigo uma regra consistente de idioma para o código e os termos do domínio

---

[← 26.7 Comunicação assíncrona](07-comunicacao-assincrona.md) · [← Índice](README.md) · [26.9 Escrita pública →](09-escrita-publica.md)

# 9.8 Design de eventos

Um evento publicado é um contrato com consumidores que você talvez nem conheça, e, num log com retenção longa, ele pode ser lido anos depois. Mudar um evento é tão difícil quanto mudar uma API pública (aula 8.6), então vale pensar no design antes da primeira publicação.

## Notificação ou transferência de estado

Dois estilos de evento, com trade-offs opostos:

- **Notificação** ("a fatura 123 foi paga", só com o ID): o evento é pequeno e o contrato é estável, mas cada consumidor precisa chamar o produtor para buscar os dados, criando acoplamento em tempo de execução (se o produtor estiver fora, o consumidor também para).
- **Transferência de estado** (o evento leva os dados relevantes: valor, data, devedor, meio de pagamento): os consumidores são independentes, mas o evento é maior e o seu formato vira um contrato importante.

Na notificação, há ainda um problema sutil: quando o consumidor busca os dados, ele recebe o estado **atual**, não o do momento do evento. Se o evento "pagamento registrado" for processado depois de um estorno, a busca já mostra o pagamento estornado. Às vezes é o desejado, às vezes não.

Na prática, o mais comum é a transferência de estado com os dados que **os consumidores precisam** (não a entidade inteira). Um meio-termo é incluir o essencial e deixar dados volumosos ou sensíveis para busca sob demanda.

```json
{
  "eventoId": "0192f3a4-7c1e-7d2a-9b1f-3c4d5e6f7a8b",
  "tipo": "PagamentoRegistrado",
  "versaoSchema": 2,
  "ocorridoEm": "2026-10-07T14:03:11Z",
  "correlacaoId": "req-8f2a91",
  "agregadoId": "fatura-123",
  "versaoAgregado": 7,
  "dados": { "faturaId": "123", "valor": "150.00", "moeda": "EUR", "meio": "SEPA" }
}
```

Repare que o valor está como texto (`"150.00"`): números em JSON costumam ser lidos como ponto flutuante por muitas bibliotecas, o que é inaceitável para dinheiro (aula 7.6).

Dois detalhes do exemplo: o `eventoId` é um **UUID v7**, ordenado por tempo, o que deixa os índices de deduplicação dos consumidores (aula 9.6) compactos e permite ordenar eventos pelo ID quando o relógio for confiável (aula 7.6). E o `versaoSchema` no corpo faz sentido em JSON puro; com Avro ou Protobuf e um Schema Registry, o serializador já grava o ID do schema no início da mensagem, e repetir a versão no corpo vira redundância que pode divergir.

## Boas práticas

- **Nome no passado e com significado de negócio:** `AcordoQuebrado`, `ParcelaPaga`; não `AcordoUpdated`, que não diz o que aconteceu.
- **Metadados sempre:** ID único do evento (para idempotência), tipo, versão do schema, momento em que ocorreu, ID de correlação (para rastrear o fluxo) e a versão do agregado (para ordem).
- **Não publique a entidade interna do banco:** o evento é um contrato público; a tabela é um detalhe interno que precisa poder mudar.

Por que eventos genéricos como `AcordoUpdated` são ruins? Porque cada consumidor precisa comparar campos para descobrir o que aconteceu, e várias situações de negócio diferentes (uma renegociação, uma correção de dado, uma quebra) ficam indistinguíveis. Eventos com significado deixam a intenção explícita e permitem que cada consumidor se inscreva só no que importa.

**Eventos e CDC.** Publicar mudanças de tabelas diretamente com o Debezium (sem outbox) é tentador, mas expõe o esquema do banco como contrato: renomear uma coluna quebra todos os consumidores. Para eventos entre serviços, use a outbox (aula 9.5) com eventos desenhados; o CDC direto serve para replicação de dados (um data warehouse, por exemplo).

**Dados pessoais em eventos.** Um evento com nome, endereço e IBAN do devedor fica em todos os tópicos, réplicas e DLTs pela retenção inteira, e é copiado para cada consumidor. Inclua só o que for necessário, e lembre que apagar dados de um log é difícil (o direito ao esquecimento, aulas 13.10 e 19.10). Uma técnica é guardar os dados sensíveis criptografados com uma chave por pessoa e, para "apagar", descartar a chave (*crypto-shredding*).

## Schemas

Formatos como Avro ou Protobuf, registrados num **Schema Registry**, permitem que o registry recuse schemas incompatíveis antes que eles quebrem os consumidores. Com JSON, use JSON Schema e testes de contrato (tópico 5). Além do Confluent Schema Registry, há alternativas como o Apicurio Registry e o AWS Glue Schema Registry, com os mesmos conceitos.

O que é "compatível" depende do **modo** configurado no registry, e cada modo permite mudanças diferentes:

| Modo | Garantia | Pode | Não pode | Quem atualiza primeiro |
|---|---|---|---|---|
| **BACKWARD** (padrão do Confluent) | consumidores com o schema novo leem eventos antigos | remover campos; adicionar campos **com valor padrão** | adicionar campo obrigatório sem padrão | os **consumidores** |
| **FORWARD** | consumidores com o schema antigo leem eventos novos | adicionar campos; remover campos que tinham valor padrão | remover campo obrigatório | os **produtores** |
| **FULL** | as duas garantias ao mesmo tempo | adicionar ou remover só campos com valor padrão | quase todo o resto | qualquer ordem |

Renomear um campo ou mudar o seu tipo de forma incompatível quebra em todos os modos. E há uma armadilha nos nomes: BACKWARD, FORWARD e FULL comparam o schema novo **só com a última versão**. Num log com retenção longa, em que um consumidor pode reler eventos de várias versões atrás, use as variantes **`_TRANSITIVE`** (`FULL_TRANSITIVE`, por exemplo), que comparam com **todas** as versões registradas.

O registry só verifica a compatibilidade quando o schema é **registrado**. Se os produtores registrarem schemas sozinhos na primeira publicação (`auto.register.schemas=true`, o padrão de vários serializadores), a verificação acontece em produção. O fluxo seguro: `auto.register.schemas=false` nos produtores, e o CI registra (ou testa a compatibilidade com a API do registry) antes do deploy, falhando o build se a mudança for incompatível. O *subject* (o nome sob o qual as versões são guardadas) segue uma estratégia configurável; a padrão é `<tópico>-value`, e a `RecordNameStrategy` permite vários tipos de evento no mesmo tópico.

Para documentar os eventos, a **AsyncAPI** (versão 3) faz para mensageria o que o OpenAPI faz para HTTP (aula 8.5), e o **CloudEvents** padroniza os metadados do envelope (`id`, `type`, `source`, `time`), o que ajuda quando eventos atravessam ferramentas diferentes.

**E quando a mudança incompatível é inevitável?** Crie um **novo tipo de evento** (ou um novo tópico, `eventos-pagamento-v2`), publique os dois durante a migração dos consumidores, e só então pare de publicar o antigo. É o expand-contract (aula 7.8) aplicado a eventos.

**Exercício:** defina os eventos do ciclo de vida de uma dívida no seu domínio (registrada, notificada, acordo criado, parcela paga, acordo quebrado, quitada), com nome, estilo escolhido, metadados e campos. Registre o schema de um deles no Schema Registry e tente uma mudança incompatível.

- [ ] Sei escolher entre notificação e transferência de estado
- [ ] Sei os metadados que todo evento deve ter
- [ ] Sei o que cada modo de compatibilidade permite, a ordem de atualização e por que usar `_TRANSITIVE` com retenção longa
- [ ] Sei validar a compatibilidade dos schemas no CI em vez de registrar automaticamente em produção
- [ ] Sei por que não publicar mudanças de tabela como eventos entre serviços
- [ ] Sei os cuidados com dados pessoais em eventos

**Versões verificadas em nov/2026:** Confluent Schema Registry 8, Apache Avro 1.12, AsyncAPI 3, CloudEvents 1.0

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-18 — Event schemas and compatibility](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-18-event-schemas-and-compatibility.md)
- [P2-19 — Consumer-driven contract tests between services](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-19-consumer-driven-contract-tests-between-services.md)
- [P2-20 — Disputes](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-20-disputes.md)

---

[← 9.7 Tratamento de falhas](07-tratamento-de-falhas.md) · [← Índice](README.md) · [9.9 Sagas →](09-sagas.md)

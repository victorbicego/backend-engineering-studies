# 8.5 Contract-first com OpenAPI

No modelo **code-first**, você escreve o controller e gera a documentação a partir do código. No **contract-first**, o arquivo OpenAPI é escrito e revisado **antes** do código. As vantagens: a discussão de design acontece num pull request pequeno e fácil de revisar, com os consumidores participando, e não depois que tudo já está implementado; consumidores começam a trabalhar em paralelo usando mocks gerados do contrato; e o contrato vira a fonte da verdade.

## Code-first ou contract-first

| | Code-first (springdoc) | Contract-first (openapi-generator) |
| --- | --- | --- |
| Fonte da verdade | O código | O arquivo OpenAPI |
| Esforço inicial | Baixo: anotações e documentação automática | Maior: escrever o YAML antes |
| Risco | A documentação reflete o que foi implementado, inclusive os erros de design | O código gerado pode ser estranho e difícil de customizar |
| Bom para | APIs internas, um único time, protótipos | APIs públicas, vários consumidores, times diferentes |

O problema típico do code-first é que o design da API acontece sem ninguém perceber, como efeito colateral da implementação: nomes de campos vêm das classes Java, erros não documentados, mudanças incompatíveis entram num pull request de refatoração. Com contract-first, toda mudança na API aparece como uma mudança num arquivo que é revisado como tal.

```yaml
openapi: 3.1.0
info: { title: API de Acordos, version: 1.0.0 }
paths:
  /acordos:
    post:
      operationId: criarAcordo
      parameters:
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string, format: uuid } }
      requestBody:
        required: true
        content: { application/json: { schema: { $ref: '#/components/schemas/NovoAcordo' } } }
      responses:
        '201': { description: Acordo criado, content: { application/json: { schema: { $ref: '#/components/schemas/Acordo' } } } }
        '422': { description: Regra de negócio violada, content: { application/problem+json: { schema: { $ref: '#/components/schemas/Problema' } } } }
components:
  schemas:
    NovoAcordo:
      type: object
      required: [dividaId, parcelas]
      properties:
        dividaId: { type: string, format: uuid }
        parcelas: { type: integer, minimum: 1, maximum: 24 }
```

O `operationId` vira o nome do método gerado; escolha nomes estáveis e claros. Documente **todos** os erros que a operação pode devolver, não só o caminho feliz: são os erros que mais geram perguntas dos consumidores. E inclua exemplos (`examples`) nas requisições e respostas, que aparecem na documentação e servem para mocks.

## Gerando código

O plugin **openapi-generator** gera, a cada build, as interfaces dos controllers (Spring) e os DTOs; a sua implementação apenas implementa a interface gerada, e o compilador garante que o código segue o contrato. O mesmo arquivo gera clientes para os consumidores.

Algumas recomendações práticas:

- Gere com `interfaceOnly=true` (só as interfaces e os DTOs), e escreva os controllers à mão implementando-as. Assim você controla a implementação.
- Não versione o código gerado: ele é recriado a cada build em `target/`.
- Os DTOs gerados são da camada web; não os use no domínio. Converta na borda, como com qualquer DTO (aula 6.7).
- Configure o gerador para usar `java.time`, `BigDecimal` para números decimais e Jakarta, e avalie a geração de records.

**Mas o código gerado não é feio e difícil de customizar?** Às vezes é. O gerador tem muitas opções e templates customizáveis; para casos raros, uma camada fina de adaptação resolve. O ganho (impossível divergir do contrato) costuma compensar.

## Validação no CI

Ferramentas como o **Spectral** validam o contrato contra o guia de estilo da empresa (nomes, paginação, formato de erros) no CI, e ferramentas de diff de OpenAPI detectam mudanças incompatíveis automaticamente.

O diff (com ferramentas como o oasdiff) compara o contrato do pull request com o da branch principal e falha o build quando detecta uma mudança incompatível: um campo removido, um parâmetro que virou obrigatório, um tipo alterado (aula 8.6). Isso transforma uma regra que dependia da memória de quem revisa numa verificação automática.

Para garantir que a implementação realmente segue o contrato (além da compilação), valide as respostas nos testes de integração contra o schema, ou use testes de contrato com os consumidores (aula 5.6).

**Exercício:** escreva o contrato OpenAPI completo da API de acordos da aula 8.1, gere as interfaces com o openapi-generator num projeto Spring Boot, implemente uma operação, e configure o Spectral no pipeline com pelo menos três regras próprias.

- [ ] Sei escrever um contrato OpenAPI completo
- [ ] Sei gerar código a partir do contrato
- [ ] Sei validar o contrato e detectar quebras no CI
- [ ] Sei quando code-first é suficiente e quando contract-first compensa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-04 — Payment plan API designed contract-first](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-04-payment-plan-api-designed-contract-first.md)
- [P2-05 — Payment plans](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-05-payment-plans.md)

---

[← 8.4 Concorrência na API](04-concorrencia-na-api.md) · [← Índice](README.md) · [8.6 Evolução e versionamento →](06-evolucao-e-versionamento.md)

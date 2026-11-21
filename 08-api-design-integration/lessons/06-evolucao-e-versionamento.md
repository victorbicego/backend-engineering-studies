# 8.6 Evolução e versionamento

APIs mudam; o desafio é mudar sem quebrar quem já as usa. Dentro de um serviço, você muda uma assinatura e o compilador mostra todos os lugares afetados. Numa API, os "lugares afetados" estão em outros repositórios, de outros times, com outros ciclos de deploy, e você não consegue atualizá-los ao mesmo tempo que o seu serviço.

## Compatível ou incompatível

| Mudanças compatíveis (seguras) | Mudanças incompatíveis (exigem nova versão) |
| --- | --- |
| Adicionar um campo opcional na resposta | Remover ou renomear um campo |
| Adicionar um endpoint | Mudar o tipo ou o formato de um campo |
| Adicionar um parâmetro opcional | Tornar obrigatório um campo da requisição |
| Aceitar novos valores de entrada | Mudar o significado de um campo ou de um status |
|  | Adicionar um valor a um enum que o cliente precisa tratar |

A regra por trás da tabela: você pode **aceitar mais** (entradas novas, opcionais) e **devolver mais** (campos novos), mas não pode **exigir mais** do cliente nem **devolver menos** ou algo diferente do que ele espera.

Algumas mudanças parecem seguras e não são:

- **Mudar o significado sem mudar o formato:** `valor` passa a incluir os juros. Nenhuma ferramenta detecta, todos os clientes continuam funcionando, e todos passam a calcular errado. É a mudança mais perigosa da lista.
- **Mudar a validação:** passar a recusar valores que antes eram aceitos (um limite de 50 caracteres onde antes cabiam 100) quebra clientes que enviavam valores válidos.
- **Mudar o comportamento padrão:** a ordenação padrão de uma listagem, o tamanho padrão da página, um campo que deixa de vir quando é nulo.
- **Mudar um código de status:** um 200 que vira 201, ou um 404 que vira 410, quebra clientes que verificam o código exato.

## Leitores tolerantes

Para que adições sejam realmente seguras, os clientes precisam ser **leitores tolerantes**: ignorar campos desconhecidos (no Jackson, `FAIL_ON_UNKNOWN_PROPERTIES` desligado, que já é o padrão no Spring Boot) e tratar valores desconhecidos de enums com um caso padrão.

Na prática, com Jackson: `@JsonEnumDefaultValue` num valor como `DESCONHECIDO`, junto com `READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE`. Leia só os campos de que precisa e não valide a resposta inteira contra um schema rígido. Isso é **Postel's law** aplicada: seja conservador no que envia e liberal no que aceita.

## Versionando

Quando a mudança incompatível é inevitável, crie uma nova versão. As opções mais comuns são por URL (`/v2/acordos`: simples, visível e fácil de rotear) e por header (`Accept: application/vnd.empresa.acordo.v2+json`: URLs estáveis, mais difícil de testar no navegador). Muitas vezes, em vez de versionar a API inteira, basta adicionar um campo novo e descontinuar o antigo.

Para o caso do exercício abaixo (mudar `valor` de número para objeto), o caminho sem versão nova seria: manter `valor` como está, adicionar `valorDetalhado: {quantia, moeda}`, migrar os clientes para o campo novo e, quando ninguém mais ler o antigo, removê-lo (o que é, aí sim, uma mudança incompatível, mas sem ninguém afetado). É o expand-contract (aula 7.8) aplicado a APIs.

**Versionar a API inteira ou cada recurso?** Uma `/v2` da API inteira obriga a manter duas cópias de tudo, mesmo do que não mudou. Versionar por recurso ou por operação é mais granular. O mais importante é a regra de ouro: mudanças compatíveis nunca geram versão nova, e versões novas são raras.

A partir do Spring Framework 7 (Spring Boot 4), o versionamento é suportado nativamente: você configura onde a versão vem (header, parâmetro, caminho ou media type) e indica a versão em cada mapeamento, por exemplo `@GetMapping(path = "/{id}", version = "2")`. O framework também pode marcar versões como descontinuadas e enviar os headers correspondentes. Antes disso, era preciso implementar o roteamento à mão (veja a aula 6.10).

Manter duas versões tem custo: duas implementações (ou uma com adaptadores), dois conjuntos de testes, duas documentações. A forma mais barata é ter uma única implementação interna e traduzir na borda: o controller da v1 converte a resposta da v2 para o formato antigo.

## Descontinuação

O processo de descontinuação:

1. Anuncie com antecedência, com data e guia de migração.
2. Envie os headers `Deprecation` e `Sunset` (com a data de remoção) nas respostas da versão antiga.
3. **Meça quem ainda usa** (métricas por cliente e por endpoint) e procure os times diretamente.
4. Remova só quando o uso chegar a zero, ou depois do prazo combinado.

O passo 3 é o que separa uma descontinuação tranquila de um incidente: anúncios por e-mail são ignorados, e headers só são lidos por quem os procura. Saber exatamente quem ainda chama a versão antiga (por isso a identidade de cada cliente precisa estar nos logs e métricas, aula 8.9) permite falar com as pessoas certas. Testes de contrato (aula 5.6) dão a mesma informação antes mesmo do deploy.

Para APIs públicas, com clientes desconhecidos, o uso raramente chega a zero. Defina prazos realistas (meses, não semanas), e, perto da data, considere "apagões programados": desligar a versão antiga por alguns minutos para que quem não migrou perceba antes da remoção definitiva.

**Exercício:** você precisa trocar o campo `valor` (número) por `valor` como objeto `{quantia, moeda}` numa API usada por cinco serviços. Escreva o plano completo: como manter as duas formas, como medir o uso, o cronograma e a comunicação.

- [ ] Sei classificar mudanças em compatíveis e incompatíveis
- [ ] Sei o que é um leitor tolerante
- [ ] Sei conduzir a descontinuação de uma versão
- [ ] Sei reconhecer mudanças incompatíveis disfarçadas (significado, validação, padrões)
- [ ] Sei evoluir um campo com expand-contract, sem criar uma versão nova

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-06 — Breaking API change with versioning and deprecation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-06-breaking-api-change-with-versioning-and-deprecation.md)

---

[← 8.5 Contract-first com OpenAPI](05-contract-first-com-openapi.md) · [← Índice](README.md) · [8.7 gRPC, GraphQL e webhooks →](07-grpc-graphql-e-webhooks.md)

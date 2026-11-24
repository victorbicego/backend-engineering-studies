# 8.7 gRPC, GraphQL e webhooks

REST é o padrão razoável para a maioria das APIs, mas não o único. gRPC e GraphQL resolvem problemas específicos, e webhooks resolvem um problema que nenhum deles resolve: avisar o cliente quando algo acontece, em vez de ele perguntar.

## gRPC

O contrato é definido em Protocol Buffers, a comunicação usa HTTP/2 com payload binário compacto, e há geração de código cliente e servidor em várias linguagens. Suporta streaming nos dois sentidos. Bom para comunicação interna entre serviços com alto volume ou baixa latência. Desvantagens: difícil de inspecionar e de chamar do navegador sem um proxy, e exige ferramentas próprias para debug. Regras de evolução: nunca reutilize números de campo, e não mude o tipo de um campo existente (existem trocas compatíveis no formato binário, como entre `int32`, `int64` e `bool`, mas elas truncam valores; na dúvida, crie um campo novo).

```protobuf
service AcordoService {
  rpc Buscar (BuscarAcordoRequest) returns (Acordo);
  rpc AcompanharPagamentos (AcompanharRequest) returns (stream EventoPagamento);   // streaming do servidor
}
message Acordo {
  string id = 1;
  int64 valor_centavos = 2;
  int32 parcelas = 3;
  reserved 4;            // campo removido: o número nunca pode ser reutilizado
  reserved "desconto";   // e o nome também, para ninguém trazê-lo de volta com outro sentido
}
```

**Por que os números importam?** No formato binário, os campos são identificados pelo número, não pelo nome. Renomear um campo é seguro **para o formato binário** (o nome nem viaja), mas quebra o mapeamento JSON do protobuf (que usa o nome) e o código gerado dos clientes. Reutilizar o número 4 para outro campo faria clientes antigos interpretarem o dado novo como o campo antigo. O `reserved` impede isso (reserve o número e o nome).

**Por que não `null`?** No proto3, campos escalares ausentes têm valor padrão (0, string vazia). Não dá para distinguir "zero" de "não informado" sem marcar o campo como `optional` ou usar tipos *wrapper*. Isso surpreende quem vem do JSON. O *Protobuf Editions* (a partir da edição 2023), que está substituindo `syntax = "proto2"` e `"proto3"`, muda esse padrão: a presença explícita passa a ser o comportamento normal (`features.field_presence`), sem mudar o formato binário.

**O que um staff precisa saber além do básico:**

- **Deadlines:** todo chamador deve definir um prazo por chamada. O gRPC o propaga para os serviços seguintes, que sabem quanto tempo resta e cancelam o trabalho quando ele estoura (`DEADLINE_EXCEEDED`). É o mecanismo central de timeout e resiliência do gRPC (tópico 12); sem deadline, uma chamada pode ficar pendurada para sempre.
- **Erros:** o gRPC tem códigos de status próprios, não HTTP (`NOT_FOUND`, `INVALID_ARGUMENT`, `FAILED_PRECONDITION`, `UNAVAILABLE`...). Mapeie cada erro de domínio para o código certo (`UNAVAILABLE` pode ser repetido; `INVALID_ARGUMENT`, não). Para detalhes estruturados, o equivalente ao Problem Details é o `google.rpc.Status` com detalhes como `ErrorInfo`.
- **Infraestrutura:** *interceptors* (autenticação, logs, métricas), o protocolo padrão de *health checking* (para o Kubernetes) e *reflection* (para ferramentas como o `grpcurl` listarem os serviços). O Spring Boot 4.1 passou a ter suporte a gRPC, via Spring gRPC.
- **Compatibilidade no CI:** `buf breaking` compara os `.proto` do pull request com os da branch principal e falha o build numa mudança incompatível, o equivalente do oasdiff (aula 8.5).

**Ganho de performance compensa?** Para a maioria das APIs internas, a diferença de serialização entre JSON e Protobuf é pequena perto do tempo de banco e de rede. Os ganhos reais do gRPC são o contrato forte com geração de código, o streaming e conexões HTTP/2 multiplexadas. Os custos: load balancers precisam entender HTTP/2 (uma conexão longa vai para um único pod, o que exige balanceamento por requisição), e menos ferramentas conhecem o protocolo. Para medir de verdade, rode o mesmo serviço nos dois protocolos com a mesma carga, aqueça antes, reutilize conexões e compare percentis (p50/p99) e bytes por resposta, não médias.

## GraphQL

O cliente pede exatamente os campos que quer, numa única chamada, sobre um grafo de tipos. Bom para front-ends com telas muito variadas sobre muitos dados relacionados. Custos: cache HTTP mais difícil (em geral tudo é um `POST`; consultas por `GET` e *persisted queries*, em que o cliente envia só o ID de uma consulta previamente registrada, ajudam a resolver), erros que voltam com **HTTP 200** e uma lista `errors[]` no corpo (então o monitoramento por status HTTP não enxerga falhas), risco de consultas muito caras (é preciso limitar profundidade e complexidade), e N+1 no servidor, resolvido com o padrão DataLoader (o Spring for GraphQL tem suporte com `@BatchMapping`).

O N+1 do GraphQL é estrutural: cada campo é resolvido por uma função própria, e uma consulta de 100 acordos pedindo o devedor de cada um chama a função do devedor 100 vezes. O DataLoader junta essas chamadas e faz uma única busca com todos os IDs. A autorização também fica mais complexa: ela precisa ser verificada por campo e por objeto, não por endpoint.

**Quando escolher o quê?** REST para APIs públicas e a maioria dos casos (é o que todos conhecem, com cache e ferramentas maduras). gRPC para comunicação interna com alto volume ou streaming, entre times que controlam os dois lados. GraphQL para um BFF (*backend for frontend*) que agrega vários serviços para telas variadas. Nada impede usar mais de um no mesmo sistema.

## Webhooks

O seu sistema chama uma URL do cliente quando algo acontece ("pagamento confirmado"). A alternativa seria o cliente consultar o status periodicamente (*polling*), o que gera carga inútil e atraso. Para serem confiáveis e seguros:

- **Assinatura:** assine o corpo com HMAC usando um segredo compartilhado, para que o receptor verifique a origem e a integridade.
- **Retries:** com backoff exponencial, por horas ou dias, se o receptor estiver fora.
- **Idempotência no receptor:** cada evento tem um ID único; o receptor ignora repetições.
- **Entrega rápida:** o emissor usa um timeout curto (poucos segundos) e trata qualquer resposta que não seja 2xx como falha; por isso o receptor deve responder 2xx logo e processar o evento de forma assíncrona.
- **Reenvio e consulta:** um endpoint ou painel para reenviar eventos perdidos.
- **Ordem:** não garanta ordem; inclua a versão ou o timestamp do recurso no evento.

```java
// Fragmento (dentro de um método que declara throws GeneralSecurityException)
// Assinatura de um webhook: o timestamp entra na assinatura para impedir reenvio (replay)
long timestamp = Instant.now().getEpochSecond();
Mac mac = Mac.getInstance("HmacSHA256");
mac.init(new SecretKeySpec(segredoDoCliente, "HmacSHA256"));
String assinatura = HexFormat.of().formatHex(
    mac.doFinal((timestamp + "." + corpoJson).getBytes(StandardCharsets.UTF_8)));
// header: X-Assinatura: t=<timestamp>,v1=<assinatura>
// O receptor recalcula, compara com MessageDigest.isEqual (tempo constante)
// e rejeita timestamps com mais de 5 minutos.
```

Existe uma especificação aberta, o *Standard Webhooks*, que padroniza os headers e o formato da assinatura; vale usá-la (ou se inspirar nela) em vez de inventar o seu esquema.

Alguns porquês:

- **Por que comparar em tempo constante?** Uma comparação comum de strings para no primeiro caractere diferente. Medindo o tempo de muitas tentativas, um atacante consegue descobrir a assinatura correta caractere por caractere.
- **Por que assinar o corpo cru?** O receptor precisa calcular o HMAC sobre os **mesmos bytes** que foram enviados. Se ele desserializar o JSON e serializar de novo, a ordem dos campos ou os espaços podem mudar e a assinatura não confere. Leia o corpo como texto antes de converter.
- **Como enviar de forma confiável?** Grave o evento numa tabela de entregas na mesma transação da mudança de negócio (o padrão Outbox, aula 9.5), e um processo separado faz as entregas e os retries. Enviar o webhook direto do código de negócio perde eventos quando a aplicação cai no meio.
- **Webhook com dados ou só o aviso?** Uma alternativa segura é o evento levar só o tipo e o ID ("o pagamento 123 mudou"), e o receptor buscar o estado atual pela API. Isso resolve a ordem (sempre se lê o estado mais recente) e evita mandar dados pessoais para uma URL que pode ter sido mal configurada.
- **E se o receptor ficar fora por muito tempo?** Depois de um limite de falhas, desative o endpoint e avise o cliente, para não acumular retries infinitos; o painel de reenvio permite recuperar o que ficou para trás. Proteja também o emissor contra SSRF (tópico 19): um cliente que cadastra `http://localhost` ou um IP interno pode usá-lo para atacar a sua própria rede. Validar a URL só no cadastro **não basta**: o DNS pode passar a apontar para um IP interno depois (*DNS rebinding*) e a URL pode responder com um redirect (30x) para um endereço interno. A cada entrega, exija HTTPS, resolva o nome e valide o IP **no momento da conexão** (bloqueie loopback, redes privadas e *link-local*, incluindo o endereço de metadados de nuvem `169.254.169.254`), e **não siga redirects**. Segundo as notas de lançamento, o Spring Boot 4.1 traz um `InetAddressFilter` para clientes HTTP que ajuda nisso.
- **E se o cliente precisar trocar o segredo?** Permita dois segredos ativos durante a troca e envie as duas assinaturas (`v1=...,v1=...`), para o receptor migrar sem janela de falhas.

**Exercício:** implemente um emissor de webhooks com assinatura, tabela de entregas e retries com backoff, e um receptor que verifica a assinatura e é idempotente. Teste o receptor fora do ar por 10 minutos e confirme que tudo chega depois, uma única vez.

- [ ] Sei quando escolher REST, gRPC ou GraphQL
- [ ] Sei as regras de evolução do Protocol Buffers
- [ ] Sei desenhar webhooks seguros e confiáveis
- [ ] Sei por que a assinatura é calculada sobre o corpo cru e comparada em tempo constante
- [ ] Sei proteger o emissor de webhooks contra SSRF (validar o IP na conexão, não seguir redirects)
- [ ] Sei os pontos além do básico do gRPC: deadlines, códigos de erro e compatibilidade no CI

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-07 — Webhooks to creditors](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-07-webhooks-to-creditors.md)

**Versões verificadas em nov/2026:** Spring Boot 4.1 (suporte a gRPC via Spring gRPC), Protobuf Editions (2023 em diante), Java 25

---

[← 8.6 Evolução e versionamento](06-evolucao-e-versionamento.md) · [← Índice](README.md) · [8.8 Integração com terceiros →](08-integracao-com-terceiros.md)

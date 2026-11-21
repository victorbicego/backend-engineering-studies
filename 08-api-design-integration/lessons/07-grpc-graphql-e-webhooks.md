# 8.7 gRPC, GraphQL e webhooks

REST é o padrão razoável para a maioria das APIs, mas não o único. gRPC e GraphQL resolvem problemas específicos, e webhooks resolvem um problema que nenhum deles resolve: avisar o cliente quando algo acontece, em vez de ele perguntar.

## gRPC

O contrato é definido em Protocol Buffers, a comunicação usa HTTP/2 com payload binário compacto, e há geração de código cliente e servidor em várias linguagens. Suporta streaming nos dois sentidos. Bom para comunicação interna entre serviços com alto volume ou baixa latência. Desvantagens: difícil de inspecionar e de chamar do navegador sem um proxy, e exige ferramentas próprias para debug. Regras de evolução: nunca reutilize números de campo, e nunca mude o tipo de um campo existente.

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
}
```

**Por que os números importam?** No formato binário, os campos são identificados pelo número, não pelo nome. Renomear um campo é seguro (o nome nem viaja); reutilizar o número 4 para outro campo faria clientes antigos interpretarem o dado novo como o campo antigo. O `reserved` impede isso.

**Por que não `null`?** No proto3, campos escalares ausentes têm valor padrão (0, string vazia). Não dá para distinguir "zero" de "não informado" sem marcar o campo como `optional` ou usar tipos *wrapper*. Isso surpreende quem vem do JSON.

**Ganho de performance compensa?** Para a maioria das APIs internas, a diferença de serialização entre JSON e Protobuf é pequena perto do tempo de banco e de rede. Os ganhos reais do gRPC são o contrato forte com geração de código, o streaming e conexões HTTP/2 multiplexadas. Os custos: load balancers precisam entender HTTP/2 (uma conexão longa vai para um único pod, o que exige balanceamento por requisição), e menos ferramentas conhecem o protocolo.

## GraphQL

O cliente pede exatamente os campos que quer, numa única chamada, sobre um grafo de tipos. Bom para front-ends com telas muito variadas sobre muitos dados relacionados. Custos: cache HTTP mais difícil (tudo é um `POST`), risco de consultas muito caras (é preciso limitar profundidade e complexidade), e N+1 no servidor, resolvido com o padrão DataLoader (o Spring for GraphQL tem suporte com `@BatchMapping`).

O N+1 do GraphQL é estrutural: cada campo é resolvido por uma função própria, e uma consulta de 100 acordos pedindo o devedor de cada um chama a função do devedor 100 vezes. O DataLoader junta essas chamadas e faz uma única busca com todos os IDs. A autorização também fica mais complexa: ela precisa ser verificada por campo e por objeto, não por endpoint.

**Quando escolher o quê?** REST para APIs públicas e a maioria dos casos (é o que todos conhecem, com cache e ferramentas maduras). gRPC para comunicação interna com alto volume ou streaming, entre times que controlam os dois lados. GraphQL para um BFF (*backend for frontend*) que agrega vários serviços para telas variadas. Nada impede usar mais de um no mesmo sistema.

## Webhooks

O seu sistema chama uma URL do cliente quando algo acontece ("pagamento confirmado"). A alternativa seria o cliente consultar o status periodicamente (*polling*), o que gera carga inútil e atraso. Para serem confiáveis e seguros:

- **Assinatura:** assine o corpo com HMAC usando um segredo compartilhado, para que o receptor verifique a origem e a integridade.
- **Retries:** com backoff exponencial, por horas ou dias, se o receptor estiver fora.
- **Idempotência no receptor:** cada evento tem um ID único; o receptor ignora repetições.
- **Reenvio e consulta:** um endpoint ou painel para reenviar eventos perdidos.
- **Ordem:** não garanta ordem; inclua a versão ou o timestamp do recurso no evento.

```java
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

Alguns porquês:

- **Por que comparar em tempo constante?** Uma comparação comum de strings para no primeiro caractere diferente. Medindo o tempo de muitas tentativas, um atacante consegue descobrir a assinatura correta caractere por caractere.
- **Por que assinar o corpo cru?** O receptor precisa calcular o HMAC sobre os **mesmos bytes** que foram enviados. Se ele desserializar o JSON e serializar de novo, a ordem dos campos ou os espaços podem mudar e a assinatura não confere. Leia o corpo como texto antes de converter.
- **Como enviar de forma confiável?** Grave o evento numa tabela de entregas na mesma transação da mudança de negócio (o padrão Outbox, aula 9.5), e um processo separado faz as entregas e os retries. Enviar o webhook direto do código de negócio perde eventos quando a aplicação cai no meio.
- **Webhook com dados ou só o aviso?** Uma alternativa segura é o evento levar só o tipo e o ID ("o pagamento 123 mudou"), e o receptor buscar o estado atual pela API. Isso resolve a ordem (sempre se lê o estado mais recente) e evita mandar dados pessoais para uma URL que pode ter sido mal configurada.
- **E se o receptor ficar fora por muito tempo?** Depois de um limite de falhas, desative o endpoint e avise o cliente, para não acumular retries infinitos; o painel de reenvio permite recuperar o que ficou para trás. Valide também as URLs cadastradas: um cliente que cadastra `http://localhost` ou um IP interno pode usar o seu emissor para atacar a sua própria rede (SSRF, tópico 19).

**Exercício:** implemente um emissor de webhooks com assinatura, tabela de entregas e retries com backoff, e um receptor que verifica a assinatura e é idempotente. Teste o receptor fora do ar por 10 minutos e confirme que tudo chega depois, uma única vez.

- [ ] Sei quando escolher REST, gRPC ou GraphQL
- [ ] Sei as regras de evolução do Protocol Buffers
- [ ] Sei desenhar webhooks seguros e confiáveis
- [ ] Sei por que a assinatura é calculada sobre o corpo cru e comparada em tempo constante
- [ ] Sei proteger o emissor de webhooks contra SSRF

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-07 — Webhooks to creditors](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-07-webhooks-to-creditors.md)

---

[← 8.6 Evolução e versionamento](06-evolucao-e-versionamento.md) · [← Índice](README.md) · [8.8 Integração com terceiros →](08-integracao-com-terceiros.md)

# 15.5 Armazenamento

**S3** é o armazenamento de objetos: arquivos (documentos, PDFs de cartas, exportações, backups) guardados por chave, com capacidade praticamente ilimitada e durabilidade altíssima. Conceitos essenciais:

- **Classes de armazenamento** (verificado em nov/2026 na documentação do S3; preços por GB variam, consulte a página de preços):

| Classe | Acesso | Duração mínima cobrada | Observações |
| --- | --- | --- | --- |
| Standard | Frequente, milissegundos | Nenhuma | Padrão |
| Intelligent-Tiering | Muda automaticamente entre camadas conforme o uso | Nenhuma | Sem taxa de recuperação; cobra monitoramento por objeto; objetos menores que 128 KB não são monitorados |
| Standard-IA | Infrequente, milissegundos | 30 dias | Taxa por GB recuperado; cobra no mínimo 128 KB por objeto |
| One Zone-IA | Infrequente, milissegundos | 30 dias | Uma única AZ: perde-se o objeto se a AZ for perdida; só para dados recriáveis |
| Glacier Instant Retrieval | Raro, milissegundos | 90 dias | Taxa por GB recuperado; mínimo de 128 KB |
| Glacier Flexible Retrieval | Raro, de minutos a horas | 90 dias | Precisa restaurar o objeto antes de ler |
| Glacier Deep Archive | Muito raro, horas (até cerca de 2 dias, conforme o modo) | 180 dias | A mais barata para guardar; precisa restaurar antes de ler |

- **Lifecycle rules:** mover objetos para classes mais baratas depois de um tempo e apagá-los ao fim da retenção ("cartas enviadas: Glacier após 90 dias, apagar após 10 anos"). Cuidado com **objetos pequenos**: as classes IA e Glacier têm tamanho mínimo e duração mínima cobrados, então mover milhões de PDFs de poucos KB para o Glacier pode custar mais do que mantê-los no Standard (e ainda há a taxa por transição e por recuperação). Faça a conta com o tamanho médio real dos seus objetos, ou use Intelligent-Tiering.
- **Versionamento:** guarda versões antigas e protege contra exclusões e sobrescritas acidentais; **Object Lock** impede exclusão por um período (útil para exigências regulatórias).
- **Segurança:** bloqueie o acesso público em todos os buckets (o padrão atual) e acesse por roles. A **criptografia em repouso já vem ligada**: desde 2023, todo objeto novo é criptografado com chaves gerenciadas pelo S3 (SSE-S3). A decisão relevante é usar **SSE-KMS** com uma chave sua, quando você precisa controlar quem usa a chave, revogá-la e auditar o uso (aula 15.9); o custo são requisições ao KMS, que o recurso **S3 Bucket Keys** reduz bastante. Para saber **quem leu** cada documento, habilite os **data events** do CloudTrail para o bucket (aula 15.9), o que ajuda a responder pedidos do GDPR (aula 13.10). Para recuperação de desastres, existe replicação entre regiões e contas (aula 15.10).
- **URLs pré-assinadas:** permitem que um cliente baixe ou envie um arquivo diretamente ao S3, por tempo limitado, sem passar pela sua aplicação e sem tornar o bucket público.

**Por que a URL pré-assinada é segura?** Ela carrega uma assinatura feita com as credenciais da sua aplicação, válida só para aquele objeto, aquela operação e aquele prazo. Quem tiver a URL pode usá-la até expirar, então gere-a só depois de verificar que o usuário tem direito ao documento (a autorização por dono do recurso da aula 6.6), e use prazos curtos.

```java
// URL pré-assinada para o devedor baixar a sua carta por 10 minutos (AWS SDK v2)
var pedido = GetObjectPresignRequest.builder()
    .signatureDuration(Duration.ofMinutes(10))
    .getObjectRequest(r -> r.bucket("cobranca-documentos").key("cartas/" + cartaId + ".pdf"))
    .build();
URL url = presigner.presignGetObject(pedido).url();
```

**EBS** é o disco de bloco de uma instância EC2 (numa única AZ; snapshots para backup). **EFS** é um sistema de arquivos compartilhado entre várias instâncias ou containers, em várias AZs.

**Upload por URL pré-assinada: o que ela não garante.** Uma URL pré-assinada de **PUT** só valida o que você incluiu na assinatura: dá para travar o `Content-Type` e um `Content-Length` exato, mas **não uma faixa de tamanho** nem o conteúdo real do arquivo (o cliente pode enviar um executável com a extensão `.pdf`). Para limitar tamanho por faixa, o S3 oferece o **POST pré-assinado** com uma policy (`content-length-range`); até onde consegui confirmar em nov/2026, o AWS SDK for Java v2 ainda não tem helper nativo para isso (há uma solicitação aberta no repositório do SDK), então você monta a policy à mão ou valida depois. Para documentos de devedores, que podem conter dados pessoais e arquivos maliciosos, o desenho seguro é: o cliente envia para um **bucket de quarentena**; o evento do S3 dispara uma validação (tamanho, tipo real pelo conteúdo, antivírus); só então o arquivo é movido para o bucket definitivo e o registro no banco passa a apontar para ele. Enquanto isso, o objeto não é entregue a ninguém.

**O S3 é um sistema de arquivos?** Não: não há diretórios de verdade (o "/" é parte da chave), não dá para alterar parte de um objeto (é preciso regravá-lo inteiro), e listar prefixos com milhões de objetos é lento. Desde 2020, a leitura logo após uma escrita é fortemente consistente. Para arquivos de aplicação gerados e lidos inteiros (cartas, exportações, anexos), é perfeito. Para analytics, o S3 também guarda tabelas em formato aberto (Iceberg; há o **S3 Tables**, aula 13.9).

**Nomes de objetos com dados pessoais** (`cartas/joao-silva-cpf.pdf`) aparecem em logs de acesso e em listagens. Use identificadores opacos nas chaves.

**Exercício:** crie um bucket com bloqueio de acesso público, criptografia (SSE-KMS com Bucket Key), versionamento e uma lifecycle rule. Implemente no projeto integrador o upload de documentos pelo cliente direto ao S3 com URL pré-assinada de upload (para um prefixo de quarentena, validando tamanho e tipo antes de aceitar o arquivo), e o download com URL pré-assinada de leitura.

- [ ] Sei usar classes de armazenamento e lifecycle no S3, incluindo durações mínimas e o efeito de objetos pequenos
- [ ] Sei proteger um bucket (acesso público bloqueado, SSE-KMS, data events do CloudTrail) e gerar URLs pré-assinadas
- [ ] Sei o que a URL pré-assinada de PUT não valida e como desenhar um upload seguro (quarentena e validação)
- [ ] Sei a diferença entre S3, EBS e EFS
- [ ] Verifico a autorização antes de gerar uma URL pré-assinada
- [ ] Uso identificadores opacos nas chaves dos objetos

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-12 — Dispute documents on S3 with pre-signed URLs](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-12-dispute-documents-on-s3-with-pre-signed-urls.md)

**Versões verificadas em nov/2026:** AWS SDK for Java v2 (sem helper nativo de POST pré-assinado, até onde pude confirmar); classes do S3 (Standard-IA e One Zone-IA com 30 dias e 128 KB mínimos; Glacier Instant e Flexible com 90 dias; Deep Archive com 180 dias); criptografia padrão SSE-S3 em objetos novos.

---

[← 15.4 Computação](04-computacao.md) · [← Índice](README.md) · [15.6 Bancos gerenciados →](06-bancos-gerenciados.md)

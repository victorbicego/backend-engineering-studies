# 15.5 Armazenamento

**S3** é o armazenamento de objetos: arquivos (documentos, PDFs de cartas, exportações, backups) guardados por chave, com capacidade praticamente ilimitada e durabilidade altíssima. Conceitos essenciais:

- **Classes de armazenamento:** Standard (acesso frequente), Standard-IA e One Zone-IA (acesso infrequente, mais barato para guardar e mais caro para ler), Glacier (arquivo, com recuperação em minutos ou horas) e Intelligent-Tiering (move automaticamente entre classes conforme o uso).
- **Lifecycle rules:** mover objetos para classes mais baratas depois de um tempo e apagá-los ao fim da retenção ("cartas enviadas: Glacier após 90 dias, apagar após 10 anos").
- **Versionamento:** guarda versões antigas e protege contra exclusões e sobrescritas acidentais; **Object Lock** impede exclusão por um período (útil para exigências regulatórias).
- **Segurança:** bloqueie o acesso público em todos os buckets (o padrão atual), criptografe (com chaves gerenciadas pelo S3 ou pelo KMS) e acesse por roles.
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

**O S3 é um sistema de arquivos?** Não: não há diretórios de verdade (o "/" é parte da chave), não dá para alterar parte de um objeto (é preciso regravá-lo inteiro), e listar prefixos com milhões de objetos é lento. Desde 2020, a leitura logo após uma escrita é fortemente consistente. Para arquivos de aplicação gerados e lidos inteiros (cartas, exportações, anexos), é perfeito.

**Nomes de objetos com dados pessoais** (`cartas/joao-silva-cpf.pdf`) aparecem em logs de acesso e em listagens. Use identificadores opacos nas chaves.

**Exercício:** crie um bucket com bloqueio de acesso público, criptografia, versionamento e uma lifecycle rule. Implemente no projeto integrador o upload de documentos pelo cliente direto ao S3 com URL pré-assinada de upload, e o download com URL pré-assinada de leitura.

- [ ] Sei usar classes de armazenamento e lifecycle no S3
- [ ] Sei proteger um bucket e gerar URLs pré-assinadas
- [ ] Sei a diferença entre S3, EBS e EFS
- [ ] Verifico a autorização antes de gerar uma URL pré-assinada
- [ ] Uso identificadores opacos nas chaves dos objetos

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-12 — Dispute documents on S3 with pre-signed URLs](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-12-dispute-documents-on-s3-with-pre-signed-urls.md)

---

[← 15.4 Computação](04-computacao.md) · [← Índice](README.md) · [15.6 Bancos gerenciados →](06-bancos-gerenciados.md)

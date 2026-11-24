# 19.7 Criptografia

**Em trânsito:** TLS 1.2 ou 1.3 em **todas** as conexões, inclusive as internas e as com o banco (`sslmode=verify-full` no PostgreSQL, que também verifica o certificado do servidor). Certificados vêm do ACM, do cert-manager com Let's Encrypt, ou do service mesh.

**Em repouso:** criptografia de discos, bancos, backups e buckets. Na AWS, quase todos os serviços oferecem isso com chaves do KMS, com um clique ou uma linha de Terraform. Protege contra acesso físico aos discos e contra backups vazados.

Repare no que a criptografia em repouso **não** protege: quem tem acesso legítimo à aplicação ou ao banco lê os dados normalmente, porque o banco os descriptografa de forma transparente. Ela protege contra o roubo do disco ou do arquivo de backup, não contra uma consulta indevida ou uma injeção de SQL. Para isso existe a criptografia em nível de campo, abaixo.

**Em nível de campo:** para dados especialmente sensíveis (documentos de identidade, dados bancários), criptografe na aplicação **antes** de gravar. Assim, nem quem tem acesso ao banco (um DBA, um backup vazado, uma consulta mal autorizada) consegue ler. Use bibliotecas consolidadas, como o **Google Tink** ou o **AWS Encryption SDK**, que escolhem algoritmos e modos seguros por você. A técnica de **envelope encryption** usa uma chave de dados para criptografar cada registro, e uma chave mestra no KMS para criptografar as chaves de dados.

```java
// Google Tink com envelope encryption: a chave mestra (KEK) fica no KMS e nunca sai de lá.
// Para cada valor, o Tink gera uma chave de dados (DEK) nova, cifra o valor com ela,
// pede ao KMS para cifrar a DEK, e guarda a DEK cifrada junto com o valor.
String kekUri = "aws-kms://arn:aws:kms:eu-central-1:123456789012:key/...";
Aead kek = new AwsKmsClient().withDefaultCredentials().getAead(kekUri);
Aead envelope = KmsEnvelopeAead.create(PredefinedAeadParameters.AES256_GCM, kek);

byte[] ibanCifrado = envelope.encrypt(iban.getBytes(UTF_8), devedorId.getBytes(UTF_8));   // "associated data"
String ibanLido = new String(envelope.decrypt(ibanCifrado, devedorId.getBytes(UTF_8)), UTF_8);
// O associated data impede que o valor cifrado de um devedor seja copiado para o registro de outro.
```

Sem o KMS (num teste, por exemplo), o mesmo código funciona com um `Aead` obtido de um *keyset* local (`keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead.class)`), mas aí a chave fica onde o keyset estiver guardado: isso é criptografia autenticada local, não envelope encryption. O envelope tem um custo: cada `encrypt` e `decrypt` chama o KMS para cifrar ou decifrar a chave de dados. Em volumes altos, use um cache de chaves de dados (o AWS Encryption SDK tem um) ou um keyset local cifrado pelo KMS.

Campos criptografados não podem ser pesquisados diretamente. Se for preciso buscar por um deles (o IBAN, por exemplo), guarde também um **hash com chave** (HMAC) para busca por igualdade. Esse "índice cego" tem um limite: ele revela **igualdade e frequência**. Quem lê o banco não descobre o IBAN, mas descobre que dois devedores têm o mesmo IBAN, e quantos registros compartilham cada valor. Para a maioria dos casos isso é aceitável; para campos com poucos valores possíveis (o sexo, o estado), o índice cego praticamente revela o valor.

**Por que um HMAC, e não um hash simples (SHA-256)?** Porque o espaço de IBANs, CPFs ou números de documento é pequeno o bastante para ser testado inteiro: com o hash simples, um atacante que obtém o banco calcula o hash de todos os valores possíveis e descobre os originais. O HMAC exige uma chave secreta (guardada no KMS, longe do banco), o que torna esse ataque inviável.

**E a rotação de chaves?** Com envelope encryption, trocar a chave mestra exige só recriptografar as chaves de dados, não os dados em si. O Tink guarda um *keyset* com várias chaves e o ID da chave usada em cada valor cifrado, permitindo rotacionar sem perder a capacidade de ler os dados antigos.

**Detalhes que derrubam implementações próprias** (e por que usar uma biblioteca): no AES-GCM, **reusar um nonce** com a mesma chave quebra a confidencialidade e a autenticação de todas as mensagens envolvidas; o Tink gera nonces aleatórios e evita isso. No transporte, prefira **TLS 1.3**, que removeu os algoritmos fracos do 1.2 e é mais rápido no handshake.

**O que mudou em 2025 e 2026: criptografia pós-quântica.** Um computador quântico grande o bastante quebraria RSA e curvas elípticas. Ele ainda não existe, mas dados de vida longa (documentos, IBANs, históricos de dívidas guardados por anos) estão sujeitos ao ataque *harvest now, decrypt later*: o atacante grava hoje o tráfego cifrado e espera para decifrar no futuro. O Java 24 trouxe os algoritmos padronizados pelo NIST, **ML-KEM** (troca de chaves, JEP 496) e **ML-DSA** (assinatura, JEP 497), e a troca de chaves **híbrida** no TLS (`X25519MLKEM768`, que combina o clássico com o pós-quântico) já é usada por navegadores e CDNs e está chegando ao JDK. Para um backend, a lição prática é a **cripto-agilidade**: não espalhar algoritmos fixos pelo código, guardar junto do dado cifrado qual chave e algoritmo foram usados (o Tink faz isso), e conseguir rotacionar sem migrações heroicas.

**Senhas de usuários** nunca são criptografadas (o que poderia ser revertido): elas passam por um **hash lento e com salt** (Argon2, bcrypt ou scrypt). O `PasswordEncoder` do Spring Security faz isso; na prática, prefira delegar o login a um servidor de autorização.

**Exercício:** criptografe o IBAN dos devedores no projeto integrador com Tink e envelope encryption usando o KMS (ou o LocalStack), com um HMAC para busca. Verifique no banco que o valor está ilegível e que a busca por IBAN continua funcionando.

- [ ] Sei os três níveis de criptografia de dados
- [ ] Sei criptografar campos com envelope encryption e buscar por hash
- [ ] Sei como guardar senhas corretamente
- [ ] Sei o que a criptografia em repouso não protege
- [ ] Sei por que usar HMAC, e não hash simples, para buscar dados sensíveis, e o que o índice cego ainda revela
- [ ] Sei a diferença entre AEAD local e envelope encryption com KMS
- [ ] Sei o que é *harvest now, decrypt later* e o que significa cripto-agilidade

**Versões verificadas em nov/2026:** Google Tink 1.x para Java, AWS Encryption SDK 3, Java 25 (ML-KEM e ML-DSA desde o Java 24)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-41 — Encrypted IBANs with searchable hash](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-41-encrypted-ibans-with-searchable-hash.md)

---

[← 19.6 Gestão de segredos](06-gestao-de-segredos.md) · [← Índice](README.md) · [19.8 Cadeia de suprimentos →](08-cadeia-de-suprimentos.md)

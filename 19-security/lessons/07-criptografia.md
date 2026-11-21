# 19.7 Criptografia

**Em trânsito:** TLS 1.2 ou 1.3 em **todas** as conexões, inclusive as internas e as com o banco (`sslmode=verify-full` no PostgreSQL, que também verifica o certificado do servidor). Certificados vêm do ACM, do cert-manager com Let's Encrypt, ou do service mesh.

**Em repouso:** criptografia de discos, bancos, backups e buckets. Na AWS, quase todos os serviços oferecem isso com chaves do KMS, com um clique ou uma linha de Terraform. Protege contra acesso físico aos discos e contra backups vazados.

Repare no que a criptografia em repouso **não** protege: quem tem acesso legítimo à aplicação ou ao banco lê os dados normalmente, porque o banco os descriptografa de forma transparente. Ela protege contra o roubo do disco ou do arquivo de backup, não contra uma consulta indevida ou uma injeção de SQL. Para isso existe a criptografia em nível de campo, abaixo.

**Em nível de campo:** para dados especialmente sensíveis (documentos de identidade, dados bancários), criptografe na aplicação **antes** de gravar. Assim, nem quem tem acesso ao banco (um DBA, um backup vazado, uma consulta mal autorizada) consegue ler. Use bibliotecas consolidadas, como o **Google Tink** ou o **AWS Encryption SDK**, que escolhem algoritmos e modos seguros por você. A técnica de **envelope encryption** usa uma chave de dados para criptografar cada registro, e uma chave mestra no KMS para criptografar as chaves de dados.

```java
// Google Tink: criptografia autenticada de um campo, ligada ao ID do registro
Aead aead = keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead.class);
byte[] ibanCifrado = aead.encrypt(iban.getBytes(UTF_8), devedorId.getBytes(UTF_8));   // "associated data"
String iban = new String(aead.decrypt(ibanCifrado, devedorId.getBytes(UTF_8)), UTF_8);
// O associated data impede que o valor cifrado de um devedor seja copiado para o registro de outro.
```

Campos criptografados não podem ser pesquisados diretamente. Se for preciso buscar por um deles (o IBAN, por exemplo), guarde também um **hash com chave** (HMAC) para busca por igualdade.

**Por que um HMAC, e não um hash simples (SHA-256)?** Porque o espaço de IBANs, CPFs ou números de documento é pequeno o bastante para ser testado inteiro: com o hash simples, um atacante que obtém o banco calcula o hash de todos os valores possíveis e descobre os originais. O HMAC exige uma chave secreta (guardada no KMS, longe do banco), o que torna esse ataque inviável.

**E a rotação de chaves?** Com envelope encryption, trocar a chave mestra exige só recriptografar as chaves de dados, não os dados em si. O Tink guarda um *keyset* com várias chaves e o ID da chave usada em cada valor cifrado, permitindo rotacionar sem perder a capacidade de ler os dados antigos.

**Senhas de usuários** nunca são criptografadas (o que poderia ser revertido): elas passam por um **hash lento e com salt** (Argon2, bcrypt ou scrypt). O `PasswordEncoder` do Spring Security faz isso; na prática, prefira delegar o login a um servidor de autorização.

**Exercício:** criptografe o IBAN dos devedores no projeto integrador com Tink e envelope encryption usando o KMS (ou o LocalStack), com um HMAC para busca. Verifique no banco que o valor está ilegível e que a busca por IBAN continua funcionando.

- [ ] Sei os três níveis de criptografia de dados
- [ ] Sei criptografar campos com envelope encryption e buscar por hash
- [ ] Sei como guardar senhas corretamente
- [ ] Sei o que a criptografia em repouso não protege
- [ ] Sei por que usar HMAC, e não hash simples, para buscar dados sensíveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-41 — Encrypted IBANs with searchable hash](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-41-encrypted-ibans-with-searchable-hash.md)

---

[← 19.6 Gestão de segredos](06-gestao-de-segredos.md) · [← Índice](README.md) · [19.8 Cadeia de suprimentos →](08-cadeia-de-suprimentos.md)

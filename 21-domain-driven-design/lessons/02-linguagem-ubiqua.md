# 21.2 Linguagem ubíqua

A **linguagem ubíqua** é uma linguagem compartilhada, precisa e usada **em todo lugar dentro de um contexto delimitado** (bounded context, aula 21.4): nas conversas com o negócio, nos documentos, nos tickets, nos nomes de classes, métodos, tabelas, eventos e endpoints. Ela não é um dicionário único da empresa inteira: em Evans, cada contexto tem a sua linguagem, e o mesmo termo pode ter outro significado em outro contexto (o "cliente" da cobrança não é o "cliente" do marketing). Se o negócio fala "acordo de pagamento" e o código tem `PaymentPlan` numa parte e `Agreement` em outra, cada tradução é uma chance de erro, e cada conversa entre desenvolvedores e negócio exige um dicionário mental.

```java
// Linguagem técnica e genérica: o negócio não reconhece nada disso
class DebtService {
    void updateStatus(Long id, int status) { ... }       // status 4 = ?
    void processRecord(Record r) { ... }
}

// Linguagem ubíqua: o especialista do domínio consegue ler e corrigir
class Acordo {
    void registrarPagamentoDeParcela(NumeroParcela numero, Dinheiro valor, LocalDate data) { ... }
    void quebrar(MotivoQuebra motivo, LocalDate data) { ... }
    boolean estaEmAtraso(LocalDate hoje) { ... }
}
```

**Por que a linguagem importa tanto no código?** Porque o código é lido muito mais vezes do que escrito, inclusive em conversas com o negócio ("o que acontece quando...?"). Quando o nome no código é o mesmo da conversa, o desenvolvedor encontra a regra rapidamente e o especialista consegue validar exemplos e testes. E os testes viram especificações legíveis (aula 5.3): `acordo_com_duas_parcelas_atrasadas_e_quebrado` é algo que o analista de cobrança entende e pode corrigir.

Na prática:

- Mantenha um **glossário vivo por contexto**, revisado com o negócio, com a definição precisa de cada termo ("Acordo quebrado: acordo com duas parcelas consecutivas não pagas após 10 dias do vencimento").
- Quando o código usa um termo diferente do negócio, **renomeie** o código.
- Quando o negócio usa **a mesma palavra com dois sentidos** diferentes, isso é um sinal importante de que existem dois contextos (próxima aula).
- Em empresas alemãs, decida conscientemente se a linguagem do código será em alemão ou em inglês, e mantenha o glossário com as duas versões. Termos jurídicos alemães (Mahnung, Inkasso, Verjährung) às vezes não têm tradução exata, e manter o termo original pode ser mais preciso.

**Exercício:** monte um glossário de 20 termos de um contexto do seu domínio com a definição precisa de cada um, validado por alguém de negócio. Compare com os nomes usados no código e liste as divergências.

- [ ] Mantenho um glossário do domínio por contexto delimitado
- [ ] Uso os termos do negócio nos nomes do código
- [ ] Reconheço palavras com dois sentidos como sinal de contextos diferentes
- [ ] Escrevo testes com nomes que o especialista do domínio consegue validar

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-06 — Ubiquitous language aligned with the code](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-06-ubiquitous-language-aligned-with-the-code.md)

---

[← 21.1 Por que DDD](01-por-que-ddd.md) · [← Índice](README.md) · [21.3 Subdomínios →](03-subdominios.md)

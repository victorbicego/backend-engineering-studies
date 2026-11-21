# 8.8 Integração com terceiros

APIs externas (provedores de pagamento, de SMS, bancos, birôs de crédito, parceiros) são lentas, falham, têm limites de uso e mudam sem avisar. Você não controla o código, o deploy, nem a disponibilidade delas, e muitas vezes nem a documentação está correta. A integração precisa ser desenhada assumindo que tudo isso vai acontecer.

## As proteções necessárias

- **Timeouts** curtos e explícitos em toda chamada, e todos os padrões de resiliência do tópico 12.
- **Anti-corruption layer:** traduza o modelo do parceiro para o seu. Códigos de status, nomes e formatos dele não devem se espalhar pelo seu domínio; se você trocar de provedor, só a camada de tradução muda.
- **Respeite os limites de taxa** do parceiro com um rate limiter do seu lado, em vez de descobrir o limite tomando erros 429.
- **Estado desconhecido:** se uma chamada de cobrança deu timeout, não presuma que falhou. Marque como "pendente de confirmação" e consulte o status depois (a maioria dos provedores oferece consulta por uma referência que você enviou). Nunca repita uma cobrança sem idempotência do lado do provedor.
- **Conciliação:** um processo periódico compara os seus registros com os do parceiro (o relatório diário do provedor de pagamento, o extrato bancário) e trata as divergências. É a rede de segurança para tudo o que escapou.
- **Ambiente de testes e contratos:** use o sandbox do parceiro e grave respostas reais (WireMock) para testes automatizados.

```java
enum StatusCobrancaExterna { CONFIRMADA, RECUSADA, PENDENTE_CONFIRMACAO }

StatusCobrancaExterna cobrar(Cobranca c) {
    try {
        var resposta = provedor.cobrar(c.referencia(), c.valor());      // referência = nossa chave de idempotência
        return traduzir(resposta.codigo());                             // ACL: códigos do provedor -> nosso modelo
    } catch (TimeoutException | ConnectException e) {
        agendarVerificacao(c.referencia(), Duration.ofMinutes(2));      // consultar o status depois
        return StatusCobrancaExterna.PENDENTE_CONFIRMACAO;
    }
}
```

## Os detalhes que mais importam

**Por que o timeout e a conexão recusada não são iguais?** Repare que o código trata os dois igual, por simplicidade. Mas uma conexão recusada (`ConnectException`) significa que a requisição nem chegou ao provedor: é seguro considerar que não houve cobrança e tentar de novo. Um timeout de **leitura** significa que a requisição chegou e pode ter sido processada: o estado é realmente desconhecido. Separar os dois casos reduz o número de cobranças pendentes de verificação.

**A anti-corruption layer na prática.** Uma interface do seu domínio (`ProvedorPagamento`, com métodos e tipos seus) e uma implementação por provedor, que converte os tipos e os códigos dele. Os códigos de erro do provedor viram um conjunto pequeno de resultados que o seu domínio entende (confirmada, recusada por saldo, recusada por fraude, pendente), e os detalhes originais vão para o log, para investigação. Assim, a regra "cobrança recusada por saldo pode ser tentada de novo em 3 dias" não depende de saber que o provedor X usa o código `51`.

**Rate limit do seu lado.** O limite do parceiro vale para a sua conta inteira, não por instância. Com 10 pods, cada um precisa respeitar uma fração do limite, ou o controle precisa ser compartilhado (por exemplo, no Redis). E lembre de respeitar o `Retry-After` quando um 429 chegar mesmo assim.

**A conciliação** é o que garante que, no fim, os seus números batem com os do mundo real. Ela encontra cobranças que você acha que falharam mas o provedor confirmou (o timeout que deu certo), estornos feitos direto no painel do provedor, e pagamentos recebidos sem referência. Em sistemas financeiros, ela não é opcional (tópico 32). Desenhe-a para gerar uma lista de divergências com uma ação clara para cada tipo, e acompanhe o número de divergências como uma métrica: se ele cresce, há um bug na integração.

**Mudanças sem aviso.** Parceiros adicionam campos, mudam formatos de data ou passam a devolver códigos novos. Seja um leitor tolerante (aula 8.6), registre as respostas que não conseguiu interpretar (sem dados sensíveis), e trate códigos desconhecidos como um resultado próprio, com alerta, em vez de deixá-los cair num erro genérico.

**Webhooks do parceiro.** Muitos provedores avisam o resultado por webhook. Trate-os com as mesmas regras da aula 8.7, do lado do receptor: verifique a assinatura, seja idempotente, não confie na ordem, e não dependa só deles (a consulta ativa e a conciliação cobrem os webhooks perdidos).

**Exercício:** com WireMock, simule um provedor de pagamentos que às vezes demora 10 segundos e às vezes responde com sucesso depois do timeout do cliente. Implemente o fluxo de "pendente de confirmação" com consulta posterior e um job de conciliação que encontra e corrige divergências.

- [ ] Sei tratar o estado desconhecido após um timeout
- [ ] Sei isolar o modelo do parceiro com uma anti-corruption layer
- [ ] Sei desenhar um processo de conciliação
- [ ] Sei a diferença entre conexão recusada e timeout de leitura
- [ ] Sei respeitar o limite do parceiro com várias instâncias da aplicação

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-08 — Extract the `payments` service](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-08-extract-the-payments-service.md)
- [P2-09 — Online payments through a fake payment provider](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-09-online-payments-through-a-fake-payment-provider.md)

---

[← 8.7 gRPC, GraphQL e webhooks](07-grpc-graphql-e-webhooks.md) · [← Índice](README.md) · [8.9 Operação de APIs →](09-operacao-de-apis.md)

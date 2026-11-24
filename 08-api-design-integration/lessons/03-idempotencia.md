# 8.3 Idempotência

Redes falham de forma ambígua. O cliente envia `POST /pagamentos`, o servidor processa e cobra, mas a resposta se perde no caminho: o cliente recebe um timeout e não sabe se a cobrança aconteceu. A reação natural (e a de muitas bibliotecas) é tentar de novo. Se a operação não for idempotente, o devedor é cobrado duas vezes.

O problema não é raro: acontece em todo deploy (conexões cortadas), em todo timeout de load balancer, em toda instabilidade de rede, e se multiplica com retries automáticos (tópico 12). Em sistemas de pagamento, é uma das fontes mais comuns de reclamação de clientes.

## Idempotency key

A solução padrão é a **idempotency key**: o cliente gera um identificador único (um UUID é o mais comum) para cada operação lógica e o envia no header `Idempotency-Key`. Se precisar repetir, envia a mesma chave.

Isso ainda não é um RFC: é uma convenção de fato (a Stripe a popularizou) que o IETF está padronizando num *draft* (`draft-ietf-httpapi-idempotency-key-header`, ainda em revisão em nov/2026). Pelo draft, o valor é uma string opaca (um *Structured Field* String, então tecnicamente vem entre aspas: `Idempotency-Key: "8e03978e-..."`, embora na prática muitas APIs aceitem sem aspas), UUID é só recomendado (a Stripe aceita até 255 caracteres), e os códigos de erro coincidem com os desta aula: 400 se a chave obrigatória faltar, 422 se for reutilizada com outro corpo e 409 se houver uma requisição concorrente em andamento. O servidor:

1. Tenta inserir a chave numa tabela com restrição única, junto com um hash do corpo da requisição e o status "em processamento".
2. **Chave nova:** processa a operação e grava a resposta junto com a chave.
3. **Chave existente, já concluída:** devolve a resposta gravada, sem processar de novo.
4. **Chave existente, ainda em processamento** (duas requisições simultâneas): responde 409, e o cliente tenta mais tarde.
5. **Chave existente com corpo diferente:** responde 422, porque o cliente reutilizou a chave por engano.

A restrição única no banco é o que torna isso correto sob concorrência. Verificar "a chave existe?" e depois inserir teria uma condição de corrida (duas requisições verificam ao mesmo tempo, as duas não acham, as duas processam). Com `INSERT ... ON CONFLICT DO NOTHING`, só uma requisição consegue inserir, e o banco decide qual.

**Quem gera a chave?** O cliente, e por **operação lógica**, não por tentativa: a chave é criada quando o usuário clica em "pagar" e reutilizada em todas as tentativas desse mesmo pagamento. Se o cliente gerar uma chave nova a cada retry, a proteção desaparece.

```sql
CREATE TABLE idempotencia (
  chave       text PRIMARY KEY,                -- string opaca, não só UUID
  cliente_id  text NOT NULL,              -- a chave vale por cliente da API
  hash_corpo  text NOT NULL,
  status      text NOT NULL,              -- EM_PROCESSAMENTO | CONCLUIDA
  resposta_status int,
  resposta_corpo  jsonb,
  criada_em   timestamptz NOT NULL DEFAULT now()
);
```

```java
@PostMapping("/pagamentos")
ResponseEntity<?> pagar(@RequestHeader("Idempotency-Key") String chave, @RequestBody NovoPagamento req) {
    // Fronteiras de transação: veja os desenhos A e B abaixo (em A, tudo isto roda numa única @Transactional)
    var registro = idempotencia.iniciar(chave, clienteAtual(), hash(req));   // INSERT ... ON CONFLICT DO NOTHING
    return switch (registro) {
        case Nova _              -> idempotencia.concluir(chave, pagamentos.registrar(req));
        case JaConcluida(var r)  -> r.comoResponseEntity();
        case EmProcessamento _   -> ResponseEntity.status(409).build();
        case CorpoDiferente _    -> ResponseEntity.unprocessableEntity().build();
    };
}
```

Repare que a tabela do exemplo tem a chave como `PRIMARY KEY` sozinha; se a chave "vale por cliente", a unicidade deveria ser `(cliente_id, chave)`, para que dois clientes diferentes que por acaso usem o mesmo valor não colidam (e para que um cliente não consiga ler a resposta gravada de outro).

## Onde ficam as transações

O passo a passo acima esconde uma escolha: a resposta 409 do passo 4 só existe se a chave for visível para a segunda requisição enquanto a primeira ainda processa. Isso depende de onde você coloca os limites de transação, e há dois desenhos com trade-offs diferentes:

- **A) Tudo numa só transação** (chave, efeito e resposta gravada commitam juntos). Uma queda no meio desfaz tudo e não sobra chave presa. Em compensação, a requisição duplicada **não recebe 409**: no PostgreSQL, o `INSERT` dela fica bloqueado no índice único até a primeira transação terminar. Se a primeira commitou, o `INSERT` conflita e você devolve a resposta gravada (passo 3); se deu rollback, o `INSERT` passa e a duplicata processa normalmente. O custo é uma conexão presa esperando (use timeout), e só funciona quando o efeito está no mesmo banco.
- **B) Chave commitada antes** (o `INSERT` como `EM_PROCESSAMENTO` numa transação própria, com commit imediato; o efeito e a conclusão em outra). Agora a duplicata enxerga o estado e leva 409 sem esperar. O custo é que uma queda entre os passos deixa a chave **presa**: guarde um prazo (um *lease*, como `bloqueada_ate = agora + 30 s`) e deixe uma nova tentativa reassumir a chave depois que ele vencer. Como a retomada pode repetir um efeito que já aconteceu pela metade, o efeito precisa ser verificável ou idempotente.

Se o efeito é só no seu banco, A é mais simples e mais segura. Escolha B quando o efeito é longo ou inclui chamadas externas (aula 8.8), que não participam da transação.

## Detalhes que fazem diferença

As chaves expiram depois de um período (por exemplo, 24 horas), e o prazo deve estar na documentação da API. A documentação da Stripe é uma ótima referência.

- **E se a operação chama um sistema externo?** Aí a mesma transação não cobre tudo: o provedor de pagamento pode ter cobrado e a sua gravação ter falhado. Envie a sua chave (ou uma derivada dela) também para o provedor, que normalmente aceita uma referência idempotente, e trate o estado desconhecido (aula 8.8).
- **Erros também são gravados?** Erros definitivos (um 422 de regra de negócio), sim: repetir a mesma requisição deve dar o mesmo erro. Erros transitórios (um 503 porque o banco estava fora), não: a chave deve ser liberada para que o retry possa funcionar.
- **O que entra no hash?** O corpo normalizado (a ordem dos campos no JSON não deveria importar) e, se fizer sentido, o caminho e o método.
- **Precisa de idempotency key em tudo?** Não. `PUT` e `DELETE` já são idempotentes por definição (aula 8.1). A chave é necessária nos `POST` que criam algo ou têm efeitos (cobranças, envios, criação de acordos). Alternativa: deixar o cliente escolher o ID do recurso (`PUT /pagamentos/{uuid}`), o que dá idempotência natural.

O mesmo princípio vale fora do HTTP: consumidores de mensagens recebem duplicatas (tópico 9) e precisam de uma tabela de mensagens processadas, com a mesma lógica.

**Exercício:** implemente idempotency keys no `POST /pagamentos` com os cinco casos, escolhendo (e justificando) o desenho A ou B. Escreva testes que provem: retry depois de sucesso não cobra de novo; duas requisições simultâneas com a mesma chave geram uma única cobrança; a mesma chave com outro valor é rejeitada.

- [ ] Sei explicar por que retries exigem idempotência
- [ ] Sei implementar idempotency keys com todos os casos
- [ ] Sei tratar requisições simultâneas com a mesma chave
- [ ] Sei comparar os dois desenhos de transação (A: tudo junto; B: chave commitada antes, com lease) e o que cada um faz com a requisição simultânea e com a chave presa
- [ ] Sei por que a chave é gerada por operação lógica, e não por tentativa
- [ ] Sei quais erros gravar e quais liberam a chave para um novo retry

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-02 — Idempotency keys on payment registration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-02-idempotency-keys-on-payment-registration.md)

**Versões verificadas em nov/2026:** Java 25 (`case Nova _` exige Java 22+), `draft-ietf-httpapi-idempotency-key-header-09` (ainda draft do IETF)

---

[← 8.2 Paginação, filtros e ordenação](02-paginacao-filtros-e-ordenacao.md) · [← Índice](README.md) · [8.4 Concorrência na API →](04-concorrencia-na-api.md)

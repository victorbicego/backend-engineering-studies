# 4.8 Tratamento de erros

Tratamento de erros é onde muito código "funciona no caminho feliz" e falha mal no resto: erros engolidos, mensagens inúteis, logs duplicados, clientes recebendo stack traces. A base de uma boa estratégia é separar dois tipos de erro, porque eles merecem tratamentos diferentes.

## Dois tipos de erro

- **Erros de negócio esperados:** o pagamento foi recusado por saldo insuficiente; o acordo já foi quebrado; o valor está abaixo do mínimo; a fatura não existe. Fazem parte do fluxo normal: o sistema sabe exatamente o que aconteceu, e quem chama precisa tratar cada caso (mostrar uma mensagem, tomar outro caminho).
- **Falhas técnicas:** o banco está fora, a chamada deu timeout, um bug causou `NullPointerException`. Normalmente não há o que fazer no ponto onde acontecem; devem subir até um tratamento central, que registra o erro e devolve uma resposta genérica. Algumas são temporárias e podem ser tentadas de novo (tópico 12).

## Erros de negócio como resultados selados

Para erros de negócio, um resultado selado obriga quem chama a tratar cada caso, com ajuda do compilador:

```java
sealed interface ResultadoAcordo permits AcordoCriado, ValorAbaixoDoMinimo, ParcelasDemais, DividaPrescrita {}
record AcordoCriado(Acordo acordo) implements ResultadoAcordo {}
record ValorAbaixoDoMinimo(Dinheiro minimo) implements ResultadoAcordo {}
record ParcelasDemais(int maximo) implements ResultadoAcordo {}
record DividaPrescrita(LocalDate desde) implements ResultadoAcordo {}

// No controller, cada caso vira uma resposta HTTP
return switch (servico.proporAcordo(cmd)) {
    case AcordoCriado(var a)          -> ResponseEntity.created(uri(a)).body(dto(a));
    case ValorAbaixoDoMinimo(var min) -> problema(422, "Valor mínimo: " + min);
    case ParcelasDemais(var max)      -> problema(422, "Máximo de parcelas: " + max);
    case DividaPrescrita(var desde)   -> problema(409, "Dívida prescrita desde " + desde);
};
```

Vantagens: a assinatura do método documenta todos os resultados possíveis; um caso novo gera erro de compilação em quem não o trata; e cada resultado carrega os dados úteis para a resposta (o valor mínimo, a data).

## Resultados selados ou exceções de negócio?

As duas abordagens funcionam, e muitos projetos usam exceções de negócio unchecked (`AcordoInvalidoException`) mapeadas para HTTP num `@RestControllerAdvice`.

| | Resultado selado | Exceção de negócio unchecked |
| --- | --- | --- |
| Visível na assinatura | Sim | Não (só na documentação) |
| O compilador obriga a tratar | Sim | Não |
| Atravessa várias camadas sem código | Não (cada camada repassa) | Sim |
| Rollback automático de `@Transactional` | Não (é um retorno normal) | Sim, por padrão |
| Custo | Um objeto comum | Criação do stack trace (pequeno, mas existe) |

Uma regra prática: use resultados selados quando quem chama **precisa** decidir algo diferente para cada caso (o fluxo principal de um caso de uso), e exceções para condições que só precisam virar um erro HTTP no topo (por exemplo, "recurso não encontrado"). O importante é o projeto ter uma convenção, não misturar estilos ao acaso. Atenção à interação com transações: se um caso de uso devolve `ValorAbaixoDoMinimo` depois de já ter gravado algo, nada é desfeito automaticamente (aula 6.4); valide antes de gravar.

**E as exceções checked do Java?** Para erros de negócio, elas poluem as assinaturas de todas as camadas, não combinam com lambdas e streams (aula 1.5), e na prática acabam embrulhadas ou engolidas. Por isso o ecossistema moderno (Spring incluído) usa quase só exceções unchecked.

## Falhas técnicas: tratamento central

Use exceções unchecked e trate num ponto central (por exemplo, `@RestControllerAdvice`), registrando o erro com contexto e devolvendo uma resposta genérica no formato Problem Details (aula 6.7), sem stack trace nem detalhes internos para o cliente. Regras gerais:

- **Nunca engula exceções** com `catch` vazio ou só com `printStackTrace` (que escreve na saída de erro, fora do sistema de logs).
- **Ao relançar, preserve a causa original:** `new FalhaIntegracaoException("consulta ao provedor X", e)`. Sem a causa, o stack trace do problema real se perde.
- **Não use exceções para controle de fluxo comum:** são mais lentas que um `if` e escondem a lógica.
- **Registre o erro uma vez**, no ponto onde ele é tratado, e não em cada camada que o relança. Logs duplicados confundem a investigação e enchem o armazenamento.
- **Capture exceções específicas**, não `Exception` genérica, a menos que esteja no ponto de tratamento central.
- **Cuidado com dados pessoais** nas mensagens de exceção: elas acabam em logs (tópico 17).

## Mensagens de erro úteis

Uma boa mensagem diz o que aconteceu, com os identificadores necessários para investigar, sem dados sensíveis: "Não foi possível registrar o pagamento da cobrança 8f3a...: a cobrança está encerrada (Paga desde 2026-03-02)" em vez de "Erro ao processar". Para o cliente da API, a mensagem deve ajudar a corrigir a requisição; para o log, deve ajudar quem está de plantão.

**Exercício:** escolha um caso de uso do seu projeto que hoje usa exceções para erros de negócio e reescreva com um resultado selado, incluindo o mapeamento para respostas HTTP. Revise também o tratamento de exceções técnicas: existe um handler central? As causas são preservadas?

- [ ] Sei separar erros de negócio de falhas técnicas
- [ ] Sei modelar resultados com sealed types e tratá-los com switch
- [ ] Sei quando preferir resultados selados ou exceções de negócio, e o efeito de cada um nas transações
- [ ] Sei tratar exceções de forma centralizada, sem engolir nem duplicar logs
- [ ] Escrevo mensagens de erro úteis e sem dados sensíveis

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-19 — Creditor withdraws a case; business errors as results](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-19-creditor-withdraws-a-case-business-errors-as-results.md)

---

[← 4.7 Princípios práticos](07-principios-praticos.md) · [← Índice](README.md) · [4.9 Nulabilidade e contratos →](09-nulabilidade-e-contratos.md)

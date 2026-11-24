# 1.6 Optional

`Optional<T>` é um contêiner que tem um valor ou está vazio. Ele foi criado com um propósito específico: ser o **tipo de retorno** de métodos que podem legitimamente não ter resultado (como "buscar cliente por ID"), deixando isso visível na assinatura e forçando quem chama a pensar no caso vazio. Ele não foi feito para campos, parâmetros ou coleções, e não substitui toda verificação de `null`.

## Criando e consumindo

```java
Optional.of(valor)           // valor não pode ser null (lança NullPointerException)
Optional.ofNullable(valor)   // vazio se valor for null; útil na fronteira com código antigo
Optional.empty()             // vazio
```

```java
// Errado: usar Optional como um null mais verboso
Optional<Cliente> cliente = repo.buscar(id);
if (cliente.isPresent()) {
    Contato c = cliente.get().getContatoFinanceiro();
    if (c != null && c.getEmail() != null) return c.getEmail();
}
throw new ClienteSemContatoException(id);

// Certo: encadear transformações
return repo.buscar(id)
    .map(Cliente::contatoFinanceiro)          // map com resultado null vira Optional vazio
    .map(Contato::email)
    .filter(email -> !email.isBlank())
    .orElseThrow(() -> new ClienteSemContatoException(id));
```

O segundo estilo lê como uma frase: "busque o cliente, pegue o contato financeiro, pegue o e-mail, exija que não esteja em branco, senão falhe com esta exceção". Cada passo só executa se o anterior teve valor.

## Os métodos principais

| Método | Para quê |
| --- | --- |
| `map(f)` | Transforma o valor, se existir. Se `f` devolver `null`, o resultado vira vazio. |
| `flatMap(f)` | Quando `f` já devolve um `Optional` (evita `Optional<Optional<T>>`). |
| `filter(p)` | Mantém o valor só se a condição for verdadeira. |
| `or(() -> outroOptional)` | Alternativa que também pode estar vazia (por exemplo, buscar em outra fonte). |
| `orElseThrow(() -> excecao)` | Valor ou exceção de negócio. A forma mais comum no fim de uma cadeia. |
| `orElseThrow()` (sem argumento) | Igual a `get()`, mas o nome deixa claro que pode lançar. Prefira-o a `get()`. |
| `orElse(x)` / `orElseGet(() -> x)` | Valor padrão (veja a armadilha abaixo). |
| `ifPresent`, `ifPresentOrElse` | Executar algo com o valor (efeito colateral). |
| `isPresent`, `isEmpty` | Testes; se você os usa seguidos de `get()`, provavelmente queria `map`. |
| `stream()` | Uma stream com zero ou um elemento: `ids.stream().map(repo::buscar).flatMap(Optional::stream).toList()` junta só os encontrados. |

## Armadilhas

- **`orElse(x)` sempre avalia `x`**, mesmo quando há valor. `orElse(buscarNoBanco())` faz a consulta toda vez. Use `orElseGet(() -> buscarNoBanco())`. `orElse` só é adequado para constantes ou valores já calculados.
- **Nunca retorne `null`** de um método que declara `Optional`. Quem chama confia que nunca é nulo, e o `NullPointerException` aparece onde ninguém espera.
- **`Optional.get()` sem teste** é o mesmo que acessar um campo possivelmente nulo, só que com outra exceção. Elimine-o; use `orElseThrow` quando realmente for um erro não existir valor.
- **Coleções:** devolva coleção vazia, nunca `Optional<List<...>>`. Uma lista vazia já representa "nenhum resultado".
- **Primitivos:** existem `OptionalInt`, `OptionalLong` e `OptionalDouble`, que evitam boxing (são os retornos de `IntStream.max()` etc.).

## Onde não usar, e o que usar no lugar

- **Campos:** `Optional` não é serializável, não é suportado como campo pelo JPA e ocupa um objeto a mais por instância. Se um campo é opcional, deixe-o anulável (marcado com `@Nullable`, aula 4.9) e, se quiser, exponha um getter que devolve `Optional`.
- **Parâmetros:** um parâmetro `Optional` obriga quem chama a embrulhar valores (`metodo(Optional.of(x))`) e ainda permite passar `null` no lugar do próprio `Optional`. Prefira sobrecarga (`buscar(id)` e `buscar(id, filtro)`) ou um parâmetro anulável documentado.
- **DTOs de API:** no Jackson 2 (Spring Boot 3), `Optional` exige o módulo extra `jackson-datatype-jdk8`; no Jackson 3 (padrão do Spring Boot 4) esse suporte já vem no `jackson-databind`. Mesmo assim, evite: o JSON não distingue bem "ausente" de "nulo" com `Optional`. Use campos anuláveis e Bean Validation.
- **Records:** um componente `Optional` funciona, mas herda os mesmos problemas de campo. Prefira componente anulável com acessor auxiliar quando for realmente opcional.

## Optional e o Spring Data

Métodos de repositório como `findById` devolvem `Optional` exatamente pelo motivo certo: o registro pode não existir. Métodos derivados também podem declarar `Optional<Fatura> findByCredorIdAndNumero(...)`. O padrão "buscar ou criar" fica natural:

```java
return repo.findByCredorIdAndNumero(credorId, numero)
    .map(existente -> new Resultado(existente, false))
    .orElseGet(() -> new Resultado(repo.save(nova), true));   // "nova" é a fatura montada a partir do pedido
```

Cuidado: isso é *check-then-act* (verifica e depois age), e duas requisições simultâneas podem não encontrar nada e criar duas faturas iguais. O código só é de fato idempotente com uma restrição `UNIQUE (credor_id, numero)` no banco (aula 7.6) e o tratamento da `DataIntegrityViolationException` (repetindo a busca quando ela ocorre), ou com um `INSERT ... ON CONFLICT`. A idempotência de ponta a ponta é assunto da aula 8.3.

## Custo

Criar um `Optional` aloca um objeto pequeno, que o JIT frequentemente elimina (escape analysis, aula 2.3). Em código de negócio o custo é irrelevante; o que importa é a clareza da assinatura.

**Exercício:** procure no seu projeto 5 métodos que retornam `null` para indicar "não encontrado" e troque por `Optional`, ajustando quem chama para usar `map`, `orElseThrow` e `orElseGet`. Depois procure usos de `Optional.get()` e elimine todos.

- [ ] Sei a diferença entre `orElse` e `orElseGet`
- [ ] Sei encadear `map`, `flatMap`, `filter` e `orElseThrow`
- [ ] Sei onde não usar `Optional` e o que usar no lugar
- [ ] Sei juntar vários `Optional` com `stream()` e `flatMap`
- [ ] Sei por que "buscar ou criar" com `Optional` não basta para ser idempotente sem uma restrição única no banco

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-06 — Invoice details and idempotent registration](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-06-invoice-details-and-idempotent-registration.md)

**Versões verificadas em nov/2026:** Java 25 (`Optional.orElseThrow()` sem argumento desde o Java 10, `or` e `stream()` desde o 9), Spring Boot 4.1 com Jackson 3 (no Jackson 2: Spring Boot 3)

---

[← 1.5 Streams avançado](05-streams-avancado.md) · [← Índice](README.md) · [1.7 Outros recursos do dia a dia →](07-outros-recursos-do-dia-a-dia.md)

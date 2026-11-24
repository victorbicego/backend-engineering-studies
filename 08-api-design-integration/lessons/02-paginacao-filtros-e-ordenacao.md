# 8.2 Paginação, filtros e ordenação

Todo endpoint que devolve uma lista precisa de paginação desde o primeiro dia. Uma listagem sem limite funciona com 100 registros no ambiente de testes e derruba o serviço com 2 milhões em produção (memória, tempo de resposta, consultas pesadas no banco). Adicionar paginação depois é uma mudança incompatível para os clientes.

## Offset

**Paginação por offset** (`?page=500&size=20`, ou `OFFSET 10000 LIMIT 20` no SQL) é simples e permite pular para qualquer página. Mas tem dois problemas: o banco precisa ler e descartar todas as linhas anteriores, então a página 50.000 é muito mais lenta que a primeira; e se registros forem inseridos ou removidos enquanto o cliente navega, itens se repetem ou somem entre as páginas.

Por que o banco não pula direto para a linha 10.000? Porque ele não sabe qual é a linha 10.000 sem contar: mesmo com um índice, precisa percorrer as 10.000 entradas anteriores na ordem e descartá-las. O custo cresce linearmente com a posição.

O problema de consistência acontece assim: o cliente lê a página 1 (itens 1 a 20). Antes de pedir a página 2, um item novo é inserido no começo da ordenação. Tudo desliza uma posição, e o item 20 aparece de novo no topo da página 2. Com uma remoção, um item é pulado e nunca aparece. Numa tela, é um incômodo; numa integração que exporta todos os registros, é um item que nunca chega ao outro sistema.

## Cursor (keyset)

**Paginação por cursor (keyset)** usa o último item visto como ponto de partida:

```sql
-- Primeira página
SELECT id, vencimento, valor FROM fatura
WHERE cliente_id = :cliente
ORDER BY vencimento, id LIMIT 20;

-- Próximas páginas: "depois do último que você viu"
SELECT id, vencimento, valor FROM fatura
WHERE cliente_id = :cliente AND (vencimento, id) > (:ultimoVencimento, :ultimoId)
ORDER BY vencimento, id LIMIT 20;
-- Com um índice em (cliente_id, vencimento, id), cada página custa o mesmo, em qualquer posição.
```

O `id` na ordenação desempata registros com o mesmo vencimento e garante uma ordem total. Sem ele, dois itens com o mesmo vencimento poderiam ficar um de cada lado da fronteira entre páginas e um deles ser pulado. A comparação de tuplas `(vencimento, id) > (...)` é a forma compacta de "vencimento maior, ou vencimento igual e id maior", e o PostgreSQL usa o índice para ela.

**Três cuidados com a comparação de tuplas.** (1) Ela só vale quando **todas** as colunas ordenam no mesmo sentido: com `ORDER BY vencimento DESC, id ASC` (ordem mista) ela dá o resultado errado, e é preciso a forma expandida, `(vencimento < :v) OR (vencimento = :v AND id > :id)`. (2) Colunas que aceitam `NULL` também exigem a forma expandida (`NULL` não compara com nada), ou então evite `NULL` nas colunas de ordenação. (3) Em outros bancos a sintaxe pode existir sem o otimizador usar o índice (o MySQL, por exemplo, historicamente não usa): confira com `EXPLAIN` e, se for o caso, use a forma expandida.

A API devolve um **cursor opaco** (os valores codificados em Base64URL, a variante segura para URLs, para que o cliente não dependa do formato interno) e o cliente o envia na próxima chamada:

```json
{
  "itens": [ ... ],
  "proximoCursor": "eyJ2IjoiMjAyNi0wOS0xMCIsImlkIjo5ODF9",
  "temMais": true
}
```

**Por que opaco?** Se o cliente souber que o cursor é `{vencimento, id}`, vai começar a montá-lo à mão, e você não poderá mais mudar a ordenação ou o formato. Opaco não é o mesmo que seguro: Base64 não protege nada. Se o cursor carrega informação que o cliente não deveria alterar (filtros, por exemplo), assine-o ou guarde o estado no servidor. E sempre valide o cursor recebido como qualquer outra entrada.

Para saber se `temMais` é verdadeiro sem uma consulta extra, peça `LIMIT 21` e devolva só 20: se veio o 21º, há mais.

No Spring Data há suporte pronto para isso, a *Scroll API* (Spring Data 3.1+): o repositório devolve um `Window<Fatura>` e recebe um `ScrollPosition.keyset()`, que guarda as chaves do último item; você só converte essa posição para o cursor opaco. Se preferir não pôr o cursor no corpo, o header `Link` com `rel="next"` (RFC 8288) é uma alternativa comum.

O custo: não dá para pular direto para a página 37, e o total de itens precisa de uma consulta separada (contar milhões de linhas também é caro; muitas APIs evitam devolver o total). Para listagens grandes, exportações e integrações, cursor é a escolha certa; para telas administrativas pequenas, offset costuma bastar.

**E a ordenação escolhida pelo cliente?** O cursor depende da ordenação: a ordenação precisa ser a mesma em todas as páginas (guarde-a no cursor), e cada ordenação permitida precisa de um índice adequado e de um desempate pelo ID. Por isso, limite as ordenações disponíveis às que você consegue atender bem.

## Filtros e ordenação

Para filtros e ordenação: aceite apenas campos conhecidos (uma lista permitida, nunca concatene o nome do campo no SQL), defina limites máximos para o tamanho da página, e documente os valores padrão.

Nomes de colunas não podem ser passados como parâmetros de consultas preparadas (só valores podem), por isso a tentação de concatenar é grande, e é exatamente aí que entra a injeção de SQL. Mapeie o valor recebido para uma coluna conhecida (`Map.of("vencimento", "f.vencimento", "valor", "f.valor")`) e rejeite qualquer outro com 400.

Defina também o comportamento para página vazia (200 com lista vazia, não 404), para `size` acima do máximo (limitar ao máximo ou devolver 400, mas documentado) e para filtros sem índice: um filtro por texto livre que faz seq scan numa tabela de milhões de linhas é um risco de disponibilidade. Para buscas realmente flexíveis, um motor de busca é a ferramenta certa (tópico 13).

**Exercício:** implemente as duas paginações num endpoint de faturas com 10 milhões de linhas e meça o tempo da página 1 e da página 50.000 em cada uma. Depois insira registros durante a navegação e mostre a diferença de comportamento.

- [ ] Sei por que offset degrada e gera inconsistências
- [ ] Sei implementar paginação por cursor com desempate
- [ ] Sei proteger filtros e ordenação contra injeção
- [ ] Sei por que o cursor deve ser opaco, e que opaco não é seguro
- [ ] Sei quando a comparação de tuplas do keyset não vale (ordem mista, `NULL`, outros bancos)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-01 — Cursor (keyset) pagination](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-01-cursor-keyset-pagination.md)

**Versões verificadas em nov/2026:** Spring Boot 4.1 (Scroll API do Spring Data, disponível desde a 3.1)

---

[← 8.1 REST bem feito](01-rest-bem-feito.md) · [← Índice](README.md) · [8.3 Idempotência →](03-idempotencia.md)

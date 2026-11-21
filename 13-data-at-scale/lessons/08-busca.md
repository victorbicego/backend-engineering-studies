# 13.8 Busca

Buscar texto com `LIKE '%silva%'` não usa índice B-tree (por causa do curinga no início), não entende relevância (qual resultado é mais importante), nem acentos, plurais ou erros de digitação. Para busca de verdade, existem os **motores de busca**.

Eles se baseiam num **índice invertido**: para cada termo, a lista de documentos que o contêm, como o índice remissivo no fim de um livro. Na indexação e na consulta, **analisadores** processam o texto: dividem em termos, passam para minúsculas, removem acentos, reduzem palavras ao radical ("pagamentos" vira "pagament"), aplicam sinônimos.

O **Elasticsearch** e o **OpenSearch** oferecem: relevância (algoritmo BM25), busca aproximada ("Shmidt" encontra "Schmidt"), filtros combinados, facetas (contagens por categoria), agregações rápidas e destaque dos termos encontrados.

O padrão de arquitetura é sempre o mesmo: **o banco é a fonte da verdade e o índice de busca é uma cópia**, atualizada por eventos ou CDC, que pode ser reconstruída do zero a qualquer momento. Nunca grave dados apenas no índice de busca.

**Por que nunca como fonte da verdade?** Motores de busca não têm transações nem as garantias de durabilidade de um banco relacional, os índices às vezes precisam ser recriados (para mudar um analisador, por exemplo, é preciso reindexar), e o modelo dos documentos é desenhado para a busca, não para o negócio. Se o índice for uma cópia, recriá-lo é só reprocessar a fonte.

**Atraso na busca:** como o índice é atualizado de forma assíncrona (e o próprio Elasticsearch só torna documentos visíveis depois de um *refresh*, por padrão a cada segundo), um devedor recém-cadastrado pode não aparecer na busca por alguns segundos. Para a tela logo depois do cadastro, use o resultado da própria escrita (aula 10.4), não a busca.

Para casos simples, a busca do próprio PostgreSQL costuma bastar e evita mais um sistema para operar:

```sql
-- Busca textual com relevância e sem acentos (extensão unaccent)
ALTER TABLE devedor ADD COLUMN busca tsvector
    GENERATED ALWAYS AS (to_tsvector('simple', unaccent(nome || ' ' || coalesce(cidade, '')))) STORED;
CREATE INDEX idx_devedor_busca ON devedor USING gin (busca);

SELECT id, nome FROM devedor
WHERE busca @@ plainto_tsquery('simple', unaccent('joao silva'))
ORDER BY ts_rank(busca, plainto_tsquery('simple', unaccent('joao silva'))) DESC
LIMIT 20;

-- Busca aproximada (erros de digitação) com pg_trgm
CREATE INDEX idx_devedor_nome_trgm ON devedor USING gin (nome gin_trgm_ops);
SELECT nome FROM devedor WHERE nome % 'Shmidt' ORDER BY similarity(nome, 'Shmidt') DESC LIMIT 10;
```

(A coluna gerada exige que `unaccent` seja declarada como imutável num wrapper, um detalhe de configuração comum.)

**Quando o PostgreSQL basta?** Para buscar em algumas colunas, com volumes de até milhões de linhas, sem necessidade de relevância sofisticada, facetas ou sinônimos complexos, a busca nativa resolve, com a enorme vantagem de ser transacional e sempre atualizada. Quando a busca vira uma funcionalidade central (com ajuste fino de relevância, análise por idioma, muitos campos, agregações em tempo real), um motor de busca compensa o custo de operação.

**Exercício:** implemente a busca de devedores por nome e cidade de duas formas: com PostgreSQL (tsvector e pg\_trgm) e com OpenSearch alimentado por CDC. Compare qualidade dos resultados para nomes com acentos e erros de digitação, latência e esforço de operação.

- [ ] Sei o que são índice invertido e analisador
- [ ] Sei que o índice de busca é uma cópia reconstruível
- [ ] Sei quando o PostgreSQL basta e quando usar um motor de busca
- [ ] Sei por que o índice de busca tem atraso e como lidar com isso na interface

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-33 — Case and debtor search fed by CDC](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-33-case-and-debtor-search-fed-by-cdc.md)

---

[← 13.7 Change Data Capture](07-change-data-capture.md) · [← Índice](README.md) · [13.9 OLTP versus OLAP →](09-oltp-versus-olap.md)

# 13.8 Busca

Buscar texto com `LIKE '%silva%'` não usa índice B-tree (por causa do curinga no início; um índice trigram, mostrado adiante, usa), não entende relevância (qual resultado é mais importante), nem acentos, plurais ou erros de digitação. Para busca de verdade, existem os **motores de busca**.

Eles se baseiam num **índice invertido**: para cada termo, a lista de documentos que o contêm, como o índice remissivo no fim de um livro. Na indexação e na consulta, **analisadores** processam o texto: dividem em termos, passam para minúsculas, removem acentos, reduzem palavras ao radical ("pagamentos" vira "pagament"), aplicam sinônimos.

O **Elasticsearch** e o **OpenSearch** oferecem: relevância (algoritmo BM25), busca aproximada ("Shmidt" encontra "Schmidt"), filtros combinados, facetas (contagens por categoria), agregações rápidas e destaque dos termos encontrados.

O padrão de arquitetura é sempre o mesmo: **o banco é a fonte da verdade e o índice de busca é uma cópia**, atualizada por eventos ou CDC, que pode ser reconstruída do zero a qualquer momento. Nunca grave dados apenas no índice de busca.

**Por que nunca como fonte da verdade?** Motores de busca não têm transações nem as garantias de durabilidade de um banco relacional, os índices às vezes precisam ser recriados (para mudar um analisador, por exemplo, é preciso reindexar), e o modelo dos documentos é desenhado para a busca, não para o negócio. Se o índice for uma cópia, recriá-lo é só reprocessar a fonte.

**Atraso na busca:** como o índice é atualizado de forma assíncrona (e o próprio Elasticsearch só torna documentos visíveis depois de um *refresh*, por padrão a cada segundo), um devedor recém-cadastrado pode não aparecer na busca por alguns segundos. Para a tela logo depois do cadastro, use o resultado da própria escrita (aula 10.4), não a busca.

**Dados pessoais e reindexação:** o índice de busca guarda o nome do devedor, então é mais uma cópia a apagar no direito de exclusão (aula 13.10). Uma exclusão no banco precisa chegar ao índice (o CDC publica o `DELETE`, e o consumidor remove o documento). Para mudar um analisador ou o mapeamento sem downtime, crie um índice novo, reindexe a partir da fonte e troque um **alias** (a aplicação sempre consulta o alias, nunca o nome físico do índice).

**Versões e licença:** o Elasticsearch voltou a oferecer a licença AGPL (além da Elastic License e da SSPL) em 2024, e o OpenSearch é o fork mantido sob a Apache 2.0 e usado como serviço gerenciado na AWS. A API é parecida, mas não idêntica: confirme a compatibilidade da versão que você usa.

Para casos simples, a busca do próprio PostgreSQL costuma bastar e evita mais um sistema para operar:

```sql
-- Busca textual com relevância e sem acentos
CREATE EXTENSION IF NOT EXISTS unaccent;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- unaccent() é STABLE, e uma coluna gerada exige expressão IMMUTABLE: o wrapper resolve
CREATE FUNCTION f_unaccent(text) RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT
    AS $$ SELECT unaccent('unaccent', $1) $$;

-- 'simple' só separa em termos e põe em minúsculas; use 'portuguese' ou 'german' para ter radicais (stemming)
ALTER TABLE devedor ADD COLUMN busca tsvector
    GENERATED ALWAYS AS (to_tsvector('simple', f_unaccent(nome || ' ' || coalesce(cidade, '')))) STORED;
CREATE INDEX idx_devedor_busca ON devedor USING gin (busca);

SELECT id, nome FROM devedor
WHERE busca @@ plainto_tsquery('simple', f_unaccent('joao silva'))
ORDER BY ts_rank(busca, plainto_tsquery('simple', f_unaccent('joao silva'))) DESC
LIMIT 20;

-- Busca aproximada (erros de digitação) com pg_trgm
CREATE INDEX idx_devedor_nome_trgm ON devedor USING gin (nome gin_trgm_ops);
SELECT nome FROM devedor WHERE nome % 'Shmidt' ORDER BY similarity(nome, 'Shmidt') DESC LIMIT 10;
```

(O wrapper é seguro enquanto o dicionário `unaccent` não mudar; se mudar, reconstrua a coluna.) O mesmo índice trigram acelera `LIKE '%silva%'` e `ILIKE`, o que desfaz a limitação do início da aula: para busca por trecho de nome, o PostgreSQL basta, e isso pesa na decisão de precisar ou não de um motor de busca.

**Quando o PostgreSQL basta?** Para buscar em algumas colunas, com volumes de até milhões de linhas, sem necessidade de relevância sofisticada, facetas ou sinônimos complexos, a busca nativa resolve, com a enorme vantagem de ser transacional e sempre atualizada. Quando a busca vira uma funcionalidade central (com ajuste fino de relevância, análise por idioma, muitos campos, agregações em tempo real), um motor de busca compensa o custo de operação.

**Exercício:** implemente a busca de devedores por nome e cidade de duas formas: com PostgreSQL (tsvector e pg\_trgm) e com OpenSearch alimentado por CDC. Compare qualidade dos resultados para nomes com acentos e erros de digitação, latência e esforço de operação.

- [ ] Sei o que são índice invertido e analisador
- [ ] Sei que o índice de busca é uma cópia reconstruível
- [ ] Sei quando o PostgreSQL basta e quando usar um motor de busca
- [ ] Sei por que o índice de busca tem atraso e como lidar com isso na interface
- [ ] Sei por que o índice de busca entra no inventário de dados pessoais e como reindexar sem downtime (alias)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P2-33 — Case and debtor search fed by CDC](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P2-33-case-and-debtor-search-fed-by-cdc.md)

**Versões verificadas em nov/2026:** PostgreSQL 18 e 19 (extensões `unaccent` e `pg_trgm`; o SQL da aula foi executado no 19), Elasticsearch 9.x, OpenSearch 3.x

---

[← 13.7 Change Data Capture](07-change-data-capture.md) · [← Índice](README.md) · [13.9 OLTP versus OLAP →](09-oltp-versus-olap.md)

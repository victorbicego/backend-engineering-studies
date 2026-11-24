# 22.6 Migração de dados

Mover dados é geralmente a parte mais difícil e mais arriscada de uma modernização: os dados são o patrimônio do negócio, erros podem ser silenciosos e difíceis de desfazer, e os dois sistemas precisam enxergar dados consistentes durante a transição.

Uma sequência segura, com um passo reversível de cada vez:

1. **Sincronizar:** o sistema novo passa a receber uma cópia contínua dos dados do legado, por **CDC** lendo o banco antigo (tópico 13), ou por eventos, ou por dupla escrita na aplicação.
2. **Backfill:** copiar o histórico em lotes pequenos, com controle de progresso e possibilidade de retomar.
3. **Verificar:** um job de **reconciliação** compara os dois lados (contagens, somas, comparação registro a registro por amostragem ou completa) e reporta as divergências. Investigue e corrija até zerar, e mantenha o job rodando.
4. **Trocar a fonte da verdade:** o sistema novo passa a receber as escritas, e a sincronização **se inverte** (do novo para o legado), mantendo o antigo atualizado para quem ainda depende dele e para permitir voltar atrás.
5. **Desligar** a sincronização reversa e, por fim, o legado.

```sql
-- Reconciliação: compara totais por credor e dia entre o legado e o sistema novo
SELECT coalesce(l.credor_id, n.credor_id) AS credor, coalesce(l.dia, n.dia) AS dia,
       l.qtd AS qtd_legado, n.qtd AS qtd_novo, l.total AS total_legado, n.total AS total_novo
FROM legado_resumo l
FULL OUTER JOIN novo_resumo n ON n.credor_id = l.credor_id AND n.dia = l.dia
WHERE l.qtd IS DISTINCT FROM n.qtd OR l.total IS DISTINCT FROM n.total;
-- Qualquer linha retornada é uma divergência a investigar.
```

Defina **antes** os critérios para avançar em cada passo ("zero divergências por 7 dias consecutivos") e o **plano de volta** de cada um. Cuidado com dados "sujos" do legado (formatos inconsistentes, duplicatas, registros órfãos): decida explicitamente se serão corrigidos, migrados como estão, ou descartados, e documente.

**Por que não dupla escrita na aplicação?** Ela está na lista, mas é a opção mais frágil: gravar em dois bancos sem uma transação comum é o problema do dual write (aula 9.5), e uma falha entre as duas gravações deixa os lados divergentes. Ela funciona com reconciliação forte e tolerância a divergências temporárias; o CDC costuma ser mais confiável, porque lê o que foi realmente confirmado no banco de origem.

**Por que inverter a sincronização no passo 4?** Para manter o caminho de volta aberto: se o sistema novo tiver um problema sério depois de assumir as escritas, o legado ainda está atualizado e pode voltar a ser a fonte da verdade. Sem a sincronização reversa, o passo 4 seria irreversível.

**Os problemas da sincronização reversa.** É aqui que migrações reais quebram. Primeiro, o **eco**: a escrita que o novo replica para o legado volta, pelo CDC, como uma "nova mudança" do legado, e entra num ciclo infinito. Marque a **origem** de cada mudança (uma coluna ou um cabeçalho de origem) e ignore o que veio do outro lado. Segundo, os **conflitos**: defina **uma única fonte da verdade por entidade em cada fase** (por exemplo, acordos escritos só no novo, cadastros de devedor ainda só no legado), para que dois lados nunca editem o mesmo registro. Terceiro, a **tradução inversa**: o modelo novo precisa voltar ao formato do legado, e isso é uma ACL de escrita (aula 22.4).

**Mudanças de schema e dados pessoais.** Se o schema precisa mudar durante a migração, use o padrão *expand/contract* (aula 7.8) para que os dois lados convivam com versões diferentes. E lembre que migrar também é copiar dados pessoais: cópias para homologação, para testes ou para o job de reconciliação precisam de anonimização ou de acesso controlado, e o prazo de retenção vale para os dois lados (aula 13.10).

**Exercício:** migre os acordos do legado simulado para o serviço novo seguindo os cinco passos, com CDC (Debezium) para a sincronização, um job de reconciliação e critérios escritos para cada passo. Injete uma divergência proposital e verifique que a reconciliação a encontra.

- [ ] Sei planejar uma migração de dados em etapas reversíveis
- [ ] Sei montar um job de reconciliação
- [ ] Sei definir critérios para avançar e planos de volta
- [ ] Sei por que inverter a sincronização ao trocar a fonte da verdade
- [ ] Sei evitar eco e conflitos na sincronização reversa

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-16 — Migrate legacy plans with CDC and reconciliation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-16-migrate-legacy-plans-with-cdc-and-reconciliation.md)

**Versões verificadas em nov/2026:** Debezium 3.7

---

[← 22.5 Branch by abstraction](05-branch-by-abstraction.md) · [← Índice](README.md) · [22.7 Execução paralela →](07-execucao-paralela.md)

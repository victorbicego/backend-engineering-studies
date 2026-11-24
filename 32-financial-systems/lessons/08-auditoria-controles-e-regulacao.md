# 32.8 Auditoria, controles e regulação

Sistemas financeiros precisam provar, anos depois, o que aconteceu, quem fez e por quê. Isso molda a arquitetura:

- **Trilha de auditoria imutável:** quem, quando, o quê, de qual valor para qual valor, e por qual motivo, para toda operação sensível (concessão de desconto, cancelamento de dívida, mudança de configuração de juros, aprovação de repasse). Registros só de acréscimo, protegidos contra alteração, e também de leituras de dados sensíveis (tópico 19).
- **Segregação de funções e princípio dos quatro olhos** (Vier-Augen-Prinzip): quem cria uma operação de alto valor ou risco não pode ser quem a aprova; desenvolvedores não alteram dados de produção sem um processo aprovado e registrado.
- **Retenção:** registros contábeis e documentos relacionados têm prazos legais de guarda de vários anos, que variam por país e por tipo de documento (na Alemanha, pelas regras comerciais e fiscais e pelas GoBD; na Suíça, pelo Código das Obrigações). Como referência, em novembro de 2026: na Alemanha, livros contábeis e balanços ficam 10 anos, e os comprovantes de lançamento (*Buchungsbelege*) passaram de 10 para 8 anos a partir de 2025, com a lei de redução de burocracia BEG IV; na Suíça, a regra geral é de 10 anos. Os prazos exatos vêm da área fiscal e jurídica, e precisam conviver com as regras de exclusão de dados pessoais do GDPR (tópico 13 e aula 19.10).
- **Dados de cartão:** o padrão PCI DSS torna caro qualquer sistema que guarda ou processa o número do cartão. A arquitetura recomendada é nunca tê-lo: o provedor de pagamento captura os dados e devolve um token.

O contexto regulatório que um engenheiro do setor financeiro deve conhecer em linhas gerais:

| Regulação ou órgão | Do que trata |
| --- | --- |
| BaFin (Alemanha), FINMA (Suíça) | Supervisores financeiros; exigências de TI e de risco operacional para as instituições supervisionadas |
| DORA, o *Digital Operational Resilience Act* (União Europeia, em aplicação desde 17/01/2025; não confundir com as métricas DORA da aula 18.9) | Resiliência operacional digital do setor financeiro: gestão de risco de TI, notificação de incidentes, testes de resiliência e gestão de fornecedores de tecnologia, inclusive a nuvem |
| PSD2 (em revisão, para ser substituída pela PSD3 e por um regulamento de serviços de pagamento, o PSR) | Serviços de pagamento, autenticação forte do cliente, acesso de terceiros a contas |
| GDPR | Proteção de dados (tópicos 13 e 19) |
| Prevenção à lavagem de dinheiro | Identificação de clientes e monitoramento de transações suspeitas, nas instituições obrigadas |

Você não precisa ser especialista jurídico, mas precisa reconhecer quando um requisito vem dessas regras, envolver as áreas certas cedo, e desenhar sistemas que facilitem o cumprimento. Os tópicos 17, 18 e 19 já cobrem boa parte do que o DORA pede em termos de engenharia: observabilidade, gestão de incidentes, testes de resiliência e gestão de mudanças.

```java
// Operação sensível com princípio dos quatro olhos e auditoria
@Transactional
public DescontoPendente solicitarDesconto(DividaId divida, Dinheiro valor, String motivo, Usuario solicitante) {
    var pendente = descontos.criarPendente(divida, valor, motivo, solicitante);   // guarda o hash do conteúdo pedido
    auditoria.registrar(Evento.descontoSolicitado(pendente, solicitante));
    return pendente;
}

@Transactional   // ledger, estado do pedido e auditoria: tudo ou nada
public void aprovarDesconto(DescontoId id, String hashDoQueFoiVisto, Usuario aprovador) {
    var pedido = descontos.buscar(id).orElseThrow();                 // entidade com @Version (lock otimista)
    if (pedido.status() != StatusDesconto.PENDENTE) {
        throw new DescontoJaDecididoException(id);                    // clique duplo ou segunda aprovação concorrente
    }
    if (!pedido.hashDoConteudo().equals(hashDoQueFoiVisto)) {
        throw new PedidoAlteradoException(id);                        // o valor mudou depois que o aprovador abriu a tela
    }
    if (pedido.solicitante().equals(aprovador)) throw new SegregacaoDeFuncoesException();   // não aprova o próprio pedido
    if (!aprovador.podeAprovarAte(pedido.valor())) throw new AlcadaInsuficienteException();
    pedido.aprovar(aprovador);                                       // PENDENTE -> APROVADO
    ledger.lancar(Lancamentos.desconto(pedido), "desconto:" + id);   // referência idempotente no ledger (aula 32.6)
    auditoria.registrar(Evento.descontoAprovado(pedido, aprovador));
}
```

Três defesas trabalham juntas: o **estado explícito** recusa uma segunda decisão sobre o mesmo pedido; a **versão otimista** (`@Version`) faz falhar a segunda de duas aprovações simultâneas, mesmo que as duas tenham lido `PENDENTE`; e a **referência idempotente** no ledger impede o lançamento duplicado, mesmo que algo escape das duas primeiras. O **hash do conteúdo** liga a aprovação exatamente ao que o aprovador viu: se alguém alterar o valor depois do pedido, a aprovação antiga não vale para o valor novo.

## Como tornar uma trilha imutável

"Imutável" precisa de uma técnica, não só de uma intenção. Três opções, da mais simples à mais forte:

| Técnica | Como funciona | Protege contra | Quando basta |
|---|---|---|---|
| **Tabela só de acréscimo** | o usuário da aplicação tem só `INSERT` e `SELECT` na tabela de auditoria (sem `UPDATE`, `DELETE` ou `TRUNCATE`), e um papel separado é o dono da tabela | erros e bugs da aplicação, e um atacante com as credenciais da aplicação | auditoria interna, na maioria dos sistemas |
| **Cadeia de hashes** | cada registro guarda o hash do registro anterior mais o próprio conteúdo; o último hash é publicado periodicamente fora do banco (num log, num sistema de outro time) | alterações silenciosas feitas por quem tem acesso ao banco, incluindo um DBA: qualquer mudança quebra a cadeia e é detectada na verificação | quando é preciso **provar** que nada foi alterado |
| **Armazenamento WORM** | os registros são exportados para um armazenamento que não aceita alteração nem exclusão antes do prazo (o S3 Object Lock em modo *compliance*, aula 7.10), opcionalmente com carimbo de tempo de uma autoridade externa | qualquer pessoa, inclusive o administrador da conta | exigências regulatórias de guarda à prova de adulteração |

A combinação comum: tabela só de acréscimo para a consulta do dia a dia, cadeia de hashes para detectar adulteração, e exportação diária para WORM para a guarda de longo prazo. A segregação de funções vale também aqui: quem administra o banco não deve ser quem administra o armazenamento WORM.

**Isso tudo não deixa o desenvolvimento lento?** Os controles têm custo, mas costumam ser exigências dos clientes e dos reguladores, não opções. O caminho para não ficar lento é automatizar os controles (trilhas de auditoria geradas pelo código, aprovações no fluxo da aplicação, evidências tiradas do pipeline, como na aula 18.10), em vez de depender de planilhas e processos manuais. A área de compliance é uma parceira: envolvê-la cedo evita retrabalho perto do lançamento.

**Exercício:** implemente no projeto integrador a concessão de descontos com alçadas (limites por papel), princípio dos quatro olhos e trilha de auditoria imutável. Depois escreva uma página listando quais práticas dos tópicos 17 a 19 atendem a cada um dos grandes temas do DORA, e onde haveria lacunas.

- [ ] Desenho trilhas de auditoria imutáveis (só acréscimo, cadeia de hashes, WORM) e segregação de funções
- [ ] Protejo aprovações contra decisões duplicadas e contra a mudança do conteúdo aprovado
- [ ] Evito guardar dados de cartão usando tokenização
- [ ] Conheço o contexto regulatório do setor financeiro e sei quando envolver as áreas certas
- [ ] Prefiro controles automatizados a processos manuais de conformidade

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-27 — Discounts with approval limits, four eyes and immutable audit](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-27-discounts-with-approval-limits-four-eyes-and-immutable-audit.md)

---

[← 32.7 Juros, prazos e calendários](07-juros-prazos-e-calendarios.md) · [← Índice](README.md) · [32.9 Projeto: núcleo financeiro no projeto integrador →](09-projeto-nucleo-financeiro-no-projeto-integrador.md)

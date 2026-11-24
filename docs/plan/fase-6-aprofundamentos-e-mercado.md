# Fase 6 — Aprofundamentos e preparação para o mercado

As fases 1 a 5 formam o núcleo do plano. Esta fase reúne quatro tópicos (49 aulas) que **diferenciam** você no mercado, especialmente para vagas sênior, tech lead e arquiteto em empresas internacionais e no setor financeiro. O mercado-alvo principal do plano é Berlim; Zurique (setor financeiro, QR-bill suíça, FINMA) é um mercado secundário e opcional, que aparece nos tópicos 29 e 32. Eles não precisam ser estudados em sequência nem depois de tudo: cada um tem o seu momento ideal.

| Tópico | Quando estudar | Depende de |
| --- | --- | --- |
| 29. Algoritmos e estruturas de dados | Nos 4 a 6 meses antes de aplicar para vagas | Nada; só Java |
| 30. IA para engenheiros backend | Aulas 30.1 a 30.4 desde o início do plano; aulas 30.5 a 30.13 depois da Fase 3 | Tópicos 6, 7 (pgvector), 12, 17 e 19 |
| 31. Multi-tenancy | Depois da Fase 3 (o tópico 19, Segurança, é pré-requisito), ou quando o seu trabalho envolver vários clientes | Tópicos 6, 7, 11, 12 e 19; as aulas também fazem referência a 3, 9, 13, 15 e 17 |
| 32. Sistemas financeiros e pagamentos | Depois do tópico 21 (DDD, Fase 4); antes de aplicar para bancos, seguradoras e fintechs | Tópicos 7, 8, 9 e 21; as aulas também fazem referência a 1, 5, 10, 12, 13, 17, 19, 24 e 26 |

## 29. Algoritmos e estruturas de dados

O objetivo é passar com segurança nas rodadas de código das entrevistas para sênior e usar as estruturas certas no dia a dia, reconhecendo padrões em vez de decorar soluções.

**Conceitos, na ordem de estudo**

1. **Método de entrevista:** os sete passos (entender, exemplos, força bruta, otimizar, codificar, testar, complexidade), sempre em voz alta.
2. **Complexidade:** Big-O de tempo e espaço, complexidade esperada pelo tamanho da entrada, custo das operações das coleções do Java.
3. **Arrays e strings:** dois ponteiros, janela deslizante, somas de prefixo.
4. **Hashing:** como o HashMap funciona, contagem, agrupamento, busca de complemento.
5. **Listas ligadas:** nó sentinela, ponteiros lento e rápido, inversão.
6. **Pilhas e filas:** ArrayDeque, pilha e deque monotônicos.
7. **Busca binária:** um modelo sem bugs de limite, busca binária na resposta.
8. **Ordenação:** propriedades dos algoritmos, Comparators, problemas de intervalos.
9. **Recursão e backtracking:** escolher, explorar, desfazer; poda.
10. **Árvores:** percursos, BST, recursão que combina os filhos.
11. **Heaps:** top k, intercalar k listas, mediana com dois heaps.
12. **Grafos:** DFS, BFS, ordenação topológica, Dijkstra, Union-Find.
13. **Programação dinâmica:** estado, transição, casos base; mochila e sequências.
14. **Gulosos:** quando funcionam, argumento da troca, contraexemplos.
15. **Tries e bits.**
16. **Projetar estruturas:** cache LRU, armazenamento com histórico no tempo.
17. **Plano de prática:** tabela de reconhecimento de padrões, cronograma de 20 semanas, repetição espaçada e simulações.

**Erros comuns:** começar a codificar sem entender o problema nem discutir a complexidade; ficar em silêncio durante a entrevista; decorar soluções em vez de entender o padrão; esquecer casos de borda.

**Entregável:** pasta `29-algorithms/` (módulo Maven) com uma pasta por padrão, soluções com testes JUnit e a complexidade comentada, e a planilha de acompanhamento com repetição espaçada.

## 30. IA para engenheiros backend

O objetivo é usar assistentes e agentes de IA no trabalho com método, e construir funcionalidades com modelos de linguagem num backend Java de forma segura, mensurável e com custo controlado.

**Conceitos, na ordem de estudo**

1. **Como os LLMs funcionam:** tokens, janela de contexto, temperatura, alucinação, tamanhos de modelo.
2. **Boas instruções:** contexto, tarefa, restrições, formato, exemplos e verificação; instruções de produção versionadas.
3. **Configurar assistentes para o projeto:** arquivo de instruções no repositório, MCP, permissões.
4. **Agentes de código:** tarefas pequenas, plano aprovado, testes como verificação, revisão do diff, ambiente isolado.
5. **Modelos no Spring:** Spring AI, saída estruturada, streaming, memória de conversa, o modelo como dependência externa não confiável.
6. **Tool calling e agentes no backend:** autorização nas ferramentas, confirmação humana, MCP.
7. **RAG:** chunking, embeddings, pgvector, filtros de metadados e controle de acesso.
8. **Avaliação:** conjuntos rotulados, métricas por classe, LLM-as-judge, testes com fakes.
9. **Produção:** custo, latência, resiliência, observabilidade de tokens e custo, versionamento.
10. **Segurança e regulação:** prompt injection, OWASP Top 10 for LLM Applications, GDPR, pseudonimização, EU AI Act.
11. **Padrões de workflows e agentes:** roteamento, encadeamento, paralelização, orquestrador, avaliador e otimizador.
12. **Escolher abordagem, modelo e fornecedor:** de "não usar IA" a fine-tuning; residência de dados; IA em system design.
13. **Projeto:** assistente para operadores de cobrança.

**Erros comuns:** confiar na saída do modelo sem validação; deixá-lo agir sem confirmação humana; avaliar com três exemplos; enviar dados pessoais sem necessidade; usar o maior modelo por padrão.

**Entregável:** o módulo de IA do projeto integrador, com conjuntos de avaliação, painel de custo e qualidade, ADRs e um artigo técnico.

## 31. Multi-tenancy

O objetivo é desenhar e operar sistemas que atendem vários clientes com a mesma base de código, mantendo os dados isolados, o desempenho justo entre eles e a operação automatizada.

**Conceitos, na ordem de estudo**

1. **O que é multi-tenancy:** multi-tenant e single-tenant, e os cinco desafios centrais.
2. **Modelos de isolamento:** banco, schema ou tabela por tenant, e o modelo híbrido por camadas.
3. **Contexto do tenant:** origem confiável, propagação em HTTP, mensagens, jobs e logs, falhar fechado.
4. **Tabelas compartilhadas:** `@TenantId` no Hibernate e Row-Level Security no PostgreSQL.
5. **Schema ou banco por tenant:** roteamento, migrações em muitos tenants, conexões.
6. **Vizinho barulhento:** cotas por tenant, processamento justo, observabilidade por tenant.
7. **Configuração por tenant:** configuração tipada, feature flags e pontos de extensão.
8. **Ciclo de vida:** onboarding idempotente, mudança de camada, exportação, exclusão e crypto-shredding.
9. **Segurança:** os lugares onde vazamentos acontecem e os testes de isolamento.
10. **Projeto:** o projeto integrador como plataforma multi-tenant, com credores como tenants.

**Erros comuns:** filtrar o tenant manualmente em cada consulta; chaves de cache sem o tenant; tenant vindo de um parâmetro que o cliente controla; regras por cliente em `if` no código.

**Entregável:** o projeto integrador multi-tenant, com testes de isolamento e um ADR do modelo escolhido.

## 32. Sistemas financeiros e pagamentos

O objetivo é dominar o conhecimento de domínio que o setor financeiro mais valoriza: dinheiro, contabilidade, pagamentos, conciliação, juros e controles.

**Conceitos, na ordem de estudo**

1. **Dinheiro no código:** escala, arredondamento, moedas, divisão sem perder centavos.
2. **Partidas dobradas e ledgers:** lançamentos balanceados, imutáveis e idempotentes; estornos.
3. **Ciclo de vida de um pagamento:** estados, liquidação, devoluções tardias.
4. **Pagamentos na Europa e na Suíça:** SEPA, SEPA Instant, débito direto, cartões, QR-bill, ISO 20022, IBAN.
5. **Conciliação:** em camadas, com fila de exceções.
6. **Consistência em pagamentos:** os erros mais caros e as defesas; o fluxo de repasse aos credores.
7. **Juros e calendários:** convenções de contagem de dias, taxas variáveis, dias úteis, fusos horários.
8. **Auditoria e regulação:** trilha imutável, quatro olhos, PCI DSS, BaFin, FINMA e o regulamento europeu DORA (resiliência operacional digital; não confundir com as métricas DORA de entrega do tópico 18).
9. **Projeto:** núcleo financeiro com ledger, conciliação e controles.

**Erros comuns:** guardar só uma coluna de saldo; quitar dívidas antes da liquidação; arredondar em cada passo; forçar correspondências duvidosas na conciliação.

**Entregável:** o núcleo financeiro no projeto integrador e um design doc do ledger e do fluxo de repasse.

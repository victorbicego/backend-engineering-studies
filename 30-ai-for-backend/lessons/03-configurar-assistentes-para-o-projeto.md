# 30.3 Configurar assistentes para o projeto

Repetir as mesmas explicações a cada pedido desperdiça tempo e gera inconsistência. As ferramentas de código atuais leem um **arquivo de instruções do projeto** no repositório (com nomes como `AGENTS.md`, `CLAUDE.md` ou `.github/copilot-instructions.md`, conforme a ferramenta) e o incluem automaticamente no contexto. É o "onboarding" do assistente no seu projeto.

O que colocar:

- Visão geral curta do sistema e da arquitetura (com link para os ADRs e os diagramas, tópico 24).
- Stack e versões.
- **Comandos** exatos para compilar, rodar os testes e o lint.
- **Convenções:** estrutura de pacotes, nomes, padrões de teste, como tratar erros, o que nunca fazer.
- Armadilhas conhecidas do projeto.

```markdown
# Instruções para assistentes de código

## Sistema
Plataforma de cobrança: serviços de dívidas, acordos, pagamentos e notificações.
Arquitetura hexagonal por módulo (ver docs/arquitetura.md e docs/adr/).

## Stack
Java 25, Spring Boot 4, PostgreSQL 17, Kafka, Testcontainers, ArchUnit.

## Comandos
- Compilar e testar: ./mvnw verify
- Só testes unitários: ./mvnw test -Dgroups=unit
- Formatação: ./mvnw spotless:apply

## Convenções
- Dinheiro sempre com o value object Dinheiro (BigDecimal, escala 2, HALF_EVEN). Nunca double.
- Datas de negócio com LocalDate e Clock injetado; nunca LocalDate.now() no domínio.
- Erros de negócio como sealed interfaces de resultado (ver acordos/dominio/ResultadoAcordo.java).
- Todo código novo de domínio tem testes unitários; repositórios têm testes com Testcontainers.
- Não usar Lombok. Não adicionar dependências sem pedir.

## Nunca
- Alterar migrações Flyway já aplicadas (crie uma nova).
- Colocar dados reais de devedores em testes, logs ou exemplos.
```

Além das instruções, muitas ferramentas permitem dar **ferramentas extras** ao assistente pelo **MCP** (Model Context Protocol), um padrão aberto para conectar modelos a sistemas externos: o banco de desenvolvimento, o gerenciador de tickets, a documentação interna. E permitem definir **permissões**: quais comandos o agente pode executar sem perguntar.

Cuidados: o arquivo de instruções é lido por uma ferramenta que pode enviar o conteúdo a um fornecedor externo, então nada de segredos nele; mantenha-o curto e atualizado (instruções desatualizadas pioram o resultado); e trate mudanças nele como mudanças de código, com revisão.

**Por que o arquivo deve ser curto?** Porque ele entra no contexto de toda tarefa: instruções longas consomem tokens e diluem o que importa (aula 30.1). Coloque no arquivo o que vale para quase todas as tarefas (convenções, comandos, proibições) e use links para o que é específico (o ADR de uma decisão, o guia de um módulo), que o assistente pode ler quando precisar.

**Exercício:** escreva o arquivo de instruções para o repositório de estudos e para o projeto integrador. Peça a um assistente a mesma tarefa antes e depois do arquivo existir, e compare se o resultado seguiu as convenções.

- [ ] Mantenho um arquivo de instruções para assistentes no repositório
- [ ] Sei o que é MCP e para que serve
- [ ] Não coloco segredos nem dados reais em instruções e contexto
- [ ] Mantenho o arquivo de instruções curto, com links para detalhes

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-02 — Instruction file for coding assistants](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-02-instruction-file-for-coding-assistants.md)

---

[← 30.2 Escrever boas instruções](02-escrever-boas-instrucoes.md) · [← Índice](README.md) · [30.4 Trabalhar com agentes de código →](04-trabalhar-com-agentes-de-codigo.md)

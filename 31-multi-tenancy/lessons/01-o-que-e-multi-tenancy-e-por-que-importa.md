# 31.1 O que é multi-tenancy e por que importa

Um **tenant** é um cliente (normalmente uma empresa) cujos usuários e dados precisam ficar separados dos de outros clientes. Num sistema **multi-tenant**, uma única instalação atende todos os tenants; num **single-tenant**, cada cliente tem a sua própria instalação.

|  | Multi-tenant | Single-tenant |
| --- | --- | --- |
| Custo por cliente | Baixo: infraestrutura compartilhada | Alto: uma instalação por cliente |
| Operação | Um deploy para todos | N deploys, N bancos, N versões |
| Isolamento | Lógico: depende do código estar certo | Físico: mais simples de garantir |
| Personalização | Limitada a configurações e pontos de extensão | Total, mas cada cliente tende a virar um fork (ou, no mínimo, uma configuração própria para manter) |
| Risco de vazamento entre clientes | Existe e precisa ser tratado | Praticamente nenhum |

Os desafios centrais, que as próximas aulas tratam um por um:

1. **Isolamento de dados:** um tenant nunca pode ver os dados de outro. É o requisito número um: um vazamento entre clientes é um incidente grave de segurança, de proteção de dados e de confiança.
2. **Contexto:** todo código precisa saber, de forma confiável, para qual tenant está trabalhando.
3. **Vizinho barulhento:** um tenant grande ou mal comportado não pode degradar o serviço dos outros.
4. **Personalização:** cada cliente quer regras um pouco diferentes, sem que o código vire uma coleção de `if (cliente == X)`.
5. **Ciclo de vida:** criar, migrar, exportar e apagar tenants de forma automatizada.

No domínio de cobrança, os credores (bancos, operadoras, varejistas) são os tenants: cada um tem as suas dívidas, as suas regras de juros e de régua, os seus relatórios, e exige por contrato que os seus dados fiquem isolados dos de concorrentes.

**Por que o vazamento entre tenants é tão grave?** Porque, num sistema de cobrança, cada credor confia à empresa os dados dos seus devedores. Mostrar a um credor os dados de devedores de outro é, ao mesmo tempo, um incidente de proteção de dados (na LGPD e no GDPR, a cobradora costuma ser operadora e o credor o controlador: a cobradora avisa o credor sem demora, e o credor notifica a autoridade; os papéis dependem do contrato, aula 19.10), uma quebra de contrato e, muitas vezes, a perda dos dois clientes. Por isso o isolamento não pode depender de cada desenvolvedor lembrar de um `WHERE` em cada consulta (aula 31.4).

**Exercício:** para o sistema em que você trabalha, responda: quem seriam os tenants? Os dados deles estão isolados hoje, e como? Existe código com regras específicas de um cliente? O que aconteceria se um cliente enorme dobrasse de volume amanhã?

- [ ] Sei explicar multi-tenant e single-tenant e os seus trade-offs
- [ ] Conheço os cinco desafios centrais
- [ ] Sei explicar as consequências de um vazamento entre tenants

---

[← Índice](README.md) · [31.2 Modelos de isolamento de dados →](02-modelos-de-isolamento-de-dados.md)

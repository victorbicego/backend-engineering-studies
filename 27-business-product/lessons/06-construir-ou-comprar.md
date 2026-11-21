# 27.6 Construir ou comprar

Antes de construir algo, pergunte se o problema é **diferencial para o negócio** (subdomínio core, tópico 21) ou **genérico**. Depois compare o **custo total em 3 anos**, não só o custo inicial:

|  | Construir | Comprar (SaaS ou licença) | Open source |
| --- | --- | --- | --- |
| Custo inicial | Desenvolvimento | Integração e configuração | Integração e configuração |
| Custo recorrente | Manutenção, evolução, operação, plantão, segurança | Licença ou assinatura (que pode subir) | Operação, atualização, segurança |
| Controle | Total | Limitado ao que o fornecedor oferece | Alto, se o time dominar o código |
| Riscos | Subestimar a manutenção; a pessoa que construiu sai | Dependência do fornecedor; mudança de preço; descontinuação; dados fora da empresa | Projeto abandonado; mudanças de licença |
| Tempo até o valor | Longo | Curto | Médio |

O custo de manter e evoluir algo construído internamente costuma ser **muito maior** que o custo de construí-lo; é o erro mais comum nas estimativas. Na Alemanha e no setor financeiro, considere também a **proteção de dados** (onde ficam os dados, contratos de processamento, transferência para fora da União Europeia) e as exigências de **auditoria** dos clientes.

Regra geral: **construa o que diferencia** o negócio (o motor de estratégia de cobrança, o cálculo de propostas de acordo); **compre ou use pronto o que é genérico** (autenticação, feature flags, envio de e-mails e SMS, observabilidade, folha de pagamento).

**Por que a manutenção é tão subestimada?** Porque o custo de construir é visível e concentrado (um projeto com início e fim), enquanto o de manter é diluído ao longo dos anos: correções, atualizações de dependências, vulnerabilidades, novas exigências, plantão, e o conhecimento que sai junto com quem construiu. Uma regra prática: para cada mês de construção, conte vários meses de manutenção ao longo da vida do sistema.

**Comprar tem custos escondidos também:** integração, adaptação dos processos ao que a ferramenta permite, limites que aparecem só depois (uma API sem a operação de que você precisa), e o custo de sair se o fornecedor mudar de preço ou desaparecer. Isolar o fornecedor atrás de uma interface (uma anti-corruption layer, aula 21.5) reduz esse último risco.

**Exercício:** faça uma análise de construir, comprar ou usar open source para uma necessidade real do seu time (por exemplo, feature flags, envio de notificações, busca, ou um motor de workflow), comparando o custo total em 3 anos, os riscos e as questões de proteção de dados, e termine com uma recomendação.

- [ ] Sei comparar construir, comprar e open source pelo custo total
- [ ] Considero proteção de dados e dependência de fornecedores
- [ ] Sei estimar o custo de manutenção e os custos escondidos de comprar

---

[← 27.5 Dívida técnica como risco de negócio](05-divida-tecnica-como-risco-de-negocio.md) · [← Índice](README.md) · [27.7 Discovery e experimentação →](07-discovery-e-experimentacao.md)

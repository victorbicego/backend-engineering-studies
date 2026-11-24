# 27.6 Construir ou comprar

Antes de construir algo, pergunte se o problema é **diferencial para o negócio** (subdomínio core, tópico 21) ou **genérico**. Depois compare o **custo total em 3 anos**, não só o custo inicial:

|  | Construir | Comprar (SaaS ou licença) | Open source (self-host) | Serviço gerenciado (ex.: RDS, MSK) |
| --- | --- | --- | --- | --- |
| Custo inicial | Desenvolvimento | Integração e configuração | Integração e configuração | Configuração; migração |
| Custo recorrente | Manutenção, evolução, operação, plantão, segurança | Licença ou assinatura (que pode subir) | Operação, atualização, segurança, plantão | Preço por uso, normalmente mais alto que a infraestrutura crua; o fornecedor opera e atualiza |
| Controle | Total | Limitado ao que o fornecedor oferece | Alto, se o time dominar o código | Médio: você escolhe a configuração, não o software por dentro |
| Riscos | Subestimar a manutenção; a pessoa que construiu sai | Dependência do fornecedor; mudança de preço; descontinuação; dados fora da empresa | Projeto abandonado; mudanças de licença | Dependência da nuvem; custo que cresce com o volume; limites do serviço |
| Tempo até o valor | Longo | Curto | Médio | Curto |

Na prática, a decisão mais frequente nos times de backend nem é "construir ou comprar", e sim **operar o open source por conta própria ou pagar o serviço gerenciado** (PostgreSQL ou Kafka próprios × RDS ou MSK, por exemplo). O gerenciado costuma custar mais por unidade de infraestrutura, mas troca horas de plantão e de atualização do seu time por uma fatura; compare as duas colunas com o custo de pessoas da aula 27.3.

O custo de manter e evoluir algo construído internamente costuma ser **muito maior** que o custo de construí-lo; é o erro mais comum nas estimativas. Na Alemanha e no setor financeiro, considere também a **proteção de dados** (onde ficam os dados, contratos de processamento, transferência para fora da União Europeia) e as exigências de **auditoria** dos clientes. A transferência para os EUA, por exemplo, hoje costuma se apoiar na decisão de adequação do EU–US Data Privacy Framework, que o Tribunal Geral da UE manteve em set/2025 mas que segue em recurso no Tribunal de Justiça (e que sucedeu dois acordos anteriores derrubados em Schrems I e Schrems II); confirme o status atual com o jurídico antes de depender dele.

Regra geral: **construa o que diferencia** o negócio (o motor de estratégia de cobrança, o cálculo de propostas de acordo); **compre ou use pronto o que é genérico** (autenticação, feature flags, envio de e-mails e SMS, observabilidade, folha de pagamento).

**Por que a manutenção é tão subestimada?** Porque o custo de construir é visível e concentrado (um projeto com início e fim), enquanto o de manter é diluído ao longo dos anos: correções, atualizações de dependências, vulnerabilidades, novas exigências, plantão, e o conhecimento que sai junto com quem construiu. Uma regra de bolso (não uma medida): ao longo da vida de um sistema, a manutenção costuma somar várias vezes o custo de construção; meça o histórico dos seus próprios sistemas (tempo de plantão, atualizações, correções) para chegar a um número do seu contexto.

**Licenças mudam.** O open source de hoje pode deixar de ser open source amanhã: a HashiCorp passou suas ferramentas para a licença BSL em 2023 (a comunidade respondeu com o fork OpenTofu), e o Redis trocou de licença em 2024 (o fork Valkey, mantido pela Linux Foundation, surgiu daí); o Elastic fez algo parecido em 2021. Antes de adotar, olhe a licença, quem mantém o projeto e se há alternativa; confirme o estado atual de cada projeto, pois voltaram a mudar.

**Plano de saída.** Para fornecedores de TIC de bancos, a regulação europeia de resiliência digital (DORA, Regulamento (UE) 2022/2554, em aplicação desde 17/01/2025) exige que o cliente tenha estratégia de saída e controle o risco de concentração em poucos fornecedores, e esses requisitos descem para o contrato com você. Na prática: dados exportáveis em formato aberto, cláusulas de saída e de transição no contrato, e o fornecedor isolado atrás de uma interface (ver também a aula 32.8).

**Comprar tem custos escondidos também:** integração, adaptação dos processos ao que a ferramenta permite, limites que aparecem só depois (uma API sem a operação de que você precisa), e o custo de sair se o fornecedor mudar de preço ou desaparecer. Isolar o fornecedor atrás de uma interface (uma anti-corruption layer, aula 21.5) reduz esse último risco.

**Exercício:** faça uma análise de construir, comprar ou usar open source para uma necessidade real do seu time (por exemplo, feature flags, envio de notificações, busca, ou um motor de workflow), comparando o custo total em 3 anos, os riscos e as questões de proteção de dados, e termine com uma recomendação.

- [ ] Sei comparar construir, comprar e open source pelo custo total
- [ ] Considero proteção de dados e dependência de fornecedores
- [ ] Sei estimar o custo de manutenção e os custos escondidos de comprar
- [ ] Sei comparar operar open source por conta própria com um serviço gerenciado
- [ ] Sei checar o risco de licença e planejar uma estratégia de saída

**Versões verificadas em nov/2026:** DORA (Reg. UE 2022/2554) em aplicação desde 17/01/2025; EU–US Data Privacy Framework mantido pelo Tribunal Geral (set/2025), com recurso pendente

---

[← 27.5 Dívida técnica como risco de negócio](05-divida-tecnica-como-risco-de-negocio.md) · [← Índice](README.md) · [27.7 Discovery e experimentação →](07-discovery-e-experimentacao.md)

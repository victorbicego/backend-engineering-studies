# 21.3 Subdomínios

O negócio de uma empresa se divide em **subdomínios**, de três tipos diferentes:

| Tipo | O que é | Exemplo numa empresa de cobrança | Estratégia |
| --- | --- | --- | --- |
| Core (principal) | O diferencial competitivo: o que a empresa faz melhor que os concorrentes | Estratégia de recuperação, segmentação de devedores, negociação e propostas de acordo | Os melhores desenvolvedores, design cuidadoso, desenvolvimento próprio, DDD tático completo |
| Supporting (de suporte) | Necessário e específico do negócio, mas não diferencial | Gestão de documentos dos processos, integração com credores | Desenvolvimento próprio mais simples, ou terceirizado |
| Generic (genérico) | Problemas resolvidos da mesma forma em qualquer empresa | Autenticação, envio de e-mail e SMS, contabilidade, folha de pagamento | Comprar ou usar uma solução pronta |

Essa classificação orienta **onde investir**. Um erro comum é gastar meses construindo algo genérico (um sistema de envio de e-mails, um motor de workflow) enquanto o core recebe pouca atenção ou é feito às pressas. Outro é tratar o core como genérico e comprar uma solução padrão que elimina justamente o diferencial da empresa.

A classificação também orienta **como implementar** (é a ponte com as aulas 21.7 a 21.9). Uma heurística de Vlad Khononov (*Learning Domain-Driven Design*) é cruzar a **complexidade** do problema com a **vantagem competitiva** que ele dá:

| Subdomínio | Complexidade / vantagem competitiva | Como implementar |
| --- | --- | --- |
| Core | Alta / alta | Modelo rico com DDD tático completo (aulas 21.7 a 21.9) |
| Supporting | Baixa / baixa | Transaction script ou Active Record: CRUD simples, sem cerimônia (aula 21.9) |
| Generic | Alta / baixa | Comprar, ou usar uma solução pronta ou de código aberto |

Para decidir, também existem ferramentas como o **Core Domain Chart** e o **Domain Vision Statement**, e os canvases do repositório ddd-crew.

A classificação muda com o tempo: o que era core pode virar commodity, e o que era supporting pode passar a ser diferencial.

**Como descobrir o que é core?** Pergunte: o que os clientes (os credores) escolhem a empresa por fazer? Onde uma melhoria aumenta diretamente a taxa de recuperação ou a receita? O que um concorrente teria mais dificuldade de copiar? E também: onde a regra muda com mais frequência por decisão do negócio? Normalmente, o core é pequeno: uma parte do sistema, não ele todo.

**Subdomínio não é bounded context.** O subdomínio é uma parte do **problema** (como o negócio se divide); o bounded context é uma parte da **solução** (como o software se divide). Idealmente eles se alinham, mas um subdomínio pode ser atendido por mais de um contexto, ou um sistema legado pode misturar vários subdomínios num único contexto.

**Exercício:** classifique os subdomínios da sua empresa em core, supporting e generic. Para cada um, verifique onde está o maior investimento de desenvolvimento hoje e se isso faz sentido com a classificação.

- [ ] Sei classificar os subdomínios da minha empresa
- [ ] Sei usar a classificação para decidir onde investir
- [ ] Sei ligar o tipo de subdomínio ao estilo de implementação
- [ ] Sei a diferença entre subdomínio e bounded context

---

[← 21.2 Linguagem ubíqua](02-linguagem-ubiqua.md) · [← Índice](README.md) · [21.4 Bounded contexts →](04-bounded-contexts.md)

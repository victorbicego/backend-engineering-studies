# 21.4 Bounded contexts

Um **bounded context** (contexto delimitado) é uma fronteira dentro da qual um modelo e a sua linguagem são **consistentes**. Dentro dele, cada termo tem um único significado preciso. Fora dele, o mesmo termo pode significar outra coisa.

A palavra "cliente" numa empresa de cobrança:

| Contexto | O que "cliente" significa | O que importa sobre ele |
| --- | --- | --- |
| Cobrança | O **devedor** | Dívidas, histórico de contatos, capacidade de pagamento, canais preferidos |
| Cadastro | A **pessoa ou empresa** com os dados cadastrais | Nome, documento, endereço, contatos oficiais |
| Faturamento | O **credor** que contrata o serviço | Contrato, comissões, faturas da empresa para ele |
| Marketing | Um **lead** ou empresa prospectada | Segmento, interesse, funil de vendas |
| Jurídico | A **parte** de um processo | Documentos, prazos processuais |

Tentar um único modelo de "Cliente" que sirva a todos gera uma classe gigante, com dezenas de campos que só fazem sentido em um contexto, que ninguém entende por inteiro e que ninguém consegue mudar sem quebrar algo de outra área.

Cada bounded context tem o seu **próprio modelo**, o seu próprio código e, idealmente, os seus próprios dados e um **único time** responsável. O mesmo devedor existe nos contextos de cobrança e de jurídico, mas cada um guarda o que precisa, ligado por um identificador comum.

**Mas isso não duplica dados?** Duplica alguns, e é intencional. O nome e o endereço do devedor podem existir em cobrança e no jurídico; cada um guarda o que precisa e mantém a sua cópia atualizada por eventos (aula 13.6). Em troca, cada contexto evolui o seu modelo sem pedir permissão aos outros. A alternativa (um modelo único compartilhado) parece economizar, mas o custo aparece em cada mudança coordenada entre áreas.

**Quem é o dono de cada dado?** Para cada informação, um único contexto é a fonte da verdade e os outros têm cópias somente leitura. O endereço do devedor, por exemplo, é alterado só no contexto de **cadastro**; os contextos de cobrança e jurídico recebem a mudança por evento. Duas fontes de verdade para o mesmo dado sempre acabam divergindo.

Um bounded context é o principal candidato a fronteira de um **serviço** ou de um **módulo** (tópico 20). Mas **contexto ≠ microsserviço**: um contexto pode ser implementado por vários serviços (do mesmo time), enquanto um serviço não deve conter vários contextos. A relação saudável é contexto ≈ time ≈ módulo ou serviço (aula 20.9; veja também a aula 21.10). Os sinais para encontrá-los: mudança de significado das palavras; especialistas de negócio diferentes; processos que funcionam de forma independente; e dados que só uma área altera.

**Exercício:** escolha três termos centrais do seu domínio ("cliente", "conta", "caso", "status") e descubra quantos significados cada um tem nas diferentes áreas da empresa. Use o resultado para propor os bounded contexts do sistema.

- [ ] Sei identificar bounded contexts pela mudança de significado das palavras
- [ ] Sei a relação entre bounded contexts, serviços e times
- [ ] Sei definir um único contexto dono de cada informação

---

[← 21.3 Subdomínios](03-subdominios.md) · [← Índice](README.md) · [21.5 Context mapping →](05-context-mapping.md)

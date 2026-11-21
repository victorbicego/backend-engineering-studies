# 21.1 Por que DDD

Em muitos sistemas, a parte mais difícil não é a tecnologia: é entender e representar corretamente as regras do negócio. Bugs graves costumam nascer de mal-entendidos ("eu achei que 'acordo quebrado' era quando atrasava uma parcela, mas era quando atrasava duas"), e não de problemas técnicos.

O **Domain-Driven Design**, apresentado por Eric Evans em 2003, é um conjunto de práticas para colocar esse conhecimento no centro do desenvolvimento:

- Desenvolvedores e **especialistas do domínio** (as pessoas que conhecem o negócio: analistas de cobrança, jurídico, operações) constroem juntos um **modelo** do domínio.
- O código **reflete** esse modelo, com os mesmos conceitos e a mesma linguagem.
- Sistemas grandes são divididos em partes com modelos próprios e fronteiras claras.

DDD vale o esforço em domínios **complexos e que mudam com frequência**. Cobrança e negociação de dívidas é um bom exemplo: regras jurídicas que variam por país, regras diferentes por credor, estágios de cobrança, prescrição, juros, acordos, contestação, proteção de dados. Para um CRUD simples ou um sistema puramente técnico (um proxy, um conversor de arquivos), DDD é exagero.

**DDD é sobre agregados, repositórios e value objects?** Esses são os padrões **táticos** (aulas 21.7 a 21.9), a parte mais visível no código e a mais copiada. Mas a parte de maior impacto é a **estratégica**: a linguagem compartilhada, a divisão em subdomínios e bounded contexts, e as relações entre eles (aulas 21.2 a 21.6). Um projeto com todos os padrões táticos e nenhuma conversa com o negócio é DDD só no nome; um projeto com uma boa linguagem e fronteiras certas, mesmo com código simples, já captura a maior parte do valor.

**E se não houver especialistas disponíveis?** É o caso mais comum, e o mais arriscado: o conhecimento existe, mas está espalhado em pessoas ocupadas, planilhas e no comportamento do sistema antigo. Parte do trabalho é encontrar essas fontes e criar momentos curtos e frequentes de conversa (revisar um glossário, validar um exemplo concreto), em vez de esperar uma especificação completa que nunca vem.

**Exercício:** liste as dez regras de negócio mais complexas do seu domínio e, para cada uma, anote quem na empresa é a referência sobre ela. Marque as que já causaram bugs por mal-entendido.

- [ ] Sei explicar o problema que o DDD resolve
- [ ] Sei avaliar se um domínio justifica DDD
- [ ] Sei a diferença entre DDD estratégico e tático, e qual traz mais valor

---

[← Índice](README.md) · [21.2 Linguagem ubíqua →](02-linguagem-ubiqua.md)

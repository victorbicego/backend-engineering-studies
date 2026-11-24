# Fase 5 — Habilidades de Staff e a promoção

Estes tópicos não são técnicos, mas definem se o conhecimento das outras fases vira cargo e salário. A Fase 5 corre em paralelo às demais (cerca de 30 minutos por semana); os entregáveis são documentos pessoais e não devem entrar neste repositório se tiverem dados ou nomes do seu empregador (veja a regra no README raiz).

## 25. Liderança técnica e influência

O objetivo é aumentar o resultado do time e de outros times, liderando decisões técnicas sem depender de um cargo formal de gestão.

**Conceitos, na ordem de estudo**

1. **A mudança de mentalidade:** de "o que eu entrego" para "o que o time entrega"; impacto como medida, não volume de código.
2. **Arquétipos de staff:** tech lead (guia um time), arquiteto (dono de uma área técnica), solver (resolve problemas difíceis onde for preciso), right hand (extensão de um diretor). Qual combina com você e com a sua empresa.
3. **Liderar sem autoridade:** construir confiança e credibilidade, entender os interesses de cada pessoa, alinhar antes da reunião, "disagree and commit".
4. **Conduzir decisões técnicas:** explicitar opções e critérios, dar prazo, definir quem decide (modelos como RACI ou DACI), registrar.
5. **Code review como ferramenta de ensino:** diferenciar o bloqueante do opcional, perguntar em vez de impor, revisar o design antes do código.
6. **Mentoria e sponsorship:** ajudar outros a crescer, delegar tarefas que te desenvolveram, dar crédito publicamente.
7. **Feedback:** dar e receber feedback técnico e comportamental; modelos como SBI (situação, comportamento, impacto).
8. **Conflitos técnicos:** separar pessoas de ideias, usar dados e protótipos, escalar com cuidado quando necessário.
9. **Escolher no que trabalhar:** o trabalho "glue" que ninguém vê, problemas que atravessam times, encontrar o que é importante e não só urgente.
10. **Cultura de engenharia em empresas alemãs:** decisões mais consensuais e documentadas, comunicação direta, hierarquias às vezes mais formais; adaptar o estilo de influência a isso.
11. **Assistentes de IA no trabalho de engenharia:** onde rendem mais, riscos (código plausível e errado, dados sensíveis, perda de aprendizado) e práticas combinadas para o time.
12. **Estimativa e execução de projetos:** estimar em faixas, atacar o risco primeiro, registro de riscos, status semanal e como comunicar atrasos com opções.
13. **Contratar e integrar pessoas:** entrevistar com critérios e exercícios realistas, cuidados legais, e planos de onboarding.

**Erros comuns**

- Continuar sendo o "herói" que resolve tudo sozinho, virando gargalo.
- Impor a solução técnica em vez de construir consenso.
- Trabalho de liderança invisível, sem registro ou reconhecimento.
- Evitar conflitos técnicos até eles virarem problemas de projeto.

**Exercícios**

- *Básico:* nos próximos 30 code reviews, marque cada comentário como "bloqueante" ou "sugestão" e explique o porquê em cada um.
- *Intermediário:* assuma a liderança técnica de uma feature do seu time: escreva o design, divida o trabalho, delegue partes desafiadoras para outros e acompanhe até a entrega.
- *Intermediário:* mentore um dev mais júnior por 3 meses, com encontros quinzenais, objetivos definidos juntos e acompanhamento do progresso.
- *Avançado:* identifique um problema técnico que afeta vários times (ex.: pipeline lento, falta de padrão de observabilidade, biblioteca duplicada), proponha a solução, consiga apoio e conduza até o fim.
- *Avançado:* organize uma tech talk interna ou uma sessão de estudo recorrente sobre um tópico deste plano.

**Perguntas de entrevista**

- Conte de uma vez em que você influenciou uma decisão técnica sem ter autoridade formal.
- Como você lida com um colega sênior que discorda fortemente do seu design?
- Como você ajudou alguém do time a crescer?
- Como você decide no que trabalhar quando há mais demandas do que tempo?

**Recursos:** *The Staff Engineer's Path* (Tanya Reilly), *Staff Engineer: Leadership Beyond the Management Track* (Will Larson; parte do conteúdo gratuita em staffeng.com), *The Manager's Path* (Camille Fournier, para entender o lado da gestão), palestra "Being Glue" de Tanya Reilly.

**Entregável:** no seu brag document, uma seção de liderança com cada iniciativa, o que você fez e o impacto no time.

## 26. Escrita técnica

O objetivo é escrever documentos que levam a decisões, que pessoas ocupadas entendem rápido e que continuam úteis meses depois. Em empresas grandes, influência técnica passa pela escrita.

**Conceitos, na ordem de estudo**

1. **Escrever para o leitor:** quem vai ler, o que já sabe, que decisão precisa tomar; documentos diferentes para devs, gestores e negócio.
2. **A conclusão primeiro:** começar pela recomendação ou pelo resumo (estilo BLUF ou pirâmide de Minto) e depois os detalhes.
3. **Clareza:** frases curtas, um assunto por parágrafo, voz ativa, números concretos em vez de adjetivos, cortar o que não ajuda a decisão.
4. **Design docs:** contexto e problema, objetivos e não objetivos, proposta, alternativas consideradas, riscos, plano de rollout, perguntas em aberto.
5. **RFCs:** quando usar, processo de comentários, prazo de decisão, como lidar com discordâncias por escrito.
6. **Postmortems sem culpados:** linha do tempo, impacto, causas contribuintes, o que funcionou, ações com responsáveis e prazos.
7. **Comunicação assíncrona:** mensagens de Slack e e-mails que podem ser respondidos sem reunião, status updates para a gestão.
8. **Escrever em inglês e em alemão:** muitas empresas em Berlim usam inglês para documentos técnicos; ter modelos prontos nos dois idiomas ajuda.
9. **Escrita pública:** blog técnico, palestras e meetups como forma de consolidar o aprendizado e ganhar visibilidade no mercado.
10. **Apresentações e reuniões técnicas:** estruturar uma apresentação, conduzir e participar de reuniões técnicas.
11. **Explicar para quem não é técnico, e falar em outro idioma:** adaptar a explicação ao público e à língua.

**Erros comuns**

- Documentos que contam a história em ordem cronológica e deixam a recomendação para o fim.
- Design doc sem alternativas: parece que a decisão já estava tomada.
- Excesso de detalhe técnico para um público de negócio.
- Postmortem que aponta culpados, fazendo as pessoas esconderem erros na próxima vez.

**Exercícios**

- *Básico:* reescreva um documento ou ticket longo e confuso do seu trabalho em metade do tamanho, com a conclusão no primeiro parágrafo.
- *Intermediário:* escreva um design doc completo para uma mudança real do seu time e conduza a revisão, registrando as objeções e como foram resolvidas.
- *Intermediário:* escreva um postmortem sem culpados de um incidente real (ou do game day do tópico 12) com ações concretas.
- *Avançado:* escreva uma proposta técnica para a gestão (ex.: investir 20% do tempo do time em dívida técnica por um trimestre), com custo, risco, benefício e métricas de sucesso, em no máximo uma página.
- *Avançado:* publique 3 artigos técnicos sobre o que aprendeu no projeto integrador (ex.: "Outbox na prática com Spring e Kafka", "Como provei que meu pagamento é idempotente").

**Perguntas de entrevista**

- Como você comunica uma decisão técnica para pessoas não técnicas?
- Conte de um documento seu que mudou a decisão de outras pessoas.
- Como você conduz uma RFC em que as opiniões estão divididas?
- Como deve ser um bom postmortem?

**Recursos:** *Docs for Developers* (Bhatti e outros), guia de escrita técnica gratuito do Google (Technical Writing One e Two), artigo "Design Docs at Google" (Malte Ubl), *On Writing Well* (William Zinsser), guias de postmortem do livro SRE do Google.

**Entregável:** uma pasta pessoal com modelos próprios de design doc, ADR, postmortem e status update, e os 3 artigos publicados.

## 27. Visão de negócio e produto

O objetivo é conectar decisões técnicas a resultados de negócio, para que suas propostas sejam aprovadas e o seu trabalho seja visto como estratégico.

**Conceitos, na ordem de estudo**

1. **Como a empresa ganha dinheiro:** modelo de negócio, principais clientes, fontes de receita, principais custos; onde o seu sistema entra nessa conta.
2. **Métricas de negócio e de produto:** receita, margem, custo de aquisição, retenção, conversão; no seu domínio, métricas como taxa de recuperação, tempo até o pagamento e custo por caso.
3. **Custo de engenharia:** custo de cloud por serviço e por transação, custo de pessoas, custo de oportunidade (o que deixamos de fazer).
4. **Priorização:** valor vs esforço, custo do atraso, RICE; como entrar na conversa de roadmap com o product manager.
5. **Dívida técnica como risco de negócio:** traduzir "código ruim" em incidentes, lentidão de entrega, risco regulatório e custo.
6. **Build vs buy:** quando construir, quando comprar ou usar open source; custo total de propriedade.
7. **Discovery e experimentação:** MVP, testes A/B, feature flags para medir impacto, decisões baseadas em dados.
8. **FinOps básico:** visibilidade de custos por time, tags, otimizações típicas (rightsizing, reservas, desligar o que não é usado).
9. **Contexto regulatório:** como regras (GDPR, regras do setor financeiro e de cobrança) viram requisitos técnicos e prioridades.

**Erros comuns**

- Propor refatorações com argumentos só técnicos ("o código está feio").
- Não saber qual métrica de negócio o seu time deveria melhorar.
- Construir internamente algo que existe pronto e barato.
- Ignorar custo de cloud até a conta assustar a diretoria.

**Exercícios**

- *Básico:* converse com o product manager do seu time e descubra as 3 métricas de negócio mais importantes; anote como cada funcionalidade recente afetou alguma delas.
- *Intermediário:* calcule o custo mensal de infraestrutura de um serviço seu (ou estime com o AWS Pricing Calculator) e o custo por transação; proponha uma otimização com a economia estimada.
- *Intermediário:* pegue um item de dívida técnica do seu time e escreva uma proposta de uma página em linguagem de negócio: problema, custo atual (horas perdidas, incidentes), custo da solução, benefício esperado.
- *Avançado:* faça uma análise build vs buy para uma necessidade real (ex.: feature flags, envio de notificações, busca), comparando custo total em 3 anos.
- *Avançado:* participe ativamente de um ciclo de planejamento trimestral do seu time, trazendo propostas técnicas ligadas a métricas.

**Perguntas de entrevista**

- Conte de uma decisão técnica que você tomou por motivos de negócio.
- Como você convenceria a gestão a investir um trimestre em dívida técnica?
- Como você decide entre construir ou comprar uma solução?
- Qual foi o impacto de negócio do seu último projeto?

**Recursos:** *Inspired* (Marty Cagan), *The Lean Startup* (Eric Ries), newsletter The Pragmatic Engineer (Gergely Orosz), relatórios anuais e apresentações para investidores da sua própria empresa ou do grupo controlador, se forem públicos.

**Entregável:** no brag document, cada entrega associada à métrica de negócio que ela moveu, e as propostas escritas neste tópico.

## 28. Como conseguir a promoção (ou o novo cargo)

O objetivo é transformar o que você aprendeu em cargo e salário, seja na empresa atual ou numa nova, com evidências concretas e boa preparação.

**Conceitos, na ordem de estudo**

1. **A matriz de carreira:** a maioria das empresas tem uma descrição por nível; consiga a sua e compare o que você já faz com o que o próximo nível exige.
2. **Promoção é reconhecimento, não prêmio:** em geral você precisa já estar atuando no nível seguinte por alguns meses antes da promoção.
3. **Brag document:** registro semanal de entregas, impacto, decisões, mentoria e feedbacks recebidos; base para avaliações e entrevistas.
4. **Conversas com o gestor:** deixar o objetivo explícito, pedir feedback específico sobre o que falta, combinar oportunidades de crescimento, revisar a cada trimestre.
5. **Visibilidade:** trabalho bem feito e invisível não promove; demos, documentos, apresentações, ajudar outros times.
6. **Processo seletivo para sênior e staff:** etapas típicas em Berlim (triagem, coding (tópico 29), system design, comportamental, conversa com o gestor), o peso do system design.
7. **Entrevista comportamental:** método STAR (situação, tarefa, ação, resultado), histórias com números e com o seu papel claro.
8. **Mercado e salários em Berlim:** faixas por nível, diferença entre startups, scale-ups e empresas tradicionais, benefícios (formação, home office, previdência da empresa).
9. **Negociação:** nunca aceitar a primeira oferta sem conversar, ancorar com dados de mercado, negociar o pacote todo, usar ofertas concorrentes com honestidade.
10. **Promoção interna vs mudar de empresa:** quando cada caminho rende mais; trocar de empresa costuma trazer aumentos maiores, mas promoção interna constrói histórico.

**Erros comuns**

- Esperar ser notado em vez de deixar o objetivo claro.
- Chegar na avaliação sem evidências escritas do impacto.
- Histórias de entrevista vagas ("nós fizemos...") sem o seu papel e sem resultados.
- Aceitar a primeira oferta ou revelar o salário atual cedo demais.

**Exercícios**

- *Básico:* crie hoje o brag document e adicione toda sexta-feira 3 linhas: o que fez, impacto, evidência (link, métrica, feedback).
- *Básico:* peça a matriz de carreira e marque, para cada critério do próximo nível, uma evidência que você já tem ou a lacuna.
- *Intermediário:* tenha a conversa com o gestor: "Meu objetivo é chegar a sênior (ou staff). O que falta, na sua visão?" Saia com 2 ou 3 ações concretas e combine uma revisão em 3 meses.
- *Intermediário:* escreva 8 histórias STAR (conflito, falha, liderança, decisão difícil, incidente, mentoria, influência, entrega sob pressão), cada uma com números, e treine em voz alta.
- *Avançado:* faça pelo menos 1 processo seletivo por ano em outras empresas, mesmo sem intenção de sair, para medir seu valor de mercado e treinar entrevistas.
- *Avançado:* pesquise faixas salariais para o seu próximo nível em Berlim (levels.fyi, Glassdoor, Kununu, relatórios de salário de recrutadores) e prepare o seu número-alvo e o mínimo aceitável.

**Perguntas de entrevista**

- Por que você se considera pronto para o nível sênior (ou staff)?
- Conte do projeto de maior impacto da sua carreira.
- Conte de uma falha sua e o que mudou depois dela.
- Qual a sua expectativa salarial?

**Recursos:** artigo "Get your work recognized: write a brag document" (Julia Evans), *The Staff Engineer's Path* (capítulos sobre carreira), *Never Split the Difference* (Chris Voss) para negociação, levels.fyi para salários, newsletter The Pragmatic Engineer sobre o mercado europeu.

**Entregável:** o brag document atualizado, a matriz de carreira com suas evidências, as 8 histórias STAR e seus números de mercado.

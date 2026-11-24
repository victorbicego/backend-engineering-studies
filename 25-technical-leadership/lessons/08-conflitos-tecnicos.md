# 25.8 Conflitos técnicos

Discordâncias técnicas são saudáveis: são assim que os times encontram soluções melhores. O problema são conflitos que viram pessoais, que se arrastam, ou que são evitados até explodirem. Para lidar bem:

- **Separe pessoas de ideias:** "essa abordagem tem um risco de consistência quando o consumidor reinicia", nunca "a sua ideia é ruim".
- **Encontre onde está realmente a discordância.** Muitas vezes as pessoas concordam nos fatos e discordam nas **prioridades** (uma valoriza simplicidade, a outra escalabilidade), ou têm **informações diferentes**. Explicitar isso muda a conversa: "parece que concordamos que a opção A é mais simples e a B escala melhor; a questão é se o volume previsto justifica a B. Que dado nos ajudaria a decidir?".
- **Use dados, protótipos ou um experimento pequeno** para decidir questões que são empíricas.
- **Concorde em discordar com um critério de revisão:** "vamos com A, e se o volume passar de X, migramos para B".
- **Escale de forma conjunta e transparente**, quando necessário: "não estamos chegando a um acordo; vamos levar as duas opções ao arquiteto, cada um apresenta a sua, e aceitamos a decisão". Escalar escondido destrói a confiança.

```text
Frases que ajudam numa discussão difícil:
- "Me ajuda a entender o que te preocupa na opção A?"
- "Em que condições você acha que a minha proposta falharia?"
- "O que te convenceria a mudar de ideia? E a mim?"
- "Parece que discordamos sobre a prioridade, não sobre os fatos. Quem deveria decidir a prioridade?"
```

**O pré-requisito: segurança psicológica.** Amy Edmondson definiu *segurança psicológica* como a crença compartilhada de que o time é um lugar seguro para assumir riscos interpessoais: discordar, admitir um erro, fazer uma pergunta "boba". Sem ela, os conflitos não desaparecem; eles se escondem, e reaparecem como decisões ruins que ninguém contestou. O comportamento de quem lidera define o tom: agradecer quem discorda, admitir os próprios erros em público, e nunca punir quem trouxe uma má notícia.

**Cuidado com o bikeshedding.** A lei da trivialidade, de Parkinson: o grupo gasta 40 minutos discutindo a cor do bicicletário (o nome de um campo, o formato do log) e 5 minutos aprovando o reator nuclear (a arquitetura de pagamentos), porque todos se sentem capazes de opinar sobre o trivial. Quem conduz a discussão precisa notar isso e cortar: "isso é reversível e de baixo impacto; decide quem está implementando".

**Conflitos entre times.** Os mais difíceis não são sobre técnica, mas sobre **prioridades concorrentes**: o seu time precisa de uma mudança na API de pagamentos, e o time de pagamentos tem outras prioridades no trimestre. Ninguém está errado; os objetivos de cada um vêm de cima. Primeiro, procure um acordo direto (a mudança cabe se você fizer o pull request e eles revisarem?). Se não houver, escale **juntos**, pela hierarquia (os gestores, e depois o diretor que responde pelos dois times), levando as duas prioridades e o custo de cada escolha. Quem tem a visão das duas prioridades é quem deve decidir.

**E quando a discordância é com o seu gestor ou com alguém muito mais sênior?** As mesmas técnicas valem, com um cuidado a mais: discorde em particular primeiro, com dados, e pergunte o que você pode não estar vendo (muitas vezes há contexto de negócio que não chegou ao time). Se a decisão for mantida, apoie-a. Se for algo que você considera um risco sério (segurança, dados, regulação), registre por escrito, de forma objetiva; isso protege a empresa e você.

**Exercício:** relembre a última discordância técnica forte que você viveu. Escreva qual era realmente o ponto de discordância (fatos, prioridades ou informações), como ela foi resolvida, e o que você faria diferente com as técnicas acima.

- [ ] Sei identificar em que critério está a discordância
- [ ] Sei usar dados e experimentos para decidir questões empíricas
- [ ] Sei escalar uma discordância de forma construtiva
- [ ] Sei discordar de pessoas mais seniores de forma construtiva
- [ ] Sei por que a segurança psicológica é pré-requisito e como evitar o bikeshedding
- [ ] Sei conduzir um conflito de prioridades entre times até a pessoa certa

---

[← 25.7 Feedback](07-feedback.md) · [← Índice](README.md) · [25.9 Escolher no que trabalhar →](09-escolher-no-que-trabalhar.md)

# 25.13 Contratar e integrar pessoas

Tech leads e seniores participam muito da contratação: entrevistam candidatos, desenham os exercícios técnicos, dão a recomendação final e cuidam de quem chega. Poucas decisões afetam tanto um time quanto quem entra nele.

**Como entrevistador:**

- **Critérios definidos antes**, ligados ao que a vaga realmente exige, e iguais para todos os candidatos. Sem eles, a avaliação vira "gostei" ou "não gostei", que é onde entram os vieses.
- **Perguntas e exercícios realistas:** próximos do trabalho do dia a dia (um problema de design do seu domínio, um code review de um trecho com problemas, um bug para investigar), em vez de quebra-cabeças que só testam memorização.
- **Explore a profundidade:** pergunte "por quê?", "e se o volume fosse 100 vezes maior?", "o que você faria diferente?". É aí que aparece a diferença entre quem decorou e quem entende.
- **Avalie e registre logo depois**, por escrito, com evidências ("identificou sozinho a condição de corrida no código"), antes de conversar com os outros entrevistadores, para não ser influenciado.
- **Lembre-se de que você também está sendo avaliado:** o candidato decide se quer trabalhar com você. Seja pontual, respeitoso, deixe espaço para perguntas e explique bem o time e o trabalho.
- **Na Alemanha,** a legislação antidiscriminação (AGG) torna fundamental perguntar só o que é relevante para a vaga: nada sobre idade, família, planos de ter filhos, religião, origem ou saúde.

```text
Critérios para uma vaga sênior backend (exemplo de ficha de avaliação)
  Design de sistemas:       decompõe o problema, discute trade-offs, considera falhas         (1 a 4)
  Código:                   correto, legível, testado, trata casos de borda                    (1 a 4)
  Profundidade técnica:     explica o porquê de escolhas (transações, concorrência, dados)    (1 a 4)
  Comunicação:              explica com clareza, faz perguntas, aceita sugestões               (1 a 4)
  Colaboração e liderança:  exemplos concretos de mentoria, conflitos, influência (STAR)       (1 a 4)
  Evidências: ...           Recomendação: contratar / não contratar, com o motivo principal

  Âncoras (exemplo para "Design de sistemas"):
    1 = não decompõe o problema; propõe uma solução sem discutir alternativas
    2 = decompõe com ajuda; menciona trade-offs quando perguntado
    3 = decompõe sozinho, compara alternativas e trata as falhas principais
    4 = como 3, e antecipa problemas de operação, evolução e custo sem ser perguntado
```

O **STAR** (situação, tarefa, ação, resultado) é o formato das respostas comportamentais, explicado na aula 28.7: peça um exemplo concreto e explore cada parte ("e o que *você* fez?", "qual foi o resultado medido?"). As **âncoras** são o que transforma a ficha numa **entrevista estruturada**: cada nota tem uma descrição observável, e dois entrevistadores que viram a mesma resposta chegam à mesma nota. Sem elas, "3" significa coisas diferentes para cada pessoa.

**Exercício para casa ou ao vivo?** O exercício para casa (*take-home*) mostra o código num ambiente mais próximo do real, mas custa horas do candidato, sem garantia, e favorece quem tem tempo livre (quem tem filhos pequenos ou outro emprego sai em desvantagem). Se usar, limite o tempo esperado (duas ou três horas), avise como será avaliado e discuta a solução numa conversa depois. O exercício ao vivo é mais curto e mostra o raciocínio, mas cria pressão artificial. Uma combinação comum é um exercício ao vivo pequeno, com pareamento, num problema do domínio.

**O debrief.** Depois das avaliações escritas e independentes, a reunião de decisão começa pelas evidências, não pelas recomendações ("o que vimos sobre design de sistemas?"), e a pessoa mais sênior fala por último. Quando há empate ou dúvida, a regra mais usada é "na dúvida, não contrate": o custo de uma contratação errada é bem maior que o de uma vaga aberta por mais algumas semanas.

**Na Alemanha, além do AGG:**

- **Proteção de dados:** os dados dos candidatos têm base legal só para o processo seletivo. Depois da decisão, costumam ser guardados por cerca de seis meses (o prazo para uma reclamação por discriminação com base no AGG) e então apagados, a não ser que o candidato autorize mantê-los para vagas futuras.
- **Betriebsrat:** em empresas com mais de 20 funcionários e um Betriebsrat, ele precisa concordar com cada contratação (BetrVG §99) e participa das regras de seleção (aula 25.10).
- **Transparência salarial:** a Diretiva da UE sobre transparência salarial (2023/970) exige informar a faixa salarial antes da entrevista e proíbe perguntar o salário atual ou os anteriores do candidato. Os países tinham até junho de 2026 para incorporá-la à lei nacional; confira com o RH o estado da lei alemã e o que a empresa já aplica.

**Por que avaliar antes de conversar com os outros entrevistadores?** Porque a primeira opinião expressa numa reunião ancora as outras, especialmente se vier da pessoa mais sênior. Avaliações escritas e independentes primeiro, e a discussão depois, fazem com que cada evidência seja considerada. Se as avaliações divergirem muito, é sinal de que os critérios não estão claros, ou de que cada entrevistador viu uma parte diferente do candidato: discuta as evidências, não as impressões.

**Integrando quem chega (onboarding):** o objetivo é a pessoa fazer o primeiro deploy em produção na primeira semana e se tornar produtiva e confiante o mais rápido possível.

- **Antes do primeiro dia:** acessos, máquina, contas e um plano escrito para as primeiras semanas.
- **Um padrinho** (buddy) no time, disponível para dúvidas, que não seja o gestor.
- **Documentação de entrada:** o README de cada serviço, os ADRs, os diagramas C4, o glossário do domínio (tópicos 21 e 24) e os runbooks. Peça à pessoa nova para corrigir o que estiver desatualizado: ela é quem melhor enxerga as lacunas.
- **Tarefas graduais:** uma correção pequena na primeira semana, uma funcionalidade pequena com pareamento, depois algo mais autônomo, e participação no plantão só depois de acompanhar alguns turnos.
- **Conversas regulares** nas primeiras semanas para ajustar o plano e ouvir o que está difícil.

**Exercício:** monte, para o seu time, a ficha de avaliação de uma vaga sênior e um exercício técnico realista do domínio de cobrança (com o que se espera de uma resposta boa e de uma excelente). Depois escreva o plano de onboarding das primeiras quatro semanas para uma pessoa nova no time, e peça a alguém que entrou recentemente para revisá-lo.

- [ ] Entrevisto com critérios definidos, exercícios realistas e registro com evidências
- [ ] Conheço os cuidados legais e de vieses em entrevistas
- [ ] Sei planejar o onboarding de uma pessoa nova
- [ ] Registro a avaliação de forma independente antes da discussão em grupo
- [ ] Sei montar uma ficha com âncoras e conduzir um debrief sem ancoragem
- [ ] Sei os prós e contras de exercícios para casa e ao vivo

---

[← 25.12 Estimativa e execução de projetos](12-estimativa-e-execucao-de-projetos.md) · [← Índice](README.md)

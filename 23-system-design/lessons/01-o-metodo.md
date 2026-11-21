# 23.1 O método

Use sempre a mesma estrutura. Ela evita que você se perca, garante que nada importante fique de fora, e deixa o entrevistador (ou os colegas, numa revisão de design) acompanharem o seu raciocínio.

| Etapa | Tempo numa entrevista de 45 min | O que produzir |
| --- | --- | --- |
| 1. Requisitos | cerca de 5 min | Funcionais (3 a 5 casos principais) e não funcionais (escala, latência, disponibilidade, consistência, segurança); o que fica fora do escopo |
| 2. Estimativas | cerca de 5 min | Usuários, requisições por segundo (média e pico), armazenamento, banda |
| 3. API e dados | cerca de 5 min | Os endpoints principais; as entidades e as suas chaves |
| 4. Alto nível | cerca de 10 min | Um desenho simples que atende aos requisitos de ponta a ponta |
| 5. Aprofundamento | cerca de 15 min | Os 1 ou 2 componentes mais difíceis ou críticos |
| 6. Gargalos e evolução | cerca de 5 min | Pontos únicos de falha, o que muda com 10 ou 100 vezes mais carga, monitoramento |

Na etapa de **requisitos**, pergunte em vez de presumir. Perguntas que quase sempre importam:

- Quem são os usuários e quantos? Como o uso se distribui no tempo (picos)?
- Quais são as operações mais frequentes? Leitura ou escrita domina?
- Qual latência é aceitável para cada operação?
- Qual a consequência de um dado desatualizado? E de um dado perdido? (define consistência e durabilidade)
- Precisa funcionar em várias regiões? Há requisitos de privacidade ou regulatórios?

Diga explicitamente o que **fica fora** do escopo ("vou deixar de fora a parte de autenticação e de cobrança por cartão"); isso mostra maturidade e protege o tempo.

**Por que gastar tempo nos requisitos, se o desenho é o que interessa?** Porque o desenho só pode ser avaliado em relação a eles. "Um sistema de lembretes" para 1.000 devedores e para 5 milhões são problemas completamente diferentes. Um desenho sofisticado para o problema errado mostra que você não escuta; um desenho simples que atende aos requisitos levantados mostra julgamento. Os requisitos também dão os argumentos para cada escolha depois ("como atrasos de minutos são aceitáveis, posso usar uma fila").

**E se o entrevistador não responder?** Assuma valores razoáveis, diga-os em voz alta e escreva-os no quadro ("vou assumir 5 milhões de devedores e picos de 10 vezes no início do mês"). Assim, o seu raciocínio continua verificável, e o entrevistador pode corrigir se quiser.

**Exercício:** pegue a lista de exercícios do tópico (aula 23.7 e as listadas no plano) e, para três deles, escreva só a etapa 1: as perguntas que você faria e as respostas que assumiria.

- [ ] Sei as seis etapas e o tempo de cada uma
- [ ] Sei as perguntas de requisitos que quase sempre importam
- [ ] Sempre começo pelos requisitos e defino o que fica fora
- [ ] Quando não há resposta, assumo valores razoáveis e os escrevo explicitamente

---

[← Índice](README.md) · [23.2 Estimativas de guardanapo →](02-estimativas-de-guardanapo.md)

# 20.1 O que é arquitetura

Uma definição útil: arquitetura são as decisões **difíceis de mudar depois**. Como o sistema é dividido em partes; como essas partes se comunicam; onde ficam os dados e quem é dono de cada um; quais tecnologias formam a base; como o sistema é implantado e operado. Escolher entre duas bibliotecas de JSON não é arquitetura; escolher entre comunicação síncrona e por eventos entre dez serviços é.

**Por que "difíceis de mudar" é um bom critério?** Porque concentra a atenção onde ela vale mais. Uma decisão fácil de reverter pode ser tomada rápido e corrigida depois; uma decisão difícil de reverter (a divisão dos dados entre serviços, o banco principal, o estilo de comunicação) merece análise, protótipos e registro (tópico 24). Uma das tarefas do arquiteto, aliás, é transformar decisões difíceis de mudar em decisões fáceis, por exemplo isolando uma tecnologia atrás de uma porta (aula 20.4).

Essas decisões são guiadas pelos **atributos de qualidade** (também chamados de características arquiteturais ou requisitos não funcionais):

| Atributo | Pergunta |
| --- | --- |
| Escalabilidade | Aguenta 10 vezes mais carga? |
| Disponibilidade | Quanto tempo pode ficar fora? |
| Desempenho | Qual latência e throughput são necessários? |
| Segurança e privacidade | Quais dados e quais ameaças? |
| Manutenibilidade | Quão fácil é mudar? |
| Testabilidade | Dá para verificar que funciona? |
| Implantabilidade | Com que frequência e segurança fazemos deploy? |
| Auditabilidade | Conseguimos provar o que aconteceu, para quem e quando? |
| Custo | Quanto custa construir e operar? |

O trabalho do arquiteto começa por descobrir quais atributos importam **para este negócio**, de preferência expressos como **cenários mensuráveis**, e não como adjetivos:

```text
Vago:        "O sistema deve ser escalável e rápido."
Mensurável:  "No primeiro dia útil do mês, com 3 vezes o volume normal de devedores,
              a régua de lembretes termina em até 2 horas, e o portal mantém p99
              abaixo de 800 ms."
```

Cenários mensuráveis podem ser testados, discutidos com o negócio e usados para comparar opções de arquitetura.

**De onde vêm os atributos?** Dos requisitos de negócio, quase nunca ditos de forma explícita. "Os credores recebem um relatório no dia 1" implica uma janela de processamento (desempenho); "somos auditados pelo regulador" implica auditabilidade; "o portal é usado por devedores em situação delicada" implica disponibilidade e cuidado com a privacidade. Parte do trabalho é fazer as perguntas que transformam essas frases em requisitos.

**Exercício:** para um sistema do seu trabalho, escolha os cinco atributos de qualidade mais importantes, em ordem, e escreva um cenário mensurável para cada um. Valide a lista com o product manager ou com alguém de negócio.

- [ ] Sei o que diferencia uma decisão de arquitetura
- [ ] Sei escrever atributos de qualidade como cenários mensuráveis
- [ ] Sei extrair atributos de qualidade de requisitos de negócio implícitos

---

[← Índice](README.md) · [20.2 Trade-offs →](02-trade-offs.md)

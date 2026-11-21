# 22.8 Decomposição de monólitos

Quando o objetivo é extrair serviços de um monólito:

1. **Identifique as fronteiras com DDD** (tópico 21): Event Storming, bounded contexts, context map.
2. **Modularize primeiro, dentro do monólito:** crie módulos com fronteiras claras (tópico 20), elimine os acessos cruzados às classes internas e às **tabelas** uns dos outros, e faça a comunicação entre módulos por interfaces e eventos. Isso já traz boa parte dos benefícios, e pode ser feito aos poucos, com tudo funcionando.
3. **Escolha o primeiro módulo a extrair:** um com poucas dependências, valor claro e um motivo concreto para ser separado (escala diferente, outro time, ciclo de deploy diferente).
4. **Extraia o código e os dados juntos.**

O ponto 4 é onde muitas extrações falham. Um serviço novo que continua lendo e gravando as tabelas do monólito **não é independente**: qualquer mudança no schema quebra os dois, os deploys continuam acoplados, e a escala do banco continua compartilhada. É um monólito distribuído (tópico 20). Os dados precisam migrar para o banco do novo serviço (aula 22.6), e o monólito passa a acessá-los pela API ou pelos eventos do serviço.

**E as consultas do monólito que faziam join com as tabelas de pagamentos?** Elas são o trabalho mais trabalhoso da extração, e por isso o passo 1 (modularizar e eliminar acessos cruzados às tabelas) vem antes. Cada join precisa virar uma chamada à API do módulo, um evento que alimenta uma cópia local dos dados necessários (aula 13.6), ou ser movido para o lado que é dono dos dados. Descobrir esses acessos cedo, com uma regra de arquitetura (aula 5.8), evita surpresas no meio da extração.

```text
Passo a passo de uma extração de "pagamentos":
1. Módulo pagamentos isolado no monólito (sem acesso cruzado a classes e tabelas)  ✓
2. Serviço de pagamentos criado; o monólito chama o módulo por uma interface
3. Implementação da interface trocada por um cliente HTTP do serviço (branch by abstraction + flag)
4. Dados de pagamentos sincronizados para o banco do serviço; reconciliação
5. Escritas passam para o serviço; sincronização reversa para o monólito
6. Tabelas de pagamentos removidas do monólito
```

**Exercício:** escolha um módulo do projeto integrador (ou do seu trabalho) e escreva o plano de extração completo no formato acima, incluindo a migração de dados, os pontos de reversão e as métricas que mostram que cada passo deu certo.

- [ ] Sei por que extrair os dados junto com o código
- [ ] Sei modularizar antes de extrair
- [ ] Sei planejar uma extração em passos reversíveis
- [ ] Sei tratar joins entre tabelas de módulos antes de extrair um serviço

---

[← 22.7 Execução paralela](07-execucao-paralela.md) · [← Índice](README.md) · [22.9 Dívida técnica →](09-divida-tecnica.md)

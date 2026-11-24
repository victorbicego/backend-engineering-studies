# 10.7 Tempo e ordem

Relógios de máquinas diferentes nunca estão perfeitamente sincronizados. O NTP corrige diferenças com erro de milissegundos (às vezes mais), e uma correção pode até fazer o relógio **voltar** no tempo. Por isso, usar timestamps de máquinas diferentes para decidir "qual escrita veio por último" (a estratégia last-write-wins) pode descartar silenciosamente a escrita que de fato foi a mais recente.

```text
Servidor A (relógio 3 ms adiantado): grava status = QUEBRADO às 10:00:00.005
Servidor B (relógio correto):        grava status = CUMPRIDO às 10:00:00.003  (aconteceu depois!)
Last-write-wins pelo timestamp: fica QUEBRADO, e a escrita mais recente é perdida.
```

O pior é que nada indica o erro: não há exceção nem log, só um dado errado. E, entre máquinas, o problema não é só a precisão: uma VM pausada, um relógio mal configurado ou um container com o horário errado podem estar segundos ou minutos fora.

**Onde isso aparece sem você perceber?** Em ordenar eventos de serviços diferentes pelo `ocorridoEm`; em caches que comparam timestamps para decidir se um valor é mais novo; em bancos com last-write-wins (o Cassandra usa timestamps por padrão para resolver conflitos); em "o token expirou?" entre servidores com relógios diferentes (por isso validações de tempo usam uma tolerância, o *clock skew*).

## Relógios lógicos

Alternativas para ordenar eventos sem depender de relógios físicos:

- **Relógios de Lamport:** cada nó mantém um contador, incrementado a cada evento e atualizado ao receber mensagens. Garante uma ordem consistente com a causalidade (se A causou B, A vem antes de B).
- **Vector clocks:** cada nó mantém um contador por nó. Permitem detectar quando duas escritas foram **concorrentes** (nenhuma causou a outra), para que o conflito seja resolvido explicitamente.
- **Hybrid Logical Clocks:** combinam tempo físico e lógico; usados em bancos distribuídos como o CockroachDB.

## Relógios com erro limitado: TrueTime

E se tivermos relógios muito bons? O Spanner, do Google, usa o **TrueTime**: relógios atômicos e GPS nos data centers, e uma API que não devolve "agora é 10:00:00.005", e sim um **intervalo** `[mais cedo, mais tarde]` que garante conter o tempo real. Antes de confirmar uma transação, o Spanner espera a incerteza passar (*commit wait*, alguns milissegundos), para ter certeza de que nenhuma transação posterior terá um timestamp menor. É assim que ele consegue ordem global por timestamps, com consistência externa. A lição: relógios físicos só servem para ordenar quando o **erro é conhecido e limitado**, e o sistema paga o preço de esperar esse erro.

**Cuidado com IDs ordenáveis por tempo** (UUIDv7, ULID, Snowflake): eles começam com um timestamp, então ordenam *aproximadamente* por criação, mas usam o relógio de cada máquina. Dois IDs gerados por máquinas diferentes podem sair fora da ordem real, e a ordem do ID **não** é ordem causal. Servem muito bem como chave primária (boa localidade no índice), mal como "quem veio primeiro".

A limitação do Lamport: se A vem antes de B na ordem dele, isso **não** significa que A causou B; eles podem ser independentes. Ele dá uma ordem total consistente, mas não detecta concorrência. Os vector clocks detectam: comparando os vetores, dá para saber se uma escrita "viu" a outra ou se as duas aconteceram sem conhecimento uma da outra, caso em que alguém precisa decidir o resultado (a aplicação, o usuário, ou uma regra de negócio).

**Concorrência no sentido distribuído** não é "ao mesmo tempo no relógio": é "nenhuma das duas sabia da outra". Dois operadores que editam o mesmo acordo com uma hora de diferença, partindo da mesma versão, fizeram edições concorrentes. É exatamente o que o ETag detecta (aula 8.4).

## Na prática de aplicação

O caminho mais simples é usar versões ou números de sequência gerados por **uma única fonte**: a coluna `@Version` no banco, o offset numa partição do Kafka, um contador por agregado. E, para medir duração dentro de uma máquina, use sempre o relógio monotônico (`System.nanoTime()`; `Instant` só para datas), nunca `System.currentTimeMillis()`, que pode pular. O `nanoTime()` não tem relação com a data: ele só serve para subtrair um valor de outro na mesma JVM, e nunca anda para trás, enquanto um `currentTimeMillis()` usado para medir uma operação pode dar duração negativa se o NTP ajustar o relógio no meio.

Uma única fonte não tem dois relógios para discordar: a versão do agregado é incrementada pelo banco, numa transação, e é sempre consistente. É por isso que os eventos da aula 9.8 carregam a versão do agregado, e não só o `ocorridoEm`, e por isso o consumidor da aula 9.6 ordena por versão.

Timestamps continuam úteis para **exibir** e para **auditar** ("quando aconteceu, aproximadamente"), só não para **decidir a ordem** entre máquinas. Guarde-os sempre em UTC (aula 7.6), e mantenha todos os servidores sincronizados por NTP, monitorando a diferença. Um detalhe a mais: o *leap second* (segundo bissexto) pode repetir ou pular um segundo; provedores de nuvem costumam diluí-lo ao longo de horas (*smearing*), e misturar servidores com e sem smearing cria diferenças de até meio segundo.

**Exercício:** simule dois serviços com relógios defasados gravando o status de um acordo com last-write-wins por timestamp e mostre a escrita perdida. Corrija usando uma versão incremental controlada pelo banco.

- [ ] Sei por que timestamps não ordenam eventos entre máquinas
- [ ] Sei o que são relógios de Lamport e vector clocks
- [ ] Sei usar versões de uma única fonte para ordenar
- [ ] Sei o que significa "concorrente" num sistema distribuído
- [ ] Sei por que o TrueTime precisa do commit wait e por que IDs ordenáveis por tempo não dão ordem causal
- [ ] Uso o relógio monotônico para medir durações

---

[← 10.6 Quorum](06-quorum.md) · [← Índice](README.md) · [10.8 Consenso e Raft →](08-consenso-e-raft.md)

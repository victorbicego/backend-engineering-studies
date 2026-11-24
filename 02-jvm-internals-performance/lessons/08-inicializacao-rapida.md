# 2.8 Inicialização rápida

Um serviço Spring Boot típico leva de 5 a 20 segundos para subir e mais um tempo para aquecer (aula 2.3). Na maior parte do tempo isso não importa. Importa em três situações: **autoscaling** (um pod que demora para ficar pronto não ajuda a atender o pico que motivou a escala), **serverless** (cada cold start é sentido pelo usuário) e **deploys frequentes** com muitas instâncias.

## Para onde vai o tempo de inicialização

1. **Carregar e verificar classes:** um serviço Spring carrega dezenas de milhares de classes.
2. **Inicializar o Spring:** escanear componentes, avaliar condições de auto-configuration, criar beans e proxies (tópico 6).
3. **Conectar a dependências:** pool de conexões do banco, Flyway verificando migrações, clientes de Kafka.
4. **Aquecer:** o JIT ainda está compilando, e as primeiras requisições são lentas.

Cada técnica abaixo ataca uma parte dessa lista. Antes delas, aprenda a medir.

## Medindo o startup

Não adivinhe onde o tempo vai:

- **Passos do Spring:** configure um `BufferingApplicationStartup` (`new SpringApplication(App.class)` com `setApplicationStartup(new BufferingApplicationStartup(2048))`) e exponha o endpoint do Actuator `startup` (`management.endpoints.web.exposure.include=startup`). Ele lista cada etapa (criação de beans, auto-configurations, contexto) com a duração. Como todo endpoint do Actuator, proteja-o (aula 2.5).
- **Classes carregadas:** `-Xlog:class+load:file=classes.log` grava cada classe carregada; contar as linhas (`wc -l`) dá o número de classes, e a ordem mostra o que a subida carrega.
- **O que não é JVM:** compare os tempos de Flyway, do pool de conexões e das primeiras consultas nos logs de inicialização.

Há também alternativas baratas, que valem testar antes de AOT, CRaC ou native image: remover dependências e auto-configurations que o serviço não usa (`spring.autoconfigure.exclude`), rodar migrações num passo separado do deploy, e a inicialização preguiçosa de beans (`spring.main.lazy-initialization=true`). Esta última encurta a subida, mas adia o custo para a primeira requisição e faz erros de configuração aparecerem só em runtime, então teste bem antes de usar em produção.

## As opções

| Opção | Como funciona | Ganho | Custo |
| --- | --- | --- | --- |
| AppCDS e cache de AOT da JVM | Guarda classes já carregadas e ligadas e, no Java 25, perfis de execução de um "treino" | Moderado: uma faixa típica é algo como 20% a 50% na subida (indicativa; varia com o serviço, meça o seu), e aquecimento mais curto | Um passo extra no build; sem mudar o código |
| CRaC | Salva um snapshot do processo já iniciado e aquecido, e restaura dele | Subida em dezenas de milissegundos, já aquecido | Conexões, segredos e aleatoriedade capturados no snapshot precisam ser tratados; depende de JDK e ambiente com suporte |
| GraalVM native image | Compila a aplicação inteira para um binário nativo antes da execução | Subida em milissegundos e menos memória | Build lento e pesado; reflexão e proxies precisam de configuração; throughput de pico pode ser menor que o do JIT |

### CDS e cache de AOT

O **Class Data Sharing** guarda num arquivo as classes já processadas, para que a próxima execução não precise ler e verificar tudo de novo. O **cache de AOT** (Projeto Leyden, a partir do Java 24 na JVM; o Spring Boot só o suporta no Java 25 ou superior, e antes disso você usa CDS) vai além: guarda também classes ligadas e, no Java 25, perfis de métodos coletados num "treino", para o JIT começar a otimizar mais cedo. Não muda o comportamento da aplicação: se o arquivo não corresponder à versão em execução, a JVM simplesmente o ignora.

```bash
# Spring Boot 3.3+: extrair o jar e gerar um arquivo CDS num "treino" rápido
java -Djarmode=tools -jar app.jar extract --destination app
java -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh -jar app/app.jar
java -XX:SharedArchiveFile=app.jsa -jar app/app.jar   # subida mais rápida

# Java 25: cache de AOT num passo só (o treino roda e grava o cache ao terminar)
java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app/app.jar
java -XX:AOTCache=app.aot -jar app/app.jar
```

O arquivo deve ser gerado no build da imagem, com a **mesma versão do JDK e o mesmo classpath** de produção. Quanto mais o "treino" se parecer com o uso real, maior o ganho no aquecimento.

**Restrições no Java 25:**

- **O coletor importa.** O cache de AOT do Java 25 não é compatível com o ZGC (segundo o JEP 516, só no Java 26 o cache passa a funcionar com qualquer coletor, inclusive o ZGC). Se a aula 2.2 o levou a usar ZGC numa API sensível a latência, você perde o ganho de classes carregadas e ligadas no Java 25. Gere o cache com o mesmo coletor com que vai rodar, ou ao menos dentro da família compatível (Serial, Parallel e G1); lembre que, em container pequeno, a JVM pode escolher o Serial sozinha (aula 2.4), então fixe o coletor explicitamente no treino e na produção.
- **Mesmo ambiente.** O cache vale para a mesma versão do JDK, o mesmo classpath e a mesma arquitetura de CPU; se algo diverge, a JVM o ignora e sobe normalmente (sem ganho).
- **Memória no fluxo de um passo.** O `-XX:AOTCacheOutput` cria o cache numa segunda JVM com um heap do mesmo tamanho (JEP 514), então o build precisa de cerca de **o dobro** da memória de heap configurada. Em CI ou container pequeno, use o fluxo de dois passos (`-XX:AOTMode=record -XX:AOTConfiguration=app.aotconf`, e depois `-XX:AOTMode=create -XX:AOTConfiguration=app.aotconf -XX:AOTCache=app.aot`).

**Cuidado com a confusão de nomes:** o "AOT do Spring" (*Spring AOT processing*) é outra coisa. Ele gera, no build, código que substitui parte da configuração feita por reflexão em tempo de execução. É obrigatório para native image e opcional na JVM. O "cache de AOT" é da JVM e não depende do Spring.

### CRaC

O CRaC (*Coordinated Restore at Checkpoint*) tira uma "foto" do processo inteiro depois de iniciado e aquecido, e cria as próximas instâncias a partir dela. O Spring Boot suporta o ciclo de checkpoint e restore (fechando e reabrindo conexões). Os cuidados: tudo o que estava em memória no momento do checkpoint vai para a foto, inclusive segredos e sementes de números aleatórios, que precisam ser recriados no restore; e só funciona em Linux. O CRaC **não faz parte** do OpenJDK nem do Oracle JDK de referência: é preciso um JDK de uma distribuição que o inclua (a documentação do Spring Boot cita, por exemplo, os builds com CRaC da BellSoft e da Azul; confirme se há build para a versão do Java que você usa). O exemplo mais comum de adoção gerenciada em nuvem é o **AWS Lambda SnapStart**, que usa um mecanismo de snapshot semelhante para Java (tópico 15; confira na documentação da AWS os runtimes suportados).

### Native image

O GraalVM compila a aplicação inteira para um executável nativo, analisando de antemão todo o código alcançável (*mundo fechado*). Por isso, tudo o que é descoberto em tempo de execução (reflexão, proxies dinâmicos, recursos) precisa ser declarado; o Spring Boot gera boa parte dessas declarações automaticamente, mas bibliotecas sem suporte exigem configuração manual. Sem JIT, não há otimização com o perfil real, e o desempenho de pico costuma ser menor numa aplicação de longa duração. O build leva minutos e usa vários GB de memória, e os testes precisam rodar também no modo nativo, porque erros de configuração só aparecem lá.

## Qual escolher

Para a maioria dos serviços de backend com tráfego estável, como os deste projeto, o JIT tradicional com CDS ou cache de AOT é suficiente: ganho real, risco quase nulo. **Native image** faz mais sentido em funções serverless, ferramentas de linha de comando e serviços que escalam a zero. **CRaC** é interessante quando o tempo de aquecimento é o problema e o ambiente suporta. Antes de escolher, meça se a inicialização é realmente um problema: muitas vezes o maior atraso está no Flyway, numa consulta lenta na subida ou numa dependência que demora a responder, não na JVM.

**Exercício:** meça o tempo de subida de um serviço Spring Boot (do start até a readiness) sem otimização, com CDS e, se tiver tempo, como native image. Registre também o uso de memória e o p99 depois de 5 minutos de carga em cada caso.

- [ ] Sei os trade-offs de CDS/AOT, CRaC e native image
- [ ] Sei quando o tempo de inicialização realmente importa
- [ ] Sei gerar e usar um arquivo CDS ou um cache de AOT com Spring Boot
- [ ] Sei a diferença entre o AOT do Spring e o cache de AOT da JVM
- [ ] Sei medir onde o tempo de startup vai (Actuator `startup`, log de classes) antes de otimizar
- [ ] Sei as restrições do cache de AOT no Java 25 (ZGC, mesmo ambiente, memória do fluxo de um passo)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-11 — Faster startup with the AOT/CDS cache](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-11-faster-startup-with-the-aot-cds-cache.md)

**Versões verificadas em nov/2026:** Java 25 (cache de AOT, JEP 514 e 515; sem suporte a ZGC) e Java 26 (cache de AOT com qualquer coletor, JEP 516), Spring Boot 4.2 (AOT cache suportado a partir do Java 25; CDS antes disso)

---

[← 2.7 Benchmarks com JMH](07-benchmarks-com-jmh.md) · [← Índice](README.md)

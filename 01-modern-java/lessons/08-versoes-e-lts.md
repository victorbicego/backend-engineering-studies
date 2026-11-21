# 1.8 Versões e LTS

O Java lança uma versão nova a cada seis meses (março e setembro). A cada dois anos, uma delas é **LTS** (*long-term support*): recebe correções de segurança e de bugs por muitos anos. As outras recebem atualizações só até a próxima versão sair, seis meses depois. Empresas quase sempre ficam em LTS: hoje, 17, 21 e 25.

## Quem dá o suporte

O Java é desenvolvido no projeto aberto OpenJDK, e vários fornecedores distribuem builds com suporte: Eclipse Temurin (Adoptium), Amazon Corretto, Azul Zulu, Microsoft Build of OpenJDK, Red Hat, Oracle e outros. O código é praticamente o mesmo; o que muda é **quanto tempo** cada fornecedor publica atualizações de uma LTS e se há suporte pago. Ao planejar, consulte o calendário do fornecedor que você usa, não uma data genérica. A imagem de container que você usa define o fornecedor (por exemplo, `eclipse-temurin:25-jre`).

## Preview, incubator e definitivo

- **Preview:** o recurso está completo, mas pode mudar ou até ser removido. Precisa de `--enable-preview` na compilação e na execução, e o bytecode só roda na mesma versão do JDK. Um exemplo real: os *string templates* passaram por duas versões em preview e foram retirados no Java 23 para serem redesenhados. **Não use preview em produção.**
- **Incubator:** APIs experimentais em módulos `jdk.incubator.*` (por exemplo, a Vector API). Mesmo cuidado.
- **Definitivo:** faz parte da linguagem e segue as regras de compatibilidade do Java.

## O que mudou entre as LTS

| Versão LTS | Principais novidades desde a LTS anterior |
| --- | --- |
| 17 (desde o 11) | Records, sealed classes, text blocks, switch expressions, pattern matching em `instanceof`, mensagens de NullPointerException detalhadas; encapsulamento forte das APIs internas do JDK (bibliotecas que usavam `sun.*` ou reflexão em classes internas quebraram) |
| 21 | Virtual threads, pattern matching em switch, record patterns, sequenced collections, ZGC geracional |
| 25 | Scoped values, stream gatherers, variáveis sem nome (`_`), código antes de `super()` nos construtores, *compact object headers* (objetos menores, menos memória), cache de AOT para inicialização e aquecimento mais rápidos, import de módulos; virtual threads deixaram de "prender" a thread da plataforma em blocos `synchronized` (desde o 24); structured concurrency e padrões com tipos primitivos ainda em preview |

Não é preciso decorar a tabela. O importante é saber, para cada LTS, quais recursos você pode usar e quais mudanças podem quebrar dependências.

## Por que vale a pena atualizar

- **Segurança:** versões fora de suporte não recebem correções.
- **Desempenho de graça:** cada LTS traz melhorias em GC, JIT e uso de memória. É comum ver menos memória e menor latência só trocando o JDK.
- **Recursos da linguagem** que simplificam o código e evitam bugs.
- **Compatibilidade do ecossistema:** frameworks passam a exigir versões mais novas (o Spring Boot 4 exige Java 17 e recomenda o 25).

## Como fazer um upgrade de LTS

Um upgrade bem feito segue passos previsíveis:

1. **Dependências primeiro:** Spring Boot, Hibernate, Lombok, Mockito, ByteBuddy, plugins do Maven ou Gradle e agentes (APM, OpenTelemetry) precisam suportar a nova versão. Lombok e bibliotecas que geram ou manipulam bytecode são as que mais quebram, porque dependem de detalhes internos do compilador ou do formato das classes.
2. **Compilar e rodar os testes** com o novo JDK, tratando avisos de APIs depreciadas e removidas (`jdeprscan` lista os usos; `jdeps --jdk-internals` mostra dependências de APIs internas).
3. **Imagem base** do container e a versão de Java do pipeline de CI.
4. **Comparar desempenho** em staging: uso de memória, pausas de GC, latência, tempo de inicialização. Os padrões do GC e da memória mudam entre versões, e flags antigas podem ter sido removidas (a JVM recusa iniciar com flags desconhecidas).
5. **Deploy gradual** (canary) e acompanhamento das métricas (tópico 18).
6. Só depois, **adotar os recursos novos** no código, em PRs separados do upgrade.

Separar o upgrade da adoção dos recursos é o detalhe mais importante: se algo der errado, você sabe se a causa foi o JDK ou a mudança de código, e consegue reverter um sem o outro.

**Compilar para uma versão e rodar em outra:** o código compilado para o 17 roda numa JVM 25 (compatibilidade para trás), então dá para trocar primeiro o runtime e depois o nível de compilação. O contrário não funciona. No Maven, a versão alvo vem de `maven.compiler.release`.

**Exercício:** escreva um plano de upgrade de Java 17 para 25 (ou de 21 para 25) para um serviço do seu trabalho: liste as dependências, verifique na documentação de cada uma a versão mínima compatível, e identifique os riscos.

- [ ] Sei o que mudou entre as LTS 11, 17, 21 e 25
- [ ] Sei a diferença entre recurso preview, incubator e definitivo
- [ ] Sei por que o fornecedor do JDK importa para o tempo de suporte
- [ ] Sei planejar o upgrade de LTS de um serviço em produção, separando upgrade e adoção de recursos

---

[← 1.7 Outros recursos do dia a dia](07-outros-recursos-do-dia-a-dia.md) · [← Índice](README.md) · [1.9 Generics na prática →](09-generics-na-pratica.md)

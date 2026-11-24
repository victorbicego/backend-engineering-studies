# 1.8 Versões e LTS

O Java lança uma versão nova a cada seis meses (março e setembro). A cada dois anos, uma delas é **LTS** (*long-term support*): recebe correções de segurança e de bugs por muitos anos. As outras recebem atualizações só até a próxima versão sair, seis meses depois. Empresas quase sempre ficam em LTS: hoje, 17, 21 e 25 (a próxima será a 29, em setembro de 2027). Em nov/2026 já existem também o Java 26 (março de 2026) e o 27 (setembro de 2026), que **não são LTS**; esta aula tem o 25 como base, e a tabela abaixo vale para as LTS.

## Quem dá o suporte

O Java é desenvolvido no projeto aberto OpenJDK, e vários fornecedores distribuem builds com suporte: Eclipse Temurin (Adoptium), Amazon Corretto, Azul Zulu, Microsoft Build of OpenJDK, Red Hat, Oracle e outros. O código é praticamente o mesmo; o que muda é **quanto tempo** cada fornecedor publica atualizações de uma LTS e se há suporte pago. Ao planejar, consulte o calendário do fornecedor que você usa, não uma data genérica. A imagem de container que você usa define o fornecedor (por exemplo, `eclipse-temurin:25-jre`).

## Preview, incubator e definitivo

- **Preview:** o recurso está completo, mas pode mudar ou até ser removido. Precisa de `--enable-preview` na compilação e na execução, e o bytecode só roda na mesma versão do JDK. Um exemplo real: os *string templates* passaram por duas versões em preview e foram retirados no Java 23 para serem redesenhados. **Não use preview em produção.**
- **Incubator:** APIs experimentais em módulos `jdk.incubator.*` (por exemplo, a Vector API). Mesmo cuidado.
- **Definitivo:** faz parte da linguagem e segue as regras de compatibilidade do Java.

## O que mudou entre as LTS

| Versão LTS | Principais novidades desde a LTS anterior |
| --- | --- |
| 11 (desde o 8) | Sistema de módulos (Java 9), `var` (10), `HttpClient` nativo (11), fábricas de coleções imutáveis (9); remoção dos módulos de Java EE e CORBA do JDK (JAXB, JAX-WS e outros passaram a ser dependências separadas); avisos de acesso reflexivo ilegal |
| 17 (desde o 11) | Records, sealed classes, text blocks, switch expressions, pattern matching em `instanceof`, mensagens de NullPointerException detalhadas; encapsulamento forte das APIs internas do JDK (bibliotecas que usavam `sun.*` ou reflexão em classes internas quebraram) |
| 21 | Virtual threads, pattern matching em switch, record patterns, sequenced collections, ZGC geracional |
| 25 | Itens finais por versão: variáveis sem nome `_` (22), stream gatherers (24), virtual threads sem "prender" a thread da plataforma em blocos `synchronized` (24), scoped values, código antes de `super()` nos construtores e import de módulos (25). *Compact object headers* (objetos menores, menos memória) são recurso de produto no 25, mas **opt-in** (`-XX:+UseCompactObjectHeaders`); só passam a ser o padrão no Java 27 (JEP 534). O cache de AOT (JEPs 483, 514 e 515) deixa a inicialização e o aquecimento mais rápidos, mas é preciso **gerar e usar o cache** (opt-in). Structured concurrency e padrões com tipos primitivos ainda são preview no 25 (e continuam preview no 27) |

Não é preciso decorar a tabela. O importante é saber, para cada LTS, quais recursos você pode usar e quais mudanças podem quebrar dependências.

## Por que vale a pena atualizar

- **Segurança:** versões fora de suporte não recebem correções.
- **Desempenho de graça:** cada LTS traz melhorias em GC, JIT e uso de memória. É comum ver menos memória e menor latência só trocando o JDK.
- **Recursos da linguagem** que simplificam o código e evitam bugs.
- **Compatibilidade do ecossistema:** frameworks passam a exigir versões mais novas (segundo a documentação do Spring Boot 4, o mínimo é o Java 17 e a recomendação é usar o LTS mais recente, hoje o 25).

## Quebras conhecidas por salto

Além das dependências, há mudanças de comportamento que costumam aparecer em upgrades:

- **11 → 17:** encapsulamento forte das APIs internas do JDK (`--add-opens` passa a ser necessário para quem usava reflexão em `sun.*`/`java.*`; precisar dele costuma ser sintoma de dependência desatualizada).
- **17 → 21:** poucas quebras na linguagem; atenção a agentes e bibliotecas de bytecode e a flags de GC removidas. Um ponto fácil de esquecer: o **UTF-8 passou a ser o charset padrão** no Java 18 (JEP 400), o que muda a leitura de arquivos sem charset explícito em quem vem do 11 (em sistemas que não usavam UTF-8 por padrão).
- **21 → 25:** desde o **JDK 23, o `javac` não executa annotation processors por padrão**, a menos que haja `-processor`, `--processor-path` ou `-proc:full`. Lombok e MapStruct podem parar de gerar código sem aviso claro, e o erro aparece como "método não encontrado". No Maven, declare os processadores em `annotationProcessorPaths` do `maven-compiler-plugin` ou defina `<proc>full</proc>` (propriedade `maven.compiler.proc=full`). Além disso: o **Security Manager** foi desativado de vez no Java 24 (JEP 486), e o JDK passou a emitir **avisos** no uso de `sun.misc.Unsafe` (JEP 498) e de código nativo/JNI sem autorização (JEP 472).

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

Um detalhe de entrevista sobre virtual threads: o Java 24 eliminou quase todos os casos de *pinning* em `synchronized` (JEP 491), mas ele ainda pode acontecer em alguns cenários (por exemplo, enquanto há um método nativo na pilha ou durante a inicialização de uma classe).

**Exercício:** escreva um plano de upgrade de Java 17 para 25 (ou de 21 para 25) para um serviço do seu trabalho: liste as dependências, verifique na documentação de cada uma a versão mínima compatível, e identifique os riscos.

- [ ] Sei o que mudou entre as LTS 11, 17, 21 e 25, e em que versão cada recurso ficou final (ou ainda é opt-in ou preview)
- [ ] Sei a diferença entre recurso preview, incubator e definitivo
- [ ] Sei por que o fornecedor do JDK importa para o tempo de suporte
- [ ] Sei planejar o upgrade de LTS de um serviço em produção, separando upgrade e adoção de recursos
- [ ] Conheço as quebras comuns por salto (annotation processing no JDK 23, UTF-8, `--add-opens`, Security Manager)

**Versões verificadas em nov/2026:** Java 25 (LTS), 26 e 27 (não LTS; próxima LTS: 29), Spring Boot 4.1, JEP 534 (compact object headers por padrão, Java 27), JEP 491 (Java 24)

---

[← 1.7 Outros recursos do dia a dia](07-outros-recursos-do-dia-a-dia.md) · [← Índice](README.md) · [1.9 Generics na prática →](09-generics-na-pratica.md)

# 14.2 Imagens Java de qualidade

```dockerfile
# syntax=docker/dockerfile:1
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
# o pom.xml define <finalName>app</finalName>, gerando target/app.jar
COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY src src
# o cache mount mantém o ~/.m2 entre builds: mudar o código não rebaixa as dependências
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -q package -DskipTests && \
    java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app/extracted/dependencies/ ./
COPY --from=build /app/extracted/spring-boot-loader/ ./
COPY --from=build /app/extracted/snapshot-dependencies/ ./
COPY --from=build /app/extracted/application/ ./
USER 10001
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

E o `.dockerignore`, que mantém lixo e segredos fora do contexto de build (e evita invalidar o cache à toa):

```
.git
target
.idea
*.env
```

O `jarmode=tools ... extract --layers` exige Spring Boot 3.3 ou superior (ele substituiu o antigo `layertools`). As tags `25-jdk` e `25-jre` seguem a base Java 25 (LTS) do curso.

O que esse Dockerfile faz bem:

- **Multi-stage:** o primeiro estágio tem o JDK, o Maven e o código-fonte; o estágio final recebe só o resultado. A imagem final fica menor e sem ferramentas de build.
- **Camadas do Spring Boot:** as dependências (que quase nunca mudam) ficam numa camada separada do código da aplicação (que muda a cada commit). Cada push e cada pull transferem só alguns KB ou MB, em vez do jar inteiro.
- **Imagem base só com JRE**, menor e com menos superfície de ataque. Alternativas ainda menores: imagens distroless (sem shell nem gerenciador de pacotes; mais seguras, mas mais difíceis de depurar) ou Alpine (cuidado: usa musl em vez de glibc, o que às vezes causa diferenças de comportamento).
- **Usuário não-root:** se a aplicação for comprometida, o atacante não é root dentro do container.

**Por que não copiar só o jar inteiro?** Funciona, mas cada mudança de código gera uma camada nova com o jar todo (dezenas de MB, a maior parte de dependências que não mudaram). Com milhares de builds, isso significa mais tempo de push e pull, mais armazenamento no registry e deploys mais lentos (cada nó precisa baixar a imagem antes de iniciar o Pod).

**JDK ou JRE no runtime?** O JRE basta para rodar. Ferramentas de diagnóstico como `jcmd` vêm no JDK; se você quiser usá-las dentro do container (aula 14.10), considere uma imagem com JDK, ou um container de debug com as ferramentas. Outra opção é montar uma JRE mínima com `jlink`, só com os módulos que a aplicação usa.

Alternativas sem escrever Dockerfile: **Jib** (constrói a imagem direto pelo Maven ou Gradle, sem Docker) e **Cloud Native Buildpacks** (`./mvnw spring-boot:build-image`), que geram imagens em camadas com boas práticas e atualizam a base com facilidade.

Boas práticas adicionais: **escaneie** as imagens em busca de vulnerabilidades (Trivy, Grype) no pipeline; use como tag o hash do commit, nunca `latest` em produção, porque você precisa saber exatamente o que está rodando e conseguir voltar.

**Tag × digest:** uma tag é um apontador que **pode ser movido** para outra imagem; só vira imutável se o registry impuser isso (*tag immutability*, disponível no ECR e no GHCR, por exemplo). A garantia real vem do **digest**: `ghcr.io/empresa/cobranca@sha256:...` identifica exatamente aquele conteúdo, e é o que um deploy rastreável deve referenciar. O mesmo vale para a imagem base: fixe `eclipse-temurin:25-jre@sha256:...` e deixe uma ferramenta (Renovate ou Dependabot) abrir os pull requests de atualização, para que a base mude de forma deliberada e revisada, e não por acaso (aula 18.3).

**Imagens que sobem rápido:** num HPA ou KEDA (aula 14.7), a velocidade de partida define quanto tempo o pico fica sem capacidade. A JVM tem ferramentas para isso: o **AOT cache** (JEP 483 no Java 24, evoluído nos JEPs 514 e 515 no Java 25), que guarda classes já carregadas e linkadas a partir de uma execução de treino e que o Spring suporta a partir do Java 24 (antes disso, o CDS/AppCDS), e que no Java 25 também guarda o perfil de execução dos métodos; o **CRaC** (checkpoint e restauração de um processo já aquecido, que depende de um JDK com suporte) e a **native image** (GraalVM), que sobe em milissegundos ao custo de build mais lento e de restrições de reflexão (aula 2.8). Medir o tempo de partida antes e depois decide se vale a complexidade.

**Multi-arquitetura:** o cluster pode ter nós `amd64` e `arm64` (como o Graviton na AWS), e o Mac com chip M do desenvolvedor é `arm64`. Uma imagem construída para uma arquitetura não roda na outra; gere uma imagem multi-arch com `docker buildx build --platform linux/amd64,linux/arm64`.

**O que fazer com as vulnerabilidades encontradas?** A maioria vem da imagem base e das dependências, e se resolve atualizando-as. Priorize as que são exploráveis no seu contexto (um pacote vulnerável que a aplicação nunca usa é menos urgente que uma biblioteca exposta na API), e reconstrua as imagens regularmente, mesmo sem mudança de código, para receber as correções da base. Com uma base mínima (JRE ou distroless), há bem menos pacotes para ter vulnerabilidades.

**Exercício:** construa a imagem de um serviço Spring Boot de três formas (Dockerfile ingênuo com o jar inteiro, o Dockerfile acima, e Buildpacks). Compare tamanho final, tempo de build com cache, tamanho do que é enviado ao registry após mudar uma linha de código, e o resultado do scan do Trivy em cada uma.

- [ ] Sei escrever um Dockerfile multi-stage com camadas
- [ ] Minhas imagens rodam como não-root e são escaneadas
- [ ] Sei a diferença entre tag e digest, e fixo a imagem base por digest
- [ ] Conheço Jib e Buildpacks
- [ ] Sei que AOT cache, CRaC e native image reduzem o tempo de partida, e que imagens multi-arch existem
- [ ] Sei por que reconstruir imagens regularmente mesmo sem mudanças de código

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-01 — Small, secure images for all services](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-01-small-secure-images-for-all-services.md)

**Versões verificadas em nov/2026:** Java 25 (Temurin 25), Spring Boot 4.1 (o `jarmode=tools` exige 3.3 ou superior; AOT cache exige Java 24 ou superior), Docker com BuildKit

---

[← 14.1 Containers por dentro](01-containers-por-dentro.md) · [← Índice](README.md) · [14.3 Objetos básicos do Kubernetes →](03-objetos-basicos-do-kubernetes.md)

# 14.2 Imagens Java de qualidade

```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
# o pom.xml define <finalName>app</finalName>, gerando target/app.jar
COPY . .
RUN ./mvnw -q package -DskipTests && \
    java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app/extracted/dependencies/ ./
COPY --from=build /app/extracted/spring-boot-loader/ ./
COPY --from=build /app/extracted/snapshot-dependencies/ ./
COPY --from=build /app/extracted/application/ ./
USER 10001
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

O que esse Dockerfile faz bem:

- **Multi-stage:** o primeiro estágio tem o JDK, o Maven e o código-fonte; o estágio final recebe só o resultado. A imagem final fica menor e sem ferramentas de build.
- **Camadas do Spring Boot:** as dependências (que quase nunca mudam) ficam numa camada separada do código da aplicação (que muda a cada commit). Cada push e cada pull transferem só alguns KB ou MB, em vez do jar inteiro.
- **Imagem base só com JRE**, menor e com menos superfície de ataque. Alternativas ainda menores: imagens distroless (sem shell nem gerenciador de pacotes; mais seguras, mas mais difíceis de depurar) ou Alpine (cuidado: usa musl em vez de glibc, o que às vezes causa diferenças de comportamento).
- **Usuário não-root:** se a aplicação for comprometida, o atacante não é root dentro do container.

**Por que não copiar só o jar inteiro?** Funciona, mas cada mudança de código gera uma camada nova com o jar todo (dezenas de MB, a maior parte de dependências que não mudaram). Com milhares de builds, isso significa mais tempo de push e pull, mais armazenamento no registry e deploys mais lentos (cada nó precisa baixar a imagem antes de iniciar o Pod).

**JDK ou JRE no runtime?** O JRE basta para rodar. Ferramentas de diagnóstico como `jcmd` vêm no JDK; se você quiser usá-las dentro do container (aula 14.10), considere uma imagem com JDK, ou um container de debug com as ferramentas. Outra opção é montar uma JRE mínima com `jlink`, só com os módulos que a aplicação usa.

Alternativas sem escrever Dockerfile: **Jib** (constrói a imagem direto pelo Maven ou Gradle, sem Docker) e **Cloud Native Buildpacks** (`./mvnw spring-boot:build-image`), que geram imagens em camadas com boas práticas e atualizam a base com facilidade.

Boas práticas adicionais: **escaneie** as imagens em busca de vulnerabilidades (Trivy, Grype) no pipeline; use **tags imutáveis** (o hash do commit), nunca `latest` em produção, porque você precisa saber exatamente o que está rodando e conseguir voltar; fixe a imagem base numa versão específica e atualize-a de forma deliberada e regular.

**O que fazer com as vulnerabilidades encontradas?** A maioria vem da imagem base e das dependências, e se resolve atualizando-as. Priorize as que são exploráveis no seu contexto (um pacote vulnerável que a aplicação nunca usa é menos urgente que uma biblioteca exposta na API), e reconstrua as imagens regularmente, mesmo sem mudança de código, para receber as correções da base. Com uma base mínima (JRE ou distroless), há bem menos pacotes para ter vulnerabilidades.

**Exercício:** construa a imagem de um serviço Spring Boot de três formas (Dockerfile ingênuo com o jar inteiro, o Dockerfile acima, e Buildpacks). Compare tamanho final, tempo de build com cache, tamanho do que é enviado ao registry após mudar uma linha de código, e o resultado do scan do Trivy em cada uma.

- [ ] Sei escrever um Dockerfile multi-stage com camadas
- [ ] Minhas imagens rodam como não-root e são escaneadas
- [ ] Uso tags imutáveis e conheço Jib e Buildpacks
- [ ] Sei por que reconstruir imagens regularmente mesmo sem mudanças de código

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-01 — Small, secure images for all services](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-01-small-secure-images-for-all-services.md)

---

[← 14.1 Containers por dentro](01-containers-por-dentro.md) · [← Índice](README.md) · [14.3 Objetos básicos do Kubernetes →](03-objetos-basicos-do-kubernetes.md)

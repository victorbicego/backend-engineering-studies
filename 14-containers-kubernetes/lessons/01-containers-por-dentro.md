# 14.1 Containers por dentro

Um container **não é uma máquina virtual**. Uma VM emula um computador inteiro, com o seu próprio kernel. Um container é um processo comum do Linux, rodando no kernel do host, mas isolado por dois mecanismos:

- **Namespaces** controlam o que o processo **vê**: o seu próprio sistema de arquivos (mount), a sua própria lista de processos (PID: dentro do container, a aplicação é o processo 1), a sua própria rede (interfaces e portas), usuários e hostname.
- **cgroups** controlam o que o processo **pode usar**: limites de CPU, memória e I/O. É por meio dos cgroups que o Kubernetes aplica os limites dos Pods, e que a JVM descobre quanta memória tem (tópico 2).

Por isso containers sobem em milissegundos e consomem pouco além da própria aplicação. E por isso ser o processo 1 importa: o PID 1 recebe os sinais de desligamento (SIGTERM). Se a aplicação é iniciada por um script shell, o sinal vai para o shell e pode não chegar ao Java; use a forma exec no `ENTRYPOINT` (`["java", ...]`).

**Container é isolamento suficiente para segurança?** Mais fraco que uma VM: todos os containers de um host compartilham o mesmo kernel, e uma falha no kernel pode permitir escapar do container. Por isso as proteções da aula 14.11 (não rodar como root, remover capabilities) importam, e ambientes que rodam código de terceiros usam isolamento extra (gVisor, Firecracker).

**Por que o PID 1 é especial?** No Linux, o PID 1 não recebe o comportamento padrão dos sinais: se a aplicação não tratar o SIGTERM, ele é simplesmente ignorado, e o container só morre no SIGKILL, sem desligamento gracioso (aula 14.6). A JVM trata o SIGTERM (executa os shutdown hooks, que é como o Spring fecha o contexto), desde que ela seja o PID 1. Se for necessário um script de inicialização, termine-o com `exec java ...`, para que o Java substitua o shell.

Uma **imagem** é um conjunto de camadas de sistema de arquivos somente leitura, cada uma gerada por uma instrução do Dockerfile, mais metadados (comando inicial, variáveis, usuário). O container é a imagem em execução, com uma camada gravável por cima (descartada quando o container é removido). As camadas são **cacheadas**: se uma instrução e tudo antes dela não mudou, o build reaproveita. Por isso, coloque primeiro o que muda pouco (imagem base, dependências) e por último o que muda sempre (o seu código).

Repare que apagar um arquivo numa camada posterior não reduz o tamanho da imagem: o arquivo continua na camada em que foi criado, só fica escondido. É por isso que segredos copiados para a imagem e "apagados" depois continuam extraíveis por qualquer um com acesso à imagem, e por isso o build multi-stage (aula 14.2) é a forma correta de deixar ferramentas e arquivos temporários de fora.

```dockerfile
# Ruim: qualquer mudança no código invalida o cache das dependências
COPY . .
RUN ./mvnw package

# Melhor: baixar as dependências numa camada própria, que só muda quando o pom.xml muda
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw -q dependency:go-offline
COPY src src
RUN ./mvnw -q package -DskipTests
```

**Exercício:** rode um container e, de dentro dele, liste os processos e as interfaces de rede; depois faça o mesmo no host e compare. Construa uma imagem duas vezes, mudando só um arquivo de código entre os builds, e observe quais camadas foram reaproveitadas, antes e depois de reorganizar o Dockerfile como acima.

- [ ] Sei explicar namespaces e cgroups
- [ ] Sei por que a aplicação deve ser o PID 1
- [ ] Sei ordenar o Dockerfile para aproveitar o cache de camadas
- [ ] Sei por que um segredo "apagado" numa camada posterior continua na imagem
- [ ] Sei por que um script de inicialização deve terminar com `exec`

---

[← Índice](README.md) · [14.2 Imagens Java de qualidade →](02-imagens-java-de-qualidade.md)

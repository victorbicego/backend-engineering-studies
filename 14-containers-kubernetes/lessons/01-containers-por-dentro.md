# 14.1 Containers por dentro

Um container **não é uma máquina virtual**. Uma VM emula um computador inteiro, com o seu próprio kernel. Um container é um processo comum do Linux, rodando no kernel do host, mas isolado por dois mecanismos:

- **Namespaces** controlam o que o processo **vê**: o seu próprio sistema de arquivos (mount), a sua própria lista de processos (PID: dentro do container, a aplicação é o processo 1), a sua própria rede (interfaces e portas), usuários e hostname.
- **cgroups** controlam o que o processo **pode usar**: limites de CPU, memória e I/O. É por meio dos cgroups que o Kubernetes aplica os limites dos Pods, e que a JVM descobre quanta memória tem (tópico 2).

Quem cria esses namespaces e cgroups é uma pilha de ferramentas: o **kubelet** pede a um *container runtime* (normalmente o **containerd** ou o CRI-O), que usa o **runc** para criar o processo isolado, tudo seguindo o padrão **OCI** (formato de imagem e de runtime). O Docker é só uma ferramenta de desenvolvimento para construir e rodar imagens; desde o Kubernetes 1.24 ele não é mais o runtime dos clusters (o `dockershim` foi removido), mas as imagens OCI que ele gera continuam funcionando. Os limites chegam à JVM pelo **cgroup v2**, que é o padrão nas distribuições Linux atuais, e é de lá que a JVM lê memória e CPU. Há também os **user namespaces** (`hostUsers: false`), que fazem o "root" do container ser um usuário sem privilégios no host (estável a partir do Kubernetes 1.36; aula 14.11).

Por isso containers sobem em milissegundos e consomem pouco além da própria aplicação. E por isso ser o processo 1 importa: o PID 1 recebe os sinais de desligamento (SIGTERM). Se a aplicação é iniciada por um script shell, o sinal vai para o shell e pode não chegar ao Java; use a forma exec no `ENTRYPOINT` (`["java", ...]`).

**Container é isolamento suficiente para segurança?** Mais fraco que uma VM: todos os containers de um host compartilham o mesmo kernel, e uma falha no kernel pode permitir escapar do container. Por isso as proteções da aula 14.11 (não rodar como root, remover capabilities) importam, e ambientes que rodam código de terceiros usam isolamento extra (gVisor, Firecracker).

**Por que o PID 1 é especial?** No Linux, o PID 1 não recebe o comportamento padrão dos sinais: se a aplicação não tratar o SIGTERM, ele é simplesmente ignorado, e o container só morre no SIGKILL, sem desligamento gracioso (aula 14.6). A JVM trata o SIGTERM (executa os shutdown hooks, que é como o Spring fecha o contexto), desde que ela seja o PID 1. Se for necessário um script de inicialização, termine-o com `exec java ...`, para que o Java substitua o shell. Outra consequência: o PID 1 também precisa "colher" processos filhos que terminam (zumbis). A JVM não faz isso, então, se a aplicação criar processos filhos (ferramentas externas, por exemplo), use um init mínimo como o `tini` (ou `docker run --init`, ou `shareProcessNamespace` no Pod); sem processos filhos, não é preciso.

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

Um aviso: o `dependency:go-offline` **não** baixa de forma confiável todos os plugins e dependências do build (alguns só são resolvidos quando o `package` roda), então parte do download pode voltar a acontecer a cada mudança no `pom.xml`. A alternativa atual é o BuildKit com um **cache mount**, que mantém o repositório do Maven entre builds, mesmo quando a camada é invalidada:

```dockerfile
COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q package -DskipTests
```

O cache mount fica no host que faz o build (em CI efêmero, precisa de um cache persistente ou exportado), e não vai para a imagem.

**Exercício:** rode um container e, de dentro dele, liste os processos e as interfaces de rede; depois faça o mesmo no host e compare. Construa uma imagem duas vezes, mudando só um arquivo de código entre os builds, e observe quais camadas foram reaproveitadas, antes e depois de reorganizar o Dockerfile como acima.

- [ ] Sei explicar namespaces e cgroups, e onde entram containerd, runc e OCI
- [ ] Sei por que a aplicação deve ser o PID 1
- [ ] Sei ordenar o Dockerfile para aproveitar o cache de camadas
- [ ] Sei por que um segredo "apagado" numa camada posterior continua na imagem
- [ ] Sei por que um script de inicialização deve terminar com `exec`, e quando usar um init como o `tini`
- [ ] Conheço o cache mount do BuildKit e o limite do `dependency:go-offline`

**Versões verificadas em nov/2026:** Kubernetes 1.35 a 1.37 (versões mantidas; user namespaces estáveis desde a 1.36), Docker com BuildKit

---

[← Índice](README.md) · [14.2 Imagens Java de qualidade →](02-imagens-java-de-qualidade.md)

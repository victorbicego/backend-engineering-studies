# 15.4 Computação

| Opção | O que você gerencia | Quando usar |
| --- | --- | --- |
| EC2 | A máquina virtual inteira: sistema operacional, atualizações, escala (com Auto Scaling Groups) | Controle total, softwares específicos, cargas que não cabem em containers |
| ECS com Fargate | Só a definição do container (task definition); sem servidores para gerenciar | Rodar containers de forma simples, sem a complexidade do Kubernetes |
| ECS com EC2 | Containers e as instâncias do cluster | Quando Fargate é caro para cargas grandes e constantes |
| EKS | Kubernetes; o plano de controle é gerenciado pela AWS, os nós por você (ou Fargate, ou **Auto Mode**, em que a AWS também gerencia os nós EC2 e add-ons essenciais, por uma taxa adicional sobre a instância) | Times que já usam Kubernetes ou precisam do seu ecossistema |
| Lambda | Só o código da função | Eventos esporádicos, tarefas curtas, integrações, cargas muito irregulares |
| ECS Express Mode | Uma imagem e duas roles do IAM; a AWS cria o serviço ECS no Fargate, o ALB, o autoscaling e a rede | Serviço web simples com o mínimo de configuração, mantendo o acesso a todo o ECS |
| App Runner (legado) | Apenas a imagem ou o código | **Fechado para novos clientes**; sem novas funcionalidades. A AWS recomenda migrar para o ECS Express Mode |

O **App Runner** aparece em material antigo (e em provas desatualizadas) como a opção mais simples; segundo a documentação oficial (verificada em nov/2026), clientes existentes continuam usando, mas contas novas não conseguem criá-lo. Para o mesmo cenário, use o **ECS Express Mode**: você informa imagem, *task execution role* e *infrastructure role* (aula 15.2), e a AWS provisiona o serviço Fargate, o ALB com TLS e o autoscaling na sua conta, sem taxa adicional (você paga só os recursos criados).

O **Lambda** cobra por execução e por milissegundo, escala automaticamente e chega a zero quando não há uso. Os limites mais relevantes (verificado em nov/2026 na [documentação de cotas do Lambda](https://docs.aws.amazon.com/lambda/latest/dg/gettingstarted-limits.html); confira antes de projetar, porque mudam):

| Limite | Valor |
| --- | --- |
| Tempo por execução | até 30 minutos (1.800 s); era 15 minutos até pouco tempo atrás |
| Memória | 128 MB a 10.240 MB; a CPU cresce junto (1.769 MB equivalem a 1 vCPU) |
| Payload (invocação síncrona) | 6 MB na requisição e 6 MB na resposta |
| Payload (invocação assíncrona) | 1 MB |
| Concorrência padrão | 1.000 execuções simultâneas por região (aumentável; contas novas começam com menos) |
| Armazenamento temporário (`/tmp`) | 512 MB a 10.240 MB |
| Pacote de implantação | 50 MB zipado / 250 MB descompactado; imagem de container até 10 GB |

Mas há o **cold start** (a primeira execução numa instância nova precisa iniciar o runtime), que em Java com Spring pode passar de alguns segundos. Desde 1º/ago/2025, a fase de inicialização (INIT) também é **cobrada** nos runtimes gerenciados com pacote zip, então o cold start agora custa dinheiro além de latência.

O **SnapStart** ataca isso. Ao publicar uma versão da função, o Lambda inicializa o ambiente uma vez, tira um **snapshot da memória e do disco** (de uma microVM Firecracker), guarda-o em cache e **restaura** novas instâncias a partir dele, em vez de iniciar a JVM e o Spring do zero. O CRaC (tópico 2) entra só nos *runtime hooks* (`org.crac`): métodos que você implementa para preparar a aplicação antes do snapshot e ajustá-la depois da restauração. Funciona com Java 11 em diante, incluindo o runtime `java25`; só vale para versões publicadas e aliases (não para `$LATEST`) e não combina com provisioned concurrency, EFS nem `/tmp` acima de 512 MB. Para runtimes Java gerenciados, a documentação diz que não há custo adicional do SnapStart (você paga requisições, duração e memória; a duração inclui o código de inicialização e os hooks). Cuidados depois da restauração: o que foi gerado na inicialização **se repete** em todas as instâncias (IDs únicos, sementes de aleatoriedade, segredos), e conexões abertas antes do snapshot (pool do banco, clientes HTTP) podem estar quebradas; regere e reabra no hook `afterRestore`.

**Modelos de execução do Lambda hoje.** No modelo padrão, uma instância atende **uma requisição por vez**. Existe também o **Lambda Managed Instances**: o Lambda roda em instâncias EC2 da sua conta (gerenciadas pela AWS, com opções como Graviton, Savings Plans e Reserved Instances) e um mesmo ambiente de execução atende **várias requisições ao mesmo tempo** (multi-concorrência). Ele serve para carga alta e previsível, onde o modelo "uma requisição por instância" fica caro, e muda parte do argumento abaixo; o custo é, em geral, perder o "escala a zero" (há instâncias ligadas o tempo todo).

Para um serviço Spring com tráfego constante, ECS Fargate ou EKS costumam ser mais adequados e mais baratos.

**Lambda com Spring faz sentido?** Para funções pequenas, o Spring Cloud Function ou código Java sem framework sobem mais rápido. Para um serviço Spring completo no modelo padrão, o cold start e o modelo de uma requisição por instância tornam o Lambda pouco natural (o SnapStart e o Managed Instances amenizam, mas não eliminam isso). Cuidado também com o banco: centenas de instâncias do Lambda abrem centenas de conexões com o RDS (aula 7.7); o RDS Proxy existe para esse caso.

Uma regra de bolso para a prova e para a vida real: quanto mais gerenciado, menos trabalho operacional e menos controle. Escolha o mais gerenciado que atende aos requisitos.

**ECS ou EKS?** O ECS é mais simples, totalmente integrado à AWS, e suficiente para a maioria dos serviços em containers. O EKS traz o ecossistema do Kubernetes (Helm, operadores, ferramentas, portabilidade entre nuvens), ao custo de mais complexidade e de mais coisas para operar e atualizar. Se a empresa não tem um time de plataforma para o Kubernetes, o ECS com Fargate costuma ser a escolha mais produtiva.

**Custo do plano de controle e das versões.** O ECS não cobra taxa pelo plano de controle; o EKS cobra **US$ 0,10 por hora por cluster** (cerca de US$ 73 por mês) enquanto a versão do Kubernetes está em suporte padrão (14 meses após o lançamento no EKS). Depois disso, a versão entra em **suporte estendido** (mais 12 meses) a **US$ 0,60 por hora** por cluster, ou seja, seis vezes mais (preços da página do EKS, verificados em nov/2026). Quem não atualiza o cluster paga por isso, além do risco de segurança. Há ainda taxas adicionais do Auto Mode sobre as instâncias EC2 que ele gerencia.

Duas alavancas de custo valem para ECS, EKS e Lambda: **Graviton** (processadores ARM da AWS; a AWS fala em até 20% de preço menor e até 40% de melhor relação preço-desempenho, e o Java roda sem mudanças em ARM, mas meça com a sua carga e use imagem multi-arquitetura) e **Spot** (no Fargate Spot e em nós EC2 Spot, com desconto grande, mas com interrupção; só para cargas tolerantes, aula 15.10).

**Exercício:** faça o deploy do mesmo serviço Spring Boot em ECS Fargate (atrás de um ALB) e como função Lambda (com SnapStart, runtime `java25`). Compare tempo de primeira resposta, latência em uso contínuo, esforço de configuração e custo estimado para 10 requisições por segundo constantes e para 1.000 requisições por dia.

- [ ] Sei escolher entre EC2, ECS, EKS e Lambda, e sei que o App Runner está fechado para novos clientes (alternativa: ECS Express Mode)
- [ ] Sei os limites do Lambda (tempo, payload, concorrência, memória) para aplicações Java, o que o SnapStart faz e seus cuidados
- [ ] Sei escolher entre ECS e EKS considerando o time que vai operar e o custo do plano de controle e do suporte estendido

**Versões verificadas em nov/2026:** Lambda com runtime `java25` e SnapStart (Java 11 em diante); limites do Lambda conforme a documentação de cotas (timeout de 30 min, payload síncrono de 6 MB, 1.000 execuções simultâneas); EKS a US$ 0,10/h (suporte padrão) e US$ 0,60/h (suporte estendido); App Runner fechado para novos clientes; ECS Express Mode.

---

[← 15.3 Redes (VPC)](03-redes-vpc.md) · [← Índice](README.md) · [15.5 Armazenamento →](05-armazenamento.md)

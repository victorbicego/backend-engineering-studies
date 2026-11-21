# 15.4 Computação

| Opção | O que você gerencia | Quando usar |
| --- | --- | --- |
| EC2 | A máquina virtual inteira: sistema operacional, atualizações, escala (com Auto Scaling Groups) | Controle total, softwares específicos, cargas que não cabem em containers |
| ECS com Fargate | Só a definição do container (task definition); sem servidores para gerenciar | Rodar containers de forma simples, sem a complexidade do Kubernetes |
| ECS com EC2 | Containers e as instâncias do cluster | Quando Fargate é caro para cargas grandes e constantes |
| EKS | Kubernetes; o plano de controle é gerenciado pela AWS, os nós por você (ou Fargate, ou Auto Mode) | Times que já usam Kubernetes ou precisam do seu ecossistema |
| Lambda | Só o código da função | Eventos esporádicos, tarefas curtas, integrações, cargas muito irregulares |
| App Runner | Apenas a imagem ou o código | Serviços web simples, com o mínimo de configuração |

O **Lambda** cobra por execução e por milissegundo, escala automaticamente e chega a zero quando não há uso. Mas tem limites: até 15 minutos por execução; memória e CPU configuradas juntas; e **cold start** (a primeira execução numa instância nova precisa iniciar o runtime), que em Java com Spring pode passar de alguns segundos. O **SnapStart** (baseado em CRaC, tópico 2) reduz muito esse tempo. Para um serviço Spring com tráfego constante, ECS Fargate ou EKS costumam ser mais adequados e mais baratos.

**Lambda com Spring faz sentido?** Para funções pequenas, o Spring Cloud Function ou código Java sem framework sobem mais rápido. Para um serviço Spring completo, o cold start e o modelo de uma requisição por instância (uma instância do Lambda atende uma requisição por vez) tornam o Lambda pouco natural. Cuidado também com o banco: centenas de instâncias do Lambda abrem centenas de conexões com o RDS (aula 7.7); o RDS Proxy existe para esse caso.

Uma regra de bolso para a prova e para a vida real: quanto mais gerenciado, menos trabalho operacional e menos controle. Escolha o mais gerenciado que atende aos requisitos.

**ECS ou EKS?** O ECS é mais simples, totalmente integrado à AWS, e suficiente para a maioria dos serviços em containers. O EKS traz o ecossistema do Kubernetes (Helm, operadores, ferramentas, portabilidade entre nuvens), ao custo de mais complexidade e de mais coisas para operar e atualizar. Se a empresa não tem um time de plataforma para o Kubernetes, o ECS com Fargate costuma ser a escolha mais produtiva.

**Exercício:** faça o deploy do mesmo serviço Spring Boot em ECS Fargate (atrás de um ALB) e como função Lambda (com SnapStart). Compare tempo de primeira resposta, latência em uso contínuo, esforço de configuração e custo estimado para 10 requisições por segundo constantes e para 1.000 requisições por dia.

- [ ] Sei escolher entre EC2, ECS, EKS e Lambda
- [ ] Sei os limites do Lambda para aplicações Java e o papel do SnapStart
- [ ] Sei escolher entre ECS e EKS considerando o time que vai operar

---

[← 15.3 Redes (VPC)](03-redes-vpc.md) · [← Índice](README.md) · [15.5 Armazenamento →](05-armazenamento.md)

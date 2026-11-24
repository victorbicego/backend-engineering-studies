# 20.6 Microsserviços

Microsserviços são serviços pequenos e independentes, cada um com o **seu próprio banco de dados**, implantados separadamente e organizados em torno de **capacidades de negócio**, cada um sob a responsabilidade de um único time.

Os benefícios reais são principalmente **organizacionais e operacionais**:

- **Autonomia dos times:** cada time faz deploy do seu serviço quando quiser, sem coordenar com os outros.
- **Escala independente:** o serviço de lembretes escala no início do mês sem escalar o resto.
- **Isolamento de falhas:** um serviço com problema não derruba necessariamente os outros (se a resiliência for bem feita, tópico 12).
- **Liberdade de tecnologia**, quando realmente necessária.

Os custos são altos e frequentemente subestimados:

- **Rede em toda parte:** latência, falhas parciais, timeouts e retries (tópicos 10 e 12).
- **Consistência eventual** entre serviços; transações viram sagas (tópico 9).
- **Testes de integração** e ambientes mais complexos; testes de contrato tornam-se essenciais.
- **Observabilidade obrigatória:** sem tracing distribuído, depurar é quase impossível.
- **Uma plataforma madura:** CI/CD por serviço, Kubernetes, gestão de segredos, service discovery, gateway.
- **Dados espalhados:** relatórios e consultas que cruzam serviços exigem replicação e modelos de leitura.

Pré-requisitos para valer a pena: **vários times** que realmente precisam de autonomia e que hoje se atrapalham num único código, e a **capacidade de operar** tudo isso. Com um time pequeno, microsserviços quase sempre geram um **monólito distribuído**: serviços que precisam ser implantados juntos, que compartilham o banco ou que se chamam em cadeias síncronas longas. Todos os custos de um sistema distribuído e nenhum dos benefícios.

**Por que cada serviço precisa do seu próprio banco?** Porque um banco compartilhado é um acoplamento escondido: uma migração feita por um time quebra o serviço do outro, os dois precisam se coordenar a cada mudança de tabela, e a autonomia, que é o principal benefício, desaparece. Separar o banco é a parte mais difícil (e por isso mais vezes "adiada") de uma migração para microsserviços, e também a que define se os serviços são independentes de verdade.

Sinais de monólito distribuído: "para entregar esta funcionalidade, precisamos fazer deploy de cinco serviços na ordem certa"; serviços que leem as tabelas uns dos outros; uma requisição que atravessa sete serviços síncronos.

**Quando NÃO usar, e o que a indústria já contou sobre isso.** Martin Fowler resumiu o argumento em dois textos de 2015: *MonolithFirst* (quase todos os sistemas de microsserviços bem-sucedidos começaram como um monólito que foi quebrado depois, e quase todos os que começaram como microsserviços acabaram em problemas) e *Microservice Premium* (os microsserviços cobram um "prêmio" de complexidade que só se paga em sistemas grandes). Há também relatos públicos de engenharia de empresas que **reconsolidaram** serviços: o Segment (2018, "Goodbye Microservices") e o time do Prime Video (2023), que contou ter movido um serviço de monitoramento de vídeo de uma arquitetura distribuída com funções serverless para um único processo e reduzido o custo. São relatos de caso, não estudos; leia as fontes originais antes de citar números. Uma regra prática, que é heurística e não lei: se não existem vários times que de fato se atrapalham no mesmo código, você ainda não precisa de microsserviços; comece pelo monólito modular (aula 20.5) e extraia serviços quando houver um motivo concreto.

**Exercício:** avalie a arquitetura de serviços do seu trabalho (ou de um sistema que você conhece) pelos sinais de monólito distribuído. Para cada serviço, responda: ele pode ser implantado sozinho? Tem o seu próprio banco? Pertence a um único time?

- [ ] Sei os benefícios reais e os custos dos microsserviços
- [ ] Sei os pré-requisitos organizacionais
- [ ] Sei reconhecer um monólito distribuído
- [ ] Sei por que banco compartilhado anula a autonomia dos microsserviços
- [ ] Sei argumentar quando NÃO usar microsserviços (MonolithFirst, Microservice Premium, casos de reconsolidação)

---

[← 20.5 Monólito modular](05-monolito-modular.md) · [← Índice](README.md) · [20.7 Arquitetura orientada a eventos →](07-arquitetura-orientada-a-eventos.md)

# 2.6 Metodologia de performance

Otimizar sem método vira chute, e chutes em performance quase sempre erram o alvo: a parte que "parece lenta" raramente é a que mais pesa. Esta aula dá um processo e os conceitos para medir e conversar sobre desempenho com precisão.

## O processo

1. **Definir o objetivo** de forma mensurável: "p99 abaixo de 200 ms com 500 requisições por segundo", e não "deixar mais rápido". Sem objetivo, não há como saber quando parar.
2. **Medir o estado atual** com carga realista: volumes, tamanho dos dados e mistura de endpoints parecidos com produção. Um teste com o banco vazio mede outra coisa.
3. **Encontrar o gargalo** com profiler e métricas (aula 2.5), não com intuição. Pela **Lei de Amdahl**, otimizar uma parte que representa 5% do tempo nunca vai ganhar mais que 5%.
4. **Mudar uma coisa por vez.** Duas mudanças juntas não dizem qual funcionou (ou qual piorou).
5. **Medir de novo** nas mesmas condições, e repetir a medição mais de uma vez: resultados de carga variam de uma execução para outra.

## Conceitos essenciais

**Percentis, não médias.** Uma média de 50 ms pode esconder 1% das requisições levando 3 segundos. O p99 é o valor abaixo do qual estão 99% das requisições. Os percentis altos importam porque:

- um usuário que faz 20 chamadas numa página tem chance alta de pegar pelo menos uma lenta;
- quando um serviço chama vários outros em paralelo, a resposta total é tão lenta quanto o **mais lento** deles (*tail latency amplification*).

Um cuidado: **não se faz média de percentis**. O p99 de três instâncias não é a média dos três p99. Para agregar, use histogramas (que o Micrometer e o Prometheus suportam, tópico 17) e calcule o percentil sobre o histograma combinado.

**Latência vs throughput.** Latência é o tempo de uma requisição; throughput é quantas por segundo o sistema processa. Otimizar um pode piorar o outro: processar em lotes aumenta o throughput e a latência de cada item.

**Lei de Little:** concorrência = throughput × latência. 500 requisições por segundo com latência de 200 ms significam, em média, 100 requisições em andamento ao mesmo tempo. Isso dimensiona pools de threads e de conexões: se cada requisição usa uma conexão do banco por 50 ms, 500 req/s precisam de pelo menos 25 conexões ocupadas, em média, só para essa consulta.

**O joelho da curva.** Conforme a utilização de um recurso (CPU, pool de conexões, disco) se aproxima de 100%, a latência não cresce de forma linear: as filas crescem e ela explode. Na prática, sistemas ficam saudáveis até 70% a 80% de utilização. Um teste de carga em degraus crescentes mostra onde fica esse joelho e, portanto, a **capacidade real** do serviço.

A teoria de filas explica o formato: no modelo mais simples (uma fila, um servidor), o tempo de resposta é `R = S / (1 − ρ)`, em que `S` é o tempo de serviço sem fila e `ρ` a utilização. Com `ρ = 50%`, o tempo dobra; com 90%, é 10 vezes; com 99%, 100 vezes. Na prática há um agravante, descrito pela **Universal Scalability Law**: acrescentar threads ou instâncias não escala linearmente, porque a contenção (locks, conexões do banco) e a coordenação entre os participantes fazem o throughput total parar de crescer e até **cair** a partir de certo ponto. Por isso mais threads nem sempre aumentam a capacidade.

**Coordinated omission.** Ferramentas de carga que esperam a resposta antes de enviar a próxima requisição (*modelo fechado*) diminuem o ritmo justamente quando o sistema fica lento, escondendo as piores latências. Usuários reais não esperam o seu servidor: continuam chegando. Use geradores com **taxa de chegada constante** (*modelo aberto*):

```javascript
// k6: 500 requisições por segundo, constantes, durante 5 minutos
import http from 'k6/http';

export const options = {
  scenarios: { carga: { executor: 'constant-arrival-rate', rate: 500, timeUnit: '1s',
                        duration: '5m', preAllocatedVUs: 200, maxVUs: 1000 } },
  thresholds: { http_req_duration: ['p(99)<200'] },
};

export default function () {
  http.get('http://localhost:8080/api/dividas/123');
}
```

O `maxVUs` é o teto de usuários virtuais que o k6 pode criar quando o sistema fica lento: no modelo aberto, cada requisição presa ocupa um VU, e sem esse teto o k6 avisa que não tem VUs suficientes e passa a descartar iterações, distorcendo justamente o cenário que você quer ver.

## Armadilhas comuns em testes de carga

- **Ambiente diferente de produção:** máquina menor, banco vazio, sem rede entre os serviços. Os números absolutos não valem para produção; use o teste para **comparar** antes e depois, e para descobrir gargalos.
- **Não descartar o aquecimento:** os primeiros minutos medem o interpretador (aula 2.3).
- **Cache quente demais:** repetir sempre os mesmos IDs mede o cache, não o sistema. Use dados variados.
- **O gerador de carga é o gargalo:** se a máquina que gera a carga está com CPU no limite, os números medem ela, não o serviço.
- **Testar uma vez só:** repita para ver a variação; diferenças menores que essa variação não significam nada.

## O que medir junto com a latência

Durante o teste, observe CPU, memória, pausas de GC, uso dos pools de threads e de conexões, latência do banco e de dependências externas. O método **USE** (*utilization, saturation, errors*) para cada recurso ajuda a encontrar o que está saturado (tópico 17).

**Exercício:** defina um objetivo de performance para um endpoint do projeto integrador, rode um teste de carga com taxa constante, encontre o gargalo com um flame graph, corrija, e registre antes e depois numa tabela (p50, p99, throughput, CPU).

- [ ] Sei definir um objetivo de performance mensurável
- [ ] Sei por que usar percentis e por que não fazer média de percentis
- [ ] Sei aplicar a Lei de Little para dimensionar pools
- [ ] Sei o que é coordinated omission e como evitar
- [ ] Sei encontrar a capacidade real com um teste em degraus e explicar o joelho da curva (fila e contenção)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-10 — Performance baseline with load tests](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-10-performance-baseline-with-load-tests.md)

**Versões verificadas em nov/2026:** k6 2.4 (executor `constant-arrival-rate` com `preAllocatedVUs` e `maxVUs`)

---

[← 2.5 Ferramentas de diagnóstico](05-ferramentas-de-diagnostico.md) · [← Índice](README.md) · [2.7 Benchmarks com JMH →](07-benchmarks-com-jmh.md)

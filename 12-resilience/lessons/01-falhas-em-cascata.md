# 12.1 Falhas em cascata

Um cenário real e muito comum: o serviço de pagamentos chama um provedor externo que ficou lento (10 segundos por resposta, em vez de 200 ms). O que acontece em seguida:

```text
1. Cada requisição ao serviço de pagamentos segura uma thread e uma conexão por 10 s.
2. Com 200 threads no Tomcat e 50 requisições por segundo, todas as threads se esgotam em 4 s.
3. O serviço de pagamentos para de responder TUDO, até endpoints que nem usam o provedor.
4. As threads do serviço de acordos, que chama pagamentos, ficam presas esperando a resposta; acordos esgota o próprio pool e também para.
5. O portal do devedor, que chama acordos, também para.
Uma lentidão num parceiro derrubou três serviços que estavam saudáveis.
```

Lição central: **lentidão é pior que erro**. Um erro rápido libera os recursos na hora; uma resposta lenta os segura, e recursos presos se acumulam até acabar. Por isso, todos os padrões deste tópico têm o mesmo objetivo: **transformar lentidão em erro rápido** e **conter o dano** na parte afetada.

Uma conta simples mostra o mecanismo (a lei de Little): o número de requisições em andamento é a taxa de chegada vezes o tempo de cada uma. Com 50 requisições por segundo e 200 ms cada, há 10 em andamento. Com 10 s cada, seriam 500, mas só há 200 threads: as outras ficam na fila, e a fila cresce sem parar. Nada no serviço "quebrou", só o tempo de uma dependência mudou.

**Por que o serviço para até nos endpoints que não usam o provedor?** Porque os recursos são compartilhados: threads do servidor, conexões do pool do banco, memória. As requisições lentas ocupam todas as threads, e as requisições rápidas não têm onde rodar. Com virtual threads (aula 3.7), o limite de threads some, mas o problema reaparece em outro recurso: conexões do banco, memória, conexões com a dependência.

Outros mecanismos de cascata: retries que multiplicam a carga sobre quem já está sofrendo (aula 12.3); filas ilimitadas que escondem a sobrecarga até a memória acabar; e pools compartilhados em que uma dependência lenta consome os recursos de todas as outras.

**Health checks também podem propagar a falha.** Se a readiness de um serviço verifica uma dependência que está lenta, o Kubernetes tira todos os pods do serviço de rotação, e uma lentidão parcial vira indisponibilidade total (aula 6.8).

**E com comunicação assíncrona?** O produtor não sofre a cascata (aula 9.1), mas o problema muda de forma: a fila acumula, o lag cresce, e o efeito aparece como atraso. O isolamento é melhor, mas ainda é preciso monitorar e limitar.

**Exercício:** desenhe a cadeia de chamadas síncronas de um fluxo crítico do seu sistema. Para cada dependência, responda: se ela ficar 50 vezes mais lenta, o que acontece com cada serviço acima dela na cadeia?

- [ ] Sei descrever como uma dependência lenta derruba quem a chama
- [ ] Sei por que lentidão é pior que erro
- [ ] Sei usar a lei de Little para entender como recursos se esgotam
- [ ] Sei por que recursos compartilhados espalham a falha para endpoints que não usam a dependência

---

[← Índice](README.md) · [12.2 Timeouts →](02-timeouts.md)

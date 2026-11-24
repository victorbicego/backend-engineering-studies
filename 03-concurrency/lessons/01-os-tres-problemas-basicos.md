# 3.1 Os três problemas básicos

Quase todo bug de concorrência é de um destes três tipos: **atomicidade**, **visibilidade** ou **ordenação**. Eles têm causas diferentes e soluções diferentes, e saber nomear qual deles está em jogo é metade do diagnóstico.

## Atomicidade

Uma operação que parece única é feita de vários passos, e outra thread pode se intrometer entre eles. `contador++` é, na verdade, três passos: ler o valor, somar um, escrever. Se duas threads leem 10 ao mesmo tempo, as duas escrevem 11, e um incremento se perde. Isso se chama *race condition* (condição de corrida): o resultado depende da ordem em que as threads foram executadas. Não confunda com *data race* (aula 3.2), que é um acesso sem sincronização ao mesmo campo, com pelo menos uma escrita. São coisas diferentes e uma pode existir sem a outra: um contador protegido por `synchronized` em cada acesso não tem data race, mas continua com race condition se o código lê o valor num bloco e escreve noutro; e dois acessos sem sincronização podem ser um data race sem que a ordem altere o resultado final.

## Visibilidade

Uma thread altera um valor, mas outra continua vendo o valor antigo. Isso acontece porque cada núcleo da CPU tem os seus caches, e porque o JIT (aula 2.3) pode guardar o valor de um campo num registrador e nunca mais relê-lo da memória, se nada no código indicar que outra thread pode mudá-lo. O exemplo clássico é um laço que nunca termina:

```java
class Worker {
    private boolean parar = false;          // sem volatile: bug
    void executar() { while (!parar) { processarLote(); } }  // pode nunca ver parar = true
    void pedirParada() { parar = true; }
}
```

O JIT tem o direito de transformar o laço em `if (!parar) while (true) { ... }`, já que, do ponto de vista daquela thread, ninguém altera `parar`. Atenção: esse exemplo mostra o que o modelo **permite**, mas na prática a chamada a `processarLote()` costuma atrapalhar a otimização (a JVM não pode assumir que o método não altera o campo), então o laço infinito pode não acontecer. Para reproduzir, use um laço sem chamadas de método (veja o exercício). A correção é declarar o campo `volatile` (aula 3.2) ou usar um `AtomicBoolean`.

## Ordenação

Compilador e CPU podem reordenar instruções, desde que o resultado seja o mesmo **para a thread que as executa**. Outra thread pode observar os efeitos numa ordem diferente da que está no código. O caso perigoso é a **publicação insegura**: uma thread cria um objeto e guarda a referência num campo compartilhado; outra thread pode ver a referência antes de os campos do objeto estarem preenchidos, e ler valores padrão (`null`, `0`).

## Por que esses bugs são tão difíceis

- **Não aparecem nos testes comuns**, que rodam numa thread e com pouca carga.
- **Dependem do hardware e do JIT:** podem nunca aparecer no notebook (x86, com regras de memória mais fortes) e aparecer num servidor ARM, ou só depois que o código foi compilado pelo C2.
- **Não deixam rastro:** um incremento perdido não lança exceção; o total simplesmente fica errado.

Por isso, a principal defesa é **design**: evitar estado mutável compartilhado (imutabilidade, aula 3.2), confinar o estado a uma thread, ou delegar a sincronização a estruturas prontas (aula 3.4).

## Dois padrões que quase sempre escondem bugs

```java
// 1. Check-then-act: verificar e depois agir
if (!cache.containsKey(id)) {          // duas threads passam aqui ao mesmo tempo
    cache.put(id, carregar(id));        // e as duas carregam (ou pior, sobrescrevem)
}
// Correto e atômico, com ConcurrentHashMap:
cache.computeIfAbsent(id, this::carregar);

// 2. Read-modify-write: ler, alterar e gravar
saldos.put(conta, saldos.get(conta).add(valor));     // não atômico
saldos.merge(conta, valor, BigDecimal::add);          // atômico no ConcurrentHashMap
```

Usar um `ConcurrentHashMap` não basta se o código combina duas operações dele; cada operação é atômica, a sequência não é (aula 3.4).

## O mesmo problema fora da memória

"Buscar a fatura no banco, verificar se está aberta e marcar como paga" é um check-then-act entre **requisições**, possivelmente em instâncias diferentes do serviço. Nenhum `synchronized` resolve isso, porque cada instância tem a sua memória. As soluções ficam no banco: locks otimistas com versão, `SELECT ... FOR UPDATE`, restrições únicas (tópico 7), ou idempotência (tópico 8). Em sistemas de cobrança e pagamentos, esse é o tipo de bug de concorrência mais comum e mais caro.

## Beans do Spring também são compartilhados

Beans do Spring são singletons por padrão: **uma única instância** atende todas as requisições, em várias threads ao mesmo tempo. Um campo mutável num `@Service` (um contador, uma lista, "o cliente atual") é estado compartilhado e tem exatamente os problemas desta aula. Beans devem ser sem estado, ou guardar estado em estruturas concorrentes.

**Exercício:** escreva um teste que roda 100 threads incrementando 10.000 vezes um contador `int` comum e mostre que o total fica abaixo de 1.000.000. Depois reproduza o laço infinito por falta de `volatile`: use um laço sem chamadas de método dentro dele, para que o JIT possa otimizar a leitura da variável (o problema pode levar alguns segundos para aparecer, e nem sempre aparece).

- [ ] Sei identificar problemas de atomicidade, visibilidade e ordenação, e a diferença entre race condition e data race
- [ ] Sei reconhecer check-then-act e read-modify-write
- [ ] Sei que o mesmo problema existe entre requisições, no banco de dados, e que `synchronized` não resolve
- [ ] Sei por que campos mutáveis em beans singleton são perigosos

---

[← Índice](README.md) · [3.2 Java Memory Model →](02-java-memory-model.md)

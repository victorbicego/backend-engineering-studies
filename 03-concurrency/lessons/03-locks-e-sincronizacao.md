# 3.3 Locks e sincronização

Um lock garante **exclusão mútua**: só uma thread por vez executa a seção crítica protegida por ele. Também garante **visibilidade**: o que uma thread escreveu antes de liberar o lock é visto pela próxima que o adquire (aula 3.2). Usar locks corretamente é simples nas regras e difícil na prática, porque os erros (deadlock, lentidão por disputa) só aparecem sob carga.

## `synchronized`

`synchronized` é a forma mais simples e cobre a maioria dos casos. Pode ser usado num método (trava o objeto `this`, ou a classe, se o método for estático) ou num bloco com um objeto específico. É **reentrante**: uma thread que já segura o lock pode entrar de novo em outro bloco protegido pelo mesmo lock sem travar a si mesma. A JVM otimiza bastante o `synchronized` sem disputa, então o custo de um lock que quase nunca é disputado é pequeno.

Desde o Java 24, virtual threads que bloqueiam dentro de `synchronized` não prendem mais a thread de plataforma (aula 3.7), o que eliminou o principal motivo para trocar `synchronized` por `ReentrantLock` em código com virtual threads.

## Os locks do `java.util.concurrent`

| Lock | O que adiciona | Quando usar |
| --- | --- | --- |
| `ReentrantLock` | `tryLock` com timeout, aquisição interrompível, várias condições, justiça opcional | Quando esperar para sempre não é aceitável |
| `ReentrantReadWriteLock` | Vários leitores ao mesmo tempo ou um único escritor | Muita leitura, escrita rara, e leituras demoradas |
| `StampedLock` | Leitura otimista sem bloquear | Leitura muito frequente e curta; API mais difícil, não reentrante |
| `Semaphore` | Limita quantas threads acessam um recurso ao mesmo tempo | Não é exclusão mútua: é limite de concorrência (aula 3.7) |

```java
private final ReentrantLock lock = new ReentrantLock();

void transferir(Conta origem, Conta destino, BigDecimal valor) throws InterruptedException {
    if (!lock.tryLock(500, TimeUnit.MILLISECONDS)) {
        throw new IllegalStateException("não foi possível obter o lock");   // em vez de esperar para sempre
    }
    try {
        origem.debitar(valor);
        destino.creditar(valor);
    } finally {
        lock.unlock();                 // sempre no finally
    }
}
```

**`synchronized` ou `ReentrantLock`?** Comece com `synchronized`: é mais simples e não há como esquecer o `unlock`. Use `ReentrantLock` quando precisar de algo que ele oferece: timeout, interrupção, várias condições de espera. Um lock de leitura e escrita só compensa se as leituras são realmente demoradas e muito mais frequentes que as escritas; caso contrário, o custo extra dele supera o ganho.

**Justiça (*fairness*):** um lock justo atende as threads na ordem de chegada, evitando que uma espere para sempre (aula 3.9), mas reduz muito o throughput. O padrão (não justo) é o certo na maioria dos casos.

## Regras de ouro

1. **Seção crítica pequena:** segure o lock só pelo tempo estritamente necessário. Prepare os dados fora do lock e faça dentro só a alteração do estado compartilhado.
2. **Nada de I/O segurando lock** (chamadas HTTP, consultas lentas), se puder evitar. Uma chamada que demora 2 segundos transforma o lock numa fila de 2 segundos para todas as outras threads.
3. **Ordem fixa** ao adquirir vários locks, para evitar deadlock (por exemplo, sempre pelo ID da conta em ordem crescente; aula 3.9).
4. **Não chame código desconhecido** (callbacks, listeners, métodos que podem ser sobrescritos) segurando um lock: você não sabe o que ele vai travar.
5. **Lock privado:** `synchronized` num método de instância trava o próprio objeto (`this`); qualquer outro código que sincronize no mesmo objeto disputa o mesmo lock, inclusive código fora da sua classe. Prefira um campo `private final Object lock = new Object()`.

## Locks só valem dentro de um processo

Um `synchronized` protege a memória **de uma instância** do serviço. Com duas réplicas, cada uma tem o seu lock, e as duas podem processar a mesma fatura ao mesmo tempo. Para coordenar entre instâncias, use o banco (locks otimistas, `SELECT ... FOR UPDATE`, `SKIP LOCKED`; tópico 7) ou, com muito cuidado, um lock distribuído (aula 10.9). Em serviços de backend, essa é a situação mais comum, e muitos bugs vêm de achar que um `synchronized` resolve.

## Custos

Um lock disputado faz as threads esperarem; com muita disputa, um serviço com 16 núcleos pode se comportar como se tivesse um. Sintomas: CPU baixa, latência alta, thread dumps com muitas threads `BLOCKED` no mesmo lugar. As saídas: reduzir a seção crítica, dividir o lock (um por conta em vez de um global), usar estruturas concorrentes (aula 3.4) ou eliminar o estado compartilhado.

**Exercício:** implemente uma classe `Conta` com saldo e o método `transferir(origem, destino, valor)` correto sob concorrência, sem deadlock quando duas threads transferem em sentidos opostos ao mesmo tempo. Prove com um teste de 1.000 transferências concorrentes que o saldo total nunca muda.

- [ ] Sei quando `synchronized` basta e quando usar `ReentrantLock`
- [ ] Sei as cinco regras de ouro com locks
- [ ] Sei evitar deadlock com ordem fixa de aquisição
- [ ] Sei por que locks em memória não protegem entre instâncias do serviço
- [ ] Sei reconhecer sintomas de disputa de lock

---

[← 3.2 Java Memory Model](02-java-memory-model.md) · [← Índice](README.md) · [3.4 Atomics e coleções concorrentes →](04-atomics-e-colecoes-concorrentes.md)

# 2.7 Benchmarks com JMH

Um microbenchmark mede o tempo de um trecho pequeno de código, para responder perguntas como "qual destas duas implementações é mais rápida?". Parece simples: um laço com `System.nanoTime()` antes e depois. Mas os resultados assim costumam estar errados, às vezes por ordens de grandeza, porque o JIT (aula 2.3) trabalha contra você.

## Por que benchmarks ingênuos mentem

- **Dead code elimination:** se o resultado do cálculo não é usado, o JIT pode remover o cálculo inteiro, e você mede o nada.
- **Constant folding:** se as entradas são constantes, o resultado é calculado uma vez em tempo de compilação.
- **Warm-up:** as primeiras iterações rodam interpretadas ou com código pouco otimizado.
- **Perfil contaminado:** medir várias coisas no mesmo processo faz o JIT otimizar para o caso que rodou primeiro, prejudicando os seguintes.
- **Otimizações de laço:** o JIT pode desenrolar ou até eliminar o laço que você escreveu para repetir a medição.
- **Ruído:** GC no meio da medição, outros processos na máquina, frequência variável da CPU.

## O JMH

O **JMH** (*Java Microbenchmark Harness*), ferramenta da própria equipe do OpenJDK, resolve esses problemas: faz warm-up, roda cada benchmark em processos separados (*forks*), usa o `Blackhole` para "consumir" resultados e impedir que sejam eliminados, controla o laço de repetição e calcula o erro estatístico.

```java
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime) @OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5) @Measurement(iterations = 5) @Fork(2)
public class ConcatBenchmark {
    @Param({"10", "1000"}) int n;

    @Benchmark
    public void concatenacao(Blackhole bh) {
        String s = "";
        for (int i = 0; i < n; i++) s += i;     // cria uma String nova a cada volta
        bh.consume(s);
    }

    @Benchmark
    public void stringBuilder(Blackhole bh) {
        var sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(i);
        bh.consume(sb.toString());
    }
}
// Rodar: mvn package && java -jar target/benchmarks.jar
```

Conceitos que você vai usar:

- **Modos:** `AverageTime` (tempo médio por operação), `Throughput` (operações por segundo), `SampleTime` (distribuição, com percentis) e `SingleShotTime` (uma execução, útil para medir custo frio).
- **`@State` e escopos:** onde ficam os dados do benchmark. `Scope.Benchmark` compartilha entre threads; `Scope.Thread` dá uma cópia por thread.
- **`@Setup`:** prepara dados fora da medição. Gerar a lista de 10.000 faturas dentro do método medido mede a geração, não o algoritmo.
- **`@Param`:** roda o mesmo benchmark com tamanhos diferentes. Algoritmos mudam de comportamento com o tamanho; medir só um tamanho engana.
- **Retornar o valor** do método `@Benchmark` tem o mesmo efeito que `bh.consume(...)`.
- **Profilers do JMH:** `-prof gc` mostra quantos bytes cada operação aloca (muitas vezes a diferença real entre duas implementações), e `-prof stack` mostra onde o tempo vai.

## Interpretando os resultados

O JMH informa a média **e** o erro (intervalo de confiança). Se as diferenças entre duas opções estão dentro da margem de erro, não há diferença. Rode numa máquina sem outros processos pesados, e desconfie de resultados bons demais (às vezes o benchmark não mede o que você acha).

O JMH fica num módulo Maven separado do código de produção, normalmente com o plugin `maven-shade-plugin` gerando um jar executável. Não rode benchmarks como parte dos testes do CI comum: eles são lentos e sensíveis a ruído.

## Quando usar microbenchmark e quando não

Microbenchmarks respondem perguntas **pequenas** e **isoladas**. Eles são úteis quando o profiler (aula 2.5) já mostrou que um trecho específico é o gargalo, e você quer comparar alternativas para ele. São inúteis para otimizar código que não aparece no profiler: ganhar 50 nanossegundos numa formatação que roda uma vez por requisição de 80 ms não muda nada.

Para a pergunta "o serviço aguenta a carga?", use teste de carga (aula 2.6). Um resultado de microbenchmark também não se transfere diretamente para produção: lá, o código roda junto com GC, outras threads, cache da CPU disputado e dados diferentes.

**Exercício:** escreva um benchmark ingênuo com `nanoTime` comparando `ArrayList` e `LinkedList` para acesso por índice, e o mesmo com JMH. Compare os números e explique a diferença. Depois faça um benchmark de duas formas de formatar dinheiro (`String.format` vs `DecimalFormat` reutilizado).

- [ ] Sei por que benchmarks ingênuos mentem
- [ ] Sei escrever, rodar e interpretar um benchmark com JMH, incluindo o erro
- [ ] Sei usar `@Setup`, `@Param` e o profiler de alocação (`-prof gc`)
- [ ] Sei quando usar microbenchmark e quando usar teste de carga

---

[← 2.6 Metodologia de performance](06-metodologia-de-performance.md) · [← Índice](README.md) · [2.8 Inicialização rápida →](08-inicializacao-rapida.md)

# 2.3 JIT e warm-up

A JVM não executa código de máquina compilado de antemão. Ela começa **interpretando** o bytecode, o que é lento, e compila para código nativo só o que realmente importa, enquanto o programa roda (*just-in-time*). Isso explica por que um serviço Java é lento logo depois de subir e fica rápido depois de alguns minutos, e por que, depois de aquecido, o Java consegue desempenho comparável ao de linguagens compiladas de antemão.

## Compilação em camadas

Enquanto interpreta, a JVM coleta estatísticas: quais métodos são chamados com frequência, quais tipos concretos aparecem em cada chamada, quais ramos de `if` são tomados. Com isso:

1. Métodos "quentes" são compilados primeiro pelo **C1**, que compila rápido e otimiza pouco, ainda coletando perfil.
2. Os mais quentes de todos são compilados depois pelo **C2**, que compila devagar e otimiza agressivamente **usando o perfil real** da execução.

Isso se chama compilação em camadas (*tiered compilation*). Laços muito longos dentro de um método que ainda está sendo interpretado podem ser trocados por código compilado no meio da execução (*on-stack replacement*), sem esperar o método terminar.

O ponto-chave: o C2 otimiza para **o que a aplicação está fazendo de verdade**, algo que um compilador que roda antes da execução não consegue saber.

## As otimizações que mais importam

- **Inlining:** copia o corpo de métodos pequenos para dentro de quem os chama, eliminando o custo da chamada e abrindo espaço para outras otimizações. Getters, setters e métodos curtos praticamente desaparecem. Por isso não vale a pena "otimizar" removendo métodos pequenos: o JIT já faz isso, e o código fica pior para ler.
- **Escape analysis:** se um objeto nunca sai do método (não é retornado nem guardado num campo), ele pode nem ser alocado no heap; os campos viram variáveis locais. É por isso que muitos objetos temporários (um `Optional`, um iterador) custam quase nada.
- **Otimização especulativa:** se uma chamada de interface sempre recebeu o mesmo tipo concreto, o C2 a trata como chamada direta e faz inlining. Se outro tipo aparecer, o código é **desotimizado** (volta para o interpretador) e recompilado. Chamadas que recebem um ou dois tipos são rápidas; chamadas que recebem muitos tipos diferentes (*megamórficas*) não podem ser otimizadas assim.
- **Eliminação de checagens** de limites de array e de nulos, quando o compilador prova que são desnecessárias.
- **Remoção de código morto e desenrolamento de laços.**

## O custo: o warm-up

Consequência prática: um serviço recém-iniciado responde mais devagar nos primeiros segundos ou minutos, e usa mais CPU nesse período (o próprio JIT consome CPU para compilar). Em deploys e no autoscaling, isso aparece como picos de latência justamente quando há mais carga. Também explica por que limites de CPU muito baixos prejudicam o Java: o JIT disputa CPU com a aplicação.

Outras armadilhas do JIT:

- **Testes de desempenho sem aquecimento** medem o interpretador, não o código real (aula 2.7).
- **Desotimizações em massa** podem acontecer quando um caminho raro de código passa a ser comum (por exemplo, quando um tipo novo aparece numa chamada antes monomórfica). Aparecem como picos de latência sem mudança de carga.
- **Code cache cheio** desliga o JIT, com queda forte de desempenho (aula 2.1).

## Mitigações para o warm-up

1. **Readiness probe** que só libera tráfego após um aquecimento (por exemplo, chamando os fluxos principais internamente na inicialização). Para o C2 entrar em ação, o caminho quente precisa rodar **dezenas de milhares de vezes** (os limiares padrão do HotSpot ficam na casa de 5.000 invocações, ou 15.000 contando as voltas de laço); algumas centenas de chamadas quase não mudam nada. O ganho é parcial: o aquecimento sintético raramente cobre todos os tipos e ramos do tráfego real. Confirme com `-XX:+PrintCompilation` ou com o JFR se os métodos chegaram à camada 4 (C2). Cuidado com efeitos colaterais: o aquecimento deve usar operações de leitura ou dados de teste, nunca criar cobranças ou enviar e-mails de verdade.
2. **Rampa gradual de tráfego** no load balancer para pods novos (*slow start*).
3. **Cache de AOT, CDS e CRaC** (aula 2.8), para começar já com classes carregadas e, no Java 25, com perfis de execução de um "treino" anterior, encurtando o aquecimento. Atenção: no Java 25 o cache de AOT é incompatível com o ZGC (o JEP 516 resolve isso no Java 26); detalhes na aula 2.8.

## Observando o JIT

```bash
# Ver o JIT em ação: cada linha é um método sendo compilado (o número indica a camada)
java -XX:+PrintCompilation -jar app.jar | head -50
```

O JFR (aula 2.5) também registra compilações e desotimizações, e é a forma mais prática de investigar em produção.

## Vantagens e desvantagens do modelo JIT

| Vantagens | Desvantagens |
| --- | --- |
| Otimiza com base no comportamento real da aplicação | Desempenho ruim no início (warm-up) |
| Pode desfazer e refazer otimizações se o comportamento muda | Consome CPU e memória para compilar |
| Desempenho de pico muito alto em serviços de longa duração | Desempenho menos previsível nos primeiros minutos |

Para serviços que rodam por horas ou dias, o JIT é uma vantagem. Para processos curtos (funções serverless, ferramentas de linha de comando), o custo do aquecimento domina, e a compilação antecipada (aula 2.8) faz mais sentido.

**Exercício:** meça a latência de um endpoint nas primeiras 1.000 requisições após o start e depois de 50.000 requisições. Faça um gráfico simples. Em seguida implemente um aquecimento na inicialização (um `ApplicationRunner` que chama o fluxo principal algumas dezenas de milhares de vezes antes de a readiness ficar verde) e compare. Use o `-XX:+PrintCompilation` para ver se o fluxo chegou ao C2 e se o ganho apareceu nas primeiras 1.000 requisições reais.

- [ ] Sei explicar interpretação, C1, C2 e compilação em camadas
- [ ] Sei o que são inlining, escape analysis e desotimização
- [ ] Sei por que métodos pequenos não custam desempenho
- [ ] Sei mitigar o pico de latência após deploy sem efeitos colaterais no aquecimento, e por que poucas centenas de chamadas não bastam

**Versões verificadas em nov/2026:** Java 25 (perfis de método no cache de AOT, JEP 515); no Java 25 o cache de AOT não é compatível com o ZGC (compatível a partir do Java 26, JEP 516)

---

[← 2.2 Garbage collection](02-garbage-collection.md) · [← Índice](README.md) · [2.4 JVM em containers →](04-jvm-em-containers.md)

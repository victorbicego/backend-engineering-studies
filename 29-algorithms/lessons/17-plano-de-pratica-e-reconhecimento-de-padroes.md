# 29.17 Plano de prática e reconhecimento de padrões

Resolver 500 problemas sem método rende menos do que resolver 100 com método. O objetivo é que, ao ler um enunciado novo, você reconheça o padrão em um ou dois minutos. Esta tabela resume as aulas anteriores:

| Sinal no enunciado | Padrão provável | Aula |
| --- | --- | --- |
| Array ordenado; pares ou trios com uma condição | Dois ponteiros, busca binária | 29.3, 29.7 |
| Subarray ou substring contíguo com uma condição | Janela deslizante | 29.3 |
| "Quantos subarrays com soma k", somas de intervalos | Soma de prefixo com HashMap | 29.3 |
| "Já vi isto?", contagem, agrupamento | HashMap ou HashSet | 29.4 |
| Aninhamento, desfazer, "próximo maior/menor" | Pilha, pilha monotônica | 29.6 |
| "Menor valor X que torna possível..." | Busca binária na resposta | 29.7 |
| Intervalos, agendas, sobreposições | Ordenar e varrer, ou guloso | 29.8, 29.14 |
| "Todas as combinações / permutações / partições" | Backtracking | 29.9 |
| Hierarquias, árvores, "por nível" | DFS recursiva ou BFS | 29.10 |
| "Os k maiores / menores / mais frequentes", mediana | Heap | 29.11 |
| Mapa, grade, rede, "ilhas", conexões | Grafo: DFS ou BFS | 29.12 |
| Dependências, pré-requisitos, ordem de execução | Ordenação topológica | 29.12 |
| Menor caminho com pesos | Dijkstra | 29.12 |
| Grupos que se juntam, "estão conectados?" | Union-Find | 29.12 |
| "De quantas formas", "mínimo/máximo" com escolhas | Programação dinâmica | 29.13 |
| Prefixos de palavras, autocompletar | Trie | 29.15 |
| "Projete uma estrutura com operações em O(1)" | Combinar HashMap com lista ou heap | 29.16 |

**E se um problema não se encaixar em nenhum padrão?** Volte ao método da aula 29.1: força bruta primeiro, depois procure o gargalo dela. O gargalo quase sempre aponta o padrão ("estou procurando o complemento num laço" leva ao hashing; "estou recalculando a soma da janela" leva à janela deslizante; "estou recalculando os mesmos subproblemas" leva à programação dinâmica). A tabela é um atalho, não um substituto para o raciocínio.

**Cronograma sugerido**, com 2 a 3 horas por semana durante cerca de 20 semanas (cerca de 3 problemas por semana, mais revisões):

| Semanas | Conteúdo |
| --- | --- |
| 1 e 2 | Aulas 29.1 a 29.4: método, complexidade, arrays, strings e hashing |
| 3 e 4 | Aulas 29.5 a 29.7: listas ligadas, pilhas e filas, busca binária |
| 5 e 6 | Aulas 29.8 e 29.9: ordenação, intervalos, backtracking |
| 7 a 9 | Aulas 29.10 e 29.11: árvores e heaps |
| 10 a 12 | Aula 29.12: grafos |
| 13 a 15 | Aulas 29.13 e 29.14: programação dinâmica e gulosos |
| 16 | Aulas 29.15 e 29.16: tries, bits e projeto de estruturas |
| 17 a 20 | Revisão mista: problemas sorteados de todos os padrões, com tempo marcado, e simulações de entrevista |

**Técnicas que aceleram o aprendizado:**

- **Tempo limite:** até 25 minutos tentando sozinho. Se não sair, estude a solução de referência, entenda a ideia, e **reescreva sem olhar** no mesmo dia.
- **Repetição espaçada:** refaça cada problema que você não resolveu sozinho depois de 3 dias, de 1 semana e de 1 mês. Uma planilha simples (problema, padrão, data, resolvi sozinho?, próxima revisão) organiza isso.
- **Explique em voz alta, em inglês**, como na entrevista. Pelo menos uma vez por semana, grave-se.
- **Simulações de entrevista** nas últimas semanas, com colegas ou em plataformas como Hello Interview e Exponent: um entrevistador de verdade revela hábitos que você não percebe sozinho.
- **Escreva os testes** dos seus exercícios com JUnit no repositório de estudos: além de verificar, treina pensar nos casos de borda.

**Dicas de Java para entrevistas:**

```java
// Overflow: int vai só até cerca de 2,1 bilhões
int meio = lo + (hi - lo) / 2;              // não (lo + hi) / 2
long soma = (long) a * b;                    // converta ANTES de multiplicar

// Integer com == compara referências: funciona por acaso entre -128 e 127, e falha acima disso
Integer x = 1000, y = 1000;
boolean errado = x == y;                     // false!
boolean certo = x.equals(y);                 // ou compare como int

// Atalhos úteis
map.getOrDefault(k, 0);  map.merge(k, 1, Integer::sum);  map.computeIfAbsent(k, kk -> new ArrayList<>());
Arrays.fill(dp, -1);  Arrays.sort(a);  int[] copia = Arrays.copyOf(a, a.length);
char c = 'd'; int indice = c - 'a';          // 3
String.valueOf(chars); new StringBuilder().append(x).reverse().toString();
List.of(1, 2, 3);  // imutável: não aceita add
```

Casos de borda para testar sempre: entrada vazia; um único elemento; todos os elementos iguais; valores negativos e zero; valores muito grandes (overflow); entrada já ordenada ou em ordem inversa; duplicatas.

**Exercício:** monte a planilha de acompanhamento com os problemas de todas as aulas deste tópico, marque um horário fixo semanal para praticar, e faça uma simulação de entrevista no fim de cada mês, registrando o que melhorar.

- [ ] Reconheço o padrão provável de um problema novo em poucos minutos
- [ ] Tenho um cronograma e uma planilha de repetição espaçada
- [ ] Fiz pelo menos três simulações de entrevista antes de aplicar para vagas
- [ ] Sei partir do gargalo da força bruta quando não reconheço o padrão

---

[← 29.16 Projetar estruturas de dados](16-projetar-estruturas-de-dados.md) · [← Índice](README.md)

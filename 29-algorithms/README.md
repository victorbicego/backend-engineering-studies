# 29 — Algorithms and data structures

Phase 6 — Deep dives and the job market. This folder is a Maven module; so far only some lessons have code (see Code below).

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You recognise the pattern of a new problem within a few minutes. The aim is to pass the coding rounds of senior interviews with confidence and to use the right data structures day to day, recognising patterns instead of memorising solutions.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 29.1 | Como as entrevistas de código funcionam | — | ⬜ |
| 29.2 | Complexidade e as coleções do Java | — | ⬜ |
| 29.3 | Arrays e strings: dois ponteiros, janela deslizante e somas de prefixo | — | ⬜ |
| 29.4 | Hashing | `TwoSum.java` | ✅ |
| 29.5 | Listas ligadas | — | ⬜ |
| 29.6 | Pilhas e filas | — | ⬜ |
| 29.7 | Busca binária | — | ⬜ |
| 29.8 | Ordenação | — | ⬜ |
| 29.9 | Recursão e backtracking | — | ⬜ |
| 29.10 | Árvores | — | ⬜ |
| 29.11 | Heaps e filas de prioridade | — | ⬜ |
| 29.12 | Grafos | — | ⬜ |
| 29.13 | Programação dinâmica | — | ⬜ |
| 29.14 | Algoritmos gulosos | — | ⬜ |
| 29.15 | Tries e manipulação de bits | — | ⬜ |
| 29.16 | Projetar estruturas de dados | `LruCache.java` | 🟨 |
| 29.17 | Plano de prática e reconhecimento de padrões | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

### How solutions are organised
One file per problem, named after the problem. The Javadoc states the pattern, the time and space complexity and the naive solution.
One test class per problem, with edge cases (empty, single element, duplicates, negatives).

### Patterns
| Pattern | Lesson | Problems | Status |
|---------|--------|----------|--------|
| Hash map | 29.4 | [`TwoSum`](src/main/java/dev/backendstudies/algorithms/TwoSum.java) | ✅ |
| Two pointers | 29.3 | | ⬜ |
| Sliding window | 29.3 | | ⬜ |
| Prefix sums | 29.3 | | ⬜ |
| Linked lists | 29.5 | | ⬜ |
| Stack / queue | 29.6 | | ⬜ |
| Binary search | 29.7 | | ⬜ |
| Sorting and intervals | 29.8 | | ⬜ |
| Recursion / backtracking | 29.9 | | ⬜ |
| Trees (DFS/BFS) | 29.10 | | ⬜ |
| Heap / top-k | 29.11 | | ⬜ |
| Graphs (BFS, topological sort, Dijkstra, Union-Find) | 29.12 | | ⬜ |
| Dynamic programming | 29.13 | | ⬜ |
| Greedy | 29.14 | | ⬜ |
| Tries and bit manipulation | 29.15 | | ⬜ |
| Data structure design | 29.16 | [`LruCache`](src/main/java/dev/backendstudies/algorithms/LruCache.java) | 🟨 |

### Practice rule
Time-box 30–40 minutes, think out loud in English as in an interview, and only then look at a solution. Revisit the problem one week later.

## Exercises
- [ ] Solve at least 3 problems per pattern listed above, with tests.
- [ ] Implement an LRU cache from scratch (HashMap + doubly linked list).
- [ ] Explain the time and space complexity of every solution out loud, in English.
- [ ] Do timed sessions (30–40 min) and revisit each problem one week later.

## Interview questions
Questions I can already answer on this topic, with a short answer.

## References
-

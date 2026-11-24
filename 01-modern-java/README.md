# 01 — Modern Java

Phase 1 — Senior engineering fundamentals. This folder is a Maven module with the examples listed under Code below (so far only lessons 1.1 and 1.2 have code). The code snippets in the lessons are checked by a snippets module that is still to be created.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can explain why sealed classes make code safer than an open hierarchy. The aim is to write 2026 Java, not Java 8 with new syntax: use the recent language features to model the domain with more safety and less code.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 1.1 | Records | [`Money.java`](src/main/java/dev/backendstudies/modernjava/Money.java) | 🟨 |
| 1.2 | Sealed classes e interfaces | [`DebtEvent.java`](src/main/java/dev/backendstudies/modernjava/DebtEvent.java) | 🟨 |
| 1.3 | Pattern matching | — | ⬜ |
| 1.4 | Data-oriented programming | — | ⬜ |
| 1.5 | Streams avançado | — | ⬜ |
| 1.6 | Optional | — | ⬜ |
| 1.7 | Outros recursos do dia a dia | — | ⬜ |
| 1.8 | Versões e LTS | — | ⬜ |
| 1.9 | Generics na prática | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Model the states of a collection case (open, in negotiation, paid, cancelled) with sealed interfaces and records, handling every state with an exhaustive switch.
- [ ] Rewrite an old class from your own code using records and pattern matching and compare both versions.
- [ ] Write a custom collector that groups and sums values in a single pass.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- What is the difference between a record and a class with Lombok `@Value`?
- Why do sealed classes make code safer as it evolves?
- When would you not use Streams?
- What changes when you migrate a production service from Java 17 to 21?

## References
-

# 16 — Infrastructure as code

Phase 3 — Infrastructure and operations. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You review a `terraform plan` and understand the impact of each change. The aim is that all infrastructure is reproducible, reviewed in pull requests and changed safely, with no console clicking.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 16.1 | Por que infraestrutura como código | — | ⬜ |
| 16.2 | Declarativo versus imperativo | — | ⬜ |
| 16.3 | Terraform básico | — | ⬜ |
| 16.4 | Estado | — | ⬜ |
| 16.5 | Módulos | — | ⬜ |
| 16.6 | Ambientes | — | ⬜ |
| 16.7 | Segurança e qualidade | — | ⬜ |
| 16.8 | IaC no CI/CD | — | ⬜ |
| 16.9 | Alternativas e GitOps | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Recreate the whole AWS infrastructure from the previous topic with Terraform.
- [ ] Destroy and recreate everything with one command to prove it is reproducible.
- [ ] Organise the code in reusable modules (network, database, service).

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How do you organise Terraform for several environments?
- What happens if two people run `apply` at the same time?
- Someone changed a resource directly in the console. How do you find out and fix it?
- Terraform or CDK? When each?

## References
-

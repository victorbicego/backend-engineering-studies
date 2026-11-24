# 15 — Cloud (AWS)

Phase 3 — Infrastructure and operations. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You pass the AWS Solutions Architect – Associate exam (check the current exam version on aws.amazon.com/certification). The aim is to design and operate systems on AWS choosing the right services, with security, high availability and costs under control.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 15.1 | Fundamentos | — | ⬜ |
| 15.2 | IAM | — | ⬜ |
| 15.3 | Redes (VPC) | — | ⬜ |
| 15.4 | Computação | — | ⬜ |
| 15.5 | Armazenamento | — | ⬜ |
| 15.6 | Bancos gerenciados | — | ⬜ |
| 15.7 | Integração entre serviços | — | ⬜ |
| 15.8 | Borda e entrada de tráfego | — | ⬜ |
| 15.9 | Operação e segurança | — | ⬜ |
| 15.10 | Arquitetura, resiliência e custos | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Deploy the integrator project to AWS with RDS in a private subnet, within a budget (AWS Budgets). Accounts created since July 2025 get credits (up to US$ 200, for up to 6 months) instead of the classic 12-month free tier, and NAT Gateway, ALB and RDS Multi-AZ cost money anyway: destroy the resources afterwards.
- [ ] Configure least-privilege IAM for each service.
- [ ] Implement an asynchronous flow with SQS + Lambda.
- [ ] Estimate the monthly cost with the AWS Pricing Calculator.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How would you design a highly available web service on AWS?
- SQS or Kafka (MSK)? When each?
- What is the difference between a security group and a NACL?
- How would you cut a team's AWS bill by 30%?

## References
-

# 19 — Security

Phase 3 — Infrastructure and operations. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You spot security risks in design reviews before they become bugs. The aim is to design secure systems from the start and to identify risks in design and code reviews, especially with personal and financial data.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 19.1 | Princípios | — | ⬜ |
| 19.2 | OWASP Top 10 e API Security Top 10 | — | ⬜ |
| 19.3 | OAuth2 e OpenID Connect | — | ⬜ |
| 19.4 | Tokens e JWT | — | ⬜ |
| 19.5 | Comunicação entre serviços | — | ⬜ |
| 19.6 | Gestão de segredos | — | ⬜ |
| 19.7 | Criptografia | — | ⬜ |
| 19.8 | Cadeia de suprimentos | — | ⬜ |
| 19.9 | Threat modeling | — | ⬜ |
| 19.10 | Privacidade e regulação | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Find and fix vulnerabilities in OWASP Juice Shop.
- [ ] Implement OpenID Connect login with Keycloak and Spring Security.
- [ ] Write a STRIDE threat model of the integrator project.
- [ ] Add vulnerable-dependency scanning (OWASP Dependency-Check or Trivy) to the pipeline.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- Explain the authorization code flow with PKCE.
- How would you protect an API against access to other users' resources?
- Where and how do you keep a service's secrets in Kubernetes?
- What GDPR precautions does a service that stores debtor data need?

## References
-

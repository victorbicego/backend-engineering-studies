# 14 — Containers and Kubernetes

Phase 3 — Infrastructure and operations. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You can debug a pod that does not start. The aim is to run Java services on Kubernetes reliably and to diagnose problems in the cluster on your own.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 14.1 | Containers por dentro | — | ⬜ |
| 14.2 | Imagens Java de qualidade | — | ⬜ |
| 14.3 | Objetos básicos do Kubernetes | — | ⬜ |
| 14.4 | Requests e limits | — | ⬜ |
| 14.5 | Probes | — | ⬜ |
| 14.6 | Ciclo de vida e deploys sem perda | — | ⬜ |
| 14.7 | Escala automática | — | ⬜ |
| 14.8 | Outros tipos de workload | — | ⬜ |
| 14.9 | Helm e Kustomize | — | ⬜ |
| 14.10 | Depuração | — | ⬜ |
| 14.11 | Segurança no Kubernetes | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Shrink a Spring Boot Docker image as much as possible (multi-stage, layered jars, slim base image).
- [ ] Deploy 3 services to a local cluster (kind or minikube) with Helm.
- [ ] Configure wrong probes on purpose, watch the restart loop, then fix it.
- [ ] Configure an HPA and generate load to see autoscaling working.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- What is the difference between a liveness and a readiness probe? What should each check?
- How do you configure memory for a Java application in a container?
- A pod is in CrashLoopBackOff. What are your steps?
- How do you make sure deployments do not drop requests?

## References
-

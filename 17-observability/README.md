# 17 — Observability

Phase 3 — Infrastructure and operations. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You find what is wrong in production quickly and alert on user symptoms. The aim is to know whether the system is healthy from the user's point of view and, when it is not, to find the cause in minutes, not hours.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 17.1 | Monitoramento versus observabilidade | — | ⬜ |
| 17.2 | Logs estruturados | — | ⬜ |
| 17.3 | Métricas | — | ⬜ |
| 17.4 | RED, USE e os quatro sinais de ouro | — | ⬜ |
| 17.5 | Tracing distribuído | — | ⬜ |
| 17.6 | Correlação | — | ⬜ |
| 17.7 | SLI, SLO e error budget | — | ⬜ |
| 17.8 | Alertas | — | ⬜ |
| 17.9 | Gestão de incidentes | — | ⬜ |
| 17.10 | Profiling contínuo | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Instrument 3 services with OpenTelemetry and follow one trace across all of them in Jaeger or Grafana Tempo.
- [ ] Build a RED dashboard (rate, errors, duration) in Grafana.
- [ ] Define SLOs for a service (e.g. 99.9% of requests under 300 ms) and configure burn-rate alerts.
- [ ] Write a fictional postmortem for an incident using your dashboards.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How do you define the SLO of a service?
- Users complain about slowness, but the dashboards are green. What could be happening?
- What is the difference between logs, metrics and traces, and when do you use each?
- How do you reduce a team's alert fatigue?

## References
-

# 11 — Caching

Phase 2 — Distributed systems. Most of the code for this topic goes into the integrator project, [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform). Keep notes and small isolated experiments here.

Full lesson material, one file per lesson (in Portuguese): [lessons/](lessons/README.md).

## Goal
You know when a cache helps and how it can serve wrong data. The aim is to use caching for performance without creating stale-data bugs, and to know when not to use it.

## Lessons
| Lesson | Subject | Code | Status |
|--------|---------|------|--------|
| 11.1 | Quando cachear | — | ⬜ |
| 11.2 | Estratégias de cache | — | ⬜ |
| 11.3 | Invalidação | — | ⬜ |
| 11.4 | Políticas de remoção | — | ⬜ |
| 11.5 | Problemas clássicos | — | ⬜ |
| 11.6 | Cache local versus distribuído | — | ⬜ |
| 11.7 | Redis a fundo | — | ⬜ |
| 11.8 | Spring Cache | — | ⬜ |
| 11.9 | Cache HTTP e CDN | — | ⬜ |

## Notes
Explanations in my own words. If I cannot write it down, I have not understood it yet.

## Exercises
- [ ] Add a two-level cache (Caffeine + Redis) to a service and measure the gain.
- [ ] Simulate a cache stampede and solve it with a lock or early expiration.
- [ ] Use Redis structures for real cases: sorted sets for rankings, counters for rate limiting.

## Interview questions
Questions from the study plan, to answer out loud in English with a short answer of your own:

- How do you keep the cache and the database consistent?
- What is a cache stampede and how do you avoid it?
- Redis went down. What happens to your service?
- Local or distributed cache for configuration data? And for sessions?

## References
-

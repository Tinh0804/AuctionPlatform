---
name: engineering
description: "Enforce Clean DDD v3.0, pure Java Domain, direct DTOs/PaginatedResult, @ConfigurationProperties, and Frontend Soft Editorial UI standards."
type: rule
applies_when: [always]
priority: high
enforcement: flexible
---

# Engineering Standards

1. **Backend Architecture (Clean DDD v3.0):**
   - Strictly preserve `Presentation -> Application -> Domain <- Infrastructure`.
   - Keep `domain/` pure Java (no Spring, JPA, Hibernate, or Jackson annotations); core aggregates extend `AggregateRoot` and repositories extend `RepositoryPort`.
   - Controllers inject `port.in.*UseCase` only, return direct DTOs or 1-based `PaginatedResult<T>` (never legacy `APIResponse` or Spring `Page`), and route errors to RFC 9457 `ProblemDetail` (`GlobalExceptionHandle`).
   - Use typed `@ConfigurationProperties` records (never `@Value`).
2. **Code Craft & Scope:**
   - Apply DRY/KISS, small focused helpers, and early returns; preserve existing comments/docstrings unrelated to your changes.
   - Never add external Maven/npm dependencies without asking the user first.
   - Note any backwards-incompatible DTO or API change upfront.
3. **Frontend Design System (Soft Editorial):**
   - Preserve the established Soft Editorial palette (`#faf7f1` background, `#1c1815` foreground, `#e8e2d5`/`#d8d1c9` subtle borders, `#9A6A2F` accent), **`Nunito`** typography only, Bento Grid structure, GSAP motion/hover feedback, responsive mobile-first layouts (`375px`/`768px`/`1440px`), and `prefers-reduced-motion` support.
   - Follow `Frontend/src/{app,features,entities,pages,shared}` modular layout; avoid generic flat student-project UI.

---
name: git-and-commits
description: "Use Conventional Commits, small atomic changes on feature/fix branches, and clean working trees."
type: rule
applies_when: [always]
priority: normal
enforcement: flexible
---

# Git and Commit Standards

1. **Branching:** Always develop on descriptive `feat/*`, `fix/*`, `refactor/*`, or `docs/*` branches rather than committing directly to `main` or `develop`.
2. **Commit Format:** Use Conventional Commits: `<type>(<scope>): <summary>` (e.g., `fix(payment): enforce callback lock`, `refactor(auction): extract buy-now settlement`).
3. **Atomic Commits:** Group logically complete changes together with matching tests and `docs/update/` entries; do not mix unrelated changes or debug leftovers.

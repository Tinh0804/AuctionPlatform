---
name: repository-safety
description: "Protect main/master/develop branches, forbid unapproved deletions, and forbid unrequested git commits or pushes."
type: constraint
applies_when: [always]
priority: critical
enforcement: hard
on_violation: stop-and-escalate
---

# Repository Safety

1. **Protected Branches:** Never commit directly to, rewrite history (`--force`), or auto-merge into `main`, `master`, or `develop` without explicit user approval. Work on feature/fix branches.
2. **Commit & Push Gate:** Never run `git commit`, `git push`, `git merge`, or tag releases unless the user explicitly asks for that operation.
3. **Destructive Operations:** Never delete source files, database migrations, or directories (`rm`, deleting modules/tests) without explicit user approval or an approved plan covering those paths.
4. **Test Integrity:** Never skip, delete, or weaken existing unit or boundary tests (`ArchitectureBoundaryTest`) to make a build pass.

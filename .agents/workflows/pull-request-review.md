---
name: pull-request-review
description: "Perform thorough pre-push, PR diff, security, and architecture boundary review."
type: workflow
applies_when: [pr-review, pre-push-check]
priority: normal
enforcement: procedural
skills: [auction-prepush-review, code-reviewer, differential-review]
rules: [engineering, secure-coding, git-and-commits, communication-and-output]
constraints: [repository-safety, secrets-and-external-access, resource-budgets]
---

# Workflow: Pull Request & Pre-Push Review

1. **Load Checklist:** Load `.agents/skills/auction-prepush-review/SKILL.md` and inspect `git diff` / `git status`.
2. **Architecture & Security Audit:** Check module DAG compliance, Integration Event isolation, `@Version` + `FOR UPDATE` locks on money flows, RBAC + ownership guards, and zero leaked secrets.
3. **Verify Gates:** Run `cd Backend && mvn clean compile && mvn test` and `cd Frontend && npm run build`.
4. **Docs Sync Check:** Verify `docs/update/`, `docs/adr/`, or `docs/specs/` match any behavioral, schema, or contract changes.
5. **Findings Report:** Present prioritized findings (blocking vs non-blocking) with exact file links and observed test outputs.

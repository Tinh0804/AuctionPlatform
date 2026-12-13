---
name: plan
description: "Structured planning workflow: Brainstorm & Clarify -> Plan Approval -> Execute -> Verify -> Update Memory."
type: workflow
applies_when: [complex-task, architecture-change, ambiguous-request]
priority: normal
enforcement: procedural
skills: [auction-conventions, concise-planning, writing-plans]
rules: [engineering, secure-coding, communication-and-output]
constraints: [repository-safety, secrets-and-external-access, resource-budgets]
---

# Workflow: Structured Plan & Execute

1. **Load Context & Memory:** Read `.agents/constraints/*.md`, `.agents/rules/*.md`, `.agents/memory/{decisions,preferences}.md`, and relevant `docs/specs/` or `docs/architecture/`.
2. **Clarify (`/grill-me`):** If requirements, scope, or trade-offs are unclear, ask one focused multiple-choice question at a time (recommended option first) via `ask_question`.
3. **Present Plan:** Produce an atomic plan covering Understanding Lock, affected files, Approval Gates (`working-method.md`), and Verification commands. Wait for user confirmation before editing.
4. **Execute & Verify:** Follow `.agents/instructions/working-method.md` (Discover -> Implement -> Verify with `runbook.md`).
5. **Save Memory (With Consent):** After verification passes, ask whether non-obvious decisions or bugs should be recorded into `.agents/memory/decisions.md` (or `docs/adr/` / `docs/update/`).

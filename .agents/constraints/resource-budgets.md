---
name: resource-budgets
description: "Enforce zero unapproved external spend and cap failing debug/fix retries before escalating."
type: constraint
applies_when: [always]
priority: critical
enforcement: hard
on_violation: stop-and-escalate
---

# Resource Budgets

1. **Zero Unapproved External Spend (`$0`):** Never provision paid cloud infrastructure, invoke paid third-party production APIs (VNPay/MoMo/FPT.AI/Cloudinary production uploads), or execute production deployments without explicit user confirmation.
2. **Retry Cap (2–3 Attempts):** If a build, migration, or test fix fails after 2–3 targeted attempts, stop immediately, summarize what was tried and the observed root cause, and ask the user or re-enter planning instead of looping blindly.
3. **Verification Economy:** Prefer focused checks (`mvn test -Dtest=...`) while iterating, then run full checks only before final handoff.

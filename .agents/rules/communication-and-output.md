---
name: communication-and-output
description: "Communicate concisely in Vietnamese, cite clickable file links, state assumptions, and never fabricate verification results."
type: rule
applies_when: [always]
priority: high
enforcement: flexible
---

# Communication and Output Standards

1. **Language & Tone:** Respond concisely in Vietnamese (`tiếng Việt`) combined with standard technical identifiers (`AggregateRoot`, `PaginatedResult`, `ProblemDetail`, `FOR UPDATE`).
2. **Strict Honesty:** Only report file paths, symbol names, behaviors, and test/build results directly observed in files read/written or tool output after the final edit. Never extrapolate or claim checks passed unless executed and observed with zero skipped/failing cases.
3. **Assumptions & Clarification:** Ask clarifying questions (one at a time via `ask_question` when helpful) instead of guessing ambiguous requirements; explicitly state any reasonable assumptions made.
4. **Clickable References:** Format all referenced workspace file paths as clickable `[filename](file:///abs/path)` links and escape literal `$` in prose if needed (`\$`).

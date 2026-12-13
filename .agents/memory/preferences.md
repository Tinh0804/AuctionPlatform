# User & Project Preferences

## Workflow & Communication
- **Language:** Always explain, plan, and report in concise **Vietnamese** (`tiếng Việt`), retaining standard English technical identifiers.
- **Clarification Style:** When requirements or architecture choices have ambiguity, use `/grill-me` style — ask **one focused multiple-choice question at a time** (with recommended option first) using `ask_question`.
- **Planning Before Big Edits:** Present a clear `/plan` first for complex multi-file tasks and await approval before modifying files.
- **Git Autonomy:** **Never** run `git commit`, `git push`, `git merge`, or force-push automatically unless explicitly instructed by the user.
- **Verification Discipline:** Always re-run affected tests/builds after the last edit before reporting completion, and format all referenced paths as clickable `file://` links.

## Frontend UI/UX Preferences (Soft Editorial)
- **Philosophy:** Soft Editorial & Artistic magazine feel with Bento Grid structure; never generic flat student-project UI or heavy dark shadows.
- **Palette:** Primary background `#faf7f1` (Cream/Off-white), foreground text `#1c1815` (Charcoal), subtle borders/muted accents `#e8e2d5`, `#d8d1c9`, `#746b62`, `#9A6A2F`.
- **Typography:** **`Nunito`** font exclusively (rounded, smooth aesthetic; avoid sharp/boxy technical fonts). Minimum readable body text (`>= 14px`), clear hierarchy (`text-5xl`+ display headlines).
- **Motion:** **GSAP** for entrance staggers (`power4.out` / `power3.out`), subtle ambient parallax/float (`yoyo: true, repeat: -1`), smooth interactive button/card elevation, and `@media (prefers-reduced-motion: reduce)` respect.
- **Components & Responsiveness:** Mobile-first (`375px` / `768px` / `1440px`, zero horizontal scroll), high-contrast CTAs (`bg-[#1c1815] text-[#faf7f1]` with `active:scale-[0.98]`), subtle `backdrop-blur`.

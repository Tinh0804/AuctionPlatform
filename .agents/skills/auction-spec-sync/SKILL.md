---
name: auction-spec-sync
description: "Record Before/After behavioral updates in docs/update/ and keep docs/specs/, docs/architecture/, and docs/adr/ aligned with code changes."
---

# Auction Spec & Decision Sync

Use whenever a change modifies user behavior, auction pricing/anti-snipe rules, escrow/fees, RBAC permissions, statuses, error contracts, or system architecture.

## 1. Behavioral / Business Rule Change (`docs/update/`)
1. Copy `docs/update/_template.md` to `docs/update/<YYYYMMDDHHMMSS>-<module>.md` (timestamp in `Asia/Ho_Chi_Minh`, lowercase kebab-case module such as `auction`, `payment`, `identity`, `dispute`, `notification`).
2. Fill **Before**, **After**, affected `BR-xx` / `FR-xx` / `PERM-*` IDs from NotebookLM (indexed in `docs/specs/README.md`), API/DTO impact, and verification commands run.
3. Detailed module specs live centrally on NotebookLM `2839fe57-1272-416f-be14-419a6967a377` (`gemini-notebook-mcp`). Update `docs/specs/README.md` if module mappings change, and remind the user to sync spec updates to NotebookLM (do not mutate NotebookLM sources without explicit user confirmation per [docs/specs/README.md](../../../docs/specs/README.md)).

## 2. Architecture / Cross-Cutting Technical Decision (`docs/adr/` & `.agents/memory/decisions.md`)
- For major architecture, concurrency, persistence, security, or third-party integration decisions, add a new numbered file `docs/adr/adr-NNN-<short-title>.md` and list it in `docs/adr/README.md`.
- Record concise pitfalls and conventions in `.agents/memory/decisions.md`.
- If container topology, module DAG, event pipeline, or schema caching changed, update the single source in `docs/architecture/*.md` and `Backend/ARCHITECTURE.md`.

---
paths:
  - "**/*.md"
---

# Documentation rules

One fact lives in one file. Link to it from the others.

| Fact | File |
|---|---|
| What the app is, how to build it, where to look | `README.md` |
| Why, scope, product rules, open product questions | `docs/PRD.md` (never renumber its sections; test cases cite them as `§n`) |
| What each screen does today | `docs/FEATURES.md` |
| Code organization, data flow, persistence | `docs/ARCHITECTURE.md` |
| What tokens and shared components are for | `docs/DESIGN_SYSTEM.md` |
| Meaning of a term | `GLOSSARY.md` |
| A decision and its reason | `docs/adr/` |
| Manual test cases, driving the emulator | `docs/qa/` (never reuse a case ID) |
| How a ticket is dispatched, reviewed and merged | `docs/agents/`, and `.claude/skills/wave/SKILL.md` for models and capacity |
| Rules for writing code and docs | `.claude/rules/` |

- The code wins. Check paths, names, numbers and commands against it before writing them.
- Describe what is true now. No build history, status, ticket numbers or work lists: git and GitHub hold those.
- Delete before adding. Do not copy values that a source file already states.

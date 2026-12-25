---
paths:
  - "app/src/**/kotlin/**"
  - "buildSrc/**"
---

# Principles

When they conflict, the order is: correctness, `architecture.md`, `readability.md`, then these.

- **YAGNI.** Build what the ticket's acceptance criteria need. No option for a case that does not exist, no interface for a second implementation nobody scheduled, no "while I am here". The one interface that needs no second user is a contract in `domain/`.
- **KISS.** The simplest structure that passes the criteria and respects the layers. A plain function beats a class with one method, except a use case. Complexity has to buy something the reviewer can name.
- **Single responsibility.** You can say what a type does without "and".
- **Open/closed.** A new check, reminder or refusal is a new enum entry or sealed member the compiler walks you through, never an edit hunted down in five files.
- **DRY, with its caveat.** The same rule written twice is a defect. Two mappers that look alike today and will change for different reasons stay apart. Extract on the third copy, or on the first when it is a product rule.
- **Rebuild, never adapt.** Code that does not fit is replaced. No shims, no `Legacy*`, no flag that keeps two paths alive.

## Rejected

- Speculative generality: generics, event buses or base classes without two real users.
- A default that hides a missing value. Absence is a `null` or a sealed member the caller must handle.
- A swallowed exception. Keep the cause, or turn it into a named result.
- A check against a state the types already forbid.
- Performance work without a measurement in the ticket.

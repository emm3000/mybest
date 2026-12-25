---
paths:
  - "app/src/**/kotlin/**"
---

# Kotlin style rules

Kotlin official style. Detekt (`config/detekt/detekt.yml`) is the hard gate: `warningsAsErrors: true`, `maxIssues: 0`, autocorrect on.

## Comments

None, KDoc included. The three one-line exceptions are in `readability.md`, Comments.

## Functions

- About 20 lines for logic. A composable may be longer while it reads as one flat layout. The hard limits live in `config/detekt/detekt.yml`.
- At most 4 parameters without a default. A composable has no such limit: it takes named values, never a bag (`readability.md`, Pass values, not bags).
- One job per function. Prefer guard clauses over nested `if`.
- No nested functions: never declare `fun` inside another function or lambda. Precompute a collection, inline, extract a private method, or as a last resort a private top-level function.

## Types and files

- One public top-level `class` / `interface` / `object` / `enum` / `sealed` type per `.kt` file, named after the file and written first in it. A `State`, `Intent` and `Effect` each get their own file.
- Allowed in the same file: private or internal helpers used only by that file's type, and nested `companion object` / `object`. Test files may keep private fixtures.
- Moving a file: `git mv`, then confirm no duplicate class remains. *Why: copy-without-delete left duplicate classes.*

## Forbidden

- `!!`, `lateinit var` (except tests), `GlobalScope`, `runBlocking` in production code.
- Magic numbers: extract named constants. Hardcoded user-visible strings: use `stringResource()`.
- Dependencies instantiated inside a class.

## Naming

- Booleans start with `is`, `has`, `should`, `can`. Constants are `UPPER_SNAKE_CASE`. Classes are nouns, functions are verbs.
- Names reveal intent: `readability.md`, Names.

## Formatting and opt-ins

- `.editorconfig` enables trailing commas; keep them.
- `ExperimentalMaterial3Api`, `ExperimentalFoundationApi`, `ExperimentalCoroutinesApi` are opted in project-wide in `app/build.gradle.kts`. Do not add `@OptIn` for them.
- Versions live only in `gradle/libs.versions.toml`.

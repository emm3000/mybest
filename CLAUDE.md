# CLAUDE.md

MyBest is a personal Android app in Kotlin: one module, `app`, with Compose, Room, WorkManager and Koin. What it does, how to build it and where each thing lives: [README.md](README.md).

If a doc contradicts the code, the code wins. Fix the doc.

## Rules that never bend

- **No comments.** Rename or extract until the code says it. The three exceptions are in `.claude/rules/readability.md`.
- **`domain/` is pure Kotlin.** No Android, Room, WorkManager or Compose. To reach outward, it declares an interface that `data/` implements.
- **Time is injected.** Logic takes a `Clock`; it never calls `Clock.System.now()`.
- **Guards first.** Refusals and empty cases leave at the top, and the happy path is not nested.
- **The gate is green before every commit that changes code**, never skipped with `--no-verify`:
  `./gradlew :app:detekt :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin`
- **No AI attribution** in a commit, pull request, issue or comment. `scripts/mybest-trailer-check` blocks it in commits and pull requests.
- **Never push `main` from a worktree.** `scripts/mybest-push-check` blocks it. From the main checkout, push it only when the owner asks, or for the log commit that closes a wave.
- **English** for code, commits, issues and docs. Text the user reads is Spanish and lives in `app/src/main/res/values/strings.xml`.

## Detailed rules

Each file loads when you touch a path it covers. A peer session does not see Claude's memory of this project, so a rule it must follow is written here.

| File in `.claude/rules/` | Covers |
|---|---|
| `architecture.md` | Layers, what each may import, MVI, Koin |
| `readability.md` | The four questions a review asks of every file, names, folders, comments |
| `principles.md` | What to build, what to reject, which rule wins |
| `kotlin-style.md` | Functions, one type per file, forbidden constructs |
| `ui.md` | Container and presentational composables, theme, previews |
| `room.md` | Schema files, versions, migrations |
| `testing.md` | The gate, test-first, flows that loop on the clock, coverage |
| `verification.md` | The evidence each kind of change owes |
| `docs.md` | Which Markdown file owns which fact |

## Gradle

- Use JDK 17 and run from the repo root.
- One test: `./gradlew :app:testDebugUnitTest --tests "com.emm.mybest.SomeClassTest.someMethod"`.
- Detekt corrects as it runs, so it may modify files.
- For a daily APK use `:app:assembleQa`, which is a release without minification. Use `:app:assembleRelease` only when R8 matters.
- Signing and coverage exclusions: `buildSrc/CLAUDE.md`.

## Commits

The history of `main` is linear, and a person can review each commit.

- Conventional commits, one logical change each. Features, refactors, formatting and dependency bumps are separate commits.
- Every commit passes the gate on its own, so `git bisect` works.
- No `wip`, no `fix review`, no merge commits. Update a branch with `git rebase origin/main`.
- A defect found before the merge is folded into its commit: `git commit --fixup=<sha>`, `GIT_SEQUENCE_EDITOR=true git rebase --autosquash origin/main`, the gate again, then `git push --force-with-lease` to your own branch.
- Never rewrite what is on `main`. A defect there gets its own `fix:` commit.

## Tickets

Work is a GitHub issue of `emm3000/mybest` with the label `ready-for-agent`. One peer session takes it in its own worktree and opens one pull request, a fresh reviewer reads it, and `scripts/mybest-merge` merges it by rebase.

| You are | Read |
|---|---|
| The orchestrator | `docs/agents/multi-session.md`, and run `/wave <issues>` |
| A peer with a ticket | `docs/agents/peer.md` |
| Writing or triaging issues | `docs/agents/issue-tracker.md`, `docs/agents/triage-labels.md` |
| Naming a concept or making a decision | `GLOSSARY.md`, `docs/adr/`, `docs/agents/domain.md` |

- Agents: `ticket-writer` writes the issues and `pr-reviewer` answers MERGE or FIX FIRST.
- The owner can type `/checks` to run the gate and `/agents-review` to review the pending diff.
- `scripts/test-mybest` tests the scripts. CI runs it beside the gate.

## Models and effort

They live in `.claude/skills/wave/SKILL.md` and in the frontmatter of `.claude/agents/`. Only the owner changes them. Pass `model` on every Agent call that has no definition of its own.

## Skills

Load the one that fits before you start:

- `mattpocock-skills:tdd`: new or changed behavior.
- `mattpocock-skills:diagnosing-bugs`: a bug whose cause is unknown.
- `mattpocock-skills:grilling`: a plan to stress-test before it becomes tickets.
- `mattpocock-skills:domain-modeling`: a new term or an ADR.
- `mattpocock-skills:research`: a question to settle against primary sources.
- `mattpocock-skills:writing-for-agents`: this file, a rule, a skill or an agent.

---
description: Self-review pending changes against the repo rules
allowed-tools: Bash(git status:*) Bash(git diff:*) Read Grep
disable-model-invocation: true
---

Review the pending changes, staged and unstaged, with `git status`, `git diff` and `git diff --cached`. Do not edit files in this turn.

1. Read `CLAUDE.md` and every file under `.claude/rules/` whose `paths` match a changed file. Check each rule against the diff.
2. Read each changed Kotlin file once and answer the four questions of The test in `.claude/rules/readability.md`.
3. Look for secrets in the diff: `keystore.properties`, `local.properties`, `key/`.

One line per violation: `file:line`, the rule, the fix. If there is none, reply **"clean, ready to commit"**.

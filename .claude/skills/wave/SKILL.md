---
name: wave
description: "Boot one herdr pane per GitHub ticket and dispatch each ticket to its own peer Claude Code session (max 3 peers per wave). Trigger: /wave, start a wave, open peers, dispatch wave; also levantar wave, abrir peers, lanzar sesiones."
argument-hint: <issue numbers>
allowed-tools: Bash(gh:*) Bash(scripts/mybest-wave:*) Bash(scripts/mybest-merge:*) Bash(scripts/mybest-wave-close:*) Bash(scripts/mybest-orphans:*) Bash(herdr:*) Bash(git worktree:*) ListAgents SendMessage Read
license: Apache-2.0
metadata:
  author: "emm3000"
  version: "2.0"
---

Run when the owner invokes `/wave` with issue numbers, or on your own once the previous wave is merged and closed. Read `docs/agents/multi-session.md` first.

## Refuse

Stop and report, before booting anything, when:

- an issue is closed or lacks the label `ready-for-agent`;
- a ticket breaks a rule of Slicing in `docs/agents/multi-session.md`, such as its caps on criteria and screens: send it back to `ticket-writer` for a split;
- a PR of the previous wave is not merged.

## Capacity

- At most 3 peers. At most 2 of them build with Gradle; a third takes a docs ticket.
- At most 1 running emulator. A second ticket that owes screenshots waits until you hand it the port.
- One peer may carry up to 3 row 1 tickets, one after another, one PR each. Any other ticket gets its own peer.

## Model and effort

Only the owner changes this section. A ticket that matches several rows takes the highest-numbered one.

| Row | Work | Model:effort | Extra instruction |
|---|---|---|---|
| 1 | Docs, strings, renames; every criterion is a command with empty output | sonnet:low | verify clause (below) |
| 2 | One screen, layout or restyle only | sonnet:medium | visual check |
| 3 | ViewModel or use-case behavior | sonnet:high | load `mattpocock-skills:tdd`, red-green-refactor |
| 4 | Shared `ui/components` or theme change | opus:high | visual check of every affected screen |
| 5 | Room schema or migration, DI wiring, WorkManager or reminders, backup import/export | opus:high | visual check if a screen changes |

Visual check: the screenshots of `docs/agents/peer.md`.

Rows 4 and 5 are Opus because no gate catches their mistakes: a row 4 change reaches several screens, and a dropped column, a missing Koin binding or a worker that never runs compiles and passes CI.

Other roles: every PR review opus:high (the reviewer is the only judgment check, and a review costs far less than an implementation), post-review fixes sonnet:low with the verify clause, ticket-writer opus:medium.

Verify clause, pasted into every sonnet:low dispatch: "Before you report done, re-read your full diff, run the gate, and check each acceptance criterion against its command output. Report done only when all three hold."

When `docs/agents/dispatch-log.md` shows two first reviews of a row with cause `judgment`, propose one step up to the owner. For `ticket-writer`, the signal is the cause `spec`.

## Steps

1. Read each issue with `gh issue view <n> --json state,title,labels,body,comments`. Corrections live in the comments. Apply Refuse.
2. Pick the row, and leave the table only with a one-line reason. Name each peer with one short lowercase word, no digits.
3. Tell the owner the plan, one line per ticket: `@<name> #<n> <model>:<effort>`. Wait for an OK on the first wave of a session only.
4. Run `scripts/mybest-wave <name>:<model>:<effort> ...` once with every peer, inside herdr. It creates the worktree `../mybest-<name>` at `origin/main` and starts the session.
5. Poll `ListAgents` until every name is listed, at most 60 seconds. If one is missing, check `herdr agent list` and report it; do not dispatch to it.
6. Send each dispatch as `docs/agents/multi-session.md`, Dispatch, describes.
7. Say in 1 or 2 lines what was booted and dispatched, then nothing until a peer reports.

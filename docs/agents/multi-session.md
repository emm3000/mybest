# Multi-session orchestration

How the orchestrator sends tickets to peer sessions, reviews their pull requests and merges them. A peer reads [peer.md](peer.md) instead.

## The loop

```
1. /wave      reads the tickets, picks a model for each, opens one session per peer
2. Peer       own worktree and branch, one PR with "Closes #<n>"
3. CI         the gate and the script tests
4. Reviewer   a fresh pr-reviewer subagent: MERGE or FIX FIRST
5. scripts/mybest-merge   merges, logs and closes the peer
6. The next wave starts on its own when every PR of this one is merged
```

A **cycle** is all the waves that serve one request of the owner.

## Roles

- **Owner**: approves the first wave of a session and checks model and effort with `/model` in each pane, because a session cannot see its own effort. In chat, `@<name>` is a peer.
- **Orchestrator**: dispatches, reviews, merges, and stays thin.
  - Investigation, tickets and docs go to a subagent with an explicit model. Inline: routing state and 1 or 2 files.
  - Report to the owner in 1 or 2 lines, and only decisions that are theirs. Merging a clean PR is not a question.
- **Peer**: carries one ticket, or up to three of row 1, one after another.

## Slicing

`ticket-writer` cuts by these rules and `/wave` refuses a ticket that breaks one.

- A ticket is one narrow path through the layers it needs, verifiable on its own: never one layer of a feature.
- A schema change plus a screen is two tickets, schema first.
- At most 5 acceptance criteria, the gate included, and at most 2 screens edited.
- Aim for under 500 changed lines, pure moves aside. *Why: in myGame's log, first reviews fail more often as PRs grow.*
- Order the waves by dependency: Room, DI, theme and shared components first, then the screens.
- Two tickets of one wave never touch the same shared component, theme token, DAO or part of `AppModule.kt`.
- Check a ticket that came from an audit against current `main`: it may already be fixed.

## Dispatch

One `SendMessage` per ticket, holding:

- the issue number, the branch `<type>/<n>-<slug>` and the worktree `../mybest-<name>`;
- "Read `docs/agents/peer.md` first", then the docs and rules the ticket turns on;
- whether it owes red runs or screenshots, and the emulator port if it needs one (even, from 5554);
- the extra instruction of its row in `.claude/skills/wave/SKILL.md`;
- your own address for the reply: the first line of `ListAgents` names it.

A peer with several row 1 tickets gets the next one after the previous PR is merged.

## Talking to peers

- Every message goes to the session name with `notify_when_idle: true`. The notice fires once, so each message asks for it again.
- A reply or an idle notice is a claim: read the PR and the branch.
- **Idle without a report**: check at once with `gh pr list --head <branch>` and `git -C ../mybest-<name> status --short`, then ask the peer where it stands. The owner is never the watchdog.
- **`blocked`**: the peer waits on a question or an approval. Show it to the owner; never answer for them.
- **Every background wait has a bound**, `/usr/bin/timeout -k 1 <seconds> <command>`. When it expires, report instead of waiting again.

## Isolation

- The main checkout may hold the owner's uncommitted work. Before you change the state of any checkout, find out who uses it: `git worktree list`, `ListAgents`, `herdr agent list`.
- Reviews are read-only on every checkout. A build on someone's branch runs in a throwaway worktree under the scratchpad, removed afterward.
- Close Docker while an emulator runs, and Android Studio when memory is short.
- The isolation rules of [peer.md](peer.md) bind you and your subagents too.

## Review

- Every PR gets a fresh `pr-reviewer`. Its prompt holds the PR number, the issue number and the criteria to look at hardest, never the peer's report or your own opinion.
- **FIX FIRST**: send the peer the blocking items, word for word, and nothing else. A claim without output goes back. Then a new reviewer reads the PR.
- **MERGE**: merge, with no polish round. First settle what the reviewer lists under `Not run:`.
- **Minor findings** go to the cycle's one open issue, `Review follow-ups: <cycle>`, one comment per PR. When the cycle ends it becomes a ticket or is closed.
- CI: `/usr/bin/timeout -k 1 1800 gh pr checks <n> --watch --fail-fast`, in the background. "No checks reported" means GitHub missed the push: ask for a new one.

## Merge and close

```sh
scripts/mybest-merge [--no-close] <pr> <name> <row> <model:effort> <merge|checklist|judgment|spec>
```

The last argument is the first review: `merge`, or the cause of its FIX FIRST. The script merges only a head whose checks all passed, writes the row of the [dispatch log](dispatch-log.md) and runs `scripts/mybest-wave-close <name>`. Read its output whole.

- `--no-close` leaves a peer running that still has row 1 tickets.
- "Behind main": ask the peer to rebase. The verdict stands unless there was a conflict.
- PR already merged by hand: run it the same way. It only logs and closes.
- The close refuses when the worktree holds uncommitted files or unpushed commits, and prints them. Settle them with the peer, then run `scripts/mybest-wave-close <name>`. There is no flag to force it.
- The close leaves Gradle daemons alone, and an emulator started outside the worktree. `scripts/mybest-orphans` lists what is left; read what a process or a branch is before you remove it.

When the wave is merged:

1. In the main checkout, `git pull --ff-only`, commit the log alone as `docs(agents): log #<pr>, #<pr>` and push. It is the only push to `main` you make without asking. *Why once per wave: each push to `main` puts every open PR behind and sends a build to Firebase.*
2. If the work made a decision, changed a term or left a doc wrong, file a docs ticket.
3. Start the next wave.

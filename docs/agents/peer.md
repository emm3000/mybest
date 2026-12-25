# Peer

The playbook of a session that carries a ticket. Read it with your issue and the docs your dispatch names. The orchestrator's side is [multi-session.md](multi-session.md): skip it.

## The ticket

- Read it with `gh issue view <n> --json title,body,comments`. Corrections to the body live in the comments.
- The acceptance criteria are the contract and win over any file list. Run every one before you open the PR. *Why: a peer that stops at the file list misses the other call sites.*
- One ticket, one small PR. When the work outgrows the ticket, stop and report.
- Past about 60% context without a PR: commit, open a draft PR and report.

## Isolation

- Work only in your worktree, `../mybest-<name>`. Start each ticket with `git fetch origin` and `git switch -c <type>/<n>-<slug> origin/main`.
- The main checkout belongs to the owner. Run no git command in it, not even with `-C`.
- Every worktree shares one stash. Commit instead of stashing.
- Stop only what you started, by PID. The `adb` server, `netsimd` and the Gradle daemons serve every checkout on the machine; an idle daemon ends on its own.
- Run anything that could loop as `/usr/bin/timeout -k 1 <seconds> <command>`.

### Emulator

Only when your dispatch gives you a port. How to create the AVD, boot, install, navigate and capture: [emulator.md](../qa/emulator.md).

- Your AVD is `Medium_Phone_<port>` and your serial `emulator-<port>`. Never install on another one.
- Start it from your worktree with `nohup emulator ... >/dev/null 2>&1 </dev/null &`. *Why: the end of a session kills its process group, and `netsimd`, which every emulator needs, can be in it.*
- Set `ANDROID_SERIAL` for Gradle and pass `-s <serial>` to every `adb` call. *Why: `installDebug` installs on every connected device.*
- When the screenshots are done, `adb -s <serial> emu kill`. Keep the AVD.

## Refused commands

`permissions.deny` in `.claude/settings.json` binds you in bypass mode too. One match refuses the whole Bash call, so give a push, a `gh pr create` and a deletion each their own call.

- The list denies the action, not the spelling. `find -delete` for `rm -rf` is the same action.
- Two scripts also read every Bash call: `scripts/mybest-trailer-check` refuses AI attribution and `scripts/mybest-push-check` refuses a push to `main`. Their message says what to do.
- If you can reach the goal without the denied action, do that. If not, skip the step and name it as not run, in the PR and in your reply.
- Ask the owner in your pane only for something that cannot be undone or that leaves the machine, and that this playbook does not already give you.

## Inner loop

What to run while you iterate, and the evidence each kind of change owes: `.claude/rules/verification.md`.

New behavior starts with a failing test (`mattpocock-skills:tdd`). For each new rule, the PR quotes the test's name and the assertion line its red run printed. A pure layout change owes no red run.

## Screenshots

A ticket that changes a screen or a shared component shows every affected screen, once, at the commit the PR opens with. After a review, shoot again only what the fix redraws.

Name each file `<screen>-<short sha>.png`. They go in the folder `<n>/` of the branch `screenshots`, which only grows: never force-push or delete it, because the links in old PRs point at it. Put this round's images alone in a scratchpad folder and run this as one call:

```sh
shots=<that folder>
git fetch -q origin screenshots
export GIT_INDEX_FILE="$shots.index"
git read-tree origin/screenshots
for file in "$shots"/*.png; do
  git update-index --add --cacheinfo "100644,$(git hash-object -w "$file"),<n>/${file##*/}"
done
commit=$(git commit-tree "$(git write-tree)" -p origin/screenshots -m "chore(screenshots): add #<n>")
git push origin "${commit}:refs/heads/screenshots"
```

If the push is rejected, another peer pushed first: run it again. Link each image in the PR as `https://raw.githubusercontent.com/emm3000/mybest/screenshots/<n>/<file>`.

## The PR

- Commits follow `CLAUDE.md`, Commits.
- When the gate is green, `git push -u origin <branch>` and `gh pr create` with `Closes #<n>`. Your branch is yours to push, with `--force-with-lease` after a rebase.
- The body holds the evidence in full, and each deleted test with the rule it covered and the test that covers it now.
- Do not merge and do not watch CI.

## The reply

Send it with `SendMessage` to the address in your dispatch, in 1 or 2 lines.

- **PR open**: its URL and the exit code of the gate, or of the check that `verification.md` asks for instead.
- **Review fix**: for each blocking item, the command and the output line that prove it. Fold each fix into the commit it belongs to.
- **Rebase asked**: `git fetch origin`, `git rebase origin/main`, the gate, then push. Say if there was a conflict.
- **PR merged**: leave the worktree clean and the emulator off. The orchestrator closes your session, or sends your next ticket.

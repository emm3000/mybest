# Dispatch log

What the first review said of each merged PR. The model table in `.claude/skills/wave/SKILL.md` is tuned from it, by the owner.

`scripts/mybest-merge` writes Recent and keeps its last 20 PRs. It adds each older row to the Summary and deletes it.

Causes of a FIX FIRST: `checklist` (a rule or criterion was skipped, the model was fine), `judgment` (a wrong decision the model made), `spec` (the issue was wrong or thin).

## Summary

Totals of rows already folded out of Recent.

| Row | Model:effort | PRs | MERGE | FIX FIRST checklist | FIX FIRST judgment | FIX FIRST spec |
|---|---|---|---|---|---|---|
| 1 | sonnet:low | 13 | 12 | 0 | 1 | 0 |
| 1 | sonnet:medium | 1 | 0 | 1 | 0 | 0 |
| 2 | sonnet:medium | 13 | 10 | 3 | 0 | 0 |
| 3 | sonnet:medium | 7 | 3 | 1 | 3 | 0 |
| 3 | sonnet:high | 54 | 46 | 5 | 3 | 0 |
| 4 | sonnet:high | 4 | 2 | 0 | 2 | 1 |
| 4 | opus:medium | 6 | 4 | 0 | 2 | 0 |
| 4 | opus:high | 4 | 1 | 3 | 0 | 0 |
| 5 | opus:high | 44 | 31 | 5 | 8 | 0 |

## Escaped bugs

Bugs found after the merge. A row whose first reviews say MERGE while its PRs show up here has a lax review, not a good model. When you triage a bug, find the PR that introduced it with `git log -S '<code>'` and add a row by hand.

| Bug issue | PR that introduced it |
|---|---|

## Recent

Last 20 PRs, oldest first. Model:effort is what actually ran, which may differ from the table row.

| PR | Issue | Row | Model:effort | First review | Cause |
|---|---|---|---|---|---|
| #325 | #296 | 5 | opus:high | FIX FIRST | checklist |
| #326 | #299 | 5 | opus:high | FIX FIRST | judgment |
| #327 | #298 | 5 | opus:high | FIX FIRST | spec |
| #328 | #302 | 5 | opus:high | FIX FIRST | checklist |
| #329 | #301 | 3 | sonnet:high | MERGE | - |
| #330 | #300 | 5 | opus:high | FIX FIRST | judgment |
| #331 | #305 | 5 | opus:high | FIX FIRST | spec |
| #332 | #308 | 3 | sonnet:high | FIX FIRST | judgment |
| #341 | #306 | 5 | opus:high | FIX FIRST | judgment |
| #342 | #307 | 1 | sonnet:low | FIX FIRST | judgment |
| #343 | #334 | 3 | sonnet:high | FIX FIRST | checklist |
| #344 | #333 | 5 | opus:high | FIX FIRST | judgment |
| #345 | #335 | 5 | opus:high | MERGE | - |
| #347 | #336 | 5 | opus:high | MERGE | - |
| #349 | #346 | 5 | opus:high | FIX FIRST | checklist |
| #348 | #338 | 4 | opus:high | MERGE | - |
| #351 | #337 | 5 | opus:high | MERGE | - |
| #353 | #350 | 5 | opus:high | FIX FIRST | judgment |
| #354 | #339 | 1 | sonnet:low | FIX FIRST | checklist |
| #355 | #352 | 5 | opus:high | MERGE | - |

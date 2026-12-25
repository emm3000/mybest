# Dispatch log

What the first review said of each merged PR. The model table in `.claude/skills/wave/SKILL.md` is tuned from it, by the owner.

`scripts/mybest-merge` writes Recent and keeps its last 20 PRs. It adds each older row to the Summary and deletes it.

Causes of a FIX FIRST: `checklist` (a rule or criterion was skipped, the model was fine), `judgment` (a wrong decision the model made), `spec` (the issue was wrong or thin).

## Summary

Totals of rows already folded out of Recent.

| Row | Model:effort | PRs | MERGE | FIX FIRST checklist | FIX FIRST judgment | FIX FIRST spec |
|---|---|---|---|---|---|---|
| 1 | sonnet:low | 5 | 5 | 0 | 0 | 0 |
| 1 | sonnet:medium | 1 | 0 | 1 | 0 | 0 |
| 2 | sonnet:medium | 10 | 8 | 2 | 0 | 0 |
| 3 | sonnet:medium | 7 | 3 | 1 | 3 | 0 |
| 3 | sonnet:high | 45 | 37 | 5 | 3 | 0 |
| 4 | sonnet:high | 4 | 2 | 0 | 2 | 1 |
| 4 | opus:medium | 4 | 3 | 0 | 1 | 0 |
| 5 | opus:high | 29 | 23 | 1 | 5 | 0 |

## Escaped bugs

Bugs found after the merge. A row whose first reviews say MERGE while its PRs show up here has a lax review, not a good model. When you triage a bug, find the PR that introduced it with `git log -S '<code>'` and add a row by hand.

| Bug issue | PR that introduced it |
|---|---|

## Recent

Last 20 PRs, oldest first. Model:effort is what actually ran, which may differ from the table row.

| PR | Issue | Row | Model:effort | First review | Cause |
|---|---|---|---|---|---|
| #228 | #224 | 3 | sonnet:high | MERGE | - |
| #235 | #229 | 3 | sonnet:high | MERGE | - |
| #236 | #231 | 4 | opus:medium | MERGE | - |
| #237 | #230 | 4 | opus:medium | FIX FIRST | judgment |
| #239 | #232 | 1 | sonnet:low | MERGE | - |
| #240 | #234 | 1 | sonnet:low | MERGE | - |
| #241 | #233 | 1 | sonnet:low | MERGE | - |
| #243 | #242 | 1 | sonnet:low | MERGE | - |
| #244 | #238 | 2 | sonnet:medium | FIX FIRST | checklist |
| #247 | #246 | 3 | sonnet:high | MERGE | - |
| #248 | #245 | 1 | sonnet:low | MERGE | - |
| #252 | #250 | 3 | sonnet:high | MERGE | - |
| #253 | #249 | 1 | sonnet:low | MERGE | - |
| #254 | #251 | 2 | sonnet:medium | MERGE | - |
| #256 | #255 | 5 | opus:high | MERGE | - |
| #258 | #257 | 5 | opus:high | MERGE | - |
| #260 | #259 | 1 | sonnet:low | MERGE | - |
| #272 | #264 | 3 | sonnet:high | MERGE | - |
| #273 | #265 | 3 | sonnet:high | MERGE | - |
| #275 | #266 | 5 | opus:high | FIX FIRST | checklist |

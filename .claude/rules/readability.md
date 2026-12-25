---
paths:
  - "app/src/**/kotlin/**"
---

# Readability rules

The goal: a person who has never seen this code opens a screen's folder, finds where a thing lives, and understands a file in one read, top to bottom, without an AI. When two rules conflict, the one that saves the reader a jump wins.

## The test

Ask these of every file you touch. A "no" is a defect a review blocks, never polish.

1. **Can I guess what is inside from the name?**
2. **Can I read it top to bottom?** The type the file is named after comes first, then its public functions, then each private function below the one that calls it.
3. **Can I follow one user action without opening more than about 4 files?** Tap, ViewModel, use case, repository.
4. **Does the name admit what the function does?** See Names.

## Files and folders

- A folder is a part of the screen the user can point at (`settings/goals`, `settings/reminders`), never a kind of file (`mappers/`, `states/`, `callbacks/`). The screen, its ViewModel and its `State` / `Intent` / `Effect` stay at the root of `presentation/`.
- A type in a subfolder drops the feature's prefix: `settings/goals/GoalEditor`, not `SettingsGoalEditor`.
- `ProjectStructureTest` caps the files per folder. Its `oversized` map lists the folders still over the cap: it only shrinks.
- Inside a feature's subfolder, a small type used by one file lives in that file, `private` or `internal`. Give a type its own file when a second file uses it.

## Pass values, not bags

- A composable takes its values and lambdas as named parameters. Never wrap them in a `Params`, `Actions`, `Callbacks` or `Host` class to shorten the signature: the reader has to open another file to learn what the composable needs. Detekt does not count a composable's parameters.
- `onIntent: (GoalIntent) -> Unit` is a named lambda: pass it down, narrowed to the intents that composable can send, instead of one lambda per button.
- More than about 8 parameters means the composable draws two things: split it.
- A class is worth creating when its fields mean something together outside that call (`Limits`, `DebtDraft`).

## Names

- A function that writes, emits, saves or calls out is a verb that says so: `saveNote`, `closeEditor`. A function that only computes is named for its result: `toGoalRows`, `timeIn`.
- One word per concept, one concept per word. Two types whose names differ only in a vague word (`SettingsEditors`, `SettingsFieldEditor`) are renamed for what each one is.
- Never `Params`, `Host`, `Handler`, `Helper`, `Util`, `Manager`, `Data`, `Info`, `process`, `handle` with nothing after it.
- Use the word of `GLOSSARY.md` when it has one.
- Booleans read as a statement and are never negated: `isSaved`, `canStart`, not `isNotReady`. Collections are plural: `debts`, not `debtList`. A quantity carries its unit: `weightKg`, `daysAgo`.
- No abbreviations: `repository`, not `repo`.

## Control flow

- Guards first: each refusal and empty case leaves at the top, and the happy path sits at the lowest indentation.
- A `when` over a sealed type or an enum lists every case. No `else`: a new case must fail to compile, not fall through in silence.
- One idea per line. Name an intermediate value when a chain passes 3 steps or mixes `?.let`, `?:` and `takeIf`.
- The same 3 lines a third time become a named function.

## Comments

None. No KDoc, no `//`, no banners, no commented-out code. A comment is a name that was not found: rename, extract or add a test until the code says it.

Three exceptions, one line each, for what no name and no test can carry:

1. A `//` with the reason for an order, a workaround or a platform quirk that would look like a mistake (`// The process dies on restart, so the user is told first`).
2. The source of an algorithm or constant taken from elsewhere.
3. `TODO(#issue)` naming an open issue.

A product rule found in an old KDoc moves to a test named after it, then the KDoc goes.

`ProjectStructureTest` counts the comments left in each folder (`commentsLeft`, which only shrinks) and lists the allowed ones word for word (`allowedComments`).

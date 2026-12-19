# What a review must look at

This file is for whoever reviews a change before it is committed: the
`code-reviewer` agent (`.claude/agents/code-reviewer.md`) or a person. It
holds the project's standing rules and the faults that have got past the
tests before. The rules come from [docs/PLAN.md](docs/PLAN.md), section 10
(the owner's decisions), and [docs/HANDOFF.md](docs/HANDOFF.md), sections 2
and 6.

**How to use it.** Read the diff, then go down the list. An item applies
when its trigger can be seen in the diff; check those and leave the rest.
Mark each finding **Important** (to be mended before the commit), **Nit**,
or **Pre-existing** (wrong before this change).

**How to change it.** An item is added when a fault got past the checks
twice, or once at a cost (the owner's verification procedure sets that
bar). It names a trigger that can be read from a diff, the check to make,
and what happened. When one is added, look for one to take out. A change
to this file is its own commit, made before the code it would judge.

## The owner's rules

### 1. Nothing from the machine

- **Trigger:** any change.
- **Check:** no user name, home path (`C:\Users\...`, `/home/...`,
  `/Users/...`), email address, key, keystore, password or token, in code,
  documents, reports or committed test output. `local.properties` and
  `.claude/settings.local.json` are not tracked. The one person named is
  the credit line. Any hit is Important.
- **Why:** the repository is to be made public and its history is never
  rewritten, so what goes in stays in.

### 2. Offline only

- **Trigger:** `AndroidManifest.xml`; a dependency or a plugin added or
  raised in a Gradle file; code that opens a URL or a socket.
- **Check:** a new dependency is justified in the commit or its report. No
  permission in the manifest, and none brought into the merged manifest by
  a dependency, but the one the package already carries: its own
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which androidx adds and which
  opens nothing. The smoke test of the `verify` skill reads the
  permissions of the built package: ask whether it was run. No analytics,
  no account.
- **Why:** decision 8. A dependency that adds a permission is a defect.

### 3. Authentic Latin only

- **Trigger:** `content/**/sentences.tsv`; an `[ex]` line on a card;
  `content/passages/`; a Latin sentence anywhere else.
- **Check:** every sentence is quoted from its source with its citation,
  and is not altered or "corrected". A sentence stands in one unit only:
  search the `sentences.tsv` of every stage. Each `[ex]` is a lesson
  sentence of its own unit.
- **Why:** decision 1. In R2 two chosen sentences were already lesson
  sentences of earlier units.

### 4. Stored progress stays valid

- **Trigger:** the packages `progress` and `srs`; the streak; a review key
  (`w:`, `f:`, `u:`, `s:`); a unit added, removed or moved in
  `pipeline/curriculum.json` or `content/`; the id of a passage or the key
  of a dictionary entry changed.
- **Check:** the new code reads what an earlier version wrote. A unit put
  in, taken out or moved needs a migration, and so does a changed id or
  key that progress is stored under.
- **Why:** progress is keyed by the number of the unit, and reviews by
  the keys.

### 5. Every extra is a module

- **Trigger:** a feature beyond the core; `allFeatures` in
  `app/build.gradle.kts`; a file in `extras/`; in `app/src/main`, an
  import of `extras.` anything but `Extras` outside that package.
- **Check:** the feature has a name in `allFeatures`, lives in `extras`,
  is reached only through `extras/Extras.kt`, and the walkthrough test
  runs with its flag both ways. The app compiles with `-Pfeatures=none`.
- **Why:** decision 9: the app must work without each extra.

### 6. Interface text is in `strings.xml`

- **Trigger:** a text in quotes in Kotlin that reaches the screen or a
  screen reader (`Text(`, `contentDescription`, `stateDescription`, a
  label, a live region).
- **Check:** it is a string resource. A sentence that counts something is
  a plural resource.
- **Why:** decision 5. Device test 1 found "1 constructions."

### 7. Fetching from a site

- **Trigger:** code in `pipeline/` or `tools/` that requests a URL.
- **Check:** one request at a time, about one a second, a plain
  descriptive User-Agent with no personal details.
- **Why:** the owner's working rule for Perseus and every other source.

## What a device showed

### 8. What the learner has entered outlives the screen

- **Trigger:** `remember {`, `rememberSaveable` or `mutableStateOf` in
  `ui/`; a new kind of exercise or answer.
- **Check:** what a learner has entered in a lesson is in `AnswerState`,
  which belongs to `LessonSession` in the view model. Anything else a
  screen must keep across a turn of the phone uses `rememberOnScreen`
  (`ui/Kept.kt`), not plain `rememberSaveable`. The one known exception is
  the reference tab's section and search in `ReferenceScreen.kt`; do not
  add another. Plain `remember` holds only what may be lost when the
  screen is built again. A test builds the screen again with the thing
  half done.
- **Why:** in device test 1, turning the screen emptied the exercise in
  hand. The first mend then let Android hand one screen's saved state to
  another after it had ended the app (a card "6 of 3"); the review of
  that mend found it (the message of commit `7386775`).

### 9. Layout on a real screen

- **Trigger:** a new screen, or a change to how one is laid out; a new
  text field; a Material component used for the first time.
- **Check:** nothing lies under the system bars, the cutout or the
  keyboard. What can be pressed is at least 48 dp. Long content scrolls,
  and a button that must be reached stands where it can be. It holds at
  text size 1.5 on a screen 320 dp wide. A field for Latin has the
  keyboard's correction off. The component takes its colours from the
  theme. Ask for a picture from a device, not only from the tests.
- **Why:** device test 1 mended four of these: the streak card broken
  into five rows in large text, a tab's label cut off, a search field that
  corrected Latin, a dialog in Material's lilac.

### 10. Latin on screen is marked as Latin

- **Trigger:** a `Text(` that shows a word, a form or a sentence of the
  course; a string in `strings.xml` that takes a Latin word; a text of the
  course (a card, an explanation, an answer to a question on a passage)
  put on screen.
- **Check:** a word or sentence goes through `latin(...)`; a text of the
  course goes through `markup(...)`, never straight into `Text(`. In
  `strings.xml` a Latin word filled in is written `*%1$s*` or
  `***%1$s***`, never `**%1$s**`.
- **Why:** R6. The answers to seventeen questions on passages were printed
  with their stars (`*eum*`), because one place showed a text of the
  course without `markup`; neither the tests nor the device test had
  reached such a question.

### 11. The shrunk release

- **Trigger:** a Gradle file; a dependency; `app/proguard-rules.pro`; a
  class, method or resource found by its name at run time
  (`Class.forName`, reflection, a serialisation library, `getIdentifier`).
- **Check:** there is a keep rule, or the shrunk build was installed and
  used (`verify` skill: `smoke release`, then one lesson played to its
  end), and the report says which.
- **Why:** R7. The tests run the debug build and do not see what R8 takes
  out.

## Tests, checks and documents

### 12. A test that can fail, and is not weakened

- **Trigger:** a change in `app/src/test` or `pipeline/tests`; an
  assertion removed or loosened; a test skipped or deleted; a seed or a
  count changed in a test.
- **Check:** no assertion is loosened and no test skipped or deleted so
  that a change passes. Each new assertion can fail: it does not run over
  a list that may be empty, or compare a thing with itself, and the author
  saw it fail against the fault it is for. A test that draws lessons by
  chance and fails is mended at its root, not seeded again until it
  passes. A bound in a test says what the app promises; a bound made wider
  is said in the report, with the reason.
- **Why:** three tests have passed by luck and failed when the order of
  chance moved, and a fourth failed by chance on 2026-12-19 for a fault
  in the app itself (a question answered by tapping a word, with no wrong
  word to tap): the root may be in the app and not in the test. In the
  review rounds of R6 (2026-12-07; they are recorded
  only here), two new assertions could not fail and one count was looser
  than the claim it stood for.

### 13. The checks are not changed with what they judge

- **Trigger:** `.claude/`, `.github/` or this file, in the same commit as
  `app/`, `pipeline/`, `tools/` or `content/`.
- **Check:** they are a commit of their own, made first.
- **Why:** a change must not edit the checks that judge it.

### 14. The course and its database move together

- **Trigger:** `content/` or `pipeline/` changed and
  `app/src/main/assets/content.db` not, or the other way round.
- **Check:** the database was built again from what was changed, the log
  of the export has no line with `PROBLEM`, and the printout of the unit
  (`show_unit.py`, `show_passage.py`) was read.
- **Why:** the app reads only `content.db`. The export checks that things
  fit together; it cannot see a wrong gloss or a "wrong" answer that is
  right. Reading the printout of unit 6.04 found a dozen such.

### 15. Documents say what is so

- **Trigger:** `docs/`, `README.md`, `CLAUDE.md`; `versionName` or
  `versionCode`.
- **Check:** a document that says a thing was verified matches what was
  run. Every number, and every "all", "every" and "never", is checked
  against the code or a command, not taken on trust. No placeholder is
  left. The version is the same in `app/build.gradle.kts`, the README, the
  handoff and `docs/store/release.md`, and `versionCode` rose with it; the
  counts of tests agree with what ran. Each report has a section "What was
  not checked". An emulator is called an emulator, and the two things
  never done (a person with a phone, a Latinist) are not struck out.
- **Why:** in the review rounds of R6 and R7 (2026-12-07; they are
  recorded only here) a report said twenty-nine sentences where the app
  has fifty-four, a placeholder stood for a commit, and a "never" was
  untrue.

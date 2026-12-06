# Handoff: where the work stands and how to carry on

Written 2026-12-06 for whoever picks the project up next, a person or an AI
session starting from a fresh clone. Read this, then
[PLAN.md](PLAN.md), sections 8 (roadmap) and 10 (the owner's decisions).

## Start here: the next session runs on the owner's computer

Until now every session ran on a rented machine in the cloud, with no
phone. The next one is to run on the owner's own computer. That changes
what can be done, and it is the reason for the order of work below.

**What a local session has that the others did not: a phone, or an
emulator.** The app has never run on one. That is the largest unknown in
the project, and roadmap items R6 and R7 wait for it too.

**What is in the repository:** everything needed to build and test the
app, the whole course as written, every report, and this file. A clone is
under 200 MB.

**What is not, and has to be made again on the new machine:**

| | Needed for | How |
|---|---|---|
| JDK 17 or later, Android SDK (platform 36, build-tools 35.0.0, platform-tools) | building and testing the app, `adb` | section 3; Android Studio brings all of it |
| Python 3 with `lxml` and `pytest` | changing the course, the pipeline tests | `pip install lxml pytest` |
| The sources (1.1 GB) and the sentence bank (160 MB) | changing the course only | section 3, "The course" |
| The two Gemma model files (6.3 GB) | repeating the tutor study only | `studies/tutor/README.md` |

Nothing else was left behind on the cloud machines: no notes, no
unpushed work.

**First steps, in this order:**

1. Clone, then prove the machine: `./gradlew :app:testDebugUnitTest
   :app:assembleDebug` (69 tests, about five minutes) and `python3 -m
   unittest discover -s pipeline/tests`. Both should pass before anything
   is changed. The long Gradle options in earlier notes
   (`--max-workers=2`, the `repository.max.tentatives` settings) were for
   the cloud machine's network and are not needed here.
2. **Put the app on a phone.** With a phone in developer mode on USB, or
   an emulator running:

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

   The package is `org.latinteacher.app`; it needs Android 8 or later. If
   no phone is at hand, an emulator with an Android 16 image is the next
   best thing, and the first run on Android 16 of any kind.
3. **Use it, and write down what is found** in a report,
   `docs/reports/device-1.md`. What to look at, because no test could
   judge it:
   - the first launch: the placement test, the first lesson, the path;
   - the translation exercise with the keyboard open;
   - scrolling in long cards and reading passages; fifteen lines of verse
     on a narrow screen (the fables keep their lines and long ones wrap);
   - the scansion exercise: small targets side by side, under a thumb;
   - the streak card with a large font size ("2 freezes in hand" may wrap);
   - dark mode; a large font size; the screen turned on its side;
   - leaving the app in the middle of a lesson and coming back; a restart
     of the phone; whether progress and the streak are kept;
   - TalkBack through one lesson: whether the verdict ("Correct", "Not
     quite") is spoken by itself, and how the Latin is pronounced (this is
     what R6 needs to know);
   - how long the first start takes and how large the app is on the phone.
4. Mend what the phone shows to be broken. Expect something: 69 tests on
   a computer are not a phone.
5. Then R6 and R7 (section 7), each of which needed the device.

When this is done, the first of the "two things never done" below can be
struck out, in this file, in the README and in `docs/store/release.md`.
Until a person has used the app on a phone, do not strike it out: an
emulator is worth saying, and saying as such.

**Rules that matter more on a personal computer:** nothing from the
machine goes into the repository: no user name, no home path, no email
address, no key. `local.properties` is git-ignored and stays so. See the
working rules in section 2.

## 1. Where things stand

- **Version 1.0-rc7** (versionCode 17), a release candidate. The course has
  7 stages, 53 units, 254 lessons, 3,029 real sentences and 32 reading
  passages. The store name is "Cicero: Learn Latin"; the repository, the
  package (`org.latinteacher.app`) and the CI artifact names keep the older
  name "Latin Teacher".
- Everything is on `main`. The build on GitHub (`.github/workflows/build.yml`)
  was green at the last push. It runs the pipeline tests and the app tests
  and builds a debug APK and a release bundle on every push.
- Roadmap items R1 (passages for Stages 2 to 6), R2 (unit 6.04), R3
  (review of constructions and scansion), R4 (Cicero and Phaedrus in the
  Read tab) and R5 (the streak freeze) are done; each has a report in
  [reports/](reports/).
- The licence is in [LICENSE.md](../LICENSE.md): software MIT, course and
  documents CC BY-NC-SA 4.0, every source under its own terms.
- The repository is private. Making it public is the owner's step.

**Two things have never been done, and every report must go on saying so:**

1. The app has not run on a real phone. It is tested on the JVM with
   Robolectric: fourteen tests play it like a learner and picture each
   screen.
2. Nobody who knows Latin has reviewed the course. The second readings were
   done by other instances of the same AI model that wrote it.

## 2. The owner's decisions

They are binding and are listed in full in PLAN.md, section 10. In short:

1. Authentic Latin only: every sentence is quoted from an ancient author or
   the Vulgate, with its citation. No made-up Latin.
2. No hearts or lives. A missed item comes back in the same lesson.
3. The app is free and stays free, for study. The sources are kept as
   separate modules all the same (`pipeline/modules.json`), so that the
   non-commercial ones could be dropped.
4. Classical authors plus the Vulgate.
5. English first; all interface text is in `strings.xml` so that it can be
   translated.
6. Translations are written by the AI and checked.
7. No human reviewer. The grammar is grounded on Allen & Greenough's New
   Latin Grammar, which the cards cite by section. Wheelock's Latin is under
   copyright: it may be consulted as a check, never quoted.
8. Offline only. No account, no network permission, no analytics.
9. Every extra feature is a module: the app must work without it.
10. Credits: "Conceived and directed by Shmuel Shmuel. The app, the course
    and its translations were written by Claude, an AI model made by
    Anthropic."
11. No AI tutor in the app for now (decided 2026-12-06, after the
    experiment).

Working rules the owner set along the way:

- Push to `main`; no pull request unless asked. Never rewrite history or
  force-push without being asked.
- Never commit a signing key or any secret. The release key comes only from
  GitHub secrets, and never on a pull request.
- No personal data in the repository beyond the credit name: no email
  address, no contact details.
- When fetching from Perseus or any other site: one request at a time, about
  one a second, a plain descriptive User-Agent with no personal details.
- Say plainly what was not checked. Do not report a thing as verified unless
  it was.

## 3. Setting up a fresh machine

The app can be built and tested from a clone alone: the course database
`app/src/main/assets/content.db` is committed. The sentence bank and the
sources are needed only to change the course.

### The app

Needs JDK 17 or later (CI uses 21) and the Android SDK: platform 36,
build-tools 35.0.0. With the command-line tools installed:

```bash
sdkmanager "platforms;android-36" "build-tools;35.0.0" "platform-tools"
```

Point Gradle at the SDK with `ANDROID_HOME` or a `local.properties` file
holding `sdk.dir=...` (git-ignored). Then:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The tests take about five minutes. Failures are easiest to read in
`app/build/test-results/testDebugUnitTest/*.xml`; pictures of every screen
are written to `app/build/outputs/screens/`, accessibility faults to
`app/build/outputs/accessibility.txt`. Once the Gradle caches are filled,
`--offline` saves time.

### The course

```bash
bash pipeline/fetch_sources.sh /path/to/sources
```

downloads the treebanks, LASLA, Whitaker's WORDS, Allen & Greenough, the
published scansion and a word list, each at the commit recorded in
`pipeline/modules.json`. Keep the folder outside the repository.

```bash
python3 pipeline/build.py /path/to/sources corpus --out build
```

builds the sentence bank `build/content-free.sqlite` (about 160 MB, three
minutes, git-ignored) from the corpus and `pipeline/curriculum.json`.

```bash
python3 pipeline/export_app.py build /path/to/sources --report build/app-content-report.json > export.log 2>&1
```

builds `content.db` from the bank and `content/`. Read the log: a line with
`PROBLEM` is a fault in the content; a line beginning `export_app:` or a
Python traceback means the old `content.db` was left in place. Do not run it
while Gradle is testing: the tests read the same file.

```bash
cd pipeline && LATIN_SOURCES=/path/to/sources python3 -m pytest -q tests
```

runs the pipeline tests (76). Without `LATIN_SOURCES` those that need the
sources skip themselves, which is what CI does. CI also has no `lxml`: a
test that loads the source readers (`latin.analysis`, `export_app`) must
skip itself when the import fails, as `tests/test_copies.py` does.

```bash
python3 pipeline/show_unit.py 6.04 > unit.txt
```

prints what the app shows a learner for every word of a unit: dictionary
entry, gloss, form, role, links, marked use, and the wrong answers of the
gap exercise. See section 5.

```bash
python3 pipeline/show_passage.py phaedrus > fables.txt
```

does the same for reading passages (every passage whose id contains the
word given): each word's dictionary entry, gloss, form and note, then the
questions with their answers.

## 4. How the course is written

One folder per stage, `content/stageN/`:

| File | What it holds | Format |
|---|---|---|
| `N.MM.md` | The cards and tables of a unit | `# id Title`, `summary:`, `refs:` (sections of Allen & Greenough); `## Card: name`, prose, `- ` items, `[table key]`, `[ex] Latin` with a `note:` line; `## Paradigm: key \| title \| subtitle` with rows `\| label \| form :: meaning \|` |
| `sentences.tsv` | The chosen sentences | edition \| citation \| text \| English, alternatives after `\|\|` \| optionally the unit to hold the sentence in |
| `glossary.tsv` | Dictionary entries | `key\|headword\|gloss`; the key is `lemma`, `lemma/pos`, or `lemma+other` for an alias |
| `explain.tsv` | Answers to "what is this word doing?" | key, unit, `Label :: explanation`, tab-separated |
| `uses.tsv` | Which word of which sentence has which use | sentence \| word, or `word#n` for the n-th \| use |
| `unlink.tsv` | Takes away a wrong "goes with" between two words | sentence \| word \| why |
| `nogap.tsv` | Takes single wrong answers out of the gap exercise | sentence \| word \| forms, comma-separated, or `*` for no gap at all \| why |

`content/analysis.tsv` corrects the sources' analysis of single words
(`form|how the sentence begins|field=value, ...`). `content/passages/` holds
the reading passages; copy the form of an existing one.

The existing units are the best guide to the format. To add a unit, read
[reports/roadmap-r2.md](reports/roadmap-r2.md), which records every step
and every surprise of the last one.

## 5. The method that proved necessary

- **Choose sentences by hand.** Search the bank for the construction, read
  the candidates, keep short ones that make sense alone. Translate each
  yourself.
- **Read the grammar before writing the card.** Each section of Allen &
  Greenough named in `refs:` was read in the source first.
- **Print what the app shows and read all of it** (`show_unit.py`,
  `show_passage.py`). The
  content build checks that things exist and fit together; it cannot see
  that *libros* is shown as "free" instead of "books", that an adjective is
  said to go with the wrong noun, or that a "wrong" answer is right. In unit
  6.04 this reading found a dozen such faults.
- **Have it read again by someone who has not seen your reasoning.** For an
  AI session: fresh agents given the files and the grammar, not your
  conclusions. One reads the cards against Allen & Greenough; others read
  the sentences with the printout. Their findings are advice to weigh, and
  they have found real errors every time.
- **Write a report** in `docs/reports/` with a section "What was not
  checked".

## 6. Traps

- A sentence should stand in only one unit. Before adding one, search the
  `sentences.tsv` of every stage for it. In R2 two chosen sentences turned
  out to be lesson sentences of earlier units and were taken out by hand.
- Abbreviations such as "L." cannot be lined up with the sources' analysis.
  Avoid sentences that have them.
- A stretch of an edition can be a passage only if every sentence of it is
  in the bank. Two things can hide a sentence, and R4 met both. Where the
  source read first left a word without analysis and a later source
  analysed the whole sentence, the bank now keeps the later copy for
  reading (grade R; `load_sentences` in `pipeline/latin/analysis.py`).
  Where two sources divide the words differently (*quam diu*, *quamdiu*),
  the same printed sentence is in the bank twice, and a passage takes the
  copy whose words fit the print (`first_source` in `export_app.py`).
  `pipeline/passage_draft.py` shows what a stretch still lacks.
- Every `[ex]` example on a card must be a lesson sentence of that unit.
  Every form in a table must be known to the dictionary or printed in the
  grammar (`LEXICON_FORMS` in `export_app.py` holds the exceptions).
- Unit 6.04 has no grammar tag of its own in `curriculum.json`
  (`"skills": []`). Its sentences are held in place by the fifth field of
  `sentences.tsv`. A new tag would re-grade the whole bank and move
  sentences between earlier lessons.
- **Stored progress is keyed by the number of the unit.** A unit put in the
  middle of the course moves every later unit up by one. Nobody has the app
  yet. After a release this needs a migration.
- Several tests draw lessons by chance. A change that alters the order of
  chance can bring out an old fault, or a test that only passed by luck. Two
  such were found and fixed in R2; expect more.
- The gap exercise offers other forms of the same word as wrong answers.
  Rules in `export_app.py` (`NO_PERSONAL_PASSIVE`, `NO_PASSIVE`,
  `SINGULAR_ONLY`) keep out forms that are right or are not Latin. They were
  applied to the whole course, but only the gap answers of unit 6.04 have
  been read by anyone.
- **Extras and the build flag.** The streak freeze is the first feature
  built as the plan's section 8 asks ("every extra is a module"). Its name
  is in the list `allFeatures` in `app/build.gradle.kts`;
  `./gradlew :app:testDebugUnitTest -Pfeatures=none` builds and tests the
  app without it. Its code is in the package `extras`; the core reaches it
  only through `extras/Extras.kt`. A new extra goes the same way: a name in
  the list, a `BuildConfig` field, a line in `Extras`, and a walkthrough
  test that sets the flag both ways. The freeze stores nothing: it is
  counted from the days of practice each time it is shown.
- Review keys: `w:` a word, `f:` a form, `u:` a use of a case or of the
  subjunctive, `s:` verse. Constructions get up to three of the ten places
  in a review; a switch on the profile screen turns them off.

## 7. What comes next

From the roadmap (PLAN.md, section 8), none started. Both want a phone:

| | Item | Note |
|---|---|---|
| R6 | Latin marked as Latin for screen readers | Wants a test on a device first |
| R7 | Code shrinking (R8) | Needs a device to test the result |

Before either of them: the first run on a phone, as set out at the top of
this file.

Two studies are written up in PLAN.md:

- **The Latin read aloud**: not decided. It also needs a phone, to hear
  what voices it has.
- **A tutor that runs on the phone**: decided on 2026-12-06, left out for
  now (PLAN.md, decision 13). The experiment is in
  [reports/tutor-experiment.md](reports/tutor-experiment.md), with its
  cases, answers and grades in `studies/tutor/`. Do not build any of it
  unless the owner asks again.

Smaller things left open:

- The gap answers of units other than 6.04 have not been read since the new
  rules.
- The tutor study read 80 lesson sentences closely and found faults in the
  analysis or translation of six of them. Three are corrected; the report
  lists the rest (*eadem* and *suis*, *improbius*, *quae*). The other
  lesson sentences have not been read in that way.
- The pipeline's `commercial` profile is kept but no longer worked on.

## 8. What only the owner can do

- Use the app on a phone for a few days. A local session can install it
  and look for faults, but whether the course is pleasant to learn from is
  for a person to say. This is the largest unknown.
- Make the repository public, then, if wanted, add a ruleset on `main` that
  forbids deletion and force pushes. "Require a pull request" would also
  block direct pushes from a working session.
- Confirm the licence of the software. MIT was a default choice; GPL-3.0
  would oblige forks to stay open, and is a change to one section of
  LICENSE.md.
- For Google Play: a developer account, a developer name and contact
  address, an upload key in the repository's secrets, a closed test. The
  steps are in [store/release.md](store/release.md). Search the store for
  other apps called "Cicero" first, and decide whether the package name
  stays.

Questions left open, for the owner to weigh:

- The course is offered under CC BY-NC-SA, and some of what it quotes comes
  from sources under CC BY-SA. LICENSE.md keeps each source under its own
  terms, which is the careful reading; whether the two fit together in one
  database has not been checked by a lawyer.
- The Perseus Hopper statement asks that modifications be offered back to
  Perseus. The texts in `corpus/hopper/` were converted from their XML to
  plain text. A short note to Perseus would settle it.
- Every commit message carries a link to the working session that made it.
  The links open only for the owner. Removing them would mean rewriting
  history, so they were left.

# Cicero

Cicero is the name of the app (until 2026-12-06 it was called Latin Teacher,
which the repository and the package name `org.latinteacher.app` still
carry).

An Android app to learn and practise Latin: Duolingo-style lessons that teach
the grammar explicitly and use real sentences and passages from classical
authors.

Conceived and directed by Shmuel Shmuel. The app, the course and its
translations were written by Claude, an AI model made by Anthropic, working
to that direction. The texts, analyses and grammar it rests on are the work
of others, credited in the app under "Sources and licences" and in
[docs/PLAN.md](docs/PLAN.md), section 4.

- **[docs/PLAN.md](docs/PLAN.md)** — the plan for the app. Start here. What
  comes after the first release is in its section 8, "Roadmap after the
  release candidate".
- **[corpus/](corpus/README.md)** — the Latin texts: about 7 million words by
  56 authors from the Perseus Digital Library, plus the Vulgate Bible, with
  English translations.
- **tools/** — the scripts that collected and converted the texts, the one
  that makes the app's sounds and the one that draws its icon.
- **pipeline/** — builds the graded sentence bank from the corpus and the
  hand-annotated datasets (`fetch_sources.sh`, then `build.py`), and the
  database that ships inside the app (`export_app.py`).
- **content/** — the course itself, written by hand: grammar cards, paradigm
  tables, the chosen sentences with their translations, the glossary.
- **app/** — the Android app (Kotlin, Jetpack Compose).
- **docs/reports/** — what each milestone produced:
  [1, the sentence bank](docs/reports/milestone-1.md);
  [2, the first installable app](docs/reports/milestone-2.md);
  [3, review and reading](docs/reports/milestone-3.md);
  [4a, Stage 2 and two more exercise types](docs/reports/milestone-4a.md);
  [4b, Stage 3 and "what is this case doing here?"](docs/reports/milestone-4b.md);
  [4c, Stage 4, free translation, passage questions and the placement test](docs/reports/milestone-4c.md);
  [5a, Stage 5, the subjunctive](docs/reports/milestone-5a.md);
  [5b, Stage 6, conditions, gerund and gerundive, supine](docs/reports/milestone-5b.md);
  [5c, Stage 7, verse and how to scan it](docs/reports/milestone-5c.md);
  [author packs: Virgil and Ovid in the Read tab](docs/reports/author-packs.md);
  [6, release work](docs/reports/milestone-6.md);
  [roadmap R1, passages for Stages 2 to 6](docs/reports/roadmap-r1.md);
  [roadmap R2, unit 6.04](docs/reports/roadmap-r2.md);
  [roadmap R3, review of constructions and scansion](docs/reports/roadmap-r3.md);
  [roadmap R4, Cicero and Phaedrus in the Read tab](docs/reports/roadmap-r4.md);
  [roadmap R5, the streak freeze](docs/reports/roadmap-r5.md);
  [the tutor study: can a model on the phone answer a learner?](docs/reports/tutor-experiment.md);
  [device test 1: the app on an emulator](docs/reports/device-1.md);
  [roadmap R6, Latin marked as Latin](docs/reports/roadmap-r6.md);
  [roadmap R7, code shrinking](docs/reports/roadmap-r7.md);
  [a lesson is kept when Android ends the app, and since 1.0-rc19 when the app is closed, the phone restarted or the app updated](docs/reports/lesson-kept.md);
  [device test 2: the app on a phone, for a few minutes](docs/reports/device-2.md);
  [roadmap R8, sounds for an answer: built and tested, run on a phone, not yet heard](docs/reports/roadmap-r8.md);
  [roadmap R9, the Latin read aloud: built, tested and measured, run on a phone, not yet heard](docs/reports/roadmap-r9.md);
  [roadmap R9, the sound in two voices of Kokoro's: made, tested and measured, run on an emulator and on a phone, on `main`, heard by the owner, who finds both voices good](docs/reports/roadmap-r9-voices.md);
  [device test 3: the sounds and the voice on a second phone, run and not yet heard](docs/reports/device-3.md);
  [roadmap R12, a companion, Catula the wolf cub, and her widget: built and tested, run on no device, seen by nobody](docs/reports/roadmap-r12.md).
- **[docs/HANDOFF.md](docs/HANDOFF.md)** — for whoever carries the work on:
  where it stands, how to set up, the method, the traps, what is next.
- **[docs/OTHER_LANGUAGES.md](docs/OTHER_LANGUAGES.md)** — how to instruct an
  LLM to adapt this project into an app for another language.
- **[docs/store/](docs/store/release.md)** — what is needed to publish on
  Google Play: the steps, the listing text and the graphics.
- **[docs/privacy.md](docs/privacy.md)** — the privacy policy.

## Status

All seven stages of the course (53 units, 254 lessons, 3,029 real sentences) work
end to end in the app, with four tabs: the path of units, a review of what is
due (spaced repetition of words, forms, constructions and scansion), 32 passages of continuous Latin to read, which open
one by one along the course from Stage 1 to Stage 7, grouped by author and each
with notes and questions (the verse ones can be shown scanned), and a
reference with every grammar card, every table and a
dictionary. Stage 1 covers the first two declensions, the cases and the
present tense; Stage 2 the third and fourth conjugations, the third
declension, the pronouns and the other five tenses of the indicative active;
Stage 3 the passive, the fourth and fifth declensions, relative clauses,
questions, numerals, comparison and the locative; Stage 4 the participles, the
ablative absolute, the infinitives and indirect statement, deponent verbs and
the irregular verbs; Stage 5 the subjunctive and its main uses, from "let us"
to purpose, result, *cum* clauses, reported questions and fear clauses;
Stage 6 conditions, the gerund and gerundive, the supine and the rarer
imperatives, impersonal verbs and clauses inside reported speech; Stage 7 verse: long and short syllables, the hexameter, the
elegiac couplet and the forms the poets use.
Lessons use ten kinds of exercise, among them writing a
translation of your own and scanning a line of verse by tapping its
syllables; a placement test lets a learner who has some Latin
start further on. The app works in dark mode and with large text, and tells a
screen reader what is on each screen.

Version 1.0-rc23 adds Catula, a wolf cub with a laurel wreath who keeps the
learner company on the path and in the lessons, and a widget for the home
screen that shows her with the streak and the day's goal ([roadmap
R12](docs/reports/roadmap-r12.md)). Version 1.0-rc24 puts her on the screen
that ends the placement test and names the widget in the privacy text. Both
are on `main` at the owner's word, are tested on a computer, and have run on
no phone: nobody has seen her move.

Version 1.0-rc22 is a release candidate: the release work of the plan is done,
and what is left needs the owner of the app (a real phone, a Play developer
account, a signing key, a closed test). See
[docs/store/release.md](docs/store/release.md). Version 1.0-rc13 added a short
sound for a right answer, for a wrong one and for a finished lesson ([roadmap
R8](docs/reports/roadmap-r8.md)); the owner heard the three on a phone and keeps them. Version 1.0-rc18 lets them follow the
media volume alone, and gives three more moments a sound: a finished unit, the day's goal reached and a stage passed in the
placement test. Those three are tested and were seen to play on an emulator, and nobody has heard them: their candidates
wait for the owner in `studies/sounds/index.html`. Version 1.0-rc14 added the Latin read aloud ([roadmap
R9](docs/reports/roadmap-r9.md)): the vowel lengths of 98 words in 100 are
worked out, and the app carries the sound of nine
texts in ten (in the app itself since 1.0-rc17, by the owner's decision of 2026-12-13; before that only in a build made for it), read by a machine's voice, with a button to hear each. It is
tested and measured. The owner heard the voice on a phone and found it very
robotic, and chose another from the page of candidates, an Italian voice of
Kokoro's, in a man's and a woman's version. Version 1.0-rc16 has the pack in
both, Nicola and Sara, and a choice between them in Profile, with a button
beside each name to hear the voice ([the two
voices](docs/reports/roadmap-r9-voices.md)): it is tested and measured, ran on an
emulator and on the second phone on 2026-12-13, driven by `adb`, and is on `main` since that day at the owner's word; **the owner heard both on the phone that day and said
"Both voices sound good, much better than before"**. In these voices a long vowel is hardly longer than a short one, and
the app says so. No Latinist has checked the vowel lengths or the
pronunciation. The candidate
voices are in `studies/voices/index.html`, and each report
begins with the decisions that are the owner's, the questions of licence
first. Earlier versions ran on an emulator ([device test
1](docs/reports/device-1.md)) and, for ten minutes and driven by `adb`, on one
real phone ([device test 2](docs/reports/device-2.md)). On 2026-12-12
version 1.0-rc14, with its sounds and with the sound pack, ran on a second
phone with Android 17, again driven by `adb`: the sounds and the readings
start and stop when they should by the phone's own record; of what they
sound like, only what the owner said of the voice is written down ([device test
3](docs/reports/device-3.md)). That phone is kept on vibrate, where the button
to listen did nothing; since 1.0-rc15 (seen on that phone on 2026-12-13, in
1.0-rc16) the Latin is read whenever the media
volume is up. Until 1.0-rc17 the sounds for an answer were still quiet while the phone was
set to silent or to vibrate; since 1.0-rc18 they follow the media volume too, which the owner heard on that phone, kept on vibrate, on 2026-12-13 in 1.0-rc19. No person has used the app yet, and nobody who knows Latin has reviewed the content.

## Install the app on a phone

Every push builds a debug APK. On GitHub open **Actions**, pick the latest
**Build** run, and download `latin-teacher-debug-apk`. Unzip it, open
`app-debug.apk` on the phone, and allow installing from that source when
Android asks. It needs Android 8.0 or later and works offline.

The same run builds the bundle that Google Play takes,
`latin-teacher-release-bundle`. It is signed only if an upload key is in the
repository's secrets.

## Build it yourself

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. This needs JDK 17 or
later and the Android SDK (platform 36).

```bash
./gradlew :app:testDebugUnitTest
```

runs the tests, including twenty-five that play the app like a learner (a lesson in
every unit, a review five days later, every passage and its questions, the
placement test, the dictionary) and save a picture of each screen to
`app/build/outputs/screens/`. Each pictured screen is also checked for
accessibility (size of what can be tapped, a spoken name for every control, a
heading); the faults, if any, are listed in
`app/build/outputs/accessibility.txt` and fail the build.

## Change the course content

The app reads `app/src/main/assets/content.db`, which is built from the files
in `content/` and the analysed sentence bank. After editing a card, a table or
a sentence:

```bash
bash pipeline/fetch_sources.sh ~/latin-sources
```

```bash
python3 pipeline/build.py ~/latin-sources corpus --out build
```

```bash
python3 pipeline/export_app.py build ~/latin-sources
```

The first two are only needed once. The export stops with a list of problems
if a table form is not accepted by the dictionary, a sentence is not in the
bank, or a word has no glossary entry.

## Licence

Free to use, copy and change for non-commercial purposes, teaching and
research included. The software is under the MIT licence; the course and
the documents are under CC BY-NC-SA 4.0; the texts and data of others keep
their own licences. The sound of the Latin read aloud, which the app
carries since 1.0-rc17, is under CC BY-NC-SA 4.0 like the
course, by the owner's decision of 2026-12-13. The whole is in
[LICENSE.md](LICENSE.md).

Texts are provided by the [Perseus Digital Library](https://www.perseus.tufts.edu/hopper/),
Tufts University. See [corpus/README.md](corpus/README.md) for the licences
of the corpus.

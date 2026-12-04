# Milestone 2: the first installable app

Built 2026-12-04.

## Outcome

**Stage 1 of the course works end to end in an Android app.** A learner can
open a unit, read its grammar cards, and play its lessons on real Latin
sentences, with explained feedback, XP, a daily goal and a streak. The app
needs no network.

**It has not yet run on a real phone.** There is no phone or emulator in the
environment it was built in. The app was exercised by a test that runs the
real screens headlessly and plays a lesson in every unit; installing the APK
on a phone is the first real-device check, and it is yours to make.

| | |
|---|---:|
| Units | 11 |
| Grammar cards | 40 |
| Paradigm tables (forms) | 14 (126) |
| Lessons | 44 |
| Authentic sentences, each with a translation | 294 |
| Words in the glossary | 410 |
| APK size (debug build) | 11 MB |

<p>
<img src="img/path.png" width="200" alt="The path of units">
<img src="img/card.png" width="200" alt="A grammar card with a table and cited examples">
<img src="img/unit.png" width="200" alt="A unit with its lessons">
</p>

## What a learner sees

1. **The path.** Eleven units in order; a unit opens when the one before it is
   finished. A switch in the profile opens everything, for people who already
   know some Latin.
2. **Grammar cards.** Each unit starts with three or four cards: the rule in
   plain English, the paradigm table with stems and endings told apart, and
   real examples with author and citation. The cards name the sections of
   Allen and Greenough they follow.
3. **Lessons.** Nine to twelve exercises on the unit's own sentences plus two
   sentences from the three units before it. A missed exercise comes back at the end until
   it is answered. There are no hearts.
4. **Feedback.** After every answer the app says what the form is, what it is
   doing in the sentence where the hand-made analysis makes that certain, the
   rule in one line, and offers the unit's cards again.
5. **XP, daily goal, streak.** 10 XP for a new lesson, 5 for a repeat, 5 more
   for a lesson without a mistake.

Every Latin word in every sentence can be tapped for its dictionary form and
meaning.

<p>
<img src="img/translate.png" width="200" alt="Build the translation">
<img src="img/parse.png" width="200" alt="Parse the word">
<img src="img/table.png" width="200" alt="Complete the table">
<img src="img/feedback.png" width="200" alt="Feedback after a wrong answer">
</p>

### The five exercise types

| # in the plan | Exercise | How it is built |
|---|---|---|
| 1 | Parse the word | From the scholar's analysis of the word: its case, its number, the person of a verb, or statement / command / infinitive. Only features taught so far are asked. |
| 3 | Fill the gap | One word is removed. The wrong options are other forms of the same word, generated from the paradigm and each accepted by Whitaker's dictionary. A form spelled like the right answer is never offered as wrong. |
| 5 | Build the translation | English tiles from the translation, plus distractors from other sentences. Other correct translations listed with the sentence are accepted too. |
| 7 | Match pairs | Words of the lesson against their meanings. No two meanings on one board share a word. |
| 8 | Complete the table | Up to three cells of a paradigm table are blanked. Only rows already taught are blanked. |

## The content

The sentences come from the Milestone 1 sentence bank: only sentences whose
every word was analysed by a scholar, and whose grammar is all taught by the
unit they are placed in. From those I chose the sentences and wrote a translation for each: 294
after the translation check described below.

| Unit | Topic | Lessons | Sentences |
|---|---|---:|---:|
| 1 | First declension; the verb *sum* | 5 | 34 |
| 2 | First and second conjugation: present | 4 | 30 |
| 3 | The accusative: direct objects | 3 | 18 |
| 4 | Second declension: masculine | 4 | 26 |
| 5 | Second declension: neuter | 5 | 32 |
| 6 | Adjectives of the first and second declension | 5 | 36 |
| 7 | The genitive | 3 | 18 |
| 8 | The dative | 3 | 16 |
| 9 | The ablative; prepositions | 3 | 23 |
| 10 | Vocative and imperative | 5 | 34 |
| 11 | Infinitive; *possum* | 4 | 27 |

By author: Seneca 62, Cicero 61, the Vulgate 58, Plautus 49, Ovid 19,
Petronius 9, Vergil 6, and one to four each from Horace, Pliny the Younger,
Tacitus, Juvenal, Phaedrus, Catullus, Tibullus, Propertius, Caesar and Cato.

The three case units (3, 7, 8) are the thinnest, as Milestone 1 predicted. They
are not short of practice: every later unit keeps using those cases.

## How it was checked

Nobody reviews the content, so the build refuses to produce the app database
when a check fails.

| Check | Result |
|---|---|
| Every table form is accepted by Whitaker's dictionary with exactly the case, number, person or mood its row and column claim | 126 of 126 |
| Vowel lengths in the tables against Allen and Greenough | 97 of 126 found printed in the grammar's text. The other 29 could not be checked this way: the digital edition has its paradigm tables as images. They follow the same endings as the checked forms. |
| Every sentence is in the analysed bank, word for word as printed in its edition | 294 of 294 |
| Every word of every sentence has a glossary entry | 294 of 294 |
| Every wrong option in a gap exercise is a real form (accepted by the dictionary) and is not spelled like the right one | 642 gap words |
| Every section of Allen and Greenough cited on a card exists and is about that topic | read one by one |
| Translations read a second time, independently | no wrong translation found; details below |
| App: lessons built for all 44 lessons with 8 different random seeds each; every exercise has exactly one right answer among its options | pass |
| App: a headless run reads the cards of every unit and plays a lesson in each; one run answers wrongly on purpose and checks that the exercise returns and XP is recorded | pass |

27 pipeline tests and 20 app tests run on every push, and the push also builds
the APK (GitHub Actions, workflow "Build").

### Translations

I wrote the translations, so I did not check them myself. A second, separate
pass read all the sentences and the whole glossary without seeing my reasoning
and judged each translation from the Latin alone. It found no wrong
translation. It raised seven smaller points, and I acted on five:

- Two sentences from John 10 (*Dii estis?* and *Filius Dei sum?*) end in a
  question mark that belongs to the longer sentence around them, so the
  printed clause read as a question while its meaning in the Gospel is a
  statement. Both are removed, which is why the course has 294 sentences and
  not 296.
- One sentence had its two accepted translations in the wrong order, and two
  "also accepted" translations were poor English or the wrong verb. Corrected.
- Two points I left as they are: an accepted answer that is clipped but
  understandable English (*I can scarcely.*), and a gate name that the
  scholar's analysis treats as a noun where the reviewer preferred an
  adjective.

This is a check by a second reader, not by a Latinist. If someone who reads
Latin can look through `content/stage1/sentences.tsv`, that is still worth
doing.

## Limits you should know about

- **Not run on a device.** See the top of this report.
- **Sentences and vocabulary are shown without long marks**, as the editions
  print them. The paradigm tables do have them (*portā*, *portārum*). A
  learner therefore sees *porta* in a sentence where the table says *portā*.
  The feedback names the case in words, but marking vowel length in sentences
  needs a checked source for every word and is not in this milestone.
- **"What the word is doing here" is given only where it is certain**: after a
  preposition, for an adjective agreeing with a noun, for a direct object, for
  a genitive that goes with a noun. That is 129 of 892 words. Elsewhere the
  feedback gives the form and the general rule of the case.
- **Sentences often begin with a small letter.** Many are clauses from a longer
  period and are printed exactly as in the edition.
- **Each unit has 16 to 36 sentences.** Repeating a lesson repeats its
  sentences, with different exercises on them.
- **Progress is stored with plain SQLite, not Room** as the plan said. Five
  small tables did not justify the extra library and build step. The plan is
  corrected.
- **The debug APK is signed with a throwaway key.** A build from another
  machine (for instance from GitHub Actions) will not install over one built
  here; uninstall the old one first. Progress is lost when you uninstall.

## Not in this milestone

Left for Milestone 3, as planned: the practice tab with spaced repetition, the
passage reader, the dictionary and the reference grammar. Also not built yet:
streak freeze, and exercise types 2, 4, 6, 9, 10 and 11.

## How to rebuild

The course is in `content/stage1/`: one file per unit for cards and tables,
`sentences.tsv`, `glossary.tsv` and `explain.tsv`. The app database is built
from them and the sentence bank:

```bash
python3 pipeline/export_app.py build ~/sources --report build/app-content-report.json
```

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

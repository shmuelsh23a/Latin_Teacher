# Milestone 3: review and reading

Built 2026-12-04.

## Outcome

**The app now has four tabs: Learn, Practise, Read and Reference.** What a
learner meets in a lesson comes back for review a few days later, at growing
intervals. Five passages of continuous Latin can be read with every word open
to a tap. Every grammar card, every table and every word of the course can be
looked up.

**It has still not run on a real phone.** As in Milestone 2, the app was
exercised by tests that run the real screens without a device. Installing the
APK is the first real-device check.

| | Milestone 2 | Now |
|---|---:|---:|
| Tabs | 1 | 4 |
| Reading passages (words) | 0 | 5 (293) |
| Words in the dictionary | 410 | 532 |
| Things the review can remember | 0 | 57 forms, 366 words |
| App tests | 20 | 38 |
| Pipeline tests | 27 | 33 |
| APK size (debug build) | 11 MB | 11 MB |

<p>
<img src="img/practise.png" width="200" alt="The practise tab with a review due">
<img src="img/reader.png" width="200" alt="A passage with a word tapped and one sentence's English shown">
<img src="img/reader-verse.png" width="200" alt="A poem, line by line, with a note on a word">
<img src="img/dictionary.png" width="200" alt="A dictionary entry with examples">
</p>

## Practise: the review

Every answer in a lesson tells the app something about one or more **items**:

| Exercise | What it says |
|---|---|
| Parse the word, fill the gap | Whether the learner knew that form: for instance "first declension, accusative plural" or "*sum*, 3rd person singular". |
| Complete the table | The same, cell by cell: two right cells count as right when the third is wrong. |
| Match pairs | Each word: right, unless it was part of a wrong try. |
| Build the translation | When right, every word of the sentence counts as known. A wrong translation says nothing about any single word, so it changes nothing. |

Each item has its own schedule. A right answer moves the next review further
away (about 4 days after the first lesson, then about 2 weeks, 7 weeks, 5
months); a wrong one brings it back the next day. Several answers about one
item on one day count once.

The schedule is **FSRS**, the open algorithm Anki uses, as section 6 of the
plan says. I wrote it from the published formulas and checked it against the
authors' own Python implementation: with their test weights, my code gives
their published test intervals exactly (5, 16, 43, 106, 236 days, then 12, 25,
47, 85, 147 after a lapse).

A review session has up to ten exercises on what is due:

- A **form** is asked in a real sentence that contains it, and of those the one
  the learner has seen least. The review does not repeat a memorised sentence
  where a fresh one exists.
- A form that occurs in no sentence of the course is asked in its table. There
  are five, for instance the imperative of *sum*.
- When several cells of one table are due together, they are asked as one
  table exercise.
- **Words** come back as pairs and as sentences to translate.
- Nothing from a unit the learner has not reached is used.

The tab also lists what the learner misses most, and offers a **drill** on any
table already reached: five rounds, every cell asked before any is asked twice.

XP: a review counts like a new lesson (10, and 5 more without a mistake), a
drill like a repeated one (5 and 5).

## Read

| Passage | Opens after | Words | Translation |
|---|---|---:|---|
| *In the beginning*: Vulgate, John 1:1–5 | Unit 9 | 52 | Douay-Rheims Bible (1899) |
| *Write to me*: Pliny the Younger, Letters 1.11, the whole letter | Unit 11 | 53 | written for the course |
| *I hate and I love*: Catullus 85, the whole poem | Unit 11 | 14 | written for the course |
| *Let us live*: Catullus 5, the whole poem | Unit 11 | 66 | written for the course |
| *Gaul and its peoples*: Caesar, Gallic War 1.1.1–4 | Unit 11 | 108 | written for the course |

Each is printed exactly as its edition has it. Tapping a word shows its
dictionary form, its meaning, and the scholar's analysis in words ("verb · 3rd
person plural · perfect indicative active"). Where the grammar is ahead of
Stage 1, a short note on the word says what is going on (30 notes); such words
are marked.
The English is hidden until asked for, sentence by sentence in prose, as a
whole under a poem. Poems keep their lines. Reading a passage to the end gives
15 XP the first time and 5 after.

<p>
<img src="img/library.png" width="200" alt="The list of passages">
</p>

The passages are real literature, so they contain grammar the course has not
taught yet (the subjunctive in Catullus 5, a gerundive in Caesar). I chose
short pieces in which most words are in forms the learner knows, and wrote an
introduction to each that says what is new. "Open all units" in the profile
opens the passages too.

## Reference

- **Grammar**: the 40 cards of the course, by unit, with a search over their
  full text.
- **Tables**: the 14 paradigm tables.
- **Dictionary**: 532 words, with a search over Latin and English. An entry
  shows where the word was first met, when it is next due for review, and up
  to three real sentences that use it.

<p>
<img src="img/reference.png" width="200" alt="The grammar cards by unit">
<img src="img/tables.png" width="200" alt="The tables">
</p>

## How it was checked

| Check | Result |
|---|---|
| Review schedule against the reference implementation's published test | exact match |
| Each of the 57 forms can be asked on its own in a review, with five random seeds | pass |
| A review session at each unit, six seeds each: asks only about what is due, uses no later unit, no sentence twice | pass |
| The sentence seen least is the one chosen | pass |
| Grading: table cell by cell, pairs, translations | pass |
| Progress saved by the Milestone 2 app survives the update, and the new tables work | pass |
| Every passage is exactly the edition's text between its two citations, nothing skipped (the build refuses otherwise) | 5 of 5 |
| The Douay-Rheims text is the corpus's, word for word | pass |
| Every word of every passage has a hand-made analysis and a dictionary entry | 293 of 293 |
| Headless run: a lesson, then the review five days later with one answer wrong on purpose, a table drill, all five passages, the reference and the dictionary | pass, three runs in a row |
| Passage translations, notes and new dictionary entries read a second time, independently | 4 errors and 8 smaller points found; all but one acted on. Details below. |

### The second reading

I wrote the translations, the notes, the introductions and 122 new dictionary
entries, so I did not check them myself. A second, separate pass read all of
them without seeing my reasoning: 24 sentences, 29 notes, 5 introductions and
122 entries. (There are 30 notes now: one was added on its advice.) Every dictionary form came through clean, and all but one
translation line. It found four errors, all corrected:

- **A note on the wrong word.** In Caesar's last sentence *cum* occurs twice,
  first as "with" and then as "when". My note on the second was attached to the
  first. The build now refuses a note on a word that occurs twice in its
  sentence unless the note says which one; that check found a second such note,
  in John, which happened to be on the right word.
- **A wrong statement in the introduction to Caesar**: it said he writes about
  Rome in the third person, and gave *nostra* ("our") as the example.
- **Catullus 5**: *aut* was translated "and"; it is "or".
- **A note said the Roman Province was modern Provence.** It was far larger;
  Provence only has its name from it.

Of the eight smaller points I changed seven: three places where the English
strayed from the Latin word a learner would look for (*At*, *quod*, *illa*), a
note on the evil eye that claimed too much, a date for Pliny's letter (now
"the late 90s AD"), a gloss for *ipse* that lacked the sense the Vulgate needs,
and three river names without a gender.

One point is left as it is. In Catullus 85 the edition's digital text has no
full stop after *requiris*. The course prints editions as they are, and in the
app the line ends there anyway.

The reader also noticed, in the built app, that *senum* ("of old men") was
shown as neuter. That comes from the LASLA file itself, which has *senex* as
neuter throughout. Whitaker's dictionary and the course's own entry say
masculine. The build now compares every noun in a passage with the gender in
its dictionary entry, shows the dictionary's, and reports each difference; this
was the only one among the 328 nouns of the lessons and passages.

This is a check by a second reader, not by a Latinist, as in Milestone 2.

Two repairs to the tooling came out of this work:

- A failed build of the app database used to delete the previous database
  before stopping. It now leaves the last good one in place.
- The headless runs of the app now each start as a new install. Before,
  progress from one run could reach the next through an object Android keeps
  for the whole process. That happens only in tests, where one process plays
  several installs; a phone is not affected.

## A correction to Milestone 1

While choosing passages I found that parts of the Gospels had no analysed
sentences where there should have been some. The cause was in my Milestone 1
code: the PROIEL treebank comes in three files, and I read them one after the
other, although chapters are spread across them. Sentences were therefore
matched out of reading order and some were missed. With the files merged in
reading order the free sentence bank grows from 138,879 to 140,530 usable
sentences. The Milestone 1 report and its tables are corrected, with a note at
the top; the plan's figures too. No sentence already in the course was
affected.

## Limits you should know about

- **Not run on a device.** See the top of this report.
- **The review covers words and forms, not constructions.** Stage 1 has no
  named constructions to review. They join when Stage 2 brings the first.
- **A right translation counts every word of the sentence as known**, even one
  the learner looked up by tapping. The app does not record taps.
- **Five passages, all after units 9 and 11.** A learner in the early units
  sees the Read tab with everything closed, unless "Open all units" is on.
- **Passages show no long marks**, like the practice sentences.
- **A commercial build would lose almost all of this content.** The data is
  modular as you asked: a commercial build drops what it may not use, and now
  does so for passages and card examples as well as sentences. But 282 of the
  294 course sentences and all five passages rest on analyses that are licensed
  for non-commercial use (LASLA and PROIEL). The build then stops, because
  unit 7 is left with no sentence. Going commercial means choosing replacement
  sentences from the commercial part of the bank, which is much smaller
  (Milestone 1 has the figures), or licensing those analyses.

## Not in this milestone

Streak freeze, and exercise types 2, 4, 6, 9, 10 and 11, which come with
Stages 2 to 4 in Milestone 4, together with the placement test.

## How to rebuild

Passages are in `content/passages/`: one file each, with the edition, the two
citations, the Latin and English sentence by sentence, and the notes. Words
that are not in the course glossary go in `content/passages/glossary.tsv`.

```bash
python3 pipeline/export_app.py build ~/sources --report build/app-content-report.json
```

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

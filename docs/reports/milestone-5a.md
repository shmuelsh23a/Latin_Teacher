# Milestone 5a: Stage 5, the subjunctive

Built 2026-12-05.

## Outcome

**Stage 5 is in the app: 4 new units, 20 lessons, 319 more real sentences.**
A learner who finishes it knows the four tenses of the subjunctive, active
and passive, and its main uses: urging and wishing, questions of what to do,
purpose, result, the relative clause that says what kind is meant, *cum*
clauses, indirect commands, reported questions and fear clauses.

**The app now asks why a verb is in the subjunctive.** It also asks whether
a verb is indicative or subjunctive, which tense a subjunctive is, and to tap
the subjunctive in a sentence. The reasons were marked by hand, verb by verb:
305 of them.

**Milestone 5 in the plan was "Stages 5 to 7". I have split it in three**, as
Milestone 4 was split. This is 5a. Stage 6 (conditions, the gerund and
gerundive, the supine) is 5b; Stage 7 (verse and scansion) with the author
packs is 5c.

**It has still not run on a real phone.** As before, the app was exercised by
tests that run the real screens without a device. Installing the APK is the
first real-device check.

**Everything new was read a second time, independently, and the reading
found mistakes.** Six separate passes read the translations, the 34 cards,
the tables and the marked reasons. They found 5 translations that said the
wrong thing, 8 errors in the cards, 1 wrong reason and 20 reasons where a
second answer would have been as good, and about 45 smaller points. All are
corrected or listed below. Nobody who knows Latin has reviewed any of it.

| | Milestone 4c | Now |
|---|---:|---:|
| Units (lessons) | 41 (194) | 45 (214) |
| Real sentences in lessons | 2,108 | 2,427 |
| Grammar cards | 190 | 224 |
| Tables | 153 | 181 |
| Words in the dictionary | 1,205 | 1,274 |
| Forms drilled in real sentences | 452 | 572 |
| Words whose use was marked by hand | 346 | 651 |
| Kinds of exercise in a lesson | 8 | 8 |
| App tests | 50 | 51 |
| Pipeline tests | 40 | 40 |

<p>
<img src="img/5a-card.png" width="200" alt="The first grammar card of unit 5.01: a second mood, with the table of amem and two real examples">
<img src="img/5a-mood.png" width="200" alt="What kind of verb form is this? Answered: subjunctive">
<img src="img/5a-find.png" width="200" alt="Tap the verb in the subjunctive, after checking">
<img src="img/5a-tense.png" width="200" alt="What tense is this subjunctive? A wrong answer, explained">
</p>
<p>
<img src="img/5a-why-main.png" width="200" alt="Why is agatur in the subjunctive? A wish, answered rightly">
<img src="img/5a-why-purpose.png" width="200" alt="Why is videantur in the subjunctive? A wrong answer, explained: purpose">
<img src="img/5a-why-cum.png" width="200" alt="Why is sint in the subjunctive? With cum, answered rightly">
<img src="img/5a-why-question.png" width="200" alt="Why is sentiam in the subjunctive? A reported question, answered rightly">
</p>

## The units of Stage 5

| Unit | Teaches | Cards | Tables | Sentences |
|---|---|---:|---:|---:|
| 5.01 | The present subjunctive: *amem, habeam, ducam, audiam; sim, possim, velim*; "let us", wishes, "what am I to do?", *velim scribas* | 8 | 14 | 71 |
| 5.02 | The imperfect subjunctive: *amarem, essem*; wishes that are not so; purpose with *ut, ne, qui, quo*; result; "the kind of person who"; which tense follows which | 9 | 10 | 74 |
| 5.03 | The perfect and pluperfect subjunctive: *amaverim, amavissem, amatus sim*; *ne feceris*; *cum*, "when", "since", "although" | 8 | 4 | 84 |
| 5.04 | Indirect commands: *rogo ut venias*; reported questions: *quaero quid agas*; fear clauses: *timeo ne veniat*; a summary of *ut* | 9 | 0 | 90 |

Each unit has five lessons. The cards cite the sections of Allen & Greenough
they rest on. Wheelock was again used only to cross-check the order of
topics; nothing is copied from it.

Where the sentences come from: Cicero 96, the Vulgate 76, Seneca 60,
Plautus 21, Ovid 13, Petronius 12, Pliny 11, Caesar 6, and four sentences or
fewer from each of ten other authors. The analyses behind them are from LASLA
(174 sentences), PROIEL (122) and the Perseus treebank (23).

## What the app asks that it did not ask before

**Indicative or subjunctive?** The question "what kind of verb form is
this?" has had the answers indicative, imperative and infinitive since Stage
1. From unit 5.01 it has a fourth.

**Which tense is this subjunctive?** The tense question is now asked of
subjunctives too, among the tenses taught so far.

**Tap the verb in the subjunctive.** A sentence with both moods in it is
shown, and the learner picks the subjunctive. The older question "tap the
verb in the imperfect" is no longer asked of a sentence that has a
subjunctive in it, because "the imperfect" there would mean two things.

**Why is this verb in the subjunctive?** The answers are eleven reasons,
each taught on a card and each with an explanation that is shown after a
wrong answer:

| Reason | Taught in | Verbs marked |
|---|---|---:|
| Urging or ordering: "let us", "let him" | 5.01 | 49 |
| What is wanted, asked or ordered, after another verb | 5.01, 5.04 | 45 |
| With *cum*: "when", "since", "although" | 5.03 | 41 |
| A reported question | 5.04 | 40 |
| A wish: "may", "if only" | 5.01 | 33 |
| Purpose: "in order to", "so that" | 5.02 | 24 |
| A softened statement: "I would like" | 5.01 | 17 |
| The kind of person or thing meant | 5.02 | 17 |
| Result: "so ... that" | 5.02 | 15 |
| Fear: "I fear that" | 5.04 | 15 |
| A question of what to do or think | 5.01 | 9 |

Indirect commands (*rogo ut venias*) share one reason with *velim scribas*,
"what is wanted after another verb". Two separate reasons would have given
two right answers to the same question.

**Fill-the-gap questions never mix the moods.** Where the gap is a
subjunctive, the wrong answers offered are other subjunctives; where it is an
indicative, other indicatives. Choosing between *amat* and *amet* in a gap
would need the learner to know the reason for the mood before the form, and
that is what the "why" question is for.

## Mistakes in earlier stages found while building this one

- **The word *ne* showed the wrong dictionary entry.** Since Stage 2, tapping
  *ne* in a sentence (*ne timeas*) showed "-ne (marks a question)", the entry
  of the ending. It affected sentences in units 2.09, 4.04 and 5.01. *ne* now
  has its own entry.
- **Eight verbs had the wrong tense in a source.** *audirem* and seven others
  were tagged as present subjunctives. The export now compares a regular
  subjunctive's spelling with both tenses and corrects the tag when only one
  fits: 8 corrections among the 65,192 words of the sentence bank.
- **A subjunctive in two words was not joined.** *factus esset* is now linked
  as one form, as *factus est* already was.
- ***plura* was declined as a noun** in fill-the-gap answers (*pluro,
  plurorum*); it is now the comparative of *multus*. The contracted genitive
  *negoti* is left out of gaps.
- **The path gave Stage 5 the title of Stage 4**, and under it said "the
  subjunctive comes next". I saw it only in the screenshot for this report.
  The test now reads the title.

## How it was checked

| Check | Result |
|---|---|
| Every table form is accepted by Whitaker's dictionary with the analysis the table gives it | 1,613 of 1,613 |
| Every form the lessons drill has a table cell where it can be looked up | pass |
| No sentence uses a form taught in a later unit; no question asks for one; no wrong answer offered is one | pass, all 214 lessons, eight random builds each |
| Every kind of question is asked over those builds, and every use that has an explanation is asked | pass |
| A lesson asks about what its unit teaches: the mood in 5.01, a reason for the subjunctive in each of the four units | pass, in at least 8 lessons of 10 |
| The label a question takes its answer from agrees with the analysis its explanation is taken from, the mood included | pass, every word of every sentence |
| "Tap the verb in the imperfect" is never asked of a sentence with a subjunctive; "tap the subjunctive" always has one of each mood | pass |
| Marked reasons: each has a name and a card, is taught no later than its sentence, and sits on a verb the analysis calls subjunctive | pass, 305 reasons |
| Saved progress: the format has not changed since Milestone 3, and the upgrade test from the first version still runs | pass |
| Headless run: cards and a lesson in every stage, the new questions of Stage 5 each played and pictured | pass, 345 pictures |
| Stage 5 translations, cards, tables, dictionary entries and marked reasons read a second time, independently | 14 errors, 20 two-answer questions and about 45 smaller points found. Details below. |

The same 40 pipeline tests and 51 app tests run on GitHub at every push.

### The second reading

I wrote the translations, the cards and the dictionary entries, and I marked
the reasons, so I did not check them myself. Six separate passes read all of
it without seeing my reasoning: four took 80 translations each against their
Latin, looking up the passage where the sense depended on it; one took the 34
cards, the 28 tables, the explanations and the dictionary entries against
Allen & Greenough; and one took the 325 reasons I had marked, asking of each
whether a second reason would be as good.

**Translations: 5 errors, 25 smaller points.**

- *rogatus eras ne referres* (Cicero) was "asked not to bring the matter
  forward". The passage is about account books: "asked not to enter it". The
  note on the card said the same wrong thing.
- *O dignum, quem in consilium patres advocarent!* (Seneca) had "senators".
  The passage is about a father judging his son: "fathers".
- *tu illi nihil dixeris* (Cicero) had "him"; *illi* is Atticus's wife.
  *nunc ubi sit, quaeritis?* (Ovid) had "it"; it is a dead wife.
- *quod cum ita sit, nihil fingam tamen* (Cicero) had "since"; with *tamen*
  it is "although".
- The smaller points were alternatives looser than the Latin (*putares* as
  "you would think" for "you would have thought"), a word's sense in its
  passage (*colligere*, "go through"; *decuriae*, "panels", not "guilds") and
  English that could be misread.

**Cards: 8 errors, about 20 smaller points.**

- Two notes named the wrong speaker. *Quid faciam, dubito* is Paris writing
  to Helen, not Helen answering; *an ne nummi vobis eriperentur timebatis?*
  is said by Catulus, and Cicero only reports it.
- The note on *Vtinam is quidem Romae esset!* said "he is not at Rome".
  Cicero's next words are *Romae est*.
- *si nihil habebis, tamen scribas aliquid* was given as an order standing by
  itself. It hangs on a *velim* earlier in the letter, and is now on the card
  for *velim scribas*.
- "Take the present infinitive and add the endings" was too broad for the
  imperfect subjunctive: *fio* has *fieri* but *fierem*, and a deponent has
  no active infinitive to take. Both are now said.
- "In telling of past events, *cum* takes the subjunctive" was too broad:
  with the perfect it has the indicative (*cum Caesar in Galliam venit*). The
  card now says so.
- The first card of 5.03 showed the perfect subjunctive only in
  constructions taught later. It now says which, and where.
- The table of the perfect subjunctive had long vowels (*amaverīs*) that
  Allen & Greenough do not print, and that made it differ from the future
  perfect in three more forms than the card said. It now follows the grammar.
- Three notes used terms the course has never taught ("accusative of
  exclamation", "genitive of description", "dative of the possessor"); they
  now say it in plain words. Section references now point at the sections
  that give the forms. *ne ... quidem* is explained where it first stands
  beside the *ne* of purpose.

**Reasons: 1 wrong, 20 dropped.**

- *dabunt operam ut eliciant* was marked purpose; the course teaches *operam
  do ut* as a thing seen to, and had marked its twin that way.
- Seven reported questions of what to do (*quid agam nescio*) were marked
  "reported question", but "a question of what to do" is just as true of
  them. Five verbs after *vellem* (*vellem adesses*) were marked "wanted
  after another verb", but the cards teach those very sentences as wishes.
  Eight single verbs were open in the same way. None of the 20 is asked now;
  the sentences stay in the lessons.
- *Unde hoc sciam?* (Luke) may be a future, as the Greek behind it is. The
  sentence is out of the course.

**Left as they were**, with the reader's doubt recorded: *Nolite judicare, ut
non judicemini* stays marked as a purpose although the rule on its card says
a purpose has *ne*, because the card has a note on exactly this; *dixerit
quispiam* stays "softened statement" although some grammars call the form a
future perfect, because Allen & Greenough does not; the card on "the kind of
person who" does not mention that *sunt qui* sometimes has the indicative.

## Limits you should know about

- **Not run on a device.** See the top of this report.
- **Nobody who knows Latin has reviewed this**, as you decided. The grammar
  is grounded on Allen & Greenough and the forms on Whitaker's dictionary; the
  translations and the reasons are mine, read a second time by separate
  passes. Those passes found 14 errors in what I had written, which is a
  measure of how much the first writing can be trusted, and no measure of
  what the second reading missed.
- **A reason for a subjunctive is a judgment.** Grammars disagree at the
  edges, and I dropped every case a reader called open. There will be others.
  The reasons are asked only of the 305 verbs marked, so about one
  subjunctive in seven in these units is never asked for its reason.
- **Conditions are not taught yet.** No sentence of Stage 5 has *si* with a
  subjunctive; "would have" is taught only where it stands alone
  (*fecissem*). Conditions belong to Stage 6.
- **Sequence of tenses is taught as a rule of thumb** on one card, with the
  note that results are freer. Its exceptions are not drilled.
- **The corrections from the second reading were made last.** They are
  covered by the tests, but the cards they changed have not been read a third
  time.
- **The sources contain errors, and the app repeats what they say.** Eight
  wrong tenses were caught by a rule; a wrong mood or person would not be.
- **The review still covers words and forms.** Reasons, uses and written
  translations are asked in lessons but are not scheduled for spaced review.
- **Reading passages are still five, all placed in Stage 1.**
- **The placement test places by stage**: eight questions for the four units
  of Stage 5.
- **A commercial build would lose almost all of this content**: 296 of the
  319 Stage 5 sentences rest on analyses licensed for non-commercial use
  (LASLA and PROIEL). The data is still modular, as you asked.

## Not in this milestone

Stage 6 (conditions, the gerund and gerundive, the supine; Milestone 5b);
Stage 7, verse and scansion, with exercise type 11 and the author packs
(5c); streak freeze; reading passages for Stages 2 to 5; spaced review of
constructions.

## How to rebuild

Stage 5 is in `content/stage5/`, laid out like Stage 4. The reasons are in
`uses.tsv`, one verb to a line, with the names explained in `explain.tsv`.

```bash
python3 pipeline/export_app.py build ~/sources --report build/app-content-report.json
```

The build prints every problem it finds and writes nothing if there is one.

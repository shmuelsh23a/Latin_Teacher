# Milestone 4a: Stage 2 and two more exercise types

Built 2026-12-04.

## Outcome

**Stage 2 is in the app: 13 new units, 65 lessons, 533 more real sentences.**
A learner who finishes it knows all four conjugations in the six tenses of the
indicative active, the third declension, and the pronouns. Lessons now use
seven kinds of exercise: the two new ones are **find the word** and **build
the Latin**.

**It has still not run on a real phone.** As before, the app was exercised by
tests that run the real screens without a device. Installing the APK is the
first real-device check.

**Milestone 4 is split in three.** The plan had Stages 2, 3 and 4 as one
milestone. I am delivering one stage at a time, so that each can be installed
and checked on its own: 4a is this report, 4b is Stage 3, 4c is Stage 4 with
the placement test. The plan is updated.

| | Milestone 3 | Now |
|---|---:|---:|
| Units (lessons) | 11 (44) | 24 (109) |
| Real sentences in lessons | 294 | 827 |
| Grammar cards | 40 | 95 |
| Tables | 14 | 69 |
| Words in the dictionary | 532 | 771 |
| Forms drilled in real sentences | 52 | 248 |
| Kinds of exercise | 5 | 7 |
| App tests | 38 | 40 |
| Pipeline tests | 33 | 35 |
| APK download from GitHub (zipped) | 10.3 MB | 10.6 MB |

<p>
<img src="img/4a-path.png" width="200" alt="The path of units, with the heading of Stage 2">
<img src="img/4a-card.png" width="200" alt="A grammar card of unit 2.10 with the table of hic">
<img src="img/4a-find.png" width="200" alt="Find the word: the noun an adjective agrees with, after checking">
<img src="img/4a-build.png" width="200" alt="Build the Latin, after checking">
</p>

## The units of Stage 2

| Unit | Teaches | Sentences |
|---|---|---:|
| 2.01 | Third conjugation: *duco, ducere*; its imperative and infinitive | 33 |
| 2.02 | Fourth conjugation and the *-io* verbs: *audio*, *capio* | 33 |
| 2.03 | Imperfect, all conjugations, *sum* and *possum* | 37 |
| 2.04 | Future: *-bo, -bis, -bit* and *-am, -es, -et* | 38 |
| 2.05 | Third declension: *rex, regis*; *nomen, nominis* | 40 |
| 2.06 | Third declension, i-stems: *hostis*, *animal* | 40 |
| 2.07 | Third-declension adjectives: *omnis, omne* | 42 |
| 2.08 | Personal and reflexive pronouns: *ego, tu, nos, vos, se* | 44 |
| 2.09 | *is, ea, id* | 44 |
| 2.10 | *hic, ille, iste* | 46 |
| 2.11 | Perfect; the perfect stem and the principal parts | 46 |
| 2.12 | Pluperfect and future perfect | 45 |
| 2.13 | *ipse, idem*; *unus, solus, totus* and the others in *-ius* | 45 |

Each unit has three to five cards and five lessons. A card explains one
point, most show a table, and all but one give two to seven real examples. Every card cites the sections of Allen &
Greenough it rests on. Wheelock was used only to cross-check the order of
topics; nothing is copied from it.

A sentence appears in a unit only if every form in it has been taught by then.
That is why the future tense has sentences from Seneca and the Vulgate but
hardly any from Caesar, who rarely uses it; and why the sentences get longer
as the stage goes on.

Where the sentences come from: 346 from texts analysed by LASLA (Seneca,
Cicero, Caesar, Sallust, Ovid, Catullus and others), 164 from the PROIEL
treebank (the Vulgate New Testament, Caesar, Cicero's letters), 23 from the
Perseus treebank.

### The dictionary now gives principal parts

From unit 2.11 a learner needs the perfect stem, so every verb in the
dictionary, in Stage 1 as well, is now shown as *duco, ducere, duxi, ductum*.
Third-declension nouns show their genitive (*rex, regis* m.) and adjectives
their forms (*omnis, omne*). The fill-the-gap exercise shows the same line as
its hint.

## The two new kinds of exercise

**Find the word** (type 2 in the plan). The sentence is shown as words to
tap. There are five questions:

| Question | Asked when |
|---|---|
| "Tap the noun that *omne* agrees with" | The adjective has exactly one noun in its case, number and gender. |
| "Tap the direct object of *debeo*" | Every accusative in the sentence is an object of that verb. |
| "Tap the subject of *vicit*" | Every nominative in the sentence is that verb's subject. |
| "Tap a word in the dative" | Any case the learner knows. Every word in that case counts as right. |
| "Tap the verb in the imperfect" | The sentence has verbs in two tenses or more. |

The app never asks a question that has a second defensible answer it would
mark wrong: if a sentence has another accusative that is not the object (after
a preposition, say), it is not used for the object question.

After the answer the app says what the word is and why: "*gratiam* is the
accusative singular of *gratia*. It is the direct object of *debeo*."

**Build the Latin** (type 6). The English is shown; the learner picks the
Latin words. Among the tiles are one or two **wrong forms of the same words**
(*dolueris* beside *dolebis*, *omne* beside *omnia*), and only forms the
learner has been taught. So the exercise is about choosing the form. **The
order of the words is not marked**: Latin order is free, and the author's
order is one of many correct ones. After the check the app shows the sentence
as the author wrote it. A wrong form is explained: which form it is, and which
was needed.

Over all 109 lessons, built eight times each with different random choices,
the mix in Stage 2 is: parse the word 17%, fill the gap 18%, build the
translation 17%, complete the table 17%, build the Latin 15%, find the word
9%, match pairs 8%. Every lesson has at least one translation and one table.

### How the app knows which words go together

The find-the-word questions need to know that an adjective belongs to a noun,
or an object to a verb. That comes from two places:

- **The syntax annotated by hand** in the Perseus and PROIEL treebanks, where
  the sentence has it. About one sentence in five does.
- **Rules, where it does not** (the LASLA texts have forms but no syntax).
  The rules only speak when the sentence leaves no choice: an adjective is
  linked to a noun only if that noun is the only one in the sentence with its
  case, number and gender; an accusative is called the object only if the
  sentence has one verb and the accusative does not follow a preposition; a
  nominative is called the subject only if it is the only one, the verb is in
  the third person and agrees with it, and the sentence has no form of *sum*
  (where the nominative might be the predicate).

427 words in 312 sentences have such a link; 288 of the links come from the
rules (111 adjective and noun, 107 object, 70 subject). The build writes every
rule-made link to its report, and I read all 288. That is my own check, not an
independent one.

### Wrong answers that the English cannot tell from the right one

Fill the gap and build the Latin offer other forms of the same word. In Stage
2 that brought a new problem: *tacebat* and *tacuit* are both "he was silent"
in English, and after *si* or *cum* English says "if I can" where Latin has
the future or future perfect. A learner who chose *tacuit* for *tacebat* would
be marked wrong with nothing in the English to go by. The build now leaves out
such a form: the imperfect is never offered against the perfect or the perfect
against the imperfect, the future perfect is not set against the present,
future or perfect, and inside a clause that *si, nisi, cum, ubi, dum* or the
like begins, the present, future and future perfect are not set against each
other. A new test checks this on every sentence.

## How it was checked

| Check | Result |
|---|---|
| Every table form is accepted by Whitaker's dictionary with the analysis the table gives it | 647 of 647 |
| Every form the lessons drill has a table cell where it can be looked up | pass |
| No sentence uses a form taught in a later unit; no question asks for one; no wrong answer offered is one | pass, all 109 lessons, eight random builds each |
| Find the word: the answer set is complete (no other word in that case, no other accusative or nominative) | pass |
| Build the Latin: the right words are among the tiles; each wrong form makes the answer wrong; any order is accepted | pass |
| Links: adjective and noun share case and number; objects are accusatives of a verb; subjects are nominatives of a finite verb in the same number | pass, 427 links |
| No wrong answer reads the same in English as the right one | pass |
| Saved progress: the format has not changed since Milestone 3, and the upgrade test from the first version still runs | pass |
| Headless run: the cards and a lesson of every one of the 24 units, a review five days later, all passages | pass |
| Stage 2 translations, cards, tables and dictionary entries read a second time, independently | 9 errors and about 40 smaller points found; 46 translations, 13 places in the cards, 2 references and 2 dictionary entries changed. No wrong form in any table. Details below. |

### The second reading

I wrote the translations, the cards and the dictionary entries, so I did not
check them myself. Three separate passes read all of it without seeing my
reasoning: two took half of the 533 translations each and compared every one
with the Latin, looking up the passage where the sense depended on it; the
third read the 13 units, every table cell and the 239 dictionary entries
against Allen & Greenough.

**Translations: 6 errors, all corrected.**

- *nullum eorum perstat* (Seneca, of the stars) was "None of them lasts". It
  means "None of them stands still".
- *'Quam brevis est!'* (Ovid) was "How short it is!". The lover is finding
  fault with a girl: "How short she is!"
- *'hic faciet, si vos non feceritis'* (Suetonius) was "This man will do it".
  The centurion is pointing at his sword: "This will do it".
- *Nescierat soror hoc* (Ovid) was "His sister had not known this". The
  speaker means her own sister.
- *sunt et sua dona parenti* (Vergil) left out *sua*: now "There are gifts of
  his own for the father too".
- *Causa tua est dispar* (Ovid): the second accepted answer, "unlike mine",
  compared the wrong people.

**About 30 smaller points, 40 lines changed.** The largest group is the
imperfect: 11 sentences showed it as a plain English past ("he asked") with
"he was asking" only as a second accepted answer. They are now the other way
round, so the English shows the tense the unit is teaching. *At illi tacebant*
(Mark) and *At illi tacuerunt* (Luke) had the same English; they are now "But
they kept silent" and "But they held their peace". Four sentences where
*hic* was shown as "him", "her" or "he" now say "this one", "this woman",
"this man". In five the English named the wrong person where the Latin leaves
it open and the passage settles it ("She had given advice", of Hersilia).
The rest are single words: *neque enim* without an added "either", *tamen*
not dropped, *de aliis* as "other things", *praesidium* as "protection", and
second accepted answers that turned *si* into "when" or "though".

**Left as it is:** sixteen sentences where Latin has the future or future
perfect after *si* or *cum* and the English has the present ("if I can", "when
it comes"). That is how English says it, the cards of units 2.04 and 2.12
explain it with these very sentences, and the build keeps the look-alike forms
out of the answers (see above).

**Cards: 3 errors, all corrected.**

- Unit 2.06 gave *nox, noctis* as an example of a noun "ending in *-s* or *-x*
  after a consonant". The rule is now stated by the stem: one syllable in the
  nominative and a stem ending in two consonants (*noct-*, *urb-*).
- Unit 2.11 said perfects in *-avi* and *-ivi* "drop the *-v-* and the vowel
  after it", with *nesciit* as an example. In *nesciit* only the *-v-* is
  gone. The two are now described separately.
- Unit 2.11 listed *veni*, *vidi* and *dedi* under the third conjugation, and
  *credidi* as doubling its first syllable. Reworded.

**Nine smaller points in the cards changed:** "first person" where "first
person singular" was meant; *capio* said to go like *duco* "everywhere else",
which is true only of the present; *canis* and *iuvenis* now named as
exceptions among the i-stems; *rete* replaced by *mare* as the model neuter
(the ablative of *rete* is irregular); *parens* taken out of an i-stem table;
the three adjectives in *-er* among the nine in *-ius*; the one-line
explanation of the present tense; a note on *fer*; the rule of thumb for
telling *habeo, habere* from *duco, ducere*. Two references pointed at a
section of Allen & Greenough that belongs to another topic. Two dictionary
entries: *parens* is masculine or feminine, *sustineo* lacked its fourth part.

**One point decided and now stated in the card.** Allen & Greenough print the
nominative *hīc* and *hōc* with long marks. The course writes *hic* and *hoc*
(nominative and accusative) short, as modern grammars do, and *hōc* long only
in the ablative. The card of unit 2.10 now says so.

**Not changed:** nouns such as *hostis* and *testis* are given as masculine,
the usual simplification, though they can be feminine; three verbs are shown
without a rare fourth part (*doleo, fremo, fugio*).

**What this check did not cover.** The third pass could read Allen &
Greenough's text but its paradigms are pictures in that edition. It opened the
pictures for *possum*, *capio*, the future perfect, *ego*, *tu*, *is*, *hic*
and *idem*, and checked the other tables from its own knowledge. Every table
form is separately accepted by Whitaker's dictionary with the right analysis,
but the dictionary does not check long marks. So the long marks of those
other tables rest on my reading and one second reading, neither against the
printed paradigm.

This is a check by a second reader, not by a Latinist, as in the earlier
milestones.

## Limits you should know about

- **Not run on a device.** See the top of this report.
- **Nobody who knows Latin has reviewed this**, as you decided. The grammar
  is grounded on Allen & Greenough and the forms on Whitaker's dictionary; the
  translations are mine, read a second time by a separate pass.
- **Build the Latin accepts any order of the right words**, even one no Roman
  would write (*non* at the end, a preposition after its noun). Marking order
  needs rules I would not trust yet.
- **Some forms are never offered as wrong answers** because the dictionary
  does not have them: the short perfects of the fourth conjugation (*audieram*
  beside *audiveram*), and the forms of two rare words. 114 forms in all,
  listed in the build report. The right answers are not affected.
- **Find the word is asked less often than the other kinds** (9% of
  exercises), because few sentences qualify under the strict rules above.
- **The review still covers words and forms, not constructions.** Stage 2
  turned out to have none to name; the first come with Stage 3 (relative
  clauses, questions).
- **Reading passages are unchanged**: five, all placed in Stage 1. Passages
  for Stage 2 are not written yet.
- **A commercial build would lose almost all of this content**, as in
  Milestone 3: 510 of the 533 Stage 2 sentences rest on analyses licensed for
  non-commercial use. The data is still modular, as you asked.

## Not in this milestone

Stage 3 (4b) and Stage 4 with the placement test (4c); exercise types 4, 9,
10 and 11; streak freeze; passages for Stage 2.

## How to rebuild

Stage 2 is in `content/stage2/`: one file per unit, `sentences.tsv` with the
chosen sentences and their translations, `glossary.tsv`, and `explain.tsv`
with the one-line explanations shown after a wrong answer.

```bash
python3 pipeline/export_app.py build ~/sources --report build/app-content-report.json
```

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

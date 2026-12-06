# Roadmap R4: Cicero and Phaedrus in the Read tab

Version 1.0-rc6, 2026-12-06.

## What was added

Ten passages, 703 words of Latin, with 311 notes and 54 questions. The Read
tab now holds 32 passages. Cicero, who had two short passages, has seven;
Phaedrus is a new author with five.

| After unit | Passage | Words | What it shows |
|---|---|---|---|
| 4.07 | Phaedrus 1, prologue, "What Aesop found" | 39 | a relative clause that comes first; deponent infinitives |
| 4.07 | Phaedrus 1.1, the wolf and the lamb | 91 | participles, deponents, the pluperfect |
| 5.03 | Phaedrus 1.4, the dog and his reflection | 42 | *cum* with the imperfect subjunctive; accusative and infinitive |
| 5.04 | Phaedrus 1.24, the frog who burst | 55 | two indirect questions; ablative of comparison |
| 6.01 | Phaedrus 1.13, the fox and the crow | 72 | a condition contrary to fact |
| 6.04 | Cicero, In Catilinam 1.1, "How long, Catiline?" | 80 | futures in *-re*; five indirect questions |
| 6.04 | In Catilinam 1.2, "What times! What morals!" | 69 | *oportebat* with an infinitive; deponents |
| 6.04 | In Catilinam 1.5, the camp in Etruria | 102 | a clause of fearing; gerundive; relative clause of result |
| 6.04 | In Catilinam 1.6 (first part), "You are held on every side" | 95 | relative clause of characteristic; *licet* with the subjunctive |
| 6.04 | In Catilinam 1.10 (from *quae cum ita sint*), "The gates are open" | 58 | imperatives, two of them deponent; *modo* with the subjunctive |

**Cicero.** The roadmap asked for "a speech or letter of Cicero in pieces".
The first speech against Catiline was chosen because it is what most
learners of Latin are aiming at, and because its opening is short sentences.
The five pieces are in the order of the speech and each intro says what
Cicero has said in between. They stand after unit 6.04, the last unit of
syntax: nothing in them is later than the course, and where the grammar is
that of unit 6.04 itself (*oportet*, *licet*) the notes say so.

**Phaedrus.** The prologue and four whole fables, each placed after the unit
whose grammar it shows best. Two of them hold sentences the lessons already
use: *an bove esset latior* is a lesson sentence of unit 5.04 and *si vocem
haberes, nulla prior ales foret* of unit 6.01, so the learner meets in its
place a sentence they have already worked on. The verse is iambic senarii,
which the course does not teach. The fables keep their lines on the screen
and have no "show the scansion" switch; each intro says they are verse to be
read as prose.

All ten translations were written for the app.

## What had to change in the pipeline

A stretch of an edition can be a passage only if every sentence of it is in
the sentence bank. Phaedrus was whole. The opening of the speech against
Catiline was not, for two reasons, and both were mended without touching
anything the lessons use.

1. **A sentence that the first source left half analysed hid the copy that
   a later source had analysed fully.** The bank keeps the first copy of a
   sentence it meets and drops the rest. The Perseus treebank has *nihilne
   te nocturnum praesidium Palati ...* with one word unanalysed, so that
   copy was unusable, and LASLA's good copy had already been dropped as a
   duplicate. Now, where the first copy has a word without analysis and a
   later source's copy is whole, the later copy is kept for reading (grade
   R, at the end of the bank, so that no existing id moves). The first copy
   is judged again after the inflection classes are filled in, because some
   words (*nihil*) only become usable then. Eleven sentences came into the
   bank this way: this one from Cicero, three from Sallust's *Catiline*,
   five from Petronius and two from Revelation. Every sentence, word, lemma
   and example that was in the bank before is unchanged, and so is the
   build report.
2. **Two sources divide the words differently.** The treebank writes
   *quamdiu* as one word where the edition prints *quam diu*, so the
   treebank's sentence and LASLA's are both in the bank for the same printed
   text. A passage now takes such a sentence from the source the bank reads
   first, unless that copy's words cannot be lined up with the printed ones
   and a later copy's can (`first_source` in `pipeline/export_app.py`).

Two tools:

- `pipeline/show_passage.py` is new. It prints what the app shows for every
  word of a passage (dictionary entry, gloss, form, note) and the questions
  with their answers: what `show_unit.py` does for lessons.
- `pipeline/passage_draft.py` no longer prints a sentence twice when two
  sources hold it.

## A fault found on the way

*latior* in the lesson sentence *tum natos suos interrogavit, an bove esset
latior* (unit 5.04) was shown as a form of *latus*, "side, flank". The frog
fable needed *latus*, "broad", in the dictionary, and with it there the
lesson word is now right as well. Comparing the new content database with
the old one table by table, this is the only thing outside the new passages
that changed: cards, tables, explanations, lesson sentences, units and the
22 older passages with their words, notes and questions are identical, and
no older dictionary entry changed (117 were added).

## Checks

- The content build accepts all 32 passages with no problem reported: every
  sentence is in the bank, the rows together are what the edition prints
  between the two citations, and every word has a dictionary entry.
- 37 words of the new passages have a correction to the source's analysis in
  `content/analysis.tsv` (mostly comparative adverbs that the source files
  under an adjective, and *castra* as the plural noun).
- I printed the ten passages with `show_passage.py` and read every word
  line. That reading changed the entry shown for *quem* in *quem ad finem*,
  the case shown for *tempora* and *mores*, and several notes.
- Pipeline tests: 76 pass (67 before). The nine new ones cover the two
  changes above and the two packs: the five pieces of the speech in order,
  five fables in verse with their lines and no scansion, no sentence shown
  twice, *quam diu* as two words.
- App tests: all pass, among them the one that opens every passage, taps a
  noted word, shows the English and pictures the screen, and the one that
  answers every passage's questions. The content test now also names the
  two packs.

## A fault GitHub's build found

The first push failed on GitHub at the pipeline tests, which had passed
here. The new test file loads the readers of the sources, and they need
`lxml`, which the build on GitHub does not install: its pipeline step is
meant to run with nothing but Python. The eight tests of that file now skip
themselves where the readers cannot be loaded, as the tests that need the
sources already do. So on GitHub those eight are not run; the check on the
two packs in the shipped database is. The suite was then run here both
ways, with `lxml` (76 pass) and with it hidden (49 pass, 27 skip).

## Independent reading

Two fresh instances of the same AI model read the passages, one the five of
Cicero and one the five of Phaedrus. Each was given the passage files, the
printout of what the app shows, and Allen & Greenough; neither was told what
I had concluded. Both checked every word line. Neither found a word under
the wrong dictionary entry or a question whose marked answer was wrong.
What they did find:

**Cicero** (3 errors, 9 probable faults, 8 matters of taste):

- *quae* in *quae iam mecum licet recognoscas* and *factum* in *quod iam
  pridem factum esse oportuit* were shown as nominative; both are accusative.
  Corrected.
- The intro of the last piece said three of its imperatives are deponent;
  there are two. Corrected.
- Notes were missing where a learner would stumble: *dicat*, singular after
  *omnes boni ... quam quisquam*; the perfect infinitive in *factum esse
  oportuit*; *consilium capere*; *etiam* meaning "still". Added.
- *obliviscere* (imperative) and *abutere* (future) are spelt alike, and the
  questions on them offered the other reading as a wrong answer without
  saying why the context excludes it. The explanations and the note now say
  so.
- *si minus* was explained as "if fewer than all" and shown under *parum*,
  "too little". It is "if not"; the note and the entry were changed.
- The meeting at Laeca's house was "a few nights before" in one note and
  "the night before" in another. Both now follow Cicero's own *superiore
  nocte*: two nights before.
- One intro called Scipio Nasica and the others "earlier consuls" (Nasica
  held no office) and gave "twenty days" as a fact; it is Cicero's round
  figure. Both reworded.
- *boni* was a noun with a note in one piece and a bare adjective in
  another. Made alike.

**Phaedrus** (3 errors, 7 probable faults, 11 matters of taste):

- The intro of the wolf and the lamb said three sentences have no verb. Two
  have none, and one of those (*Repulsus ille veritatis viribus*) finds its
  verb, *ait*, in the next line. The intro and the note on *ait* now say
  this.
- *dum* with the present in a past story was explained only in the fox
  fable, which opens later than the frog fable that also has it. The note
  was added there, and both translations now say "while she was trying",
  "while he was trying", as Allen & Greenough § 556 directs.
- In the dog fable the translation gave *adeo* as "for all that" and the
  note as "nor indeed". The translation was wrong; it is now "could not so
  much as reach". A note said the noun *cibum* stands inside the relative
  clause; it does not. Rewritten. *et ... nec* had no note. Added.
- *inops* was "the poor man" in the translation and "the weak man" in the
  question. Now "the weak man" throughout.
- The prologue's intro said more about Phaedrus's life than is known, and
  called him "the first Roman" to make a book of fables; by his own account
  he was born in Pieria. Reworded.
- One wrong answer ("he wants to eat the cheese") was true of the crow,
  though not an answer to the question. Replaced.

Left as they are, and why: form labels differ a little between sentences
taken from different sources (the gender of *te*, of *omnium*; *etiam* as
adverb or conjunction), which is how the sources tag them and does not
mislead; *adducor ut* is called a clause after a verb of persuading, which
A&G § 563 allows; "the council of state" for *publicum consilium* stands.

## What was not checked

- **The app has still not run on a real phone.** Everything here was tested
  on the JVM with Robolectric. How fifteen lines of unscanned verse sit on a
  small screen was seen only in the test's pictures: the fables keep their
  lines, and the longer lines run on to a second row.
- **Nobody who knows Latin has reviewed these passages, or the course.** The
  second readings were done by other instances of the same AI model that
  wrote them. They found real errors, which suggests others remain.
- The historical statements in the intros (the dates of November 63, the
  decree, Laeca's house, what is known of Phaedrus) were checked against
  Cicero's own text and from memory, not against a reference work.
- The sense of *adeo* with *nec* and of *improba* with *fauce* rests on our
  reading; no large dictionary was consulted.
- The Latin is what the Perseus editions print (Clark's text of Cicero; the
  Perseus text of Phaedrus, which at 1.13.2 reads *fere dat poenas turpi
  paenitentia* where other editions differ). It was not compared with any
  other edition.
- The eleven sentences that came into the bank for reading only were not
  read; none of them except the one from Cicero is shown anywhere.

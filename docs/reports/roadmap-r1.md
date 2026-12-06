# Roadmap R1: reading passages for Stages 2 to 6

Version 1.0-rc3, 2026-12-06.

## What was found

**No stretch of real Latin of passage length stays wholly inside the grammar
of an early stage.** The plan asked for passages "chosen so that they need
only the grammar taught so far". A search of the whole sentence bank showed
this cannot be kept for Stage 2 and hardly for Stage 3: of 93,869 full
sentences only 9,221 are readable with Stage 2's grammar, and they almost
never stand next to one another for sixty words. The rule actually used is:

> A passage stands after the unit whose grammar it mainly shows. Whatever it
> uses from a later unit is explained in a note on that word.

This is how the first nine passages already worked (John 1 after unit 1.09
needs a note on *erat*). From Stage 4 on, the search found many passages that
need nothing later than their own stage.

## What was added

Thirteen passages, 1,067 words of Latin, with 291 notes and 71 questions.
The Read tab now holds 22 passages, which open one by one along the course.

| After unit | Passage | Words | What it shows |
|---|---|---|---|
| 2.11 | Luke 7:44–46, "Do you see this woman?" | 53 | the perfect tense |
| 2.13 | Seneca, Letters 66.32, "Reason alone" | 64 | third declension, *hic* and *ille* |
| 2.13 | Ovid, Fasti 1.197–206, early Rome (verse, scanned) | 63 | imperfect and perfect side by side |
| 3.05 | Matthew 10:39–42, "A cup of cold water" | 70 | relative clauses, the future |
| 3.08 | Cicero, Pro Archia 22, on the poet Ennius | 57 | the present passive |
| 3.10 | Caesar, Civil War 3.88.3–6, Pompey's line at Pharsalus | 85 | numerals, fourth and fifth declension |
| 4.05 | Caesar, Civil War 1.12, the towns go over to Caesar | 83 | ablative absolute, indirect statement, deponents |
| 4.07 | Sallust, Catiline 8, why Athens is famous | 98 | deponents, *malo*, passive infinitive |
| 5.02 | John 12:46–50, "A light into the world" | 99 | purpose clauses |
| 5.04 | Caesar, Civil War 2.43, panic on the shore | 118 | indirect commands, result clauses, indirect question |
| 6.01 | Cicero, Pro Roscio Amerino 83, "If I liked accusing" | 109 | conditions contrary to fact |
| 6.02 | Seneca, On Anger 2.24, on suspicion | 87 | gerundive of obligation, gerund |
| 6.03 | Cato, On Farming 50, orders for spring | 81 | future imperatives |

Three new authors appear in the Read tab: Cicero, Sallust and Cato. Seneca,
who had no passage before, has two. The three Bible passages use the
Douay-Rheims translation, word for word as the corpus has it; the other ten
translations were written for the app.

## How they were chosen

Two small tools were added to the pipeline:

- `pipeline/find_passages.py` lists every stretch of an edition that (a)
  begins and ends where the edition's own citation units do, (b) consists
  only of sentences that are in the bank with a hand-made analysis, and (c)
  needs no grammar beyond a given unit, or beyond it in a stated share of
  its sentences. It ranks them by how much of the stage's own grammar they
  use. It chooses nothing.
- `pipeline/passage_draft.py` prints, for a chosen stretch, each sentence
  with the bank's analysis of every word and the words that still lack a
  glossary entry.

From the lists I chose by hand, preferring short sentences, a passage that
makes sense on its own, an author or a subject the course had not yet
shown, and a clear display of the stage's grammar. Passed over, among
others: Augustus's *Res Gestae* 23–24 (too many rare words for Stage 3),
Suetonius on Augustus at Alexander's tomb (three very long sentences),
lyric poems of Horace (a metre the course does not teach), and an Ovid
passage unsuitable for a general audience.

## Checks

- The content build accepts all 22 passages with no problem reported: every
  sentence is in the bank once, the rows together are exactly what the
  edition prints between the two citations, the Bible translations equal
  the corpus word for word, and every word has a glossary entry (225 new
  entries).
- Four words of the new passages have a correction to the source's analysis
  in `content/analysis.tsv` (a gender, a case, a tense, a number).
- Pipeline tests: 66 pass. App tests: all pass, among them the one that
  opens every passage, taps its words and answers its questions; the
  accessibility check reports no fault.
- The test that required the passages of one author to stand next to one
  another in the file order was replaced: passages now stand in the order
  of the course, and the Read tab shows each author once, where their first
  passage stands.

## Independent reading

See the section added below once the second reading is done.

## What was not checked

- The app has still not run on a real phone. The Read tab with 22 passages
  was pictured by the tests, not used by a person.
- Nobody who knows Latin has read the new passages. The second reading was
  done by another instance of the same AI model, given the files and not my
  opinion of them.
- The passage from Cato uses rare farming words and old spellings. Its
  translation follows the standard understanding of the chapter, but this
  is the passage most likely to hold an error.
- Ten of the thirteen translations are my own. They aim to be close to the
  Latin rather than elegant.

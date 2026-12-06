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

Thirteen passages, 1,067 words of Latin, with 296 notes and 71 questions.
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
  the corpus word for word, and every word has a glossary entry (226 new
  entries).
- Seven words of the new passages have a correction to the source's analysis
  in `content/analysis.tsv`.
- Pipeline tests: 67 pass. App tests: all pass, among them the one that
  opens every passage, taps its words and answers its questions; the
  accessibility check reports no fault.
- The test that required the passages of one author to stand next to one
  another in the file order was replaced: passages now stand in the order
  of the course, and the Read tab shows each author once, where their first
  passage stands.

## A fault GitHub's build found

The first two pushes of this work failed on GitHub although the same tests
passed here. The cause was older than this work: one Stage 4 translation
contained a dash standing alone, and the dash could be drawn, by chance, as
one of the spare word tiles of another exercise. A tile that is only a dash
gives a screen reader nothing to say, and the accessibility check added in
milestone 6 refuses it. Which spare tiles are drawn is random, so the fault
showed in one run and not in another.

Fixed in three places: the translation now uses a colon; the content build
no longer makes a tile out of a dash, a bracket or a quotation mark; and
the answer checker ignores quotation marks at the edge of a word, so a
sentence with quoted speech can still be built from its tiles. A new
pipeline test requires every tile to begin and end with a letter or a
digit (67 pipeline tests now).

## Independent reading

Two fresh agents, each given the passage files, the glossary and the tools
to print the bank's analysis, and not told what I thought of the passages,
read them word by word: one took Stages 2 to 4, the other Stages 5 and 6.
Neither found a mistranslated sentence or a question whose marked answer is
wrong or whose wrong answer could be defended. They found 9 errors,
about 15 doubts and some 30 small improvements. All errors were corrected;
every doubt was either corrected or written into a note as a doubt.

Errors, all corrected:

- **Words that showed the wrong dictionary entry when tapped.** *adpulsas*
  ("brought to land", from *appello, appellere*) showed "call, name" (from
  *appello, appellare*); *suos* ("his men") showed the pronoun *se*;
  *ubi* meaning "when" showed only "where"; *dum* meaning "so long as"
  showed only "while". The first reading had not looked at this; after the
  second found it I printed what the app shows for every word of all
  thirteen passages and read it through. No further case turned up.
- **Wrong statements in four introductions**: the coins in Ovid are given
  by people to one another, not to Janus; Caesar 1.12 has more ablatives
  absolute than the three I had counted (it now says "several", since one
  of them can be read another way); Cato 50 has twelve future imperatives
  where I had written eleven; the Caesar passage of Stage 5 shows three
  uses of the subjunctive, not "every use this stage has taught".
- An overstatement about John 12 (these words close the public teaching;
  they are not the last words spoken in public) and one glossary form
  (*comestum* beside *comesum*).

Doubts, and what was done:

- *invenit* in Matthew 10:39 can be present or perfect; the note now says
  so.
- The first sentences of Cato 50 can be divided in two ways. The
  translation follows the punctuation of this edition; a note gives the
  other reading.
- *profanata* in Cato: the note no longer derives the word from "before
  the shrine" and says only that it is a word of ritual for offering food
  to a god.
- Three statements I could not support were removed or softened: that Ovid
  coined *Martigena*, that later statues of Jupiter held a golden
  thunderbolt, and that Seneca's essay on anger dates from "about AD 45"
  (now "in the 40s").
- Thermus is called praetor by Caesar but was probably not one that year;
  the glossary now says so.
- *sinistro cornu obiecerat* in Caesar 3.88 may be dative rather than
  ablative; the note gives both.

Three more corrections to the sources' analysis came out of the reading
(seven in all for these passages).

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

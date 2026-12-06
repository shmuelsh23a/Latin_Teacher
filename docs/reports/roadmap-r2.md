# Roadmap R2: a fourth unit in Stage 6

Version 1.0-rc4, 2026-12-06.

## What was added

Unit **6.04, "Impersonal verbs; clauses inside reported speech"**, the last
unit of Stage 6. The plan named both subjects for Stage 6 and the course did
not teach them. The course now has 53 units, 254 lessons and 3,029 real
sentences.

| Part | What it holds |
|---|---|
| Cards | Nine: verbs without a person (*licet*, *oportet*); who is in the dative and who in the accusative; *constat*, *placet*, *accidit*; the five verbs of feeling (*pudet*, *paenitet*, *piget*, *taedet*, *miseret*); *interest* and *refert*; the passive without a subject (*pugnatur*); clauses inside reported speech; a long report; the writer's own words and another's reason |
| Tables | Three: the impersonal verbs with their perfects; the impersonal passive; one sentence in the speaker's words, reported now and reported in the past |
| Sentences | 105, in five lessons: 31 with *licet*, *oportet*, *decet*, *libet*, *necesse est*, *constat*, *placet* and the verbs of happening; 20 with the verbs of feeling; 9 with *interest* and *refert*; 21 impersonal passives; 24 with a clause inside reported speech |
| Authors | Cicero, Seneca, Caesar, Plautus, Virgil, Ovid, Juvenal, Tacitus, Sallust, Pliny, Petronius and the Vulgate |
| Questions | Five new answers to "what is this word doing?": who feels it (*me pudet*); what the feeling is about (*pudet tui*); to whom it matters, genitive (*Milonis interest*); to whom it matters, *mea*, *tua*; and, for a subjunctive, "part of what someone says or thinks". 96 words of the unit are marked with a use |
| Dictionary | 131 new entries; 25 older entries were given the sense these sentences use |

The grammar follows Allen & Greenough §§ 207–208, 354–355, 372, 388,
454–455, 486, 527, 540, 565, 569, 580, 583, 585–588 and 591–593. Each
section was read in the source before the card was written.

## How the unit is put together

- **The sentences were chosen by hand.** I searched the sentence bank for
  each construction, read the candidates, and kept short ones that make
  sense alone. All translations are mine.
- **The unit is held in place by hand.** The sentence bank grades every
  sentence by the grammar it needs. I gave the new unit no grammar tag of
  its own, so no sentence of an earlier unit was re-graded and no earlier
  lesson changed. The cost: sentences with *licet* or *oportet* that already
  stood in earlier lessons stayed where they were, and the bank does not
  know that a sentence "needs unit 6.04".
- **Some sentences are fragments of a long report**, for instance a clause
  of a speech in Caesar. Their translations begin with "that ...", and each
  has an alternative beginning "He said that ...". A card says so.
- **Three chosen sentences were dropped**: one contains the abbreviation
  "L.", which the build cannot line up with its analysis, and two were
  already lesson sentences of earlier units.

## What else changed

- **Fill the gap, in the whole course.** The exercise offers wrong forms of
  the same word. Three rules were added:
  - A verb that takes no object (*venio*, *pugno*, *noceo* and 45
    others) is no longer offered in the other voice. Beside *pugnatur*,
    "they fight", the form *pugnant* was offered as wrong, and it is right;
    beside *evenit* the form *evenior* was offered, and it is not Latin.
  - *facio* is no longer offered in the passive of the present, imperfect
    and future (*facior*), which Latin does not use: *fio* stands for it.
  - A few words are no longer offered in a plural they do not have (*nemo*,
    *vesper*, *plebs*).

  These rules changed the wrong answers of 456 words in earlier units and
  took the gap away from 5. A new file per stage, `nogap.tsv`, takes single
  wrong answers out by hand, with the reason; Stage 6 has 22 such lines.
- **A fault in the lesson builder.** It could ask "singular or plural?" of a
  gerund, which has no plural. The test that would have caught it draws
  lessons by chance and had never drawn one. Fixed.
- **A test that passed by chance.** The test "a lesson asks about what its
  unit teaches" counted only conditions for unit 6.01, which also teaches
  "as if" and "provided that". It had passed with nothing to spare and
  failed when the order of chance changed. It now counts everything 6.01
  teaches, and has a line for 6.04.
- A table for the present subjunctive passive of *fero* was added to unit
  5.01, because a sentence of the new unit has *ferar*.

## Checks

- The content build accepts the unit with no problem reported: every card
  example is a lesson sentence, every table form is known to the dictionary
  or printed in the grammar, every word has a dictionary entry, and every
  marked use fits the case or mood of its word.
- Pipeline tests: 67 pass. App tests: all pass, including the accessibility
  check and the test that builds every lesson eight times.
- I printed what the app shows for every word of the 105 sentences
  (dictionary entry, form, role, wrong answers) and read it through. That
  found six words shown with the wrong entry, case or sense, among them
  *libros* shown as "free" instead of "books", and six wrong statements about which
  word an adjective goes with. All were corrected.

## Independent reading

Three fresh agents read the unit, each given the files and not my opinion of
them: one the cards, tables and marked uses against the text of Allen &
Greenough; two the sentences, half each, with what the app shows for every
word. **None found a mistranslated sentence or a wrongly marked use.**

Errors found, all corrected:

- **Four in the cards.** A note called *quod imperatum esset* "a passive
  without a subject"; *quod* is its subject. "When no person is named, the
  speaker is meant" was contradicted by three of the unit's own sentences.
  A cross-reference pointed to the wrong card. The table gave *pigitum est*
  as the perfect of *piget* and the commoner *piguit* as the variant.
- **Wrong answers that are right.** About twenty-five in the gap exercise:
  the active beside an impersonal passive (above), *sabbatis* beside
  *sabbato*, *nominari* beside *nominare* after *licet*, and others.
- **Wrong answers that are not Latin**: personal passives of verbs that
  take no object, the passive of *facio*, plurals of *nemo*.
- **Twenty glosses lacked the sense the sentence uses, or said it poorly**: *consilium*
  "council", *copia* "opportunity", *fero* "report", *videor* "seem",
  *vox* "saying", *placet* "it is decided", and others.
- **Three words had no form shown** (*meis*, *nostri*, *omnibus*) because a
  source tagged them as pronouns; one was tagged ablative and is dative.
- Two statements about context: Dido's words are from her last speech, not
  its end; the fish in Petronius are the ones already eaten.

Doubts, and what was done:

- The cards listed *licet* and *necesse est* under the dative only. They
  now say both are also found with an accusative and infinitive.
- "*accidit* takes a dative and an infinitive" was too wide; that is the
  habit of *contingit*. Reworded.
- "Caesar often keeps the present" now says that the verb of saying is
  sometimes itself a present telling a past event.
- A *cum* clause inside reported speech had been marked "with *cum*". Both
  that and "part of what someone says" are true of it, so the question was
  taken out. The same was done for one clause after *esse quaedam quae*.
- That *pudet* can take a genitive of the person before whom one is ashamed
  is in Lewis and Short's lexicon, not in Allen & Greenough. It stays, and
  the answer's explanation now says it.

Added on the readers' advice: one line each on weather verbs, on *licet*
meaning "although", on the genitive of value with *interest*, on the agent
with *a* or *ab*, on commands and questions inside a report, and sixteen
more marked uses.

Not changed: deponent forms are stored as passive in form and shown as
deponent by the app; pronouns such as *se* and the genitive *tui* show no
form label, as in the rest of the course; comparatives are shown under the
headword of the positive.

## What was not checked

- **The app has still not run on a real phone.**
- **Nobody who knows Latin has read the unit.** The second reading was done
  by other instances of the same AI model.
- The readers checked gap answers that fit the English translation. A wrong
  answer that makes a different, grammatical sentence is still offered; the
  translation shown with the exercise decides.
- The new gap rules were applied to the whole course, but only the gap
  answers of this unit were read by anyone.
- Citations were not compared again with the editions; they come from the
  corpus as scraped.

## A note for later

The app stores progress by the number of the unit. Putting a unit before
Stage 7 moves the four verse units up by one. Nobody has the app yet, so
nothing is lost. After a release, a new unit in the middle of the course
needs a step that moves stored progress with it.

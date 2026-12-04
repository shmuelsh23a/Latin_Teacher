# Milestone 4b: Stage 3 and "what is this case doing here?"

Built 2026-12-04.

## Outcome

**Stage 3 is in the app: 10 new units, 50 lessons, 824 more real sentences.**
A learner who finishes it knows the passive in all six tenses, the fourth and
fifth declensions, relative clauses, questions, the numbers, comparison, the
indefinite pronouns and the locative. The app now also asks **what a word is
doing in its sentence**: which word a relative pronoun stands for, what an
ablative means, what answer a question expects.

**It has still not run on a real phone.** As before, the app was exercised by
tests that run the real screens without a device. Installing the APK is the
first real-device check.

**The second reading found 20 errors, all corrected,** among them 11 wrong
entries in the answer keys. Details are below, with what was left as it is.

| | Milestone 4a | Now |
|---|---:|---:|
| Units (lessons) | 24 (109) | 34 (159) |
| Real sentences in lessons | 827 | 1,651 |
| Grammar cards | 95 | 149 |
| Tables | 69 | 121 |
| Words in the dictionary | 771 | 1,045 |
| Forms drilled in real sentences | 248 | 374 |
| Things a "parse the word" question can ask | 5 | 9 |
| Things a "find the word" question can ask | 5 | 6 |
| App tests | 40 | 42 |
| Pipeline tests | 35 | 38 |

<p>
<img src="img/4b-card.png" width="200" alt="The first grammar card of unit 3.01 with the passive of amo and duco">
<img src="img/4b-voice.png" width="200" alt="Active or passive? A wrong answer, explained">
<img src="img/4b-use.png" width="200" alt="What is the ablative morte doing here? A wrong answer, explained">
<img src="img/4b-question.png" width="200" alt="What answer does this question expect? After checking">
</p>
<p>
<img src="img/4b-antecedent.png" width="200" alt="Tap the word that the relative pronoun stands for, after checking">
<img src="img/4b-compound.png" width="200" alt="Which tense do the participle and the form of sum make together?">
</p>

## The units of Stage 3

| Unit | Teaches | Cards | Sentences |
|---|---|---:|---:|
| 3.01 | Passive: present, imperfect, future; *a* or *ab* with the agent; the passive infinitive | 5 | 65 |
| 3.02 | The perfect passive participle; perfect, pluperfect and future perfect passive | 5 | 67 |
| 3.03 | Fourth declension: *manus*, *cornu* | 4 | 68 |
| 3.04 | Fifth declension: *res*, *dies*; expressions of time | 4 | 71 |
| 3.05 | Relative clauses: *qui, quae, quod* and its antecedent | 6 | 88 |
| 3.06 | Questions: *quis? quid?*, question words, *-ne, nonne, num* | 6 | 108 |
| 3.07 | Numerals: *unus, duo, tres*; counting; *mille* and *milia*; how long, how old | 5 | 71 |
| 3.08 | Comparison: *fortior, fortissimus*; "than"; the irregular ones; adverbs | 6 | 94 |
| 3.09 | Indefinite pronouns: *aliquis, quidam, quisque, quisquam, quisquis*; *nemo, nihil* | 6 | 96 |
| 3.10 | The locative; to and from without a preposition; *domus*; *Iuppiter, vis, bos*; Greek and Hebrew names | 7 | 96 |

Each unit has five lessons. The 54 cards carry 49 tables between them and
cite the sections of Allen & Greenough they rest on. Wheelock was again used
only to cross-check the order of topics; nothing is copied from it.

Where the sentences come from: the Vulgate 246, Seneca 182, Cicero 182, Ovid
58, Plautus 30, Vergil 19, Pliny the Younger 15, Caesar 15, Petronius 13,
Horace 10, and fewer from Tacitus, Curtius, Phaedrus and others. 509 rest on
the LASLA analyses, 284 on the PROIEL treebank, 31 on the Perseus treebank.

As before, a sentence appears in a unit only if every form in it has been
taught by then. Some sentences that would qualify earlier are deliberately
held for a later unit, where they show its point (a relative clause, a
comparison); a sentence is never moved earlier.

## What the app asks that it did not ask before

**Active or passive?** For a finite verb or an infinitive, from unit 3.01.

**Which tense do the two words make?** *gravati erant* is shown with both
words marked; the answer is the pluperfect, not the imperfect of *sum*. Asked
only where the participle and the form of *sum* stand side by side or the
treebank joins them.

**Positive, comparative or superlative?** From unit 3.08.

**Tap the word the relative pronoun stands for.** The sixth find-the-word
question. It is asked where the treebank names the antecedent, or, without a
treebank, where exactly one earlier word has the pronoun's gender and number
and stands directly before it.

**What is this case doing here?** This is exercise type 4 of the plan, "name
the construction", in the form that fits Stage 3. The app shows the sentence
with one word marked and asks what its ablative, accusative or genitive is
doing, or what answer a question expects:

| The word is | The choices |
|---|---|
| an ablative | by whom (agent) · by what (means) · when (time) · than (comparison) · from where |
| an accusative | the object · how long · where to |
| a genitive | whose (possession) · of the whole |
| *-ne, nonne, num* or no question word | yes · no · left open |

Each choice is taught on a card first and has a one-line explanation shown
after a wrong answer, with a link to the card. **The answers were marked by
hand, word by word**: 151 words in 135 sentences. No rule guesses them. The
commonest are the object (20), the agent (17), the means (16), the whole (16)
and *num* (16); the rarest are "how long" (2), "from where" (5) and "left
open" (5), so those three are asked seldom.

### How the app knows which words go together

566 words in 403 Stage 3 sentences carry a link to another word: 226 an
adjective to its noun, 123 a subject to its verb, 104 an object to its verb,
86 a participle to its form of *sum*, 27 a relative to its antecedent. 251 of
the links come from syntax annotated by hand in the treebanks; 315 come from
the rules, which only speak when the sentence leaves no choice. The second
reading found those rules wrong in seven places, and they are now stricter:

- a noun that follows a preposition is not an object, also when a genitive
  stands between them (*ad rerum ordinem*);
- *oportet, licet* and the other impersonal verbs have no subject;
- *quisquis, aliquis, quidam, quisque* and their kin are pronouns, never
  adjectives looking for a noun;
- an accusative marked as "how long" or "where to" is not an object.

Eight further links are taken back by hand, each with its reason, in
`content/stage3/unlink.tsv`: for example *paratum est*, "is ready", which is
an adjective with *est* and not a perfect passive.

## How it was checked

| Check | Result |
|---|---|
| Every table form is accepted by Whitaker's dictionary with the analysis the table gives it | 1,123 of 1,123 |
| Every form the lessons drill has a table cell where it can be looked up | pass |
| No sentence uses a form taught in a later unit; no question asks for one; no wrong answer offered is one | pass, all 159 lessons, eight random builds each |
| Every kind of question is asked at least 20 times over those builds, and every one of the 13 uses is asked | pass |
| Links: adjective and noun share case and number; objects are accusatives of a verb; subjects are nominatives of a finite verb in the same number; a participle is linked to a form of *sum* in its number; an antecedent stands before its relative and shares its number | pass |
| Marked uses: each has a name and a card, is taught no later than its sentence, and fits the case of its word | pass, 151 uses |
| Links taken back by hand are gone; no word after a preposition is called an object; *dies* is never feminine in the plural | pass |
| A sentence held for a later unit is in that unit and nowhere earlier | pass |
| Saved progress: the format has not changed since Milestone 3, and the upgrade test from the first version still runs | pass |
| Headless run: cards and a lesson in every stage, the six new questions of Stage 3 each played and pictured, a review five days later, all passages | pass, 206 pictures |
| Stage 3 translations, cards, tables, dictionary entries, explanations, marked uses and word analyses read a second time, independently | 20 errors and about 85 smaller points found. Details below. |

### The second reading

I wrote the translations, the cards and the dictionary entries, and I chose
the rules behind the answer keys, so I did not check them myself. Five
separate passes read all of it without seeing my reasoning. Four took the
units (3.01–3.03, 3.04–3.06, 3.07–3.08, 3.09–3.10): every card, every table
cell, every translation against its Latin, looking up the passage where the
sense depended on it. The fifth read the 267 dictionary entries, the
explanations, the marked uses, and a list of everything the app believes
about the words it asks questions on (1,248 lines).

**Translations: 7 errors.**

- *at unde est ista inventa Libertas?* (Cicero) was "But where was that
  Liberty found?". *Unde* is "from where".
- *hac illi sunt data templa die* (Ovid) said "to her". The line before names
  Jupiter: "to him".
- *Non sum materia fortior ipsa mea* (Ovid): the metre shows that *ipsa* goes
  with the speaker, not with *materia*. Now "I myself am not stronger than my
  material".
- *Graecorum quoque fides timebatur* (Curtius): the second accepted answer
  said the Greeks' good faith "was doubted". It was feared because it was
  firm.
- *nunc si quis erit, erit voluntarius* (Cicero) was translated of a person;
  *quis* refers to a disaster named in the sentence before. Dropped: it
  cannot be translated safely alone.
- *Quare aliquid dixi?* (Seneca) was "Why did I say anything?". Seneca is
  correcting his own word: "Why did I say 'something'?". Dropped for the same
  reason.
- *Quam multos militiae morbus eripuit!* (Seneca) was "carried off on
  campaign". It means that illness has rescued many **from** military
  service, and it stood in the unit on the locative, which it does not
  illustrate. Dropped. Two readers found this one independently.

**Answer keys: 11 errors.** The app believed something false about a word:

- five links between words made by my rules (listed above: *Dignus* joined to
  *pater* instead of *ille*, *ordinem* called an object after *ad*, *populus*
  called the subject of *oportet*, and two more);
- three made where the sense, not the form, decides (*paratum est*,
  *honestum* beside *bonum*, *annum* both "how long" and an object);
- three wrong tags in the PROIEL treebank: the relative *qui* tagged singular
  with a plural verb, twice, and *dies* tagged feminine in the plural.

The rules are corrected, the hand list covers the rest, the two sentences
with the wrong number and the one where a relative took its gender from
*dies* are dropped, and *dies* in the plural is now always shown as
masculine. Following up the last group I searched all 1,651
sentences for the same faults and found one more of the same family: PROIEL
tags *Romae*, "at Rome", as a genitive. The two Stage 3 sentences where the
app would have taught that are dropped. Nothing of the kind turned up in
Stages 1 and 2, and the corrected rules change no answer there.

**Cards: 2 errors.** Unit 3.07 said "only the first three numbers are
declined", which forgets the hundreds and *milia*; it now says "of the numbers
up to a hundred". An example in unit 3.03 carried a stray quotation mark.

**About 85 smaller points.** What changed in all, errors included:

- **35 translations** corrected or given further accepted answers. The
  largest group is questions with *num*: three were shown as "Did he turn his
  eyes? No.", a second sentence that is not in the Latin; they now read "He
  did not turn his eyes, did he?" like the others. In several the English named
  the wrong person or thing where the passage settles it (*illi* is Nature,
  *in hoc* is Octavian, *inveni* is a daughter). *Quod facis, fac citius* now
  shows the comparative the unit teaches: "do more quickly".
- **11 sentences dropped** in all: the three whose sense cannot be had
  without the passage, four with a wrong tag in the treebank, and four that
  are too ambiguous alone or contradict the rule they stand beside (*Ego enim
  vocari iussi*; *Maius hoc ira est malum*, which reads both ways without
  long marks; *Solum Aeneas vocat*; *istum quem quaeris ego sum*, where the
  antecedent is drawn into the case of the relative).
- **About 45 places in the cards.** Statements that were too general now
  carry their exception: *est* with a participle is "usually" a past tense;
  *quid* with an object is "usually" why; *cum* is joined on behind the
  relative (*quocum*); *plures* has *plurium*; *meridies* is masculine too;
  third-declension towns have a locative in *-i* or *-e*; *Abraham* is
  sometimes declined; the vocative of *Deus* is *Deus*; *ab Roma* with
  *abesse*. The numbers table gained thirty to ninety. A line now explains
  the spellings *j* and *u* that the editions print.
- **6 explanations and 4 dictionary entries** reworded; **5 marked uses
  removed** where a learner could fairly argue for another answer (*tempore
  vincor*, "by time" or "in time"; three indignant questions with no question
  word, which the form leaves open and the sense does not).
- **6 sentences added** to unit 3.10, because "where to" and "from where"
  had too few examples to be asked reliably (*veniunt Syracusas*; *Tychicum
  autem misi Ephesum*). These six were translated after the second reading
  and have not been read by anyone else.

**Left as it is:**

- **A participle separated from its form of *sum*** (*capti a Gallis sumus*)
  is not linked to it unless a treebank says so, so the "which tense?"
  question is not asked of about a dozen sentences where it could be. The
  rule that would link them is the one that got *paratum est* wrong.
- **Interrogative adjectives** (*in qua urbe?*) are filed under *qui* in four
  sentences and under *quis* in others, as their sources have them. No
  question depends on it, and the card says the adjective uses the forms of
  *qui*.
- **Constructions met but not yet taught**: the genitive of value in *parvi
  sunt foris arma*, and *plus annum* without *quam* (now mentioned on the
  card). The translation carries them.
- **Spelling is as each edition prints it**: *major* in the Vulgate, *maior*
  in Cicero, *Vnde* in two sentences.
- The first card on the comparative still uses three irregular forms in its
  examples; the notes now say so and point to the card that explains them.

**What this check did not cover.** The readers checked the tables from their
own knowledge, not against the printed paradigms of Allen & Greenough, which
are pictures in the edition we have. Every table form is separately accepted
by Whitaker's dictionary with the right analysis, but the dictionary does not
check long marks. So the long marks rest on my reading and one second
reading. The dictionary has no entry for the forms of *quidam* and
*quisquam* or for Greek accusatives such as *Aenean*, so those are taught in
the text of the cards and are not in a table or a gap exercise.

This is a check by a second reader, not by a Latinist, as in the earlier
milestones. It found more this time than in Stage 2 (20 errors against 9),
mostly in the answer keys, which had not been read line by line before. The
same reading has **not** been done for the answer keys of Stages 1 and 2;
there I read the rule-made links myself.

## Limits you should know about

- **Not run on a device.** See the top of this report.
- **Nobody who knows Latin has reviewed this**, as you decided. The grammar
  is grounded on Allen & Greenough and the forms on Whitaker's dictionary; the
  translations are mine, read a second time by a separate pass.
- **The sources contain errors, and the app repeats what they say.** Six
  sentences were dropped in this milestone because a treebank tagged a word
  wrongly (four found by the readers and by my searches, two by the tests
  earlier). There will be others that nobody has noticed.
- **Three of the thirteen uses are thin**: "how long" has 2 examples, "from
  where" 5, "left open" 5. They are asked rarely.
- **The review still covers words and forms.** The uses and the antecedent
  are asked in lessons but are not yet scheduled for spaced review.
- **Reading passages are unchanged**: five, all placed in Stage 1.
- **Build the Latin still accepts any order** of the right words.
- **A commercial build would lose almost all of this content**: 793 of the
  824 Stage 3 sentences rest on analyses licensed for non-commercial use
  (LASLA and PROIEL). The data is still modular, as you asked.

## Not in this milestone

Stage 4 with the placement test (4c); exercise types 9, 10 and 11; streak
freeze; passages for Stages 2 and 3; spaced review of constructions.

## How to rebuild

Stage 3 is in `content/stage3/`: one file per unit, `sentences.tsv` with the
chosen sentences and their translations, `glossary.tsv`, `explain.tsv` with
the one-line explanations, `uses.tsv` with the uses marked by hand, and
`unlink.tsv` with the links taken back by hand.

```bash
python3 pipeline/export_app.py build ~/sources --report build/app-content-report.json
```

The build prints every problem it finds and writes nothing if there is one.
The report lists every link made by rule and every form left out of the
answers.

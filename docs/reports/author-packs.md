# Author packs: Virgil and Ovid in the Read tab

Built 2026-12-05. Version 0.10.

## Outcome

**The author packs are inside the app, so nothing is downloaded and it still
works offline.** The plan named "downloadable author packs" for Stage 7. You
decided version 1 is offline only, so a pack is now simply the passages of one
author, shipped with the app.

**The Read tab is grouped by author and has four new passages.** They are the
opening of Virgil's *Aeneid* (1.1–33, in two passages) and the whole of Ovid's
*Amores* 1.1 (in two passages). That makes nine passages in six packs.

**A verse passage can now be shown scanned.** A switch, "Show the scansion",
redraws the poem with a mark over every syllable and bars between the feet.
It appears for poems in the two metres the course teaches.

**Two independent readers checked the new material, and their corrections are
in.** They found seven errors and about twenty weaker points. None was a
wrong scansion mark or a construction translated wrongly. The list is below.

**It has still not run on a real phone.** As before, the screens were
exercised by tests that run the real app without a device.

## What is in the Read tab now

| Pack | Passage | Opens after | Words | Lines scanned |
|---|---|---|---|---|
| The Vulgate | John 1:1–5 | 1.09 | 52 | prose |
| Pliny the Younger | *Epistulae* 1.11 | 1.11 | 53 | prose |
| Catullus | *Carmina* 85 | 1.11 | 14 | 2 of 2 |
| Catullus | *Carmina* 5 | 1.11 | 66 | none: its metre is not taught |
| Caesar | *Gallic War* 1.1 | 1.11 | 108 | prose |
| Ovid | *Amores* 1.1.1–20, "Cupid steals a foot" | 7.03 | 126 | 20 of 20 |
| Ovid | *Amores* 1.1.21–30, "The arrow" | 7.03 | 63 | 10 of 10 |
| Virgil | *Aeneid* 1.1–11, "Arms and the man" | 7.04 | 73 | 10 of 11 |
| Virgil | *Aeneid* 1.12–33, "Juno and Carthage" | 7.04 | 139 | 21 of 22 |

Each new passage has its own translation, an introduction, notes on the words
a learner will stumble over (103 notes in all), and four or five questions.
The dictionary grew by 111 words, to 1,568.

![The Read tab grouped by author](img/packs-library.png)

## The scansion view

The switch turns the poem into syllables. A line over a syllable marks it
long, a cup marks it short, a grey syllable is elided, and bars divide the
feet. A line is too long for a phone, so it is broken in two at the end of a
word, as near as possible to the middle of the third foot. In a pentameter
that is always the break between its halves.

![The opening of the Aeneid, scanned](img/packs-aeneid-scanned.png)

Two lines of the *Aeneid* are printed plainly, with the words "Not scanned
here: this line takes a liberty with the rules", and a note on the word
explains each:

- 1.2, *Laviniaque*: *Lavinia* is said in three syllables.
- 1.16, *Samo; hic*: the *-o* is not elided.

![Ovid, Amores 1.1, as words](img/packs-ovid.png)
![Ovid, Amores 1.1, scanned](img/packs-ovid-scanned.png)

## What changed underneath

- **The sentence bank keeps sentences without a finite verb for reading.**
  *Tantaene animis caelestibus irae?* has no verb, so the bank used to drop it,
  and a passage with a hole in it cannot be shown. 4,031 such sentences are
  now kept with their own grade. Lessons never draw on them.
- **The first sentence of the *Aeneid* is in the bank.** One source begins it
  with the four spurious lines *Ille ego qui quondam*; it is now taken from
  *Arma*.
- **Corrections to single words have a file of their own**,
  `content/analysis.tsv`. It holds three so far. One of them mends a fault
  that was already in version 0.9: in unit 7.03, tapping *Edere* ("to bring
  out") showed the other verb *edo*, "eat".
- **A deponent participle is now called deponent in the reader**, as it is in
  the lessons. *passus* used to be labelled passive.

## How the scansion in passages differs from the lessons

In the lessons the learner is marked, so a line is used only if the second
check can account for every syllable. In a passage nothing is marked: the
scansion is only shown. There the published scansion is accepted when the
metre and the rules of position agree with it, even where the list of vowel
lengths does not know a word or knows it both ways (*tibi*, *mihi*, *Pieridum*,
*tempe*). Without this, 8 of the 30 lines of *Amores* 1.1 would have been
left unscanned.

The second reader scanned all 31 scanned lines of the *Aeneid* passages
independently, and the first all 32 lines of Ovid and Catullus 85. They found
every long and short mark, every elision and every foot division correct.

## What the two readers found

Each reader was given the files and no conclusions of mine.

**Errors, all corrected:**

1. *Edere* was glossed "eat" (see above).
2. *tempora* in *Amores* 1.1.29 was glossed "time"; it is the temples of the
   head. It has its own dictionary entry now, and a note.
3. *tempe* was analysed as a feminine name with no case; it is a neuter
   plural.
4. *qua* in *si qua fata sinant* was analysed as a pronoun; it is the adverb.
5. A question's explanation quoted Virgil with two words silently left out.
6. *hoc* before a vowel was given "long vowel" as its reason. The mark was
   right. The reason is not shown in a passage, and is now recorded as
   uncertain so that it can never be asked.
7. *reliquias* (1.30) likewise: the mark is right, the stored reason is not.
   A note now explains that verse doubles the *l*. The stored reason is
   unchanged, and is not shown anywhere.

**Weaker points, corrected:** *flavae Minervae* translated as a genitive (it
is "from Minerva"); *in silvis iugosis* with noun and adjective swapped; "in
feet of eleven" for *undenos pedes*; *cum* with the perfect as "when" instead
of "whenever"; the long *Aeneid* sentence that breaks off at a dash, which my
English had tidied into two sentences; "about 16 BC" for a text that is
Ovid's later edition; a note calling *Achilli* an old genitive; *olim*
without its future sense; one question that rested on two sentences but named
one; and about ten notes added where a learner would tap and find nothing
(*Italiam*, *Latio*, *modis*, *materia*, *Samo* and others).

**Not changed:**

- The Virgil passages now open after unit 7.04, not 7.02, because they use
  the poets' forms that 7.04 teaches (*superum*, *deum*, *tenuere*). The plan
  gave *Aeneid* 1.1–33 as the reading goal of the whole stage, so this fits.
- In a few syllables the stored reason is "long by position, vowel
  uncertain" where the vowel is in fact known to be short (*quis*, *est*,
  *versus*), and *Tro-* in *Troiae* is stored as a long vowel. None of this
  is shown or asked.
- The lesson dictionary still gives *numerus* as "number" and *modus* as
  "limit; manner". The passages explain the sense "metre" in notes instead.

## What was not built, and why

- **Cicero, *In Catilinam* 1.1–2** (the plan's reading goal for Stage 6): the
  bank has gaps in it, and the same text in two sources that divide the
  sentences differently. It needs more work on the bank.
- **Phaedrus 1.1**: one line is missing from the bank, and his metre is not
  taught.
- **Passages for Stages 2 to 6.** Five passages open in Stage 1 and four in
  Stage 7; there is still nothing between.

## Checks

- Pipeline tests: 66 pass. One is new: every passage belongs to a pack, a
  pack's passages stand together, and a scanned line's syllables spell its
  words and fill its feet.
- App tests: 56 pass. One is new, on packs and passage scansion; the
  walkthrough opens every passage, switches the scansion on and off, and
  takes a picture of each.
- The content build reports no problems: 52 units, 249 lessons, 2,924
  sentences, 9 passages, 1,568 words.

## Limits

- Not run on a real device.
- Nobody who knows Latin has reviewed the passages. The two readers were
  independent sessions of the same assistant.
- The scansion shown in passages is the published one under the lighter
  check described above.
- The translations aim to be close and plain. They are not literary.

## Next

Milestone 6, the release work: accessibility pass, attribution screen,
privacy policy, Play Store listing.

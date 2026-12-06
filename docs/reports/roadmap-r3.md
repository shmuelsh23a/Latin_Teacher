# Roadmap R3: review of constructions and scansion

Version 1.0-rc5, 2026-12-06.

## What was found first

The roadmap said: "What is reviewed now is vocabulary and morphology only;
syntax, once passed, never returns." Reading the code showed this was only
half true, and three earlier reports (milestones 4b, 5a, 5c) said the same
half-truth.

- Answers to "what is this case doing?" and "why is this verb subjunctive?"
  **were** already stored for review, since the groundwork for Stage 3.
- But the review gave them a place only when the words and forms that were
  due left one free. A learner in the middle of the course always has more
  forms due than places, so in practice these questions did not come back.
  No test looked at it.
- Scansion was not stored at all.

## What was done

- **Constructions have places of their own.** A review of ten exercises
  keeps up to three for constructions when any are due, at least four for
  words, and gives the rest to forms. When little else is due, the
  constructions take more.
- **Scansion is remembered.** Six new things are scheduled like words and
  forms: scanning a hexameter, scanning a pentameter, and the four answers
  to "is this syllable short, or what makes it long?" (short; a diphthong;
  two consonants; a long vowel). A line scanned in a lesson or in a review
  is graded, and comes back on another line, the one the learner has seen
  least.
- **A switch in Profile**, "Review constructions and scansion", on by
  default. Switched off, the review asks about words and forms only, and
  the counts on the Practise tab leave constructions out. What the lessons
  taught stays in memory, so switching it on again loses nothing.
- The Practise tab says how many constructions are due and how many are in
  memory, and names them in "What you miss most".

As a module: the review builder takes whatever items it is given. Without
items of the new kinds it builds the session of words and forms; a test
holds it to that.

## Checks

- New tests on the real course:
  - every marked use (all but at most two, which have no second answer to
    offer and are not asked in lessons either) and each of the six verse
    items can be asked alone, and what is asked is what is graded;
  - with twelve words, twelve forms and six constructions due, a session
    has exactly three constructions, some words and some forms, no sentence
    twice, and nothing from a later unit;
  - without constructions due the session has none;
  - the switch leaves them out of what is due and keeps them in memory.
- A new walk through the app: a lesson on purpose clauses and one on the
  hexameter; five days later the Practise tab shows constructions due; the
  review asks one to three of them, among them a line to scan; with the
  switch off the next review has none.
- All app tests pass, with the accessibility check on the Profile screen
  that now has the second switch. Pipeline tests: 67 pass (nothing in the
  pipeline changed).
- One older test failed once during this work, by chance and not because
  of it: "a translation is written and compared" breaks when the exercise
  it looks for happens to be the last of its lesson. It now picks a lesson
  where it is not.

## What was not checked

- **The app has still not run on a real phone.** The new screens were
  pictured by the tests, not used by a person.
- Whether three places in ten is the right share. It is a guess; a learner
  who finds it too many or too few has only the switch.
- Other questions of the lessons still do not come back as such: which
  participle, which infinitive, deponent or not, gerund or gerundive, the
  antecedent of a relative. Their answers are counted for the form of the
  word asked about, which is reviewed as a form.
- Written translations are not scheduled; nothing was planned for them.

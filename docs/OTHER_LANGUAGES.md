# Making this app for another language

How to instruct an LLM (a coding agent such as Claude Code) to take this
repository and build the same kind of app for a language other than Latin.
It is written for the person who will give the instructions. The part to
paste is [the brief](#the-brief-to-give-the-llm) near the end; the rest
explains what the brief asks for and why.

It describes the project as it stood on 2026-12-06: Cicero 1.0-rc3, seven
stages, 52 units.

## What you are copying

Cicero is not a set of Latin lessons with an app around it. It is a method,
and the method is what transfers:

1. **The grammar is taught, not left to be guessed.** Each unit opens with
   cards that state a rule, show the table, and give real examples. A wrong
   answer is answered with the rule.
2. **Every sentence is authentic.** Nothing is written for the course. The
   learner practises on what speakers of the language actually wrote, cited.
3. **Nothing rests on the LLM's own knowledge of the language.** Nobody
   reviews the content, so every form, every syntactic role and every rule
   comes from data that people checked by hand (annotated corpora, a
   published grammar, a dictionary). The LLM writes translations and
   explanations and joins the pieces; it does not decide what is correct.

The third point is what makes the project possible without a teacher, and
it is the first thing to test for a new language: **if the hand-checked data
does not exist, this method does not work for that language**, however well
the LLM seems to know it.

## What carries over, and what does not

| Part | Where | For a new language |
|---|---|---|
| The app: path of units, grammar cards, lesson player, review with spaced repetition, reader, reference, profile, placement test | `app/src/main/java/…/ui`, `exercise`, `srs`, `progress` | Carries over. |
| Exercise types that do not depend on the language: fill the gap, arrange the tiles, match pairs, fill the table, find the word, translate freely, passage questions | `exercise/Exercise.kt`, `ui/ExerciseViews.kt` | Carry over. |
| The names of grammatical categories and the question kinds built on them ("what case?", "what is this ablative doing?", "why is this verb subjunctive?") | `ui/Labels.kt`, `exercise/LessonBuilder.kt`, `res/values/strings.xml` | Rewrite for the categories of the new language. This is the largest change in the app. |
| Verse: scanning a line, long and short syllables | `pipeline/scansion.py`, `ScanExercise`, `SyllableExercise`, Stage 7 | Drop, unless the language has a metre worth teaching. It shows how a language-specific skill is added as its own stage. |
| The formats of the course: a unit file with cards, a table of sentences, explanations, a glossary, passages | `content/stage*/`, `content/passages/` | Formats carry over. Every file's content is new. |
| The order of teaching | `pipeline/curriculum.json` | New. It follows the grammar of the language, not Latin's. |
| Reading the annotated sources into one model of a word (lemma, part of speech, features, role) | `pipeline/latin/` | The model and the Universal Dependencies reader (`ud.py`) carry over. The readers for LASLA, the Perseus treebank and Allen and Greenough are Latin's own. |
| Generating tables of forms | `pipeline/latin/words.py` (from Whitaker's Words) | New: from whatever inflection data the language has. |
| The content build with its checks, and the database the app ships | `pipeline/export_app.py`, `app/src/main/assets/content.db` | Structure carries over; the checks that name Latin forms are rewritten. |
| Collecting the texts | `tools/` | Latin's own (Perseus). New for each language. |
| Sources as modules with licences | `pipeline/modules.json`, PLAN section 4 | Carries over, with new modules. |
| Tests that play the app like a learner, the accessibility check, the pictures of every screen | `app/src/test/` | Carry over; they are driven by the content. |
| Release: icon, privacy policy, store listing, release guide | `docs/store/`, `docs/privacy.md` | Adapt the texts. |
| The plan, the decisions, the reports of each milestone | `docs/PLAN.md`, `docs/reports/` | Read them; write new ones. |

## What the new language must have

Find these before any code is written. The first milestone of this project
did exactly that, and its report
([reports/milestone-1.md](reports/milestone-1.md)) is the model.

| Need | What served for Latin | Where to look for another language |
|---|---|---|
| Texts that may be used | Perseus Digital Library (CC BY-SA), the Vulgate (public domain) | Public-domain literature (Project Gutenberg, Wikisource), national digital libraries, openly licensed corpora. For a living language most good prose is under copyright: check every source. |
| Words analysed by hand: lemma, part of speech, form | LASLA: 242 texts by 22 authors, about 92,000 sentences | Universal Dependencies has treebanks for more than 150 languages; national corpora; the licence is often non-commercial. |
| Syntax analysed by hand | The Perseus and PROIEL treebanks | Universal Dependencies again. Size varies from a few thousand words to millions. |
| A grammar to cite, section by section | Allen and Greenough (1903, public domain) | An older standard grammar in the public domain, or an open one. Under copyright it may be consulted, not copied. |
| A dictionary with short meanings, and the forms of each word | Whitaker's Words | Wiktionary extracts (CC BY-SA), UniMorph, the dictionaries of open-source spell-checkers and morphological analysers. |
| Translations into the learner's language | Written by the LLM and checked against the analysis; the Douay-Rheims for the Bible | Parallel corpora (Tatoeba, OPUS, Bible translations) help as a check. |

**Count before you promise.** The question is not whether a treebank exists
but whether it holds enough short, clean sentences that use only what the
first units teach. Latin's free sources gave 140,000 usable sentences, and
still only 628 for Stage 1; without the non-commercial sources it had 19.
A language with a 20,000-word treebank cannot fill a course this way.

## What changes for a living language

Latin made some choices easy. For a spoken language, decide these anew:

- **Listening and speaking.** Cicero has no sound. A course in a living
  language without audio is missing half of it. Plan for recorded or
  synthesised speech, and for a voice of acceptable quality in that language.
- **Authentic sentences.** Literature gives the literary language. A
  learner of a living language also needs to order coffee. Subtitles,
  dialogue corpora and sentence collections such as Tatoeba are authentic in
  a different sense; decide which register the course teaches.
- **The writing system.** A script the learner cannot read needs a stage of
  its own before grammar. Right-to-left text, text without spaces between
  words, and scripts with several forms per letter each touch the tiles,
  the gap exercises and the reader.
- **Copyright.** Roman authors are long dead. Modern authors are not.
- **What "grammar explained" means.** For a language with little
  inflection the weight moves from tables of endings to word order,
  particles, aspect or tone. The exercise types that ask for a case or a
  tense will have few questions to ask, and new kinds will be needed.

## How the work was ordered

Keep this order. It puts the risk first.

1. **Corpus.** Collect the texts with their citations and licences.
2. **Grounded content, before any app.** Load the annotated sources, match
   them to the texts, and report for each planned unit how many usable
   sentences exist. Stop and show the owner. This decides whether to go on.
3. **A thin slice.** One stage, complete: cards, a few exercise types,
   explained feedback, an installable app.
4. **Review and reading.**
5. **The remaining stages**, one at a time, each delivered with a report.
6. **Release work.**

Habits that paid for themselves:

- **A content build that refuses.** `export_app.py` reports a PROBLEM for a
  sentence whose words are not all analysed, a gloss that is missing, a
  distractor that is also a right answer, a table cell that does not match
  the generated form. The course cannot be built with a known fault.
- **Corrections in a file, not in the head.** The annotated sources have
  errors. Each correction is a line in `content/analysis.tsv`, and an unused
  correction is itself a PROBLEM.
- **A second reading by a fresh agent** that is given the files and not the
  author's opinion of them. Every stage here had one; each found real
  errors.
- **Tests that play the app**: a lesson in every unit, a review days later,
  every passage, with a picture of each screen and an accessibility check.
- **A report per milestone** that leads with what was found, counts what
  was checked, and lists what was not: here, that the app never ran on a
  real phone and that nobody who knows Latin read the content.
- **Decisions asked as cards with options**, a few at a time, and recorded
  in the plan with their date.

## Traps this project fell into

- The sources disagree on spelling (u and v, i and j), on where a sentence
  ends, and on how a clitic is split from its word. Matching them took a
  milestone.
- A dictionary gives the commonest meaning, not the one in the sentence:
  *edo* "eat" beside *edo* "publish". Homographs need their own entries.
- A wrong option in a multiple-choice question can be right as well. The
  build has to check each distractor against the sentence.
- A translation of a fragment or a line of verse reads oddly when literal
  and misleads when free. Decide the style once and say so to the learner.
- Share-alike licences with and without a non-commercial clause do not mix
  cleanly. Sort the licences before choosing the app's own.
- Dark mode, large text and screen readers were broken until a test
  pictured them. Add those tests with the first screen.
- Google Play's rules (target version, the closed test for new accounts)
  change. Check them at release time, not at the start.

## The brief to give the LLM

Fill in the brackets. Give it with this repository attached, or forked.

> You are going to build a language-learning app for **[language]**, taught
> in **[the learner's language]**, by adapting an existing project: Cicero,
> an Android app that teaches Latin. The repository is attached.
>
> **Read first, in this order:** `docs/OTHER_LANGUAGES.md`, `docs/PLAN.md`,
> `docs/reports/milestone-1.md`, then the other reports. Do not write code
> until you have.
>
> **Keep the method.** (1) Grammar is taught explicitly, in cards, before
> it is practised, and a wrong answer is explained by the rule. (2) Practice
> sentences are authentic and cited; none is written for the course, unless
> I decide otherwise below. (3) Nobody will review the content, so every
> form, role and rule must come from hand-checked data or a published
> grammar, never from your own knowledge of the language. Where the data is
> silent, leave the item out and tell me.
>
> **Start with a survey, and stop.** Before any code, find and report: the
> texts that may legally be used; the hand-annotated corpora (lemma,
> morphology, syntax) with their sizes and licences; a grammar that can be
> cited by section; a dictionary and a source of inflected forms; parallel
> translations. Measure, for a first draft of the curriculum, how many
> usable sentences each of the first ten units would have. Then give me
> your judgement of whether the method works for this language, and what
> would have to change if it does not.
>
> **Ask me these as cards with options, a few at a time:** authentic text
> only, or simplified text for beginners; which register and which period
> of the language; free or paid, since many corpora are non-commercial;
> whether sound is required, and whether speaking is; hearts or no
> penalties; who, if anyone, reviews the content; offline only or not;
> the name of the app.
>
> **Then work in milestones**, each ending with something I can install or
> read and a short report: corpus; grounded sentence bank; one complete
> stage in an installable app; review and reading; the remaining stages one
> at a time; release. Put the risk first.
>
> **What to change and what to keep.** Fork the repository under a new
> name, with a new application id and app name. Keep the app shell, the
> exercise types that do not depend on Latin, the spaced repetition, the
> reader, the reference, the tests that play the app, the accessibility
> check, the content build with its refusals, and the module system for
> licences. Replace everything under `content/`, `pipeline/curriculum.json`,
> the Latin readers in `pipeline/latin/sources/`, the form tables, the
> names of grammatical categories in the app and the question kinds built
> on them. Remove the verse stage unless this language has a metre I ask
> you to teach. Do not carry any Latin content into the new app.
>
> **Rules for the whole job.** Keep every source as a separate module with
> its licence and credit, and show the credits in the app. Record each of
> my decisions in the plan with its date. Have a fresh agent read each
> stage's content against the sources before you deliver it, and fix what
> it finds. Say plainly in every report what you could not check. Never
> invent a citation, a form or a rule.
>
> My decisions so far: **[any you already know: the name, free or paid,
> the learners you have in mind]**.

## After the brief

Expect the survey to change the plan. For Latin it showed that a
commercial version was impossible with the free sources, and that the four
case units of Stage 1 were the thinnest; both shaped everything after. For
another language it may show that the treebank is too small, that the only
grammar is under copyright, or that the texts are. Those are reasons to
change the method for that language (simplified sentences, a reviewer, a
licensed grammar), and the owner decides which. They are not reasons for
the LLM to fill the gap from memory.

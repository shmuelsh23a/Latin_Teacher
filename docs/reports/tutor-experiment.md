# Study: a tutor that runs on the phone. The experiment

2026-12-06. No change to the app; the version is still 1.0-rc7.

## The question

The plan (section 8, "Under study: a tutor that runs on the phone") asked
for one thing before anything is built: put real cases from the course to
the models a phone can run, with and without what the app already knows
about each sentence, and score the answers against what the course knows.
This is that experiment. Everything needed to check it or run it again is in
[studies/tutor/](../../studies/tutor/README.md).

## The short answer

- **Asked cold, neither model knows Latin well enough to teach it.** The
  smaller one (Gemma 4 E2B) named the right case of a word 7 times in 20,
  and 11 of its 80 explanations were right. This is the fault the plan
  expected.
- **Given the app's facts, the smaller model is still not good enough.**
  It then names the forms rightly almost every time, but one explanation in
  four carries something false beside the right point, and one in eleven
  gives a wrong reason.
- **Given the app's facts, the larger model (Gemma 4 E4B) is much better
  and still not clean.** 73 of 80 explanations were right and none was
  wrong; 7 said something false beside the right point. A second reader was
  stricter: 69 right, 10 with something false, 1 wrong (and that one
  repeated a mistake of the course's own).
- **Judging a learner's translation works only one way.** The larger
  model, given the sentence and the course's translation and nothing more,
  judged 55 of 60 rightly and let no mistake through. The smaller model
  rejects almost everything, right or wrong. Giving the larger model more
  to read made it worse.
- **My recommendation** is at the end: do not build a tutor on the smaller
  model; the larger one is worth one more round, on a real phone, for the
  translation exercise first.

## What was done

**The models.** Gemma 4 E2B (a 2.6 GB file) and E4B (3.7 GB), in the
LiteRT-LM form Google publishes for phones, run with Google's own runtime
(`litert-lm` 0.20.1) on a server's processor: four cores of an Intel Xeon
at 2.1 GHz, no graphics card. They are the same model files a phone would
load. Sampling was fixed (always the likeliest word), so a run can be
repeated. Each case was asked afresh, with no memory of the others, and the
answer was limited to three sentences.

**The cases.** 140, drawn by a seeded program from the content database:

| Task | Cases | The question | What the course knows |
|---|---|---|---|
| What is this word doing? | 20 | "What case is *te* in this sentence, and what is that case doing here?" | the case, and the use the course marks on the word (the course marks 16 uses of the ablative, accusative and genitive; each is asked at least once) |
| Why is this subjunctive? | 20 | "Why is the verb *audiam* in the subjunctive?" | the use marked on the verb (15 uses, each asked at least once) |
| Why is my gap answer wrong? | 40 | the gap exercise as the app sets it, with the right form and one of the app's own wrong forms as the learner's choice | what form each of the two is |
| Is my translation right? | 60 | the sentence and a learner's translation | 30 are a translation the course itself accepts as an alternative, in other words than its main one; 30 are the course's translation with one mistake written in by hand (a wrong person, tense, number or word, a dropped "not", subject and object exchanged) |

The sentences are 3 to 16 words long and come from all seven stages.

**With and without help.** Every case was asked twice:

- *cold*: the sentence and the question;
- *with the facts*: the same, with everything the app holds about the
  sentence: the course's translation, and for every word its dictionary
  entry, form, role, and the use marked on it with the grammar card's
  explanation. The model was told that the facts are reliable and that it
  must build on them.

The translation cases were asked two more ways: with the course's
translation only; and with the course's translation and the instruction to
name the difference in meaning first and give the verdict last.

**Scoring.** A program scored what a program can: the verdict on a
translation; whether the first case named is the word's case; whether a gap
answer says what tells each of the two forms from the other. Whether an
explanation is *true* no program can say, so I read every explanation of
the two main runs (320 answers) and gave each a grade:

- **right**: the forms are rightly named, the reason is the true one, and
  nothing in it would mislead;
- **partly**: the main point is right, but something false or muddled is
  said with it, or no real reason is given;
- **wrong**: a form is wrongly named, or the reason is not the reason.

The 160 answers given with the facts were then graded a second time by
fresh instances of the same AI model, which saw neither my grades nor my
impressions. We gave the same grade to 143 of 160; where we differed it was
by one step, and the second reader was more often the stricter. Both sets
of grades are in the study folder, each with a note saying what is false.

## Results

### Asked cold

| | E2B | E4B (half the cases) |
|---|---|---|
| Names the word's case | 7 of 20 | 6 of 10 |
| Gap: says what each of the two forms is | 8 of 40 | 13 of 20 |
| Explanations right (read and graded) | 11 of 80 | not read |
| Explanations wrong | 52 of 80 | not read |

What the smaller model says cold is fluent and mostly false. Of *te* in
*si istud te tacente nemo sciturus est*: "'te' is in the accusative case.
It is the direct object of the verb 'iudicas'." Of *velim*: "it follows the
conjunction 'vel'". Of *Mane, mane, audi*: "the verb 'manus' (to hear)".
In two gap cases it argued that the learner's wrong answer was the right
one. The larger model is better at naming forms and was not read for
truth; six cases in ten is not a teacher either.

### With the app's facts: explaining

| | E2B | E4B |
|---|---|---|
| Names the word's case | 20 of 20 | 20 of 20 |
| Explanations right, my reading | 52 of 80 (65%) | 73 of 80 (91%) |
| partly: something false beside the right point | 21 of 80 (26%) | 7 of 80 (9%) |
| wrong | 7 of 80 (9%) | 0 |
| Right, second reading | 48 of 80 (60%) | 69 of 80 (86%) |
| partly, second reading | 23 | 10 |
| wrong, second reading | 9 | 1 |

By task, my reading (right / partly / wrong):

| | E2B | E4B |
|---|---|---|
| What is this case doing | 13 / 5 / 2 | 18 / 2 / 0 |
| Why subjunctive | 13 / 3 / 4 | 19 / 1 / 0 |
| Why is my gap answer wrong | 26 / 13 / 1 | 36 / 4 / 0 |

What goes wrong with the facts in hand:

- **The smaller model sometimes does not use them.** Of *Dividamus, si
  tibi videtur*, with the fact "Urging or ordering: let us" in front of it,
  it answered as it had cold: "because it follows the conjunction 'si'".
  It called *vocavit* a present with "perfect" written beside it. All
  seven of its wrong answers are of this kind.
- **Both models add what the facts do not hold, and that is where the
  false remarks come from.** The app's facts say what form a word is and
  what use it has. They mostly do not say which verb a word depends on or
  which word it agrees with, and the model fills that in: *verba* in
  *Lacrimae sunt verba secutae* is "the direct object of the verb 'sunt'"
  (both models); *quod* in *nihil habere quod dicerent* is "the object of
  'habere'"; *hominis* "agrees with 'mens'".
- **The smaller model mistranslates on the way.** *eat*, "let him go",
  became "the action of 'eating'".
- **It repeats the course's own mistakes faithfully.** See "Faults in the
  course" below.

### Judging a translation

Each cell: accepted translations passed, of 30; mistakes caught, of 30.

| What the model was given | E2B | E4B |
|---|---|---|
| nothing (cold) | 11; 25 | 8 of 15; 14 of 15 (half the cases) |
| the course's translation | 10; 29 | **25; 30** |
| the same, "name the difference first" | 13; 29 | 10; 30 |
| all the facts | 1; 28 | 21; 23 |

- **The smaller model says "not acceptable" to nearly everything.** It
  rejected "We are not permitted to put anyone to death" for *Nobis non
  licet interficere quemquam* with the sentence it uses for most cases:
  "The learner's translation does not accurately reflect the grammatical
  structure and specific vocabulary of the Latin sentence." Its high count
  of mistakes caught is the same habit, not judgement. With all the facts
  it rejected 57 of 60.
- **The larger model with the course's translation alone** passed 25 of
  the 30 accepted translations and caught all 30 mistakes. Of the five it
  wrongly rejected, two are arguable on the bare sentence ("I perceived"
  for *sensimus*; "if any disaster comes" where the Latin has only *si
  quis erit*); three are plain misjudgements ("readiness to believe" for
  *credulitas*; "they denied that anything" for *negabant quicquam*; and
  one where it read the sentence backwards).
- **More help made it worse.** Asked to name the difference in meaning
  first, it found one in 20 of the 30 accepted translations ("demanded" is
  stronger than "asked for"). Given every word's analysis, it passed 7 of
  the 30 mistakes, among them "to have sold" for *emisse*.
- **The verdict is better than the reason.** Where the larger model caught
  a mistake, the reason it gave named the mistake that had been written in
  22 times in 30, named it with a false label on a form 4 times (*vinceris*
  called future, *exspectatis* singular), and named something else 4
  times: for "I am preparing you to resist" (*me paro*), "*paro* is 'I
  prepare', not 'you prepare'".

### Letting the smaller model think first

Gemma 4 can be allowed to reason before it answers. This was tried with the
smaller model on every second case (20 questions about a case or a
subjunctive, 20 gap answers, 30 translations). On the same cases:

| | E2B | E2B, thinking | E4B |
|---|---|---|---|
| Explanations with the facts: right / partly / wrong, of 40 | 29 / 9 / 2 | 32 / 8 / 0 | 37 / 3 / 0 |
| Translations, with the course's translation: accepted passed, of 15 | 5 | 10 | 13 |
| mistakes caught, of 15 | 15 | 14 | 15 |
| Seconds an answer, on this server | 3 | 22 | 7 to 9 |

Thinking cures the smaller model of ignoring the facts (no wrong
explanation is left) and makes it a fairer judge, but it still adds false
remarks as often, still rejects a third of the good translations, let one
mistake through ("to want to save" for *velle servari*), and takes seven
times as long. It does not reach the larger model answering at once, which
is also the faster of the two. These grades are mine alone; the thinking
answers were not read a second time.

### Speed and memory

On this server, an answer took about 3 seconds from E2B, 7 to 9 from E4B
and 22 from E2B with thinking; the process held 1.4 GB of memory with E2B
loaded and 2.9 GB with E4B. These are a server's four cores, not a phone.
The model cards give E2B about 50 tokens a second on this year's best
phone and E4B about 20; an answer of 40 words is some 60 tokens, so one
to three seconds there once the question has been read, and several times
that on a mid-range phone. Nothing was measured on a phone.

## Faults in the course, found on the way

Reading the answers beside the course's facts showed places where the
course is wrong. Those in three sentences are corrected in the content
that goes with this report (the version number is unchanged); the rest are
listed for the next session.

Corrected:

- *vobis* in *an ne nummi vobis eriperentur timebatis?* (unit 5.04) was
  shown as ablative. With *eripio* the person a thing is taken from is in
  the dative (Allen & Greenough § 381). The smaller model asked cold said
  dative; both models given the facts repeated "ablative" and invented a
  reason for it.
- *dicebant se illi nihil habere quod dicerent* (5.02) was translated "They
  said that they had nothing to say", and the accepted alternative began
  "Those men said". Both second readers took *illi* for the subject too.
  It is dative: in the sentence before, Verres urges these men to bring a
  charge against Sthenius, and they answer that they have nothing to say
  *against him*. The translation, its alternatives and the note now say
  so. *se* in the same sentence was shown as singular.
- *poetam* in *Timui ego, ne me poetam vocaret* (5.04) was shown as
  feminine.

Not corrected:

- *eadem* in *Cognoscit ex suis eadem haec accidisse rex* (4.04) is said
  to "follow the preposition *ex*"; it agrees with *haec*. *suis* in the
  same sentence is filed under *se*.
- *improbius* in *estne aliquid quod improbius fieri possit?* (5.02) is
  shown as an adjective; the course's own translation takes it as the
  adverb.
- *quae* in *Eius rei quae causa esset* (5.04) is filed under the relative
  pronoun; it is the interrogative.
- A wrong answer of the gap exercise that could be two cases carries one
  name: *eis* and *caelo* are called dative where after *in* a learner
  would have meant the ablative. The app does not show these names today,
  so no learner sees this; a tutor fed with them would.

These came out of 80 sentences read closely by two readers. The course has
3,029.

## What this means for the plan

1. **The plan's guess holds.** A model of this size is not a Latin
   authority, and is much better as a voice for what the app already
   knows. How much better depends on the size: the 2.6 GB model is not
   good enough even then.
2. **A tutor on the smaller model should not be built.** With every fact
   in front of it, one explanation in three teaches something false with
   the same assurance as the rest. Decision 7 (grammar grounded on a
   reference, nothing asserted that is not checked) rules that out.
3. **The larger model is close, for explanations, but an explanation the
   app can already give needs no model.** Where its answers were right
   they said, in other words, what the grammar card and the form line
   already say. Where they went beyond the facts (which verb, which
   agreement) is where they went wrong. So the gain is small and the risk
   is exactly in the part that is new. If this is ever built, the facts
   handed to the model should first be made complete (what each word
   depends on), and the model told to say nothing the facts do not hold;
   that is a further experiment, not a conclusion of this one.
4. **The translation exercise is where a model adds something the app
   cannot do**, as the plan thought. The larger model, given only the
   course's translation, never passed a mistake and wrongly rejected one
   good translation in six. That is good enough for a second opinion
   worded as such ("this seems to differ from the course's translation
   in ..."), not for a mark, and not for its reasons to be shown as
   grammar.
5. **The cost is the larger model's**: a download of 3.7 GB, some 300
   times the app, and by its model card up to 3.3 GB of memory, which
   leaves out phones with 6 GB. Whether a phone answers in a time a
   learner will wait is unmeasured.

**My recommendation.** Leave the tutor out of the roadmap for now. If the
owner wants to go on, the next step is a second experiment, not a feature:
the larger model, the translation exercise only, a few hundred cases
including translations that are half right, on a real phone (the same
phone roadmap items R6 and R7 are waiting for), and Gemini Nano through ML
Kit beside it, since on phones that have it the download costs nothing.
The decision is the owner's.

## What was not checked

- **Nothing ran on a phone.** Speed, memory, heat and battery there are
  unknown. The app itself has still never run on a real phone.
- **Nobody who knows Latin graded the answers, or has reviewed the
  course.** The grades are mine and a second reader's, and both are the
  same AI model that wrote the course. Where both of us are wrong in the
  same way, the figures are wrong.
- **The samples are small.** 20 to 60 cases a row. A difference of two or
  three cases between two rows means nothing; the differences reported
  above are larger than that, but the percentages should not be read to
  the last digit.
- **One wording of each question** (two for judging). Small models are
  sensitive to wording. A better prompt might help the smaller model, and
  the wordings were chosen and changed while looking at these same cases,
  so the best row for judging is the best of four tried, which flatters
  it.
- **The mistakes in the translations are mine**: one clear error each.
  Real learners' translations are half right, clumsy, or right in a way
  nobody foresaw. Those were not tried, and they are the hard ones.
- **One task of the plan was only partly covered.** "Answer this question
  about the sentence" was tried as questions about a case and a
  subjunctive only, not as free questions and not as a follow-up in a
  conversation.
- Gemini Nano, the model built into some phones, was not tried: it cannot
  be run on a computer.
- The cold answers of the larger model and the thinking pass were run on
  every second case. The larger model's cold explanations were scored by
  program only, and the thinking answers were graded by me alone. Part of
  the thinking pass ran while the app's tests were running on the same
  machine; its time is taken from the answers before that.
- Each case was run once. On another machine the same file may give
  slightly different answers; that was not tried.

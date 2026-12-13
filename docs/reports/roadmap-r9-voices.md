# Roadmap R9: the sound in two voices of Kokoro's

Version 1.0-rc16, 2026-12-12; with the owner's answers and what they
changed, 2026-12-13.

**Built, tested and measured; run on an emulator and on the owner's
phone on 2026-12-13, driven by `adb` (the two sections before "What was
not checked"); the owner heard both voices on the phone that day and
said "Both voices sound good, much better than before" ("What the
owner heard").** Since 1.0-rc17, of the same day, the sound is in the
app itself and no longer a pack beside it ("The sound in the app
itself"). **On `main` since 2026-12-13, as one commit, at the owner's
word** ("The merge", near the end). What follows is as it was written
before that run and before the merge. On 2026-12-12 the owner heard eSpeak NG's voice in the app,
called it "very robotic", listened to the page of candidates and chose
Kokoro's Italian voice, in a man's and a woman's version with the choice
left to the learner (decision 19 of the plan). This is the report of the
session that made it so. It ran in the cloud: it could reach no phone and
no emulator, and it cannot hear. So the sound of both voices has been
measured and has been heard by nobody, and the woman's voice, Sara, has
never been heard by anyone at all, on the page or in the app; the app
with its choice of voice has been tested on the JVM and has not run on a
device; and no Latinist has looked at a vowel length or at the
pronunciation. The work is on the branch `claude/confident-cori-3zauul`
and is **not merged into `main`**: the owner decides that after hearing
it, and a local session checks it on a phone first. What they must do is
at the end.

This report stands beside [the report on R9](roadmap-r9.md), which says
how the vowel lengths are found, how the sounds are worked out from them
and how the button was built. None of that was changed here. What that
report says of eSpeak NG's pack is how things were until this work.

**On 2026-12-13 the owner answered the seven points below**, before
hearing Sara or either voice in the app. Two answers changed the
branch: the pack is now offered under the terms of the course and the
text of the GPL has left it, and a button beside each voice's name in
Profile reads a sentence in that voice. Both are in "After the owner's
answers", near the end. The rest of this report is left as it was
written on 2026-12-12 and says how things stood then, but for the
weights at the top, "What was not checked" and "What the next session
does", which are as things stand now.

## Decisions that waited for the owner, and the answers

The seven points were put to the owner on 2026-12-13 as they stand
here, each with the choices it leaves, a way to leave it open until the
voices are heard among them. The owner answered every one that day.
Each point is as it was written the day before, with the answer under
it.

1. **Under which terms the new pack is offered. A proposal, not a
   decision.** The owner decided on 2026-12-10 that the pack is offered
   under the GNU General Public License, version 3 or later, because "it
   is made by eSpeak NG and holds short recordings that are part of that
   program" (decision 17). Decision 19, of 2026-12-12, records that
   this has to be read again when the sound is Kokoro's. The sound is
   Kokoro's now, and nothing that eSpeak NG made is in the pack.

   *What is in the tree until the owner has decided:* nothing of the
   decision was changed. `LICENSE.md` still offers the pack under the
   GPL, version 3 or later, the licence's text still lies beside the
   files (`app/packs/readAloud/readaloud/COPYING`) and goes into a build
   that carries the pack, the Sources screen still says so, and the
   tests that hold all this are as they were. What was changed is what
   had become untrue: each of these places now says that the pack is
   made by Kokoro and that the reason given on 2026-12-10 was eSpeak
   NG's.

   *What is proposed:* that the pack be offered under the terms of the
   course, **CC BY-NC-SA 4.0**, and that the GPL's text leave the pack.
   The reasons:
   - The reason for the GPL is gone. It was chosen so that the files
     could be given out whichever way the question fell whether eSpeak
     NG's recordings make them a work the GPL covers. Kokoro and its
     voices are under the Apache License 2.0, which puts no condition on
     what the model speaks, so the terms of the pack are the owner's to
     choose.
   - The pack is made from the course's vowel lengths and from nothing
     else of anyone's, and the course is under CC BY-NC-SA 4.0. Under
     the same terms the sound stands exactly where the course stands,
     no better and no worse.
   - It ends the one question the GPL left open. The lengths rest in
     part on LASLA, whose licence allows no commercial use of what is
     adapted from it, and the GPL allows no restriction beyond its own:
     if the sound counts as adapted from LASLA's data, the two do not
     agree (the R9 report, decision 2). CC BY-NC-SA 4.0 is LASLA's own
     licence. The older question, whether sources under CC BY-SA 4.0
     and under CC BY-NC-SA 4.0 may be joined in one annotation (the R9
     report, decision 1), is not touched by this: it is as open for the
     sound as it is for the course.
   - It lifts a duty that is not met. The GPL asks whoever gives a
     pack-carrying build to someone else to give the source too, or an
     offer of it, and the repository is private. Under CC BY-NC-SA 4.0
     a build with the pack asks for credit, no commercial use and the
     same terms for what is built on it, as the course in it already
     does.

   *What the owner's yes would change*, and nothing of it is done:
   `LICENSE.md` (the row of the table and "The reading aloud"); the file
   `COPYING` moves from the pack to `studies/voices/`, since the two
   eSpeak voices of the listening page stay under the GPL and its text
   must lie somewhere beside them; the sentence about the GPL in
   `sources_read_aloud_text`; the entry `kokoro` in
   `pipeline/modules.json`; the README's paragraph on the licence;
   `docs/store/release.md` and the handoff, which warn that a build with
   the pack owes its source; section 9 and a new decision in section 10
   of the plan; and three tests that hold the GPL's text beside the
   sound (`test_the_sound_has_its_licence_beside_it` and the folder's
   listing in `pipeline/tests/test_phonemes.py`, and the last lines of
   `thePackInsideTheAppIsFoundWhereTheBuildPutsIt` in `ReadAloudTest`),
   which would then hold that the pack carries no licence text of
   another work and that `LICENSE.md` names the terms.

   *The other answers the owner can give:* keep the GPL, version 3 or
   later, for the pack, which the owner is free to do with files of
   their own making (then nothing changes, and the duty to give the
   source and the question about LASLA stay as they are); or name other
   terms. Nothing here is legal advice, and nobody qualified has read
   any of it.

   **The owner's answer, 2026-12-13: CC BY-NC-SA 4.0.** It is decision
   20 of the plan, and what it changed is done: see "After the owner's
   answers".

2. **Sara is stored quieter than her model gives her, and Nicola is
   not.** The brief asked for Sara with the same settings as Nicola, and
   in what she is told to say and how fast, she has them. But as the
   model gives her she is louder than a sound file can hold: in 16 of
   the twenty sentences of the listening page her loudest samples go
   past the limit, by up to a fifth, and a file would cut them off
   (172 samples of 2.1 million, never more than 5 in a row). She is also
   4.8 dB louder than Nicola throughout. So her sound is stored at 0.57
   of what the model gives (`"level": 0.57` in `VOICES`), which puts her
   speech at Nicola's level and her loudest sample under the limit in
   those twenty; Nicola is stored as the model gives him, sample for
   sample what the owner heard on the page. In the whole course that
   was not enough: the first run of her 2,957 texts ended with three
   samples cut off, because a text here and there comes out of the
   model at up to 1.8 times what a file holds. So there is a second
   rule, for both voices of the course: a text whose loudest sample
   would still stand above 0.99 of what a file holds is turned down as
   a whole until it stands there, and nothing is cut. In the run that made the pack this touched three of
   Sara's 2,957 texts and none of Nicola's: two that would have been
   cut, and one that would have fitted by a hair. The other way would have been
   to store her as given and let the peaks be cut, or to turn both
   voices down. Whether the
   two now sound equally loud is for an ear: the figure equal between
   them is the root mean square level of the speech, which is not
   loudness as heard.

   **The owner's answer, 2026-12-13: keep 0.57.** Nothing changes.

3. **Nobody has heard Sara.** The owner chose `kokoro-it` on hearing
   Nicola and asked for a woman's voice of the same kind; Sara is the
   one Italian woman's voice Kokoro has. Her twenty sentences are on the
   listening page now (`studies/voices/index.html`, the buttons
   `kokoro-it-sara`), made by a session that cannot hear, and measured.
   If she is not good enough, the pack can hold Nicola alone: the app
   then offers no choice and reads in his voice (that case is tested),
   and what has to change with it is `COURSE_VOICES` in
   `pipeline/speak.py`, `Reader` in `extras/ReadAloud.kt` and the
   folder `app/packs/readAloud/readaloud/kokoro-it-sara/`; then what
   names her: the strings `read_aloud_voice_sara` and
   `sources_read_aloud_text`, `LICENSE.md`, `pipeline/modules.json`,
   and the tests that hold the two voices (`COURSE_VOICES` in
   `CourseTest`, `Reader.SARA` in `ReadAloudTest` and
   `AppWalkthroughTest`).

   **The owner's answer, 2026-12-13: keep both voices.** The owner
   could have left this until Sara is heard and did not; she has still
   been heard by nobody.

4. **In these voices a long vowel is hardly longer than a short one.**
   The owner was told so before choosing (decision 19). Measured on the
   eight pairs of the listening page, a word with the long vowel is
   1.01 times as long as its twin in Nicola's voice, and longer in 4
   pairs of 8; in Sara's 1.04 times, and longer in 7 of 8. eSpeak NG's
   voice made it 1.13 times as long, in 8 of 8. The stress falls where
   the lengths put it in every voice, since the stress is given to the
   voice and not left to it; what is lost is the length itself, which
   verse depends on. The app now says so where it speaks of the reading
   (Profile and Sources): "It is an Italian voice that was given the
   sounds of the restored classical pronunciation, and it holds a long
   vowel hardly longer than a short one." That sentence is new and the
   owner has not seen it. In Profile it says "an Italian voice"
   directly above a choice between two voices, and whether that reads
   well there is for the owner's eye.

   **The owner's answer, 2026-12-13: keep the sentence as written.**
   The owner was shown the sentence and where it stands, and not the
   screen.

5. **The pack is about twice as large, and all of it is in the
   repository.** Nicola's sound is 27.7 MB (27,697,871 bytes, 2 hours 53
   minutes of speech) and Sara's 25.7 MB (25,682,036 bytes, 2 hours 46
   minutes): 53.4 MB in 5,914 files, with the two lists and the
   licence 53.5 MB. The eSpeak NG pack was 24.7 MB. A default
   build is not changed by it: see "What each build weighs". The new
   sound adds 53.4 MB to the history of the branch, and to that of
   `main` when it is merged; the old pack was taken out of the tree and
   stays in the history. As before, the repository could keep the two
   lists alone and the sound be made again (2 hours 36 minutes for the
   two voices side by side on four processors that had other work as
   well, 53 minutes for Sara alone; eSpeak NG took nine minutes).

   **The owner's answer, 2026-12-13: keep the sound in the
   repository**, as for the old pack.

6. **The learner cannot hear a voice where they choose it.** The choice
   in Profile is two names, "Nicola, a man's voice" and "Sara, a woman's
   voice". To hear the difference the learner goes to a sentence and
   presses "Listen". A button beside each name that reads one sentence
   would cure that; it was not asked for and I did not add it.

   **The owner's answer, 2026-12-13: add the button.** It is built:
   see "After the owner's answers".

7. **What Kokoro's makers say their model does badly, and where the
   course meets it.** They write that it is weak on short texts, "less
   than 10 to 20 tokens", and rushes long ones, over 400. The course
   gives it no text over 257 sounds and marks; it gives it 245 of the
   2,957 under 20, one of them under 10 (*vivit?*, 8). A recogniser of sounds
   was given those and a sample of the others: see "What a recogniser
   heard". Its figures are as good for the longer texts as for the
   page's sentences, in both voices, and less good for the short ones,
   Sara's above all (87.7 sounds in a hundred heard as given, against
   92.6 for Nicola); and they are a machine's. The texts it heard least
   of are listed in `studies/voices/heard.json`, for a person to listen
   to first.

   **The owner's answer, 2026-12-13: keep them as they are.** Every
   text with known vowel lengths keeps its sound in both voices. The
   owner could have asked to hear the worst first and did not; nobody
   has listened to them.

What the earlier reports left open is as open as it was: whether the
phone set to silent should read as the phone on vibrate does (decision
18 names vibrate); what the three sounds for an answer are like; and
that on Google Play the pack still has to become an on-demand module,
which is not built and is now a download of twice the size.

## What each build weighs

The default build does not carry the pack and is not changed by it. It
grew by the code of the choice and of the button beside each name, and
by their five strings.

| Build | 1.0-rc14, default | 1.0-rc16, default | 1.0-rc14 with `-PreadAloudPack` | 1.0-rc16 with `-PreadAloudPack` |
|---|---|---|---|---|
| Debug APK (`assembleDebug`) | 22.2 MB | 22.2 MB | 47.4 MB | 76.6 MB |
| Release APK, shrunk (`assembleRelease -PdebugSigned`) | 12.7 MB | 12.7 MB | 37.8 MB | 67.1 MB |
| Release bundle (`bundleRelease`) | 5.4 MB | 5.4 MB | 30.4 MB | 59.8 MB |

In bytes: 22,240,305, 12,669,880 and 5,443,687 by default; 76,637,017,
67,064,324 and 59,768,716 with the pack. These are the builds of
2026-12-13, after the owner's answers. The day before, without the
button beside each name and with the text of the GPL in the pack, they
weighed 22,239,561, 12,669,132 and 5,441,608; 76,650,611, 67,075,818
and 59,778,931. The figures for 1.0-rc14 are those of the R9 report;
1.0-rc15 was not weighed by anyone. Each APK and bundle was weighed
after building afresh.

The pack itself is 53,379,907 bytes of sound in 5,914 files. Nicola's
2,957 files are 27,697,871 bytes and 2 hours 53 minutes of speech;
Sara's 2,957 are 25,682,036 bytes and 2 hours 46 minutes. Each voice's
list is 44 KB: the folder `app/packs/readAloud/readaloud` is
53,468,214 bytes in all, now that the text of the GPL (35,147 bytes)
has left it. The eSpeak
NG pack was 24,681,372 bytes of sound and 2 hours 38 minutes: these
voices speak more slowly, and there are two of them. The files are
stored in the APK as they are, not compressed again, so that Android
can play them from where they lie.

## What was done

**A seventh voice on the listening page.** `studies/voices/index.html`
has Sara's twenty sentences beside the six voices it had, made with the
settings of `kokoro-it` but for the voice itself (`if_sara` for
`im_nicola`) and the level of decision 2. The other voices' files were
kept as they were and not made again: `speak.py page OUT --voice NAME`
makes the named voices and keeps the rest, files and measures, so that
adding a voice does not change the files the owner chose from. The
twenty files of Nicola that the page had were made again here all the
same, to see: they came out byte for byte as they are in the
repository, where a session on another machine had put them.

**The pack in both voices.** `pipeline/speak.py course OUT` now makes
the sound of the course in each voice of the course, `COURSE_VOICES`,
which are `kokoro-it` and `kokoro-it-sara`; the first is the one the
app reads in until the learner chooses. Each voice has a folder of its
own under `app/packs/readAloud/readaloud/`, named as the script names
the voice, with its sound files and its own list:

```
app/packs/readAloud/readaloud/
    COPYING                     the GPL's text (decision 1)
    kokoro-it/index.json        Nicola: the list, and how it was made
    kokoro-it/s102955387.ogg    ... one file for each text
    kokoro-it-sara/index.json   Sara
    kokoro-it-sara/s102955387.ogg ...
```

The texts, their names and the coding (Ogg Opus, one channel, 20,000
bits a second) are as they were, and so is the rule that a text with a
word whose vowel lengths are not known has no sound: 2,957 texts
have sound in each voice and 339 have none, the same texts as in eSpeak
NG's pack. A build made with `-PreadAloudPack` takes the whole folder
in, so it carries both voices; a build without it carries neither and
shows no button. A pack may hold one voice alone, or the two: the app
offers what it finds. eSpeak NG's files left the pack. Its two voices
stay on the listening page.

**A choice in Profile.** Under "Reading aloud" the profile now asks
"Who reads:" and offers "Nicola, a man's voice" and "Sara, a woman's
voice". Nicola reads until the learner chooses Sara. The choice is kept
on the phone in a small file of the extra's own, like the switch of the
sounds, and not in the record of progress. "Listen" then plays the file
of the voice chosen.

**The licences, said as they are.** `LICENSE.md`, the Sources screen,
`pipeline/modules.json` and what the listening page says of each voice
now name Kokoro 1.0, its two voices and kokoro-onnx 0.6.1 as what made
the pack, with what their makers publish about their terms. What is
decided about the pack's own terms is unchanged: decision 1 above.

**A recogniser of sounds, as the nearest thing to an ear.**
`pipeline/heard.py` gives sound files to a model that writes down the
sounds of speech and lays what it writes beside what the voice was
given. It is new, and what it found is under "What a recogniser heard".

**The tools can be fetched for the course alone.**
`pipeline/fetch_voices.sh DIR course` fetches Kokoro, its voices and
kokoro-onnx and nothing else (0.5 GB), so that the next session that
has to make the pack again does not need the other voices' 3 GB or a
compiler. It was run in an empty folder, and files made with what it
fetched are byte for byte the pack's.

## The two voices, measured

On the twenty sentences of the listening page, as `speak.py page`
measures every voice. eSpeak NG's row is there to compare with.

| | `espeak` | `kokoro-it` (Nicola) | `kokoro-it-sara` (Sara) |
|---|---|---|---|
| Length of the twenty | 88.2 s | 92.1 s | 87.2 s |
| Syllables a second | 3.56 | 3.27 | 3.42 |
| Silence within the files | 12% | 10% | 11% |
| Loudest sample | −2.5 dB | −2.6 dB | −3.2 dB |
| Samples cut off at the limit | 0 | 0 | 0 |
| A word with the long vowel against its twin with the short one | 1.13 times as long | 1.01 | 1.04 |
| Pairs of 8 in which it is longer | 8 | 4 | 7 |

The eight pairs, the word with the short vowel and then the one with
the long, in thousandths of a second:

| Pair | `espeak` | Nicola | Sara |
|---|---|---|---|
| *malum*, *mālum* | 582, 680 | 971, 947 | 1123, 1144 |
| *venit*, *vēnit* | 535, 622 | 883, 897 | 941, 1064 |
| *populus*, *pōpulus* | 714, 789 | 1016, 1077 | 1257, 1285 |
| *levis*, *lēvis* | 572, 658 | 893, 968 | 1098, 1116 |
| *liber*, *līber* | 584, 671 | 993, 968 | 1189, 1151 |
| *rosa*, *rosā* | 556, 631 | 947, 933 | 1189, 1267 |
| *puella*, *puellā* | 695, 758 | 973, 1009 | 1223, 1288 |
| *manus*, *manūs* | 580, 618 | 971, 947 | 1126, 1176 |

Sara's long vowel is longer in seven pairs, by 2 to 13 parts in a
hundred, which is more than Nicola's and still far from a length that
could be heard as one: these are whole words, and a tenth of a second
either way is within what the voice does from word to word. Nothing
here says that Sara marks length; it says that she, too, does not.

Both voices speak at the pace the page had for Nicola, 0.7 of the
model's own. Sentence by sentence that is a little slower than eSpeak
NG was set to: 3.3 and 3.4 syllables a second against 3.6. A word
spoken alone is another matter: it takes about a second
in Nicola's voice and more in Sara's, where eSpeak NG took six tenths.
That is the model's way with a very short text, and is one of the
things an ear has to judge.

### Sara's level

As the model gives it, before anything is stored, the loudest sample
of a sentence of Sara's twenty is 1.058 of the most a file holds at
the median and 1.214 at the most; in 16 sentences it is past the
limit. Nicola's lies at 0.746 at most, and none of his samples is
near the limit. The root mean square level of her speech is 0.239 of
full strength against his 0.137, which is 4.8 dB. The level 0.57 is
the ratio of the two, so that the stored files have the same root mean
square level, and it brings her loudest sample of the twenty to 0.69.
The level is written into the list of her sound (`"level"` in
`index.json`) and the listening page says it in her row.

The twenty were not the whole of it. The first run of the course in
her voice ended with the list saying `"clipped": 3` and the test that
holds it to nought failed: the text `s851964893` comes out of the
model with a loudest sample of 1.80, which is 1.03 at her level.
Nicola's loudest in the whole course is 30,056 of 32,767 and nothing
of his is near the limit. The rule that was added (`levelled` in
`speak.py`) is for the voices of Kokoro's, which are the two of the
course; the other voices of the listening page are stored as their
tools give them. A text whose loudest sample would stand above 0.99
of what a file holds is turned down as a whole until that sample
stands at 0.99. The text keeps its shape and is a little quieter than
its neighbours. Her voice was then made again, all of it. The run named three texts:
`s851964893` (*nos ea non vidimus*, Cicero, Letters to Atticus 1.3.2),
stored at 0.549 of what the model gives; `s1483958204` (*Non enim
vivunt, sed victuri sunt.*, Seneca, Epistulae Morales 5.45.13), at
0.541; and `s876208118` (*multa signa sunt eius rei*, Cicero, Letters
to Atticus 1.10.5), at 0.569. The first two are the ones that were
cut in the first run. The third stood at 0.992 of what a file holds at
her level: it would have fitted, and is turned down by a hair because
the rule acts at 0.99. Her list now says `"clipped": 0` and
`"loudest": 32439`, which is 0.99 of 32,767. The other 2,954 files
came out byte for byte as in the first run. The list of a voice does not name
the texts turned down: the run that makes the sound says each one as
it comes, and they are named here. The rule itself is held by a test,
and a test holds the list of each voice to no sample cut off and to
no sample above 0.99. That the voice names a text it turned down is
held by no test, since no test runs a voice: it was seen in the run.

### What a recogniser heard

A session that cannot hear can measure how long and how loud a file
is, and that says nothing about whether the voice spoke what it was
given. Kokoro is a model, not a set of rules: it is not bound to speak
every sound, and its makers say it is weak on short texts. So the files
were given to a recogniser of sounds, Meta's wav2vec 2.0 model
`facebook/wav2vec2-lv-60-espeak-cv-ft` (Apache 2.0), which writes down
speech in the letters of the phonetic alphabet and was trained on many
languages, Italian among them and Latin not. `pipeline/heard.py` lays
what it writes beside what the voice was given, sound for sound, and
counts the sounds that were heard in their place. Near sounds count as
one (an open and a close *e*, *w* and *v*), and length and stress are
left out of the count, because the recogniser cannot be relied on for
them.

First, what the figure is worth, on the twenty sentences of the
listening page in every voice (750 sounds):

| Voice | Sounds heard as given | The last sound of the sentence heard |
|---|---|---|
| `espeak` | 85.3% | in 14 of 20 |
| `espeak-text` | 85.2% | 15 |
| `mms` | 84.4% | 19 |
| `piper-it` | 84.1% | 17 |
| `piper-fi` | 85.5% | 17 |
| `kokoro-it` (Nicola) | 94.9% | 19 |
| `kokoro-it-sara` (Sara) | 95.1% | 20 |

eSpeak NG speaks by rule every sound it is given, and the recogniser
still heard 85 in a hundred of them and missed the last sound of six
sentences. So a sound that was not heard is first of all the
recogniser's doing, and the figure is no mark for a voice: the one the
owner called very robotic and the four other voices of the page all
stand at 84 to 86, and Kokoro's two at 95. What the figure can show is
a voice that falls well below its own usual.

Then the course: every text of fewer than 20 sounds and marks, and one
in five of the others, in each voice.

| | Nicola | Sara |
|---|---|---|
| Texts of fewer than 20 sounds and marks: files heard | 245 | 245 |
| Their sounds heard as given | 92.6% | 87.7% |
| Their first sound heard | 92.2% | 86.9% |
| Their last sound heard | 92.7% | 86.9% |
| The other texts, one in 5: files heard | 543 | 543 |
| Their sounds heard as given | 95.2% | 94.8% |
| Their first sound heard | 94.5% | 90.4% |
| Their last sound heard | 97.2% | 96.9% |
| Files whose last sound was not heard | 33 of 788 | 49 of 788 |

The texts of twenty sounds and more are heard as the page's sentences
are, in both voices: 95 in a hundred, and the last sound in 97. The
short texts are heard less well, and Sara's less well than Nicola's:
92.6 in a hundred for him and 87.7 for her, and the first and the last
sound of a short text in 92 or 93 of a hundred for him and in 87 for
her. This is where Kokoro's makers say their model is weak, and it is
the first thing for an ear.

I looked at what the recogniser wrote for the twelve files it heard
least of, six in each voice (eleven texts: one is among the six of
both). All are of two or three words (*Non
voco.*, *quia vivit.*, *Timet homo*, *deum sequere!*). In eight of the
twelve it wrote a sound or two before the first one given, most often
an *i*: for *Non voco.*, given as *nˈoːn wˈɔkoː*, it wrote
*inuːnwaːkə* in Nicola's voice. Either the voice makes a short sound
before it begins a very short text, or the recogniser hears one that
is not there. I cannot tell which, and it is the second thing for an
ear. Eight texts are among those whose last sound was not heard in
both voices.

This is a machine's hearing held against a machine's speech. It can
say that a sound was probably spoken; it cannot say that a word sounds
right, that a stress is where it should be, or that the voice is
pleasant. Where it did not hear a sound, the voice may have left it
out or the recogniser may have misheard: the texts are named in
`studies/voices/heard.json` so that a person can settle it.

## The three things the brief asked to be checked first

**That every sound the voices are given is one the model knows.**
kokoro-onnx turns what it is given into the numbers of the model's
sounds and drops, without a word, any letter that is not among the 114
the model was taught. So a sound of Latin that the model does not have
would simply not be spoken. What `phonemes.py` and `speak.py` write for
these voices, over all 2,957 texts, uses 34 letters and marks
(`KOKORO_SOUNDS` in `speak.py`): 19 plain letters, *ŋ ɔ ɛ ɡ ɾ ʊ*, the
marks of stress and of length, the space and six marks of punctuation.
All 34 are among the model's 114. This is now held three times: a test
holds what the course gives its voices to that list, and the list to
what is used, so that neither can drift; and the voice itself, when it
starts, refuses to run if any letter of the list is not in the model it
has loaded, and refuses a text with a letter outside the list instead
of speaking it with a hole.

**That no text is longer than the model takes, and nothing is cut off
at the end.** The model takes 510 sounds and marks at once; kokoro-onnx
cuts anything longer into pieces at the marks of punctuation and joins
the pieces. The longest text of the course is 257 (a sentence of the
first speech against Catiline), the next 210 and 207, so nothing is cut into
pieces; the median is 39. A test holds the longest to the limit, and
the voice refuses a longer text. At the ends, two things take silence
away: kokoro-onnx trims what is more than 60 dB under the loudest
sample, and `speak.py` then cuts the file to a twentieth of a second
before the first and after the last sample louder than 200 of 32,768,
as it did for eSpeak NG. On the twenty sentences the two together
take 0.2 seconds from the start of what the model gives and 0.4 to 0.7
from its end, and the loudest sample removed is 195 of 32,768 in
Nicola's voice and 25 in Sara's, which is 44 dB and more under full
strength. Whether the last sound of a text is *spoken* is another
question, and the recogniser above is what could be done about it.

**That the files are the same from run to run.** They were, wherever
it was tried. The twenty files of Nicola
on the listening page, made here, are byte for byte those in the
repository, which another session made on another machine in the
cloud. Sara's twenty were made twice in separate runs and are the
same. Four files of each voice were made with the tools fetched afresh
into an empty folder and are the same as the pack's. And when the pack was whole,
every fiftieth file of each voice, 59 of Nicola's and 59 of Sara's,
was made again and compared: all 118 are the pack's, byte for byte.
Sara's voice was then made a second time from end to end (see "Sara's
level"), and 2,954 of her 2,957 files came out as in the first run;
the three that differ are the three the new rule turned down.
Nicola's 59 were made once more with the script as it stood after that
rule was added, and are the pack's. After that the script was changed
only in what a run says and in comments; with the script as
it is committed, twelve files of Nicola's and fifteen of Sara's, the
three turned down among them, were made a last time, and all 27 are
the pack's, byte for byte.
The model draws nothing by lot; where the two Piper voices of the page
say "made again, its files are not the same", these do not. **What was
not tried:** another kind of processor, another version of onnxruntime
or of ffmpeg (the list of each voice records both, `made_with`), a
machine with a graphics card. The sums of a neural model can differ in
the last place from one processor to another, so a session on the
owner's computer may well get other bytes. The list records what the
voice was given (`given`), so a pack can always be told from one made
of other sounds; it cannot be told from one made by another machine
from the same sounds, and need not be.

## The app

- **`Reader`** in `extras/ReadAloud.kt` names the voices the app
  knows, each with the folder of its sound and the name the interface
  gives it: Nicola (`kokoro-it`) and Sara (`kokoro-it-sara`). The
  names shown are in `strings.xml`.
- **What the phone has** is found as before, on the worker's thread
  and never on the one that draws: for each voice, the list in its
  folder. A voice whose list is not there is not on the phone; a list
  that cannot be read, or that names no text, leaves that voice out
  and the other reads.
- **Which voice reads**: the one the learner chose, if the phone has
  it; otherwise the first it has. So a pack with one voice reads in
  that voice whatever was chosen, and the learner's choice is left as
  it is for a pack that has it.
- **Where the choice is offered**: under "Reading aloud" in Profile,
  only where the phone has the sound in more than one voice. With one
  voice the profile says what the button is and offers nothing to
  choose. Without the pack, and in a build without the extra, the
  profile has no line about the reading at all, as before.
- **A reading under way when the voice is changed stops.** It is not
  finished in the old voice and not begun again in the new one: the
  learner hears the new voice at the next "Listen". A reading that was
  waiting for the sound of an answer to end is dropped in the same
  way. On the screens as they are this can hardly be met, since
  opening Profile leaves the text that was being read and that stops
  the reading already; it is held below the screen all the same.
- **What is kept**: the name of the voice's folder, in the preferences
  file `readAloud` under `voice`. Something kept there that is no
  voice of the app counts as no choice, and Nicola reads.
- **Decision 18 is untouched**: the reading follows the media volume
  alone, whatever the ringer is set to, and its test is as it was.
- **What Sources says** is one text, whatever the pack holds: it names
  Kokoro and both voices, Nicola and Sara, also where the phone has
  the sound of one of them alone. It is shown, as before, only where
  the phone has the sound.
- **The choice is the app's first set of radio buttons.** Each row is
  one thing to a screen reader, with its name, the role of a radio
  button and whether it is the one chosen; it is at least 48 dp high
  and as wide as the screen, and takes its colours from the theme. It is
  pictured in the light, in the dark and at 320 dp with the text at
  one and a half times its size (`39-aloud-voices`,
  `a11y-dark-aloud-voices`, `a11y-large-narrow-aloud-voices`), and the
  accessibility check that every pictured screen passes found nothing;
  that check does not measure how high a row is drawn, so a test holds
  each row to 48 dp. I looked at the three pictures of the last run:
  in each the two names are whole, the voice chosen is marked and the
  other is not, and at 320 dp nothing is cut off or runs over.
- **The guard of the build** (`app/build.gradle.kts`): with
  `-PreadAloudPack` the build refuses to start unless the pack has at
  least one voice's list, each list names its sounds and every file it
  names is there; and it refuses a pack's folder that holds anything
  but the voices and the licence, or a voice's folder that holds
  anything but its list and the sounds the list names, since all that
  lies there goes into the app. This was tried by hand, and no test
  holds it: a list without names, a file missing, a stray file beside
  the voices, a folder without a list and a sound that its list does
  not name each stopped the build with its own message, and the pack
  as it lies did not.
  Which voices there must be is not the build's to say: a test holds
  that the pack in the repository has exactly the voices the app
  offers, each with the same texts, and that the list of each says
  whose it is.

## The licences, as their owners publish them

Read on 2026-12-12 at the places named, and not looked into further.
Nobody qualified has read any of it.

- **Kokoro 1.0** (`hexgrad/Kokoro-82M` on Hugging Face): the model
  card gives the licence as Apache 2.0 and calls the weights
  "Apache-licensed". Of what it learned from, the card says it was
  trained "exclusively on permissive/non-copyrighted audio data and
  IPA phoneme labels": audio in the public domain, audio under Apache,
  MIT and the like, and synthetic audio made by the speech models of
  large providers. It credits two sets under Creative Commons
  Attribution: Koniwa (Japanese, under an hour, CC BY 3.0) and SIWIS
  (French, under eleven hours, CC BY 4.0). Neither is Italian.
- **The two voices** (`VOICES.md` of the same repository): `if_sara`
  and `im_nicola` are listed under Italian, each with a target quality
  of B, an overall grade of C and a training duration of "MM minutes",
  which the file explains as ten to a hundred minutes; the Italian
  data in all is "H hours", one to ten. The recordings are not named,
  for these voices or any other, and no licence is given for them
  beyond the model's.
- **What the pack was made with** is not Kokoro's own file but a
  conversion of it to the ONNX format that the author of kokoro-onnx
  publishes (`kokoro-v1.0.onnx` and `voices-v1.0.bin`, release
  `model-files-v1.0`; `pipeline/fetch_voices.sh` checks the sha256 of
  both). The converted model cannot be held against Kokoro's own by a
  checksum. The two voices can, and were: each of `voices/if_sara.pt`
  and `voices/im_nicola.pt`, as Kokoro's makers publish them (revision
  `f3ff357`), was loaded with PyTorch and laid beside the voice of the
  same name in the file used, and the numbers are the same one for
  one. The checksums of the two files begin as `VOICES.md` says they
  do.
- **kokoro-onnx 0.6.1**: MIT, by its own licence file. **onnxruntime
  1.32.0**: MIT.
- **Something that is not in the sound and should be said.**
  kokoro-onnx installs a phonemiser and a copy of eSpeak NG's library
  with it (both GPL) and loads the library when it starts, because its
  ordinary use is to be given text. Here it is given the sounds
  themselves and asks the library nothing: nothing of eSpeak NG is in
  the files. That rests on reading kokoro-onnx's code and on the fact
  that the sounds given are what the model was fed; it was not shown
  by running it without the library.
- **The recogniser** (`facebook/wav2vec2-lv-60-espeak-cv-ft`): Apache
  2.0. It is a tool for measuring, is not in the repository or the
  app, and nothing it made is in the pack.

## Checks that were changed, and why

No assertion was loosened so that this work would pass. Four were
changed because what they held is no longer so, and each is named
here:

- **"The voice of the course is one whose long vowels are longer"**
  (`PageTest` in `pipeline/tests/test_phonemes.py`) held that the
  course's voice makes the long vowel longer in every pair measured.
  The owner chose, by ear and knowing it, a voice that does not
  (decision 19). The test now holds, for each voice of the course,
  that it was measured on every pair and is not clipped, that the page
  marks it as the course's, and that what the app says of it, "hardly
  longer", is so: within a tenth. The old assertion would fail for
  both voices and no setting of this model would make it pass.
- **The size of the pack** was held under 40 MB. It is now held under
  40 MB for each voice. The pack is twice as large because the owner
  asked for two voices.
- **How much of eSpeak NG's speech is recorded sound** was counted
  over the files of the course, "in all but two of the 2,957 files".
  eSpeak NG no longer speaks the course, so the sentence in
  `LICENSE.md` and on the listening page is now about the twenty
  sentences of the page, and the test counts over those: two thirds of
  the consonants, in each of the twenty.
- **The speed in the list** was `rate`, eSpeak NG's words a minute. It
  is now `pace`, the model's own measure, and the test holds it to
  what `VOICES` says for the voice.

New assertions. Each was seen to fail against the fault it is for: the
fault was put into the code, in a copy of the tree for the pipeline and
in the tree itself for the app, the test was run and seen to fail, and
the code was put back.

In `pipeline/tests/test_phonemes.py`:

- *A voice of the course is given only what its model takes*
  (`CourseTest`): the letters and marks the course gives each voice
  are exactly `KOKORO_SOUNDS`, and no text is longer than
  `KOKORO_LIMIT`. Tried: a letter taken from the list and one added to
  it; the limit set to 200; Sara given another pace and another *r*
  than Nicola's, and given Nicola's model.
- *The list of a voice says what was made, and what is no longer the
  course goes* (`CourseTest`): the whole course is run through
  `speak.py course` with a voice that says one thing and files that
  are empty, and the list it writes is held key by key; a file left by
  an earlier run is removed and a file that is no sound of the course
  is not. Tried: the removal taken out, and made to remove everything;
  a sample at the limit not counted; the loudest sample taken without
  its sign; a key added; the stamp of what was given made of other
  texts; the seconds and the line of progress wrong.
- *The pack was made from these lengths with the voices of the course*
  (`PackTest`), for each voice: the list names its voice, tool, model,
  pace and level as `VOICES` has them, carries the stamp of what the
  voice is given today, has exactly the keys `speak.py` writes and
  names the onnxruntime and ffmpeg it was made with; no sample is at
  the limit and the loudest is neither there nor under a quarter of
  it. Tried, in a copy that holds the two lists: a sample at
  the limit; a loudest sample above 0.99 and one far too low; another
  level, pace, model, voice, version of the tool, format and rule for
  the unknown; a stamp of other lengths, of other sounds and of other
  texts given; `made_with` without onnxruntime; a key added and one
  taken away; the ceiling lowered in the script; Sara given another
  *r*. Each of the 18 failed the test, by the assertion that is for
  it. Three more faults in a list were tried in the same copy, one
  file fewer counted, one text fewer left out and a name missing, and
  each failed the test below, which is the one that holds a list's
  names and counts.
- *The pack has a file for every text that has sounds, in each voice,
  and no other* (`PackTest`): the pack's folder holds the voices of
  `COURSE_VOICES`, the licence and nothing else. Tried in the tree
  itself: a sound in Sara's folder that her list does not name, and a
  folder of another voice beside the two.
- *The voices of the course were measured and are not cut off*
  (`PageTest`): see the first of the changed checks above. Tried: a
  ratio of 1.14, three samples cut off, a level on Nicola, the
  sentence in `strings.xml` reworded, the note of the level taken from
  the page, one voice in `COURSE_VOICES`.
- *A voice asked for by name is made or refused* (`PageTest`):
  `speak.py page OUT --voice NAME` refuses where there is no page whose
  other voices could be kept, and where the voice named cannot be run,
  and writes nothing. Tried: either refusal taken out.
- *What is said of the recordings in the voice is so* (`CourseTest`):
  the sentence about eSpeak NG's recordings in `LICENSE.md` and in
  `VOICES` is held to the count over the twenty. Tried: either
  sentence reworded.
- `HeardTest`, three tests of `heard.py`: near sounds count as one and
  length and stress are left out; a sound counts where its like was
  heard in its place; and `studies/voices/heard.json` is of this
  course, these voices and this recogniser. Tried: *v* no longer
  counted as *w*, a near sound taken from the list and one folded to
  the wrong letter, every sound counted as heard, the mark of length
  kept, the guard against an empty set taken out.

In the app's tests:

- `ReadAloudTest`, six new tests: *the voices of the pack are the ones
  the app offers*; *a voice whose list is missing or broken is not in
  the pack*; *the voice the learner chose reads and the choice is
  kept*; *what is kept and is no voice of the app counts as no
  choice*; *a pack with one voice is read in that voice whatever was
  chosen*; *without a pack nothing is read and nothing is offered*.
  The older tests now ask for a voice by name, and *the pack inside
  the app is found where the build puts it* opens a file of each voice
  through the app's own assets and holds it byte for byte to that
  voice's file, and the two voices' files to be different ones.
- `AppWalkthroughTest`, two new tests and a new part of an old one:
  *the learner chooses who reads the Latin* (the picture
  `39-aloud-voices`), *the choice of the voice in the dark*, and the
  choice at 320 dp with large text.

  Tried against these, thirteen faults in `ReadAloud.kt` and
  `ReadAloudViews.kt`, one at a time:
  1. a reading not stopped when the voice is changed;
  2. the choice not kept;
  3. the voice chosen used though the phone does not have it;
  4. what was kept not read when the app starts;
  5. the file opened in Nicola's folder whatever voice was asked for;
  6. the player asking the pack for Nicola whatever it was told;
  7. a voice with an empty list kept as a voice;
  8. the voice chosen, and not the voice that reads, passed on;
  9. the choice kept again, and the reading stopped, when the voice
     already chosen is tapped;
  10. the choice drawn where the phone has one voice;
  11. a row that chooses nothing;
  12. the row of the voice chosen, and not of the voice that reads,
      marked;
  13. a row 30 dp high.

  Twelve were caught, each by a test that names what went wrong. The
fifth can only be caught where the pack is, and was tried with
`-PreadAloudPack`: *the pack inside the app is found where the build
puts it* failed on a file of Sara's that had Nicola's length. The twelfth changes nothing that can be seen: the two
  are the same whenever the choice is drawn, because it is drawn only
  when the phone has both voices; they would differ with a third. The
  thirteenth was not caught at first, and showed that the check of the
  pictures does not hold a row's height (it measures what answers a
  touch, which Compose makes 48 dp whatever is drawn): the walk-through
  test of the choice and the part at 320 dp with large text now hold
  each row to 48 dp, and the fault fails both (a row of 30 dp in the
  first, of 35 dp in the second, where 48 are asked for).

## How it was checked

Everything here was run in the cloud, on Linux, on the tree as it is
committed, after the pack was whole. Nothing was run on a phone or an
emulator, and nothing was heard.

- **The pipeline's tests**: `python3 -m unittest discover -s
  pipeline/tests`, 173 tests, all pass; 24 skip, the ones that need
  the Latin sources, which are not in the repository. The tests of
  the pack and of the page's measures are among those that ran.
- **The app's tests**: `./gradlew :app:testDebugUnitTest`, 113 tests,
  none failed, and the list of accessibility faults is empty; the same
  with `-Pfeatures=none`, 113 and none failed, the list empty; and
  with `-PreadAloudPack` the 19 tests of `ReadAloudTest`, none failed,
  which is where the test of the real pack does its work. The tests
  ran with `-x copyRobolectricSdk`: the machine could not fetch
  Robolectric's Android from Maven Central (it answered 429), and the
  same file was fetched from Google's mirror and put where the task
  would have put it. On another machine the plain command is the one
  to run.
- **The builds**, all successful: `:app:compileDebugKotlin
  -Pfeatures=none`; `:app:assembleDebug`, `:app:assembleRelease
  -PdebugSigned` and `:app:bundleRelease`, each with `-PreadAloudPack`
  and without.
- **Permissions.** `aapt2 dump permissions` on the four APKs names one
  permission in each, `org.latinteacher.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`,
  which the app had before and which is no permission asked of the
  phone; `ManifestTest` holds the same in the suite. The build asks
  for nothing new.
- **What is in each build.** Each APK made with the pack holds 2,957
  files in `assets/readaloud/kokoro-it/` and 2,957 in
  `assets/readaloud/kokoro-it-sara/`, all 5,914 stored and not
  compressed, the two lists and `COPYING`, and nothing of eSpeak NG's.
  The bundle with the pack holds the same 5,917 files. The default
  APKs and the default bundle hold no file of `readaloud`. The shrunk
  build with the pack still holds the player's code: the pack's
  folder, the name of a list, the file ending and both voices' folders
  are in its dex.
- **The guard of the build** was tried by hand with `./gradlew help
  -PreadAloudPack` against a pack half made, a stray file beside the
  voices, a voice's folder without a list, a list without names and a
  stray sound inside a voice's folder: each was refused with a message
  that says what is wrong. The whole pack passes.
- **The pictures** `39-aloud-voices`, `a11y-dark-aloud-voices` and
  `a11y-large-narrow-aloud-voices` of the last run were looked at: both
  names are whole, the voice that reads is marked, nothing is cut off.
- **The course database is not changed** by this work: `content.db` is
  byte for byte what `main` has, and `pipeline/lengths.py` and what
  `pipeline/phonemes.py` computes are untouched (a comment in
  `phonemes.py` changed before the pack was made, and both lists carry
  the stamp of the file as it is).
- **The Gradle file changed** (the version and the guard), and the
  shrunk build was built and weighed but installed nowhere: see "What
  was not checked".

## What the review found

The `code-reviewer` agent read the work before anything was committed,
in four rounds. Each time it reviewed only and changed no file.

**The first round** read the code, while the pack was still being made,
and said: mend first. It found no fault in the player, the choice or
its drawing, and nothing weakened beyond the four checks named above.
What mattered:

- A pointer in `LICENSE.md` led to the older report for what this one
  says. Mended.
- The guard of the build let a pack through that held a stray file or
  a list without names. It now refuses both.
- It asked for proof that the pack is what the script as committed
  makes, since the script was still being changed while the pack was
  made. That is the comparison of files made again, under "That the
  files are the same from run to run", and two new assertions on the
  list: that it has exactly the keys the script writes, and that it
  names what it was made with.

Its smaller points, all taken: what the script made the list with is
asked before the hours of work and not after; the line of progress
says what was cut off so far; the recogniser's names that are no
sound are dropped and more near sounds are counted as one; a message
in place of a traceback where the page has nothing to keep.

**The second round** read the code again and the documents for the
first time. What mattered:

- `docs/store/release.md` still gave the version as 1.0-rc15 in one
  place. Mended.
- This report said that thirteen faults had been tried against the
  app's tests and twelve caught, named nine of them, and counted one
  that had not yet been seen to fail. All thirteen are named now, and
  what is said of each is what was seen.

Its smaller points, all taken: the check of the pictures does not hold
a row's height, which my own trial had just shown, so two tests now
do; the guard looked one level deep, and now looks inside each voice's
folder; a word inside a quotation that the decision does not have;
"mean power" where the figures are root mean square levels; the note
at the head of the R9 report did not say that nobody has heard the
work; and `speak.py page --voice NAME` dropped a voice it could not
run from the page without a word, where it now refuses.

**Between the second and the third round the finished pack failed a
test**: three samples of Sara's were cut off (see "Sara's level"). The
assertion was left as it was, a rule was added to the script, and her
voice was made again.

**The third round** read that rule and what had been mended. It found
the rule right: it tried it against the old way of storing a sample
on 600 random texts and found them the same wherever the rule does
not act. What mattered was in three sentences of mine: this report
and a comment said the rule is "for every voice", and it is for
Kokoro's two; and the report and the handoff said "louder than a file
holds" of texts that the rule turns down at 0.99 of that, one of which
would have fitted. Both are reworded, here, in the handoff and in what
the script itself says. Its smaller points, all taken: the list of
each voice is now held to no sample above 0.99, which is tighter than
"under the limit"; the handoff dates its count of the texts turned
down; a comment on `level` is whole again; this report says that no
test holds the voice's naming of a text it turned down; and the two
tests that hold the row's height are named.

**The fourth round** read the finished tree: the pack whole, the
figures in this report and the section "How it was checked". It found
nothing that matters and said the work can be committed to its branch.
It did not run Gradle; it ran the pipeline's tests, counted the tests
of the app, weighed the six packages and the pack again, and held the
figures of the tables to the files they come from. Its smaller points,
all taken, were in this report: a count of the ways the files were
compared that did not match the ways named; three faults in a list
that were set under a test that cannot fail by them; a trial of Sara's
model said the wrong way round; the list of what changes if Sara goes,
which was short; twelve files called twelve texts; what `aapt2` prints
called one line; and that the sentence in Profile says "an Italian
voice" above a choice of two, which is now among what the owner is
shown. It also named what blocks the merge and not the commit, and
this report says both under "What was not checked": the shrunk build
was installed nowhere though a Gradle file changed, and the first
radio buttons of the app were seen in pictures from the tests alone.

## After the owner's answers

On 2026-12-13 the owner answered the seven points at the top. Five
answers leave the branch as it was. Two changed it, and this is what
was done for them, the same day, by the same session in the cloud: it
still cannot hear and can reach no phone.

**The pack is offered under the terms of the course (decision 20).**
What the proposal listed is done, and beyond it only what follows from
it, each named here:

- `LICENSE.md`: the row of the table and "The reading aloud" say that
  the pack is under CC BY-NC-SA 4.0 by the owner's decision of
  2026-12-13, and why it was under the GPL before. It also says what I
  had not listed: that the pack eSpeak NG made, which 1.0-rc14 and
  1.0-rc15 carried and the history of the repository holds, stays under
  the GPL as it was offered. A licence once given is not taken back,
  as I read it.
- The text of the GPL moved from the pack to `studies/voices/COPYING`,
  beside the two voices of the listening page that eSpeak NG made,
  which stay under the GPL (decision 17). A build with the pack no
  longer carries it.
- The Sources screen (`sources_read_aloud_text`) says "The sound files
  are offered under the licence of the course, CC BY-NC-SA 4.0." where
  it spoke of the GPL and of a copy among the app's files.
- `pipeline/modules.json` (the entry of Kokoro, and that of eSpeak NG,
  which now says where the GPL's text lies), the README's paragraph on
  the licence, `docs/store/release.md`, the handoff, the note at the
  head of the R9 report, and the plan: section 9, the text on R9, and
  decision 20.
- The guard of the build now refuses a licence text in the pack as it
  refuses any other stray file, since everything in that folder goes
  into the app.
- The three tests that held the GPL's text beside the sound hold the
  new state. In the pipeline: the pack's folder holds the voices and
  nothing else; `LICENSE.md` offers the pack under the terms of the
  course and no longer under the GPL; the GPL's text, byte for byte as
  eSpeak NG's source carries it, lies in `studies/voices/` and
  `LICENSE.md` says so. In the app, with `-PreadAloudPack`: the pack
  among the app's assets is its voices and nothing else. Tried against
  the pipeline's tests, one at a time: the GPL's text put back into
  the pack (two tests fail, and the build with the flag refuses); the
  text taken from beside the page; `LICENSE.md` offering the pack
  under the GPL again; `LICENSE.md` not saying where the text lies.
  Each failed. The app's test can fail only where the
  guard lets a licence text through, so the two were tried together:
  the text put back into the pack and the guard set to allow it, in a
  build with `-PreadAloudPack`. The test failed, naming `COPYING`
  beside the two voices. That trial also showed that the assertion as
  I had first written it was wrong: Robolectric lists the files of the
  pack by their paths, where a phone lists its folders, and it would
  have failed on the pack as it is. It holds the first part of each
  path now.

What the answer does not settle is what the proposal said it would not:
whether the sources of the vowel lengths may be joined, which is open
for the course as for the sound. Nobody qualified has read the licences
or this reading of them.

**A voice can be heard where it is chosen (decision 21).** In Profile,
at the right of each voice's name, is the sign of the listening button.
Pressed, it reads one sentence of the course in the voice of its row
and chooses nothing: the choice stays where it was, and nothing is
kept. What had to be decided, and how:

- *Which sentence.* *brevis a natura vita nobis data est* (Cicero,
  Philippicae 14.32), a sentence of unit 25 and the third of the twenty
  of the listening page, so the owner has heard it in Nicola's voice. It
  is 3.9 seconds in his voice and 3.7 in Sara's. The card put to the
  owner offered a button that reads one real sentence of the course;
  the owner chose it and named no sentence: this one is my choice. It is named once in the code, by its number in the course,
  and is not printed on the screen.
- *What the button is called.* A screen reader says "Hear a sentence in
  Nicola's voice" and "Hear a sentence in Sara's voice"; the row beside
  it is still one thing, with its name, its role and whether it is
  chosen. Both names are in `strings.xml`.
- *A sample under way.* It stops when Profile is left, as a sentence's
  reading stops when the learner goes on; it stops when another voice
  is chosen, as any reading does, also when the voice chosen is the
  one whose sample is being read; pressed again, it begins again; and
  it waits for the sound of an answer to end like any reading.
  Decision 18 holds for it: it follows the media volume alone.
- *A voice that does not have that sentence.* Its row has no button and
  is still offered. With one voice in the pack there is no choice and
  so no button; without the pack, and in a build without the extra,
  nothing is drawn, as before.
- *Its size.* The sign is drawn 40 dp wide and answers a touch over 48
  dp, like the app's other listening buttons. The check of the pictures
  holds the 48 and found no fault. At 320 dp with large text each name
  takes two lines and the button keeps its place at the right
  (`a11y-large-narrow-aloud-voices`).

The tests: one new test in `ReadAloudTest`, *a voice is heard before it
is chosen and the choice stays*; in *the voices of the pack are the
ones the app offers*, that each voice of the pack has the sample; in
`AppWalkthroughTest`, new parts of *the learner chooses who reads the
Latin* (each button named for its voice, pressed, the sample asked for
in that voice, the choice and what is kept unchanged; Profile left and
the reading stopped; a voice without the sample; one voice; no pack;
no extra) and of the test at 320 dp with large text. The sentence is
held to be a sentence of the course with that citation.

Tried against these, twelve faults in `ReadAloud.kt` and
`ReadAloudViews.kt`, one at a time:

1. the sample read in the voice chosen, and not in the voice of its row;
2. hearing a voice chooses it;
3. a voice without the sample asked to read it;
4. every voice of the pack said to have the sample;
5. the sample not stopped when Profile is left;
6. the sample begun over the sound of an answer;
7. the sample not remembered as what is being read, so that leaving
   it stops nothing;
8. the button named as any listening button is;
9. the button chooses and does not read;
10. the name not given the room that keeps the button at the right;
11. the sample named as a text the pack does not have;
12. the names of the two buttons exchanged.

Ten were caught at once, each by a test that names what went wrong. The
tenth and the twelfth were not. At 320 dp the name fills its row
whatever room it is given, so the button stood at the right all the
same, and the usual width was not held; and the test asked the code for
a button's name and then held the button to it. The walk-through now
holds that the two buttons stand in one column at the right edge at the
usual width, and holds each button to the string of its voice by the
string's own name. Both faults fail it now.

One assertion of mine was taken out again before any of this: that the
button is drawn 48 dp high and wide. It is drawn 40 dp, as the app's
other listening buttons are, and answers a touch over 48, which is what
the check of the pictures holds. No other check was changed but the
three on the licence, which hold the opposite of what they held because
the decision is the opposite.

**How it was checked.** As before, in the cloud, on the tree as it is
committed. The pipeline's tests: 173, all pass, 24 skip without the
Latin sources. The app's tests: 114, none failed and no accessibility
fault, with the extras and with `-Pfeatures=none`; with
`-PreadAloudPack` the 20 tests of `ReadAloudTest`, none failed. They
ran with `-x copyRobolectricSdk`, for the reason given above. All
seven builds succeed, each built afresh: `:app:compileDebugKotlin
-Pfeatures=none`, and `:app:assembleDebug`, `:app:assembleRelease
-PdebugSigned` and `:app:bundleRelease` with `-PreadAloudPack` and
without. `aapt2 dump permissions` names the same one permission in
each of the four APKs as before. Each package made with the pack holds
5,914 sounds, all stored and not compressed in the APKs, the two lists
and nothing else under `readaloud`: no `COPYING`. The default packages
hold nothing of `readaloud`. The shrunk build with the pack holds the
player's names in its dex, the name of the sample among them. The
pictures `39-aloud-voices`, `a11y-dark-aloud-voices` and
`a11y-large-narrow-aloud-voices` were looked at: a play sign stands at
the right of each name, in one column, the names are whole, and at
320 dp with large text each name takes two lines beside its button.
The sound files and the two lists are untouched, and so is the course
database. A Gradle file changed again (the guard), and the shrunk
build was again installed nowhere.

**What the review found.** The `code-reviewer` agent
read this change before it was committed, in three rounds, and changed
no file. The first found no fault in the code, the guard, the strings
or the tests, and three things in the documents to mend first. The
handoff still asked the owner, in one place, to answer what was
answered. No document said that the two commits already on the branch
hold, between them, Kokoro's pack beside the text of the GPL and a `LICENSE.md` that
offers it under the GPL: `LICENSE.md`, the handoff and "What was not
checked" say it now. Whether my own sentence, that a licence once
given is not taken back, applies to those commits as to eSpeak NG's
pack is not claimed either way. And this report put words
of the card in quotation marks as the owner's. Its smaller points, taken
but for the ragged line breaks it named: "nothing beyond it" where things beyond the proposal's list
were done; a reading of Kokoro's licence stated flat; the handoff's
steps on the device did not press the new button; the summary at the
head of `LICENSE.md` did not name the sound among what is
non-commercial; and that the sentence is the session's choice was not
said to the next session. The second round read the
mended documents and found two sentences to mend first: three places
said that both of those commits hold the sound files, where the first
holds the pack's two lists and the second the sound; and this
paragraph stated as fact what the others leave unclaimed. The third
round read those sentences against the history and found nothing that
matters; its smaller points, on the wording of the same sentences and
on what an ordinary merge does with the commit that holds the sound,
are taken.

## On the emulator, 2026-12-13

A session on the owner's computer checked the branch out, as "What the
next session does" asks, and did what it could of the list without a
phone: the owner's phone was not on the network. It cannot hear either.

- **The machine was proved on the branch**: 173 tests of the pipeline
  (24 skipped) and 114 of the app passed, the accessibility report was
  empty, and the build without the extras compiled.
- **Both builds with the pack ran**, for the first time anywhere: on
  the emulator (Android 16) the smoke test passed in the debug build
  (76,637,017 bytes, 70 seconds) and in the shrunk release (67,064,328
  bytes, 67 seconds). The crash log stayed empty throughout. What
  follows was done in the shrunk release, with the emulator's ringer
  set to vibrate, as the owner keeps the phone.
- **The choice is there and looks as meant** (one picture was looked
  at): under "Reading aloud" stands "Who reads:", with Nicola chosen,
  Sara under him, and the sign of the listening button at the right of
  each name.
- **Each button in Profile plays its own voice's file, and chooses
  nothing.** The phone's record of players (`dumpsys audio`) cannot
  name a file, but it times a reading, and the two voices' files of one
  text differ in length. The sentence the buttons read is 3.93 seconds
  in Nicola's file and 3.71 in Sara's. Nicola's button played for 4.08
  to 4.12 seconds, four times; Sara's for 3.83 to 3.89, three times
  (and 4.80 the first time, the first sound after the app had started).
  Nicola stayed chosen. A sample cut by leaving Profile was released
  less than a tenth of a second after it began.
- **"Listen" reads in the voice chosen.** *Vbi sum?* on a grammar card
  is 1.28 seconds in Nicola's file and 1.46 in Sara's. With Nicola
  chosen it played for 1.46 and 1.48 seconds; with Sara chosen, for
  1.60 and 1.62: each time the file's length and between a seventh and
  a fifth of a second more.
- **The choice is kept**: with Sara chosen the app was stopped and
  started, and Sara was still chosen. Nicola was then chosen again.
- **On vibrate**: every reading above was with the ringer on vibrate.
- **A build without the pack** (`:app:assembleDebug`) was installed
  over it: the smoke test passed, Profile says nothing of the reading,
  and the grammar card that had a button has none. Its package holds
  no file of the pack; the shrunk release's holds the two voices'
  folders, 2,958 files each, and nothing else, so no `COPYING`.

This strikes out, of the list below, only what it names: that the app
has run on **an emulator** in the builds with the pack and without,
and that the shrunk release runs. Everything about a phone and about
hearing stands. Not done here: the debug build with the pack beyond
its smoke test; "Listen" in a lesson, in a passage, in a poem and in
the dictionary (the grammar card stood for them); the Sources screen,
which was not opened; TalkBack.

## On the owner's phone, 2026-12-13

Later the same day the owner unlocked the phone of device test 3 (a
Samsung with Android 17, kept on vibrate) and the same session put the
shrunk release of 1.0-rc16 with the pack on it, over 1.0-rc14, and
drove it by `adb`. The ringer stayed on vibrate and the screen timeout
at its 30 seconds throughout: neither was changed, and the screen was
kept awake by a wake key every few seconds. The session cannot hear,
and the owner has not yet said what the voices sound like.

- **The shrunk release with the pack runs on the phone**: the smoke
  test passed in 73 seconds (67,064,328 bytes), and the crash log
  stayed empty to the end.
- **"Listen" on vibrate, on the phone.** *Vbi sum?* on a grammar card
  started a player of the app each of the four times it was tapped,
  and each reading ran to its end. This is the change of 1.0-rc15,
  now seen where it matters.
- **Each button in Profile plays its own voice's file, and chooses
  nothing.** Nicola's button played for 4.19 and 4.17 seconds, Sara's
  for 3.95 and 3.95 (the files are 3.93 and 3.71 seconds). Nicola
  stayed chosen.
- **"Listen" reads in the voice chosen.** With Nicola chosen *Vbi
  sum?* played for 1.53 seconds, twice; with Sara chosen, for 1.71,
  twice (the files are 1.28 and 1.46 seconds). On the phone a reading
  lasts a quarter of a second longer than its file, each time.
- **The choice is kept**: with Sara chosen the app was stopped and
  started, and Sara was still chosen. Nicola was then chosen again,
  as the phone had him.
- **Sources** says under "The reading aloud" that the sound is
  Kokoro's and that "The sound files are offered under the licence of
  the course, CC BY-NC-SA 4.0".

Not done on the phone: the debug build; a build without the pack; a
sample cut by leaving Profile; "Listen" in a lesson, in a passage, in
a poem and in the dictionary; TalkBack; the phone set to silent. No
answer was given, so nothing was written to the owner's progress. At
the end a call came in to the phone; nothing was sent to the phone
after that, and whether a reading gives way to a call was not tried.

## The merge, 2026-12-13

After the run on the phone the session asked the owner to hear Nicola
and Sara there, by the two buttons in Profile, and then to say whether
the branch is merged. The owner answered "Yes, merge it". What the
voices sound like the owner did not say, so this report still holds no
word of anyone's on the sound, and the three answers given without
hearing (Sara's level, Sara herself, the short texts) were not gone
over again.

Asked how, with the point about the branch's history from "What was
not checked" put before them, the owner chose that `main` gets the
finished state as one commit (decision 22 of the plan). So it was
done: `main` holds the branch's files as they are at its last commit,
file for file, in one commit, "The Latin is read in two voices of
Kokoro's, Nicola and Sara, and the learner chooses (1.0-rc16)". The
sound was not made again; the files are the branch's. The branch's
five commits, of which the first two hold the pack beside the text of
the GPL and a `LICENSE.md` that offered it under the GPL, are not in
the history of `main`. They are still on the branch
`claude/confident-cori-3zauul` on GitHub: nothing was deleted, and
deleting the branch before the repository is made public is the
owner's step. What those two commits mean while the branch exists is
as unread by anyone qualified as before.

Later the same day the owner said "Delete the old branch on GitHub",
and it was done. Before it, the branch was compared once more with
the commit that brought the work onto `main`: outside the documents
the two do not differ in a single file, and no pull request was open
on the branch. So the five commits are on no branch on GitHub now. A
copy of the branch is still in the checkout on the owner's computer.
Whether GitHub still gives out a deleted commit to someone who has
its number was not looked into.

## What the owner heard, 2026-12-13

After the merge the session asked once more what Nicola and Sara sound
like, and the owner answered:

> Both voices sound good, much better than before

That is the first word of anyone's on the sound of this pack, and the
whole of it. "Before" the session reads as eSpeak NG's voice of
1.0-rc14, which the owner had called "very robotic" the day before; the
owner did not say so. The owner did not say where in the app they
listened either: the phone had been left on the Profile, at the two
buttons, so the sentence those buttons read is the likeliest, and a
lesson, a grammar card, a passage, a poem or the dictionary may or may
not have been heard.

The session takes from it that both voices stay, Sara as well as
Nicola, which is one of the three answers that had been given without
hearing. The other two the owner did not speak of singly, and they
stand as answered and no more than that: Sara stored at 0.57 of what
her model gives (whether the two are equally loud), and the short
texts kept with their sound. Nor did the owner say whether the
sentence the button reads will do. Nothing in the app or the pack was
changed for this section.

## The sound in the app itself, 2026-12-13 (1.0-rc17)

Asked whether a session should now build the on-demand module that
the plan foresaw for Google Play, the owner answered: "let's integrate
the sound pack directly into the core app. It's only ~50 MB and has
the same licence" (decision 23 of the plan). So version 1.0-rc17
changes the build and nothing in the app's code: every build that has
the feature `readAloud` takes the pack into its assets, after the same
checks as before (each voice whole, nothing else in the folder), and
the switch `-PreadAloudPack` is gone. The build refuses it by name, so
that nobody takes `-PreadAloudPack=false` for a build without the
sound; such a build is one made with `-Pfeatures` without `readAloud`.

What was run on the owner's computer:

- `./gradlew :app:compileDebugKotlin -PreadAloudPack` is refused with
  a sentence that says why; `-Pfeatures=none` compiles.
- The app's tests: 114, no failure, and the accessibility report is
  empty. `ReadAloudTest` now reads the pack through the app's own
  assets in every such run. Run once more with `-Pfeatures=none`, its
  20 tests pass, among them the one that finds no pack in the app.
- The debug APK (76.6 MB), the shrunk release
  (67,064,332 bytes) and the bundle for the store (59,769,436) were built
  with no switch, and each holds 2,958 files in Nicola's folder and
  2,958 in Sara's, 53.4 MB of each APK and 53.1 MB of the bundle.
  Without the sound the three were 22.2, 12.7 and 5.4 MB.

What was seen on the emulator (Android 16), driven by `adb`; the
session cannot hear:

- The smoke test passed in the shrunk release (83 seconds; installed
  over 1.0-rc16, and the package asks for no permission but its own)
  and in the debug build (71 seconds). The crash log stayed empty
  throughout.
- In the shrunk release Profile shows "Who reads:" with Nicola chosen.
  The button beside Nicola played for 5.12 seconds, the first reading
  after the install, and the one beside Sara for 3.87; "Listen" on
  *Vbi sum?* on a grammar card played for 1.42 seconds.
- **One lesson of unit 1 was played to its end in the shrunk
  release**, as the review list asks of a change to the build: twelve
  exercises, of which the session missed one by its own slip (a tile
  had moved when the answer ran onto a second line) and met it again;
  then "Lesson complete", "+10 XP" and "Missed and repeated until
  right: 1". "Listen" on *Satis est.* inside the lesson played for 1.53
  seconds. This is the first time "Listen" was tapped in a lesson with
  these voices.
- A debug build made with `-Pfeatures=streakFreeze,sounds` holds no
  file of the pack; on the emulator its Profile says nothing of the
  reading, and the grammar card with *Vbi sum?* has no button.

What was seen on the owner's phone later the same day (the Samsung
with Android 17 of device test 3, kept on vibrate), after the owner
said it was ready; driven by `adb`, and nothing was heard by the
session:

- The shrunk release of 1.0-rc17 was installed over 1.0-rc16. **The
  first run of the smoke test failed four of its checks, and not by a
  fault of the app that was found**: partway through, a conversation
  of a messaging app was the window in front. Either the owner opened
  it, or a banner came down as the test tapped the "Dictionary" tab
  beneath it; which, is not known. The test taps nothing once the app
  is not in front, and typed nothing; the session sent nothing more,
  took no picture and asked the owner. Three of the four checks follow
  from it (the dictionary's count, its search field, the app not in
  front); the fourth, "Practise: the review is shown", failed before
  it and was not explained.
- **Run again at the owner's word, the smoke test passed in 73
  seconds**, the review in Practise among its checks; the package asks
  for no permission but its own, and the crash log is empty.
- In Profile "Who reads:" stands with Nicola chosen. The button beside
  Nicola played for 4.19 seconds and the one beside Sara for 3.93, as
  in 1.0-rc16 on this phone (4.19 and 3.95). "Listen" on *Vbi sum?* on
  a grammar card played for 1.53 seconds, twice, as it did then.
- The ringer stayed on vibrate and the screen timeout at 30 seconds:
  both were read before and after and not changed. No answer was
  given, so the owner's progress is as it was. The app was left on
  the Learn tab.

One thing met on the way, which is no fault of the app: a debug APK
built after a build with other contents keeps the size of the larger
one. The build without the sound was a file of 76.1 MB that holds
22.2 MB. So the debug build's size is given above in a round figure
only: its file was 76,637,021 bytes at one build and 76,646,145 at
another, and what it holds comes to 75.6 MB.

## What was not checked

- **1.0-rc17 ran on the owner's phone for a few minutes, in the
  shrunk release, and that is all** (above): no lesson was played
  there in this version, "Listen" was tapped on one grammar card and
  nowhere else, the debug build was not put on it, and why the first
  run of the smoke test failed at "Practise" is not known. Nothing of
  1.0-rc17 was heard by anyone the session knows of.
  The bundle with the sound has been uploaded nowhere: what Google
  Play makes of its size and what a phone then downloads are not
  known, nor how long the install takes on a slow phone. The run of
  the build on GitHub for this version, the first whose tests and
  builds carry the sound, was watched after the push and was green in
  eight minutes; that build no longer
  runs the one test of a build without the sound, which was run by
  hand here. A build with the feature `readAloud` alone was not made,
  and the build without the feature was looked at in two places, not
  walked through. The store's listing and its pictures said nothing of
  the reading aloud, which every upload now has. (On 2026-12-13 the
  owner said that they should, and the same day the description names
  it and the eight pictures were made again, of which three show the
  reading aloud: `docs/store/listing.md`.)
- **Until 2026-12-13 nobody had heard anything; since then the owner
  has heard both voices on the phone and found them good ("What the
  owner heard"), and no more than that sentence is known.** What
  follows is as it stood before, and of its particulars none is
  answered singly. Not Sara, on the page or in the app;
  not Nicola in the app (the owner heard his twenty sentences on the
  page and nothing else); not one of the 5,914 files of the
  pack; not the sentence the button in Profile reads, in Sara's voice
  or from the app in either. The owner's answers of 2026-12-13 were
  given without hearing. Whether Sara is as good as Nicola, whether the two are equally
  loud, whether a word alone or a text of three words sounds right in
  either, whether the slower pace suits a lesson: none of it is known.
- **Since 2026-12-13 the app has run on an emulator and on one
  phone** (the two sections above): the shrunk release with the pack
  on both, the debug build with the pack and the build without it on
  the emulator only. That the phone opens the file of the voice chosen
  is seen there by the length of what plays. As it stood before:
  **The app has not run on a device**, in any build, since this work:
  not the debug build, not the shrunk release, with the pack or
  without. The choice in Profile and the button beside each name have been
  drawn and tapped only on the JVM, where Robolectric's player plays
  nothing. That the phone opens
  the file of the voice chosen, from a folder inside a folder of the
  app's assets, is held by a test that reads the real pack through the
  app's own assets on the JVM, and by nothing on a phone.
- **"Listen" with the phone on vibrate** was seen on the owner's
  phone on 2026-12-13, on a grammar card and by the two buttons in
  Profile, and nowhere else in the app. The phone set to silent was
  not tried on a phone.
- **No Latinist has checked the vowel lengths or the pronunciation**,
  and the app has still not been used by a person as a learner.
- **These voices hardly mark vowel length** (decision 4 above). That
  is measured and is the owner's choice; what it does to a learner's
  ear for verse is not known.
- **Whether every sound is spoken in every file.** The recogniser
  heard a sample, and it is a machine. It was given 788 of the 2,957 files of
  each voice, all the short ones and a fifth of the others; 2,169 of
  each voice were given to nothing. It heard Sara's short texts less
  well than Nicola's, and what that means is not known.
- **The same files on another machine**: see "That the files are the
  same from run to run". Not tried on another kind of processor.
- **The shrunk release** ran on the emulator and on the phone on
  2026-12-13, as far as the two sections above say and no further.
  As it stood before: it was built and not run. R8 showed that
  shrinking can break what the tests pass; the choice adds an enum and
  a preferences file, and the button beside each name a text's name,
  which the shrinker has no reason to touch, and that is a reason and
  not a check.
- **TalkBack** was not heard on the choice or on the button beside
  each name. What a screen reader is
  told of each row is read from the screen's own description in the
  tests.
- **The build on GitHub** does not run for a branch other than `main`,
  so it has not built this work.
- **The licences** were read from what their owners publish and by
  nobody qualified. The recordings behind the two Italian voices are
  not named by anyone.
- **What the history of the branch means for the pack's terms.** Of
  the branch's first two commits, both of 2026-12-12, the first holds the pack's two lists
  and the second these same 5,914 files, both beside the text of the
  GPL, with a `LICENSE.md` that offers the pack under the GPL until
  the owner has decided again. History is not rewritten here, the
  branch is pushed, and the repository is to be made public one day.
  (On 2026-12-13 the owner chose that these commits do not reach
  `main`: "The merge", above. The rest of this point now bears on
  the branch alone, which was deleted on GitHub the same day.)
  Whether the commit with the sound also reaches `main` is the owner's
  to choose at the merge: the sound is in a commit of its own for that
  reason, though an ordinary merge of the branch takes it there. Whether those
  commits offer the files to anyone under the GPL, which allows
  commercial use, beside the terms the owner chose the day after,
  nobody qualified has read; `LICENSE.md` says that they are there and
  claims nothing. It is to be put to the owner before the repository
  is public.
- **Two older things the review named, which are the owner's to say.**
  `LICENSE.md` gives "none known" as the terms that bear on the twenty
  sentences in Kokoro's voices on the listening page and does not say
  under which terms the owner offers them; the sample is one of them.
  And the Sources screen names the licence of the sound and of the
  course without the address of the licence's text. Neither was
  changed.
- **The on-demand module for Google Play** is not built, as before.
  (Since 1.0-rc17 it is not to be built: the sound is in the app
  itself, decision 23.)

## What the next session does

On a machine with a device, in this order. Nothing here is merged
until the owner says so. (The owner said so on 2026-12-13: steps 1 to
5 are done as far as the two sections on the emulator and the phone
say, and of steps 6 and 7 only the merge is answered. Since 1.0-rc17
the commands below are to be read without `-PreadAloudPack`, which
the build refuses: every build has the sound, and a build without it
is one made with `-Pfeatures=streakFreeze,sounds`.)

1. Check out the branch `claude/confident-cori-3zauul` and prove the
   machine: `python3 -m unittest discover -s pipeline/tests`
   (173 tests, of which 24 skip without the Latin sources) and `./gradlew :app:testDebugUnitTest`
   (114 tests, about six minutes).
2. Build the app that speaks and run the smoke test on a phone and on
   the emulator: `./gradlew :app:assembleDebug -PreadAloudPack`,
   install it, `bash .claude/skills/verify/device.sh smoke`. Then the
   shrunk build: `./gradlew :app:assembleRelease -PdebugSigned
   -PreadAloudPack`, `bash .claude/skills/verify/device.sh smoke
   release`.
3. The choice, in both builds: open Profile, find "Reading aloud" and
   under it "Who reads:"; Nicola is chosen. Press the button at the
   right of Sara's name (`device.sh tapt "Hear a sentence in Sara's
   voice"`): `dumpsys audio` shows a player of the app, and Nicola is
   still chosen. Press it again and leave Profile while it reads: the
   player ends. Then press "Listen" on a
   sentence (the button has no text: `device.sh tapt "Listen to the
   Latin"`) and read `dumpsys audio` for a player of the app. Choose
   Sara, press "Listen" on the same sentence, and see a player again.
   Close the app, open it, and see that Sara is still chosen. A
   session cannot tell the voices apart by `dumpsys`: that the second
   file is another one is for the owner's ear.
4. **"Listen" with the phone on vibrate**, as the owner keeps it:
   1.0-rc15's change has only been seen on an emulator.
5. A build without the pack (`./gradlew :app:assembleDebug`): no
   button anywhere, and no line about the reading in Profile. In the
   builds with the pack, Sources says under "The reading aloud" that
   the sound files are under the licence of the course, and the APK
   holds no `assets/readaloud/COPYING`.
6. **The owner listens**: to Sara on `studies/voices/index.html`,
   then to both voices in the app, first by the two buttons in
   Profile, then in a lesson, on a grammar card, in
   a passage, in a poem line by line and in the dictionary. First of
   all to a few of the shortest texts and to those named in
   `studies/voices/heard.json` under `least_heard` and
   `ends_not_heard`.
7. **The owner says**, having heard, whether the answers of
   2026-12-13 stand (Sara's level, Sara herself and the short texts
   were answered without hearing), whether the sentence the button in
   Profile reads will do, and whether the branch is merged. (The
   owner has said that both voices sound good and that the branch is
   merged; Sara's level, the short texts and the sentence of the
   button the owner has not spoken of singly.)
8. Write what was seen and heard into this report under "What was not
   checked", striking out only what was really checked.

# Roadmap R9: the Latin read aloud

Version 1.0-rc14, 2026-12-10.

**Added on 2026-12-12: the sound was made again in the two voices the
owner chose**, Kokoro's Nicola and Sara, with a choice between them in
the app, in version 1.0-rc16, which is on `main` since 2026-12-13; it ran on
an emulator and on the owner's phone on 2026-12-13, and the owner,
having heard it there, said "Both voices sound good, much better than
before". That work has a report
of its own, [the sound in two voices of
Kokoro's](roadmap-r9-voices.md), which begins with the decisions it
left to the owner and the answers the owner gave on 2026-12-13; one of
them puts that pack under the terms of the course. What this report says of the pack, its size, its
voice and its licence is how they were with eSpeak NG's voice.

**Built and tested, not finished.** This item was built in a session that
ran in the cloud: it could reach no phone and no emulator, and it cannot
hear. So the sound has been measured and has been heard by nobody, the app
with its play buttons has been tested on the JVM and has not run on a
device, and no Latinist has looked at a vowel length or at the
pronunciation. The work was built on the branch
`claude/serene-lamport-80hryq` and **merged into `main` on 2026-12-10 at
the owner's word, before the device check**, which the plan had put
first. So `main` holds a version that no device has run and nobody has
heard. What the owner and the next session must do is at the end.

## Decisions that wait for the owner

The licence questions come first, because the brief left them open. The
owner answered the second and the third on 2026-12-10, after reading
the final message of this work, and the fourth and the sixth on
2026-12-12, after the app had run on a phone: each stands in its place
below, with the answer.

1. **Where the vowel lengths come from, and under what licence.** They
   come from sources the course already ships under, and from one new
   source of the same kind: the scansion of Latin verse published at
   hypotactic.com (CC BY-SA 4.0), the LASLA corpus (CC BY-NC-SA 4.0), the
   course's own tables of forms, and the headwords of Lewis and Short's
   dictionary as the Perseus Digital Library publishes it (CC BY-SA 4.0;
   new, credited in the app and in `LICENSE.md`). **Nothing from the Latin
   Macronizer (GPL 3.0) is in the lengths, in the app or in the sound.**
   Its word list was only measured against: the two routes are compared
   under "Step 1". Two things the owner should know all the same:
   - *The Macronizer was already used before this work, and still is, to
     check the scansion.* `pipeline/scansion.py`, which this work did not
     change, holds the published scansion of a line against the
     Macronizer's lengths and decides with that which lines the app shows
     scanned. So it bears, at one remove, on which 1,783 words take their
     lengths from their own line. Those lengths are the published
     scansion's, not the Macronizer's; but the choice of lines was made
     with its help, as it was when the scansion was built. The same check
     marks seven words (*hic* and *hoc*) as places where the line and the
     Macronizer differ, and such a word is not held against the scansion
     the app shows. The reviewer worked out all 18,656 lengths again with
     every file of the Macronizer made unreadable, and none changed.
   - *The lengths join a CC BY-SA 4.0 source to a CC BY-NC-SA 4.0 one.*
     A word's lengths are read from the verse (BY-SA) and tied to its
     dictionary form and morphology by LASLA (BY-NC-SA). The course already
     does this where it shows the scansion of a line beside LASLA's
     analysis of its words, and `LICENSE.md` says the whole is for
     non-commercial use. Whether the two licences may be combined in one
     derived annotation is a question I cannot settle, and the reviewer
     raised it too. It is the owner's. The owner said on 2026-12-10 that
     the app keeps the licences it has; the question itself is as open as
     it was.
2. **Decided by the owner on 2026-12-10: the sound is offered under the
   GPL, and the app keeps its licences.** The voice is eSpeak NG, a
   program under the GNU General Public License, version 3 or later. The
   program is not in the app: the sound was made on a build machine and
   the app holds only sound files. The usual reading is that the licence
   of a program does not cover what the program produces. One thing
   weighs against it here: eSpeak NG makes its vowels and *m*, *n*, *l*,
   *w* and *j* (the *v* of *vir* and the *i* of *iam*) from tables of
   formants, but it plays every stop and fricative (*p*, *b*, *t*, *d*,
   *k*, *g*, *f*, *s*, *h*) and the *r*, wholly or in part, from short
   recorded sounds that are part of its data. That is about two thirds of
   the consonants spoken, in all but two of the 2,957 files, so the files
   do contain sounds that came with the program. (My first wording named
   five consonants and called it "a little"; the reviewer read the
   program's phoneme tables and counted, and a test now holds the sentence
   in `LICENSE.md` against the count.) I found no statement by its authors
   about what the program speaks; the licence itself says only that
   output is covered where it is itself a covered work.

   As first written, this report offered the files under the terms of the
   course (CC BY-NC-SA 4.0) and left the question to the owner. The owner
   was told what the GPL asks and what the choices were (ask eSpeak NG's
   authors, another voice, a person's recording, or go on keeping the
   sound out of the default build until one of those is done), and
   decided: the app stays under its present licences, and the sound
   goes under the GPL. So the pack, and the files of the voices `espeak`
   and `espeak-text` on the listening page, are now offered under the GNU
   General Public License, version 3 or later. What changed with that:
   - "The reading aloud" in `LICENSE.md`, and the row of the table at its
     head;
   - the licence's text, `app/packs/readAloud/readaloud/COPYING`, which
     is the file eSpeak NG's own source carries. It lies in the folder a
     pack-carrying build takes in, so it goes into that app with the
     sound; a test of the pipeline holds it there, and a test of the app
     holds it in the app's assets;
   - the module `espeak-ng` in `pipeline/modules.json`;
   - what the listening page says of the voice (`VOICES` in
     `pipeline/speak.py`);
   - the string `sources_read_aloud_text`, which is what the app's Sources
     screen says of the voice and of the terms of the sound. A test fails
     if the string does not name the tool that made the pack.

   The app's software stays MIT, the part that plays the sound included,
   and the course stays CC BY-NC-SA 4.0. The pack is taken to be a set of
   files that a build carries beside them, not a part that brings the app
   under the GPL. That, too, is a reading and not legal advice.

   **What the decision leaves open, and the owner decided with it in
   view:** the sound is made from the vowel lengths, and the lengths rest
   in part on LASLA, whose licence allows no commercial use of what is
   adapted from it, while the GPL allows no restriction beyond its own.
   If the sound counts as adapted from LASLA's data, the two do not
   agree. Nobody qualified has said whether it does. The owner's words
   on deciding were: "I doubt anyone would even care. It's a niche
   project anyway". Another voice is still one setting (`VOICE` in
   `pipeline/speak.py`); the candidates and their licences are under
   "Step 2".

   **What the decision asks for, and is not done:** the GPL asks whoever
   gives a pack-carrying build to someone else to give the source too,
   or an offer of it. The source of the sound is this repository (the
   scripts and the vowel lengths), and the repository is private. Until
   it is public, or the source goes with the build, a build with the
   pack should go to nobody but the owner. The reviewer raised this
   after the decision; the owner has not yet been asked about it.
3. **The sound pack is in the repository, and it is 24.7 MB.** It lies in
   `app/packs/readAloud/` in a commit of its own, 2,957 sound files and a
   list. (The listening page beside it, `studies/voices/`, is 3.3 MB.) It
   is there so that the next local session can build an app that speaks
   without building eSpeak NG on its own machine. A default build does not
   take it in: see "What each build weighs". If the owner would rather not
   have 25 MB of sound in the history of `main`, the sound files can be
   left out of what is merged and made again with `pipeline/speak.py`
   (nine minutes, given eSpeak NG and ffmpeg). The list
   `app/packs/readAloud/readaloud/index.json` (44 KB) must be kept even
   then: three tests of the walk through the app read it, to hold the names
   the app asks for against the names the files were given, and they fail
   without it. With the list alone every test passes (the pipeline's test
   of the files is skipped when no sound file is there, and fails if only
   some are), and `-PreadAloudPack` refuses to build. The pack is in one
   commit, sound and list together, so leaving the sound out means taking
   the list from that commit by hand. That state was tried once in a
   copy: the pipeline's tests of the sounds passed, the app's four tests
   that read the list or the pack passed, and the build with the flag
   refused. **The owner said on 2026-12-10 to merge everything, and the
   pack was merged with the rest**: the sound is in the history of `main`.
4. **The voice was chosen without hearing it, and the owner, on hearing
   it in the app on 2026-12-12, called it "very robotic".** That is the
   first thing anyone has said of how it sounds. The owner then heard
   the page and chose `kokoro-it`, and asked for it in a man's and a
   woman's voice: decision 19 of the plan, and "After the check" in the
   report on the device. The pack was made in both the same day, on a
   branch, and is on `main` since 2026-12-13: [the sound in two voices of
   Kokoro's](roadmap-r9-voices.md). What stood here
   before, and is no longer so:

   > Of six candidates, `espeak` is the one that could be shown, by
   > measuring, to hold a long vowel longer than a short one every time.
   > It sounds like a machine: the plan said so in advance. The owner
   > listens to `studies/voices/index.html` and decides whether any
   > voice is good enough; the plan says the item is dropped if none is.
5. **One text in ten has no sound.** A sentence with a word whose vowel
   lengths are not known is not spoken at all, and has no button: 339 of
   the 3,296 texts. The other choice, to speak the unknown word with every
   vowel short, would teach a guess in a confident voice, and the rule of
   this work is that nothing is guessed: the script does not offer it.
6. **Decided by the owner on 2026-12-12: the reading follows the media
   volume alone.** Device test 3 met this at once: the owner's phone is
   kept on vibrate, and there the button did nothing. Since 1.0-rc15 the
   player no longer asks whether the phone is set to silent or to
   vibrate, the sentence in Profile says that the Latin is read then
   too, and the test that held the silence now holds the reading in all
   three settings. The sounds for an answer are not changed, and for
   them Do Not Disturb is as untried as it was. To the reading it no
   longer matters: what Do Not Disturb does to media is the phone's own
   affair. **The owner's words named vibrate**: yes to "plays whenever
   the media volume is up, even with the phone on vibrate". That the
   phone set to silent is treated the same is my reading of them
   (decision 18 of the plan), and silent is where it could cost
   something, a tap by mistake in a quiet room: it is to be put to the
   owner. What stood here before the
   decision, and is no longer so:

   > *When the phone is set to silent or to vibrate, a tap on the button
   > plays nothing and says nothing.* The profile screen says so in a
   > sentence. A learner who does not read the profile may think the
   > button is broken. A short message at the button would cure it; I
   > did not add one unasked. The reviewer adds that Android probably
   > tells an app that the phone is silent while Do Not Disturb is on as
   > well, so the button would be dead then too, and the profile's
   > sentence does not name that case. It is on the list for the device.
7. **Where the button waits for the answer.** In an exercise where hearing
   the sentence would help to answer (which word is the subject, which
   form fills the gap, how the line scans), the button appears with the
   verdict. Where the meaning is what is asked (tiles, translation), it is
   there from the first. Decision 3 under "Decisions made here".
8. **A poem's lines have their buttons only when the reader asks for
   them**, with "Listen line by line", so that the poem keeps its shape on
   a narrow screen. Decision 5.
9. **On Google Play the pack still has to become an on-demand feature
   module.** That is not built: see "What remains for Google Play".

## What each build weighs

The default build does not grow by the pack. It grows by the vowel
lengths, which are in the course database of every build, and by the
code of the player.

| Build | 1.0-rc13 | 1.0-rc14, default | 1.0-rc14 with `-PreadAloudPack` |
|---|---|---|---|
| Debug APK (`assembleDebug`) | 22.1 MB | 22.2 MB | 47.4 MB |
| Release APK, shrunk (`assembleRelease -PdebugSigned`) | 12.5 MB | 12.7 MB | 37.8 MB |
| Release bundle (`bundleRelease`) | 5.3 MB | 5.4 MB | 30.4 MB |

In bytes: 22,221,617, 12,667,564 and 5,435,348 by default; 47,351,548,
37,794,271 and 30,361,591 with the pack, which since the owner's decision
on its licence carries the text of the GPL as well (35,147 bytes before
it is packed). The course database grew by
122,880 bytes with the vowel lengths (11.06 to 11.18 MB). The debug APKs
were weighed after packaging afresh: Gradle, repackaging in place after
the database had changed, had left one of them 11 MB larger than what is
in it.

The pack itself is 24,681,372 bytes of sound in 2,957 files, 2 hours 38
minutes of speech. The files are stored in the APK as they are, not
compressed again, so that Android can play them from where they lie.

## What was done

**Step 1: the words have their vowel lengths.** The pipeline now works out
the length of every vowel of every word of the course it can and stores it
beside the word, in a new column `lengths` of the tables `token` and
`reading_token` of the course database. The printed Latin does not change.
One thing on screen changes in every build, with or without the extra:
under "What was done to them" the Sources screen says in one more sentence
that the lengths were worked out and from what, and a clause there now
reads "long vowels are not marked in what is printed". 18,261 of the
18,656 words have their lengths (97.9%), and 2,863 of the 3,201 texts have
them for every word (89.4%). A word whose lengths could not be found has
none: nothing is guessed.

**Step 2: six voices and a page to listen to.** `studies/voices/index.html`
plays twenty sentences of the course in each of six candidate voices, with
the Latin as printed, the same with its long vowels marked, its sounds in
the International Phonetic Alphabet, and the translation. It is opened from disk
and loads nothing from the network.

**Step 3: the sound of the course, and a button.** `pipeline/speak.py`
makes one sound file for each sentence and each line of a passage, in the
voice chosen. The app has a new extra, `readAloud`: a button on a sentence
in a lesson, on a sentence or a line in the reader, on a sentence quoted
on a grammar card and on an example sentence in the dictionary, which
reads the Latin aloud and reads it again when tapped again. The button is
there only where the sound for that text is on the phone. A build without
the extra, or without the pack, shows no button anywhere and no gap where
one would be.

## Step 1: the vowel lengths

### How a word's lengths are found

The code is `pipeline/lengths.py`; its first page says what follows at
more length. A word's lengths are one letter of code for each letter of
the word: long, short, "long, though the poets also have it short"
(*nemo*), "short, though the poets also have it long" (*mihi*), a letter
of a diphthong, or a consonant (which is also what *i* and *u* are in
*iam* and *uir*).

- **The verse.** hypotactic.com publishes 1.2 million words of Latin
  verse with a macron on every vowel that is long by nature. LASLA has the
  same lines with each word's dictionary form and morphology, checked by
  hand. Laid over one another, the two say that *puella* is short as a
  nominative and long as an ablative. A word of the course is looked up by
  its letters, its dictionary form and its morphology.
- **The course's own tables.** The forms of *hic*, *is*, *sum* and their
  like, and the endings of each declension and conjugation, are in the
  course's tables, which follow Allen and Greenough.
- **Forms put together.** Where the poets never use a form, its lengths
  are put together from witnesses that must agree: other forms of the same
  word for the stem, other words of the same morphology for the ending.
- **The dictionary.** For the stem of a word the poets do not use at all,
  the headword of Lewis and Short.
- **A line of verse speaks for its own words.** Where the app shows the
  scansion of a line, a word of that line takes its lengths from the
  published scansion of that very line, so that what is heard agrees with
  what is shown. The line is believed only for what its metre fixes: not
  for the last syllable of the line, and not for a vowel before two
  consonants, where the syllable is long whatever the vowel is.
- **Held against the scansion the app shows.** A length that contradicts
  the scansion the app prints for the text is thrown away, and the word is
  left without lengths.

A vowel before two consonants is called long only where a source marks it
long (*rex*). Elsewhere it is called short, which says no more than that
it is not known to be long: the syllable is long either way and the stress
falls the same. The published scansion and the Macronizer differ from one
another most in just these places.

### The two routes, measured

The brief asked for both routes to be measured. `python3
pipeline/lengths.py SOURCES` prints the measure; it reads the Macronizer's
list from the downloaded sources and writes nothing.

| | Route a: verse, LASLA, tables, Lewis and Short | Route b: the Macronizer's list |
|---|---|---|
| Words with lengths, of 18,656 | 18,261 (97.9%) | 18,141 (97.2%) |
| Texts with lengths for every word, of 3,201 | 2,863 (89.4%) | 2,753 (86.0%) |
| Why a word has none | no witness, or witnesses that disagree | 72 words are not in the list; 443 have two readings and the list cannot say which |

(A "text" here is a sentence of the lessons, a sentence of a passage in
prose, or a whole passage whose scansion the app shows.)

Both routes know 17,834 words. Route a alone knows 427, route b alone 307.
**Where both know a word they differ in 70**, and the differences are of
three kinds:

- **44 before two consonants**, where route a claims nothing:
  *Chrīstus* against *Christus* (6 times), *Pompēius* against *Pompeius*,
  *lēctō* against *lectō*, *nōnnūllī* against *nonnullī*. The syllable is
  long either way.
- **21 in the last syllable**, nearly all the second person of the perfect
  subjunctive and the future perfect: *dīxeris* in route a, *dīxerīs* in
  route b, and so with *accēperis*, *timueris*, *ōderis*, *fēceris*. The
  grammars give the future perfect a short *i* and the perfect subjunctive
  a long one, and the poets mix them. Route a takes each word as the verse
  has it, so the course has *crēdiderīs*, *fuerīs* and *meminerīs* beside
  *dīxeris* and *fēceris*: one form, two lengths, by what the poets happen
  to have written. The course's own table prints the ending short.
- **5 elsewhere**: *alterius* (route a, from its own line) against
  *alterīus*, *illius* against *illīus*, *meminerimus* against
  *meminerīmus*, *quatuor* against *quātuor*, *sōlum* against *solum*
  (the reviewer read the sentence and judged route a right).

Route a is the one that ships, as the brief said it should where it is
enough: it knows more words, it tells two words of the same letters apart
by their morphology, and its sources are ones the course already credits.

### A word whose lengths are not known

395 words have no lengths (321 different ones): 225 verbs, 98 nouns, 40
adjectives, 15 pronouns, 12 adverbs and 5 numerals. They are of these
kinds:

- forms the verse does not have and that cannot be put together from
  witnesses that agree. Most are verb forms of prose (*interrogabat*,
  *cogitavit*, *scitote*, *miseremini*, *feceritis*), and names: *Jesus*
  in its three forms twenty times, *David*, *Joannes*, *Terentia*,
  *Curionem*;
- words whose witnesses disagree: the eight *idem* whose analysis does not
  say whether it is "the same man" (*īdem*) or "the same thing" (*idem*);
  the forms of *occido* where the course's word list says that the
  dictionary form is two words, *occĭdo*, fall, and *occīdo*, kill;
  *plaga*, a blow, and *plaga*, a region, where the source of the sentence
  does not say which;
- abbreviations and numbers written in figures (*Cn.*, *cx*);
- a word whose lengths contradict the scansion the app shows: *dederis* in
  one line of Ovid, where the published scansion prints *dederīs* before
  *semper*, the word list has the *i* short, and the metre does not say.

A word without lengths is stored as empty, never as a guess. **The sound
leaves the whole sentence out**: decision 5 at the top.

### How the lengths were checked against something independent

- **The verse's own scansion, on lines the word list had not seen.** The
  course has 274 lines of verse that the app scans. The word list was
  built again without those lines, and their 1,766 words were looked up in
  it and held against the published scansion of each line: of 3,960
  vowels, 3 came out long in a place the line has short and 3 short in a
  place the line has long. The six are *dederis*, *dēsīsse*, *fēmina*,
  *alterius*, *datīs* and *rēliquiās*, each a place where the word list
  and that one line truly differ, and each is settled in the stored
  lengths by the rules above.
- **Forms put together, tried on forms the verse has.** 10,668 forms that
  the verse does have were taken out of the list one at a time and put
  together from the others. 7,168 could be; 20 came out wrong (0.28%).
- **Against the Macronizer, as a measure only.** Outside a closed
  syllable, 21 distinct forms differ; they are listed above.
- **Against the scansion the app shows.** No stored length contradicts it:
  a test holds that for every scanned text
  (`test_no_length_contradicts_the_scansion_the_app_shows`).

### What is known to be weak

- **One way in the verse does not always mean this word.** A word that
  has no ending to check (an adverb, a word in its dictionary form) is
  believed by its letters alone if the verse has those letters in one way
  only. The adverb *fortissimē* is not in the course; if it were, it would
  take the short *e* of the adjective's vocative, which is all the verse
  has. A test on the data guards it: every adverb in *-e* must end long or
  be unknown, unless it is one of twenty written in the test whose *e* is
  short (*bene*, *male*, *saepe*, *facile* and their like). Today 26
  distinct words are believed without an ending to check: 21 because the
  verse has their letters one way only, 3 because it has them one way
  under the word's own name (*mille*, *nihil*, *tempe*), and 2 as a whole
  with their enclitic (*siquis*, *tantummodo*). The reviewer read them and
  found them right.
- **Verse the app does not scan is not read by its own line, with one
  exception.** In a passage whose scansion the app shows, a line the app
  leaves unscanned is still read by the published scansion where that has
  it. The passages have three such lines (Aeneid 1.2 and 1.16, and the
  last line of the passage from the *Fasti*). The reviewer found the five
  words of Aeneid 1.16, which the scansion check refused for its hiatus
  (*posthabita*, *coluisse*, *hic*, *illius*, *arma*), among the 1,783:
  they are held against nothing; four agree with the word list, and
  *illius* is stored with the short *i* its line has. Elsewhere the rule
  holds: *fēcerimus*
  in Catullus 5 is stored with the short *i* of the future perfect, marked
  as one the poets also have long, and is spoken short, in the very line
  whose metre has it long. The same holds for any vowel the poets use both
  ways in the hendecasyllables and the senarii of the Read tab.
- **A proper name can take the letters of a common word.** *Maria* in
  John 11 has the short *i* of *maria*, seas. Lewis and Short gives the
  name's *i* as either.
- **Passages do not carry the source's name for a word**, which sentences
  of LASLA's do. One word of a passage (*mali*) is unknown for that
  reason.
- **Where LASLA's row for a word carries two names** (3,711 of 2.2 million
  words; the source did not choose between them), the word has no name
  and cannot be told from another of the same letters by it. None of the
  ten dictionary forms the course tells apart this way is among them.
- **A second entry of the word list (`edo2`, `liber2`) meets the verse
  only where the rule for two words applies.** The course has five such
  words and all are right.
- **An enclitic that is not taken off** (*siquis*, *tantummodo*) is
  believed by its letters as a whole.
- **The lengths follow the analysis the course has of a word, and that
  can be wrong.** In one couplet of Ovid *femina* is analysed as an
  ablative and would be *fēminā*; its own line has it short, and there
  the line wins, because the app shows that line scanned. In prose
  nothing would catch such a case: *venit* taken as a perfect is spoken
  *vēnit*.

## Step 2: the voices

### The candidates

Each could be run in the session. The tools are not in the repository:
`pipeline/fetch_voices.sh DIR` builds eSpeak NG, and with `all` fetches
the models of the others.

| Voice | Tool and version | Licence of the tool | Licence of what it speaks | Restored classical pronunciation? |
|---|---|---|---|---|
| `espeak` | eSpeak NG 1.52.0, Latin voice, given each sound, length and stress | GPL 3.0 or later | See decision 2 at the top | Yes: its Latin voice follows Allen's *Vox Latina*, and here every sound comes from the course's lengths |
| `espeak-text` | The same, reading the text with macrons by its own rules | GPL 3.0 or later | As above | Yes, by its own rules; it knows no elision |
| `mms` | Meta's MMS Latin voice (`facebook/mms-tts-lat`), a VITS model | CC BY-NC 4.0 | Non-commercial, with credit | No: it cannot be told a length or a stress, and it learned from the Bible read aloud |
| `piper-it` | Piper 1.9.0 with the Italian voice Paola | GPL 3.0 (Piper), MIT (the voice) | No restriction known for the voice and its own recordings (CC0); its base model was trained on the Hi-Fi TTS recordings, believed CC BY 4.0, which was not checked | In part: the restored sounds, in an Italian mouth; Italian has no long vowels, no *h*, no *y* |
| `piper-fi` | Piper 1.9.0 with the Finnish voice Harri | GPL 3.0 (Piper), MIT (the voice) | No restriction known: its recordings and its base model's are CC0 | In part: Finnish has long and short vowels and double consonants, but no [w], and stresses every first syllable |
| `kokoro-it` | Kokoro 1.0 with the Italian voice Nicola | Apache 2.0 | No restriction | In part, as the other Italian voice |

The owner prefers the restored classical pronunciation. Only eSpeak NG
speaks Latin by rule; the neural voices that take sounds were trained on
other languages, and the one neural voice that was trained on Latin
(`mms`) takes no lengths.

### What the sounds are

`pipeline/phonemes.py` turns a sentence and its lengths into sounds, by
the restored pronunciation as W. S. Allen's *Vox Latina* describes it and
Allen and Greenough teach it: *c* and *g* always hard, *v* as [w], *ae*
and *oe* diphthongs, a long vowel held longer, a double consonant spoken
double, *gn* as [ŋn], *ch*, *ph*, *th* as stops with a breath. The stress
follows Allen and Greenough, section 12: on the syllable before the last
if it is long, else on the one before it, and on the syllable before
*-que*, *-ne*, *-ve*. In verse a syllable that the app's scansion marks
as elided is not spoken; in prose every word is spoken whole.

Six smaller rules, each written down because a reader of Latin might ask:

- An *i* between two vowels is double (*eius*, *maior*, *Troia*, *Maia*,
  *Pompeius*), as Allen and Greenough teach in section 11: the syllable
  before it is long whatever its vowel is. It is single where it begins
  the second part of a compound, after one of the prefixes written in the
  code (*ēiectus*, *dēiectus*, *biiugus*). An earlier version said it
  single after any long vowel, which made *Trōia* wrong in nine files;
  the reviewer found it.
- *x* before *s* is said with one *s* (*exspecto*).
- *ch*, *ph*, *th* are stops with a breath, but not where a *t* and an
  *h* meet at the join of a compound: *posthabita* is *post-habita*.
- *adhuc* is stressed on its last syllable, like *illic* and *illuc*,
  which Allen and Greenough name; *adhuc* they do not name, and it is put
  with them by the same reasoning.
- A word of which an elision leaves only consonants (*m' ille*) is spoken
  as the head of the next word.
- eSpeak NG's Latin voice has no diphthong *ui*, so *cui* and *huic* are
  given to it as *u* and the consonant *i*: one syllable, as the diphthong
  is, and the nearest the voice has.

Two short vowels side by side (*deus*, *meus*, *eum*, *ait*) are two
syllables. The first version of the pack wrote them so that eSpeak NG read
them as its own diphthongs, *deus* like *heus*: 98 words in 95 texts. The
reviewer found it by asking the program what it had understood. They are
now written with the program's separator between them, and eSpeak NG's own
parser was asked to read back what every one of the 2,957 texts is given:
in all 16,012 words it reads the vowels and diphthongs that were meant.

### The twenty sentences

They are chosen to test what matters: the same word short and long
(*parva* and *parvā*, *venit* and *vēnit*), stress that follows length
(*pugnāre*, *fugere*), elision in verse, the hard consonants, the
diphthongs, two vowels side by side that are not a diphthong (*deus*, and
*domuī* beside *huic*), *gn*, *ch* and the Greek *y*, the stress before
*-que* and *-ne*, and one long sentence of Cicero. The page says under each sentence
what it is there to show.

### What could be measured

Nobody heard a voice. What a program can measure is in
`studies/voices/measures.json` and on the page:

| Voice | Long vowel against short, in eight pairs | Longer in | Clipped | Syllables a second |
|---|---|---|---|---|
| `espeak` | 1.13 times as long | 8 of 8 | 0 | 3.6 |
| `espeak-text` | 1.13 | 8 of 8 | 0 | 3.6 |
| `mms` | cannot be given a length | | 0 | 3.9 |
| `piper-it` | 1.05 | 6 of 8 | 0 | 3.5 |
| `piper-fi` | 0.76 | 2 of 8 | 0 | 3.4 |
| `kokoro-it` | 1.01 | 4 of 8 | 0 | 3.3 |

The pairs are words that differ in one vowel (*malum* and *mālum*,
*populus* and *pōpulus*, *rosa* and *rosā*), spoken alone; the whole word
is timed. Piper and Kokoro were told a pace that brings them near eSpeak
NG's, so that the voices are compared like for like; `mms` cannot be told
one. Piper draws the rhythm of each word by lot and was not given a fixed
seed, so its figures move from one run to the next: over seven runs, two
of them before the pace was set, `piper-it` was longer in 5 to 7 pairs of
8 and `piper-fi` in 2 to 5; `kokoro-it` was longer in 3 or 4. The table
is the run the page's files were made in.

The page's files are MP3 at 48 kbit/s, which every browser plays; the
app's are Opus at 20 kbit/s. It is the same sound coded differently, and
the page says so.

**The voice I would use is `espeak`**, and the pack is made in it: it is
the only one that speaks Latin by rule, it takes every length and stress
the course gives it, and it is the only one in which a long vowel was
longer every time. Against it: it is a formant voice and sounds like a
machine, and the difference it makes between long and short (13%) is
smaller than a careful human reader makes. **This choice was made without
hearing any of them.** Whether the voice is good enough to teach from is
for the owner's ear, and a Latinist's.

## Step 3: the sound of the course and the play button

### The sound

`python3 pipeline/speak.py course app/packs/readAloud/readaloud` makes the
pack: for each text it asks `phonemes.py` for the sounds, gives them to
the voice, trims the silence, and stores the result as Opus in an Ogg file
at 20 kbit/s, one channel. Android's documentation says its own player
plays that format from version 5 on, and the app needs version 8; it has
not been tried on a device. Another voice is one setting, `VOICE`, or
`--voice`.

| | Texts | With sound |
|---|---|---|
| Sentences of the lessons | 3,029 | 2,747 |
| Sentences of passages in prose | 128 | 74 |
| Lines of passages in verse | 139 | 136 |
| All | 3,296 | 2,957 |

A file is named so that the app finds it from the text: `s` and the
sentence's number, `r` and the number of a passage's sentence, `p-`, the
passage's name and the line's number. A list, `index.json`, names every
file, the voice, and the states of `lengths.py` and `phonemes.py` the pack
was made from, and a test fails if the pack is older than either. Long sentences of
Cicero more often have a word without lengths, which is why only 74 of
the 128 prose sentences of the Read tab can be heard.

### How the pack reaches the phone

`-PreadAloudPack` on the Gradle command line puts `app/packs/readAloud`
among the app's assets. Without the flag the folder is not looked at. The
flag fails the build if the feature is off, if the pack's list is missing,
or if a file that the list names is missing, rather than build an app
that silently cannot speak.

- Debug APK that speaks: `./gradlew :app:assembleDebug -PreadAloudPack`
- Shrunk release APK that speaks and installs:
  `./gradlew :app:assembleRelease -PdebugSigned -PreadAloudPack`

### What remains for Google Play

The plan's answer for the store is an on-demand feature module delivered
by Google Play ("How a pack reaches the phone", section 8). None of that
is built. What it needs:

- a second Gradle module of the kind `com.android.dynamic-feature` that
  holds only the pack as assets, with `dist:on-demand` delivery;
- in the app, Play's feature-delivery library to ask for the module and
  to hear when it has arrived. That library must be checked for
  permissions before it is added: the rule that the merged manifest asks
  for nothing holds for it too;
- a place in the app to ask for the pack and to remove it, and a sentence
  in the privacy policy, as the plan says;
- `AssetsPack` in `extras/ReadAloud.kt` is the one place that knows where
  the files lie; it would look in the module's assets;
- a trial on Play's closed testing track, since none of this works for an
  app installed from a file.

### The module

The feature is `readAloud` in `allFeatures` in `app/build.gradle.kts`, and
the app reaches it only through `extras/Extras.kt`.

- `extras/ReadAloud.kt` holds the player. `PhoneVoice` plays a file with
  Android's own `MediaPlayer` on a thread of its own, so that the screen
  never waits for it. `AssetsPack` reads the list of the pack. `ReadAloud`
  is what the screens talk to.
- `extras/ReadAloudViews.kt` holds the button, the switch for a poem's
  lines, the note in Profile and the part in Sources.
- The screens call `Extras.BesideSentence`, `Extras.BesidePassageSentence`,
  `Extras.BesidePassageLine`, `Extras.PassageLinesSwitch` and
  `Extras.Sources`, each of which draws nothing in a build without the
  extra or on a phone without the pack.
- All the text is in `strings.xml`: "Listen", the TalkBack names "Listen
  to the Latin" and "Listen to line 3", "Listen line by line", "Hide the
  listening buttons", the note in Profile and the part in Sources with
  the address of eSpeak NG, which opens when tapped like the others.
- No permission and no library. The merged manifest asks for what it asked
  before: nothing but the app's own permission that androidx adds.
- Nothing is stored. There is no switch, because nothing is heard that the
  learner did not ask for.

Where the button stands: in a lesson under the sentence where it is there
from the first (tiles, translation), and under the options, as the last
thing of the exercise, where it comes with the verdict; beside "Show the
English" under each sentence of a passage in prose; beside each line of a
poem, in the plain view and in the scanned one, once "Listen line by line"
is tapped; under each sentence quoted on a grammar card (in a unit's
cards, in the cards a lesson's feedback opens, and in the reference; 1,130
of the 1,261 quoted sentences have sound); and under each example sentence
on a word's page in the dictionary. Pictures of each are in
`app/build/outputs/screens/` after the tests (`37-aloud-*`, `38-aloud-*`,
and `a11y-large-narrow-aloud-*` for a screen 320 dp wide with the text at
one and a half times its size).

## Licences

- **Lewis and Short, Perseus Digital Library edition** (new source):
  CC BY-SA 4.0. In `pipeline/modules.json` as `lewis-short`, in
  `LICENSE.md`, and credited on the app's Sources screen. It is fetched by
  `pipeline/fetch_sources.sh` at a pinned commit and is not in the
  repository.
- **hypotactic.com and LASLA** were sources already; their entries now say
  that the vowel lengths rest on them.
- **The Latin Macronizer**: GPL 3.0, a module that provides a check only.
  Nothing from it is in the app. See decision 1.
- **eSpeak NG 1.52.0**: GPL 3.0 or later. A tool, not a part of the app.
  In `pipeline/modules.json` as `espeak-ng`, in `LICENSE.md` under "The
  reading aloud", and named on the Sources screen when the pack is on the
  phone. See decision 2.
- **The sound files** (`app/packs/readAloud/`, and the voices `espeak`
  and `espeak-text` in `studies/voices/`): offered under the GNU General
  Public License, version 3 or later, by the owner's decision of
  2026-12-10, with the licence's text beside the pack. (As first written,
  this report offered them under the terms of the course.) The files of
  the other voices on the listening page keep the terms in the table of
  step 2: those of `mms` are for non-commercial use with credit to Meta's
  MMS project.
- **The other tools of the page** (Piper, Kokoro, the MMS model,
  transformers, ffmpeg) are not in the repository and nothing of them is
  in the app.

## Decisions made here, for the owner to see

1. **Route a ships; route b is only measured.** Above.
2. **The lengths are in the course database of every build**, not in the
   pack. They are part of the course (the plan says they are worth having
   for their own sake), they add about 120 KB, and no Latin on screen
   changes; the Sources screen says in one sentence that they were worked
   out. Printing macrons is not part of this item.
3. **The button does not give an answer away.** In `ParseExercise`,
   `GapExercise`, `FindExercise`, `BuildExercise`, `ScanExercise` and
   `SyllableExercise` the button appears only when the answer has been
   checked: hearing the sentence would tell which form fills the gap, how
   the words are ordered, or where the long syllables are. In
   `TilesExercise` and `TranslateExercise` the meaning is what is asked
   and the Latin is given, so the button is there from the first. A
   question on a passage, the pairs and the tables have no sentence to
   read and no button. The rule is one property, `heardAfterAnswer` in
   `exercise/Exercise.kt`, with no default: a new kind of exercise does
   not compile until it has said which it is. Once the answer is checked
   the button stands under the exercise, after the options, in every kind
   alike: nothing of the exercise moves when it appears. The reviewer
   would rather have it under the sentence, where it is in the tiles and
   the translation; then the options would jump down a line at the moment
   of the verdict. A grammar card has the button on every sentence it
   quotes, also when the card is opened from the feedback of a lesson
   that may still ask one of those sentences: the same cards stand open
   before the lesson and print each sentence whole with its translation,
   so the button there gives away nothing that the card does not.
4. **A sentence with a word of unknown lengths has no sound and no
   button.** Decision 5 at the top.
5. **A poem's lines have buttons only on request.** A button beside every
   line takes a fifth of the width from the verse and breaks lines that
   fitted. So the reader taps "Listen line by line" to have them, and
   "Hide the listening buttons" to be rid of them. Prose has room under
   each sentence, beside "Show the English", and needs no switch.
6. **It lives with R8's sounds by taking turns.** A verdict stops whatever
   is being read. A reading asked for while the sound of a verdict lasts
   begins when that sound has ended; the app knows how long each of its
   three sounds is (a test holds the figures against the files), and never
   waits more than a second and a half. Both follow the media volume, and
   the volume keys set it in a build with either.
7. **It stops when the learner goes on.** The reading stops when its
   button leaves the screen (the next exercise, the next card, the back
   key, the scanned view), when the app leaves the front of the phone,
   and when another app takes the sound. Turning the phone builds the
   screen again, so it stops a reading too; the buttons of a poem's lines
   are still there afterwards. A reading that is stopped in the moment in
   which its file is made ready does not begin.
8. **Quiet when the phone is.** Nothing is played while the phone is set
   to silent or to vibrate, as with R8. Decision 6 at the top says what
   that costs. (Reversed by the owner on 2026-12-12, in 1.0-rc15: see
   decision 6 at the top. One thing is left of it and was let be: a
   verdict tells the reader how long its sound lasts whether or not the
   phone lets that sound play, so on a phone set to silent or to vibrate
   a reading asked for within about a quarter of a second of a verdict waits
   that long for a sound that is not playing.)
9. **It asks Android for the sound while it speaks** (audio focus, of the
   kind that lets music play on more softly), and gives it back at the
   end. If Android refuses, it does not speak.
10. **With TalkBack.** The button has a name, "Listen to the Latin", and
    is a button of the usual size; the button of a line of a poem is named
    with the number of its line, "Listen to line 3", so that the buttons
    of a poem can be told apart. I expect TalkBack to speak the name and
    the reading then to play over the end of it, since the reading starts
    at once; that is an expectation and has not been tried. The reviewer
    points to the other thing that may happen: the reading stops whenever
    Android takes the sound from it, even for a moment, and if TalkBack's
    own speech does that, the reading would be cut off as it begins. Only
    a device can say. TalkBack reads Latin text as English (R6), so for a
    blind learner this button is the first Latin the app pronounces as
    Latin.
11. **No switch in Profile**, because nothing sounds unasked; a note there
    says what the button is, where the phone has the pack.
12. **A file that is missing or cannot be played does nothing.** The
    button stays, the tap is lost, and the app goes on. A pack whose list
    cannot be read is no pack: no button anywhere.
13. **Elision is spoken only where the app's scansion marks it.** In verse
    the app does not scan, and in prose, every word is spoken whole.
14. **The pack is committed on the branch**, and was merged with it.
    Decision 3 at the top.
15. **Version 1.0-rc14, versionCode 24.**

## How it was checked

Everything below was run in the cloud session, on the tree that is
committed. Nothing was run on a device and nothing was heard.

**The tests.**

- The app's suite, `./gradlew :app:testDebugUnitTest`: 105 tests, none
  failed, with the extras and again with `-Pfeatures=none`. It was 90
  before this work: `ReadAloudTest` is new (13 tests of the player) and
  the walk through the app has two more tests, one of the reading aloud
  and one of its buttons on a narrow screen in large text. The
  accessibility list is empty.
- The player's tests again in a build that carries the pack
  (`-PreadAloudPack`): 13, none failed. One of them then reads the pack
  through the app's own assets, the list and two files.
- The pipeline's suite: 166 tests with the downloaded sources, none
  failed and none skipped; without them 24 are skipped. It was 81 with 19
  skipped: `test_lengths.py` (51 tests) and `test_phonemes.py` (34) are
  new. (165 and 33 until the owner's decision on the licence of the
  sound, which brought one test: that the licence's text lies beside
  the pack.)
- `ManifestTest` passes unchanged, and `aapt2 dump permissions` on the
  four APKs (debug and shrunk release, each with and without the pack)
  shows only the app's own `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`,
  which androidx adds and which was there before.

**The builds**, each of which ended without error:
`:app:compileDebugKotlin -Pfeatures=none`, `:app:assembleDebug`,
`:app:bundleRelease`, `:app:assembleRelease -PdebugSigned`, and the last
three again with `-PreadAloudPack`. In the two APKs with the pack the
2,957 sound files are stored uncompressed and the list is there; in the
bundle with the pack they are there too, compressed as a bundle's files
are, and the bundle's own settings name `.ogg` among the files to leave
uncompressed in the APKs made from it. In the default builds no file of
the pack is. The shrunk build still holds the player's code: the pack's
folder, the name of its list, the file ending and the player's log tag
are in its dex (the class itself is renamed, as R8 does). Their sizes
are at the top.

**Each new test was made to fail once, by taking its cause away.** This
was done in copies of the repository, never in the working tree:

- *The lengths.* 39 changes to `pipeline/lengths.py` (a rule switched off
  or loosened: a line believed for its last syllable, a closed syllable
  believed, an ending not checked, two words of the same letters not told
  apart, and so on) were made one at a time on the final code; each made
  a test of `test_lengths.py` fail. A course database with one adverb
  given a short *e* (*certĕ*) failed the test on the data. The reviewer
  made 34 changes of its own; all were caught but one, which changed
  nothing that can be observed. At the last review one case of the test
  (*satis*), which I had replaced by another (*nihilo*) after the step
  was committed, turned out to have a mirror that the new one did not
  hold; it is back as *nemo*, and the change to the rule that the
  reviewer used to show the gap fails it.
- *The sounds, the page and the pack.* 49 changes on the final code, each
  failing a test of `test_phonemes.py`: the separator between two vowels
  left out, put after a consonant, or put over a stress; *ui* written as
  two vowels; the consonants of an elided word not carried over; seven of
  the rule for *i* between vowels and its prefixes; *x* before *s*; *rh*,
  the aspirates, *ng*, the *r* after a consonant, *oe*, a long *o* and the
  Greek *y* in the names the voice is given; *posthabita*; *adhuc*; a
  conjunction that leans; *-ve*, written and matched; the vocative in
  *-i*, the genitive of a word in *-ium*, and the full form in *-ii*; *f*
  before *l* and *r*; the first of two marks taken for the pause where the
  second is the stronger; the end of the last line taken for a comma; the
  ends of the lines not given to a sentence in verse; the silence not cut
  from a file, or cut to nothing; the mark of a diphthong in the printed
  sounds; the share of recorded consonants that `LICENSE.md` names, and
  the consonants it names as made without a recording; a pack that names
  another state of the code, another pace or another version of the tool;
  a pack with half its files, with one file missing, with one too many,
  with a file that is no sound; a page that says of a voice something else
  than the script; a sentence of the page respelt; a marked line missing;
  a voice missing; no pairs measured. Eleven of these are there because a
  review found the change passing: one of mine, and ten of the 44 changes
  the reviewer made at its fourth round. The pack's list without any sound
  file passes, as it is meant to.
- *The player.* 20 changes to `ReadAloud.kt` at the first review (the
  phone's silence not asked, two texts at once, a refused focus ignored,
  a lost focus ignored, the wait for a verdict left out or unbounded,
  work done on the screen's thread, a failure not caught, and so on),
  each failing a test of `ReadAloudTest`; and after the review 7 more on
  the code as it is committed: the stop before the start, another text's
  file opened, the player or the focus request not told that it is
  speech, and, in a build with the pack, another folder, another file
  ending and another key of the list.
- *The screens.* 22 changes at the first review, each failing a test of
  the walk through the app: the button shown before the answer, never
  shown in a gap exercise, not shown with the tiles, shown without a
  file, shown without the feature, the wrong file asked for, the wrong
  line, a verdict played over a reading, a reading over a verdict,
  reading on in the background or after the learner has gone on, the
  lines always shown, the scanned view without buttons, the switch shown
  where no line has sound, the button without a name, the note and the
  sources shown without the pack, the dictionary and the prose reader
  without buttons, the volume keys, the button's name. After the review 7
  more: a card without its button, a line's button without its number or
  counted from 0, the address missing, another voice named than made the
  pack, the passage example without a button, the lines' buttons lost
  when the phone is turned. And for the test on a narrow screen in large
  text 5: a line of verse that does not leave room for its button, the
  same in the scanned view, no button after the answer, none in prose,
  and the prose button standing straight after "Show the English" and
  not at the right edge. Each fails it; the last did not at first, and
  the test now holds the buttons to the right edge.
- *The build's guard.* `-PreadAloudPack` was tried in a copy with one
  sound file taken away, with the list alone, with no list, with a list
  that has no `names` and with `-Pfeatures=none`: it refused each time
  and said why. With Gradle's configuration cache on, a list changed to
  name a sound that is not there was refused too (the reviewer found
  that it was not, as the guard was first written). Without the flag
  each of those states builds as before.

Not every one of the first reviews' 42 changes to the app was repeated on
the final code; the tests they failed are unchanged or stricter.

**The lengths against something independent**: under "Step 1" above. The
measure of the two routes and the trial on lines the word list had not
seen were run again on the final code and gave the figures printed here.

**The database.** The export ended without a complaint. A second export,
from a sentence bank built afresh with the changed reader of LASLA, has
the same rows in every table. Against 1.0-rc13 the database differs in
the two new columns, in the credits (Lewis and Short) and in the stamp
of the code, and in nothing else.

**What eSpeak NG understood.** The program was asked to print how it
parsed what each of the 2,957 texts gives it: in all 16,012 words the
vowels and diphthongs are the ones meant.

**The page.** A test reads it: it plays only files that lie beside it,
names no address of the network, and prints each sentence as the course
has it. The measures on it were made by a program from the sound files.

**The pictures.** I looked at the pictures the tests make of the new
buttons: on a grammar card, under an answered exercise, in a passage in
prose, beside the lines of a poem plain and scanned, in the dictionary,
in Sources, and the four on a screen 320 dp wide with the text at one and
a half times its size. In the first of those four the button stands
whole under the options, at the left; in the other three every button
stands whole at the right of its line, and the long lines break beside
it.

**The walk through the app that reads aloud** was run six times in a
row after the change that cured it, since an earlier version of one check
in it depended on which exercise a lesson happened to begin with and
failed one run in six.

## What the review found

The repository's `code-reviewer` read the diff of each step before it
was committed: five rounds for step 1, five for step 2 and four for
step 3, the last round of steps 2 and 3 being one review of both, so
thirteen reviews in all. It starts each time without this session's
context, reads `REVIEW.md`, and reads and runs but changes nothing. It
cannot hear either.

**Step 1, the lengths: five rounds.**

1. *Fix first.* Four *plaga* carried the lengths of the other word of the
   same letters; *datis* was stored short because a line's own scansion
   was believed unchecked; a word with an enclitic whose host was not
   known fell through to "these letters, whatever word they are". All
   three were mended.
2. *Fix first.* Three rules still guessed, and four stored lengths were
   wrong: neuter *idem* stored as *īdem*, from a gender the export had
   guessed; the adverb *pulcherrime* with the short *e* of the
   adjective's vocative; *fecerimus* in Seneca's prose long on the
   strength of one line of Catullus. Mended. Its smaller points (*Maria*,
   the two lengths of the perfect subjunctive, passages without the
   source's name for a word, the second entries of the word list) are
   under "What is known to be weak" or were mended.
3. *Fix first, and small.* No stored length was wrong. The rule for a
   word without an ending to check could still give an adverb an
   adjective's vocative (*fortissime*, which the course does not have); a
   test on the data now guards it. Nine of the reviewer's 31 changes to
   the code passed the tests; tests were added.
4. *Ship*, with six smaller points: one line the app does not scan is
   read by its own line (Aeneid 1.16, now said above), a test named more
   widely than it checks, three thresholds half pinned, a count in a
   docstring. They were mended.
5. *Ship*, with three nits that did not hold the commit. One is left: a
   sentence in the docstring of `find` in `lengths.py`, because any
   change to that file changes the stamp the database and the pack carry
   and would cost a new export and a new pack.

**Step 2, the voices: five rounds.**

1. *Fix first.* Two short vowels side by side (*deus*, *eum*, *ait*) were
   written so that eSpeak NG read them as its diphthongs: 98 words in 95
   texts, none of them on the listening page. The page said of eSpeak
   NG's licence something that was not so. The test named for the
   authentic text did not look at it. All three were mended, and the
   reviewer's way of finding the first (asking the program what it had
   parsed) became a test.
2. *Fix first.* The mending of the double *i* had made *Troia* wrong by
   the grammar the module names. Mended as the reviewer advised, with the
   prefixes written in the code. Its nits: Piper is not seeded, one pair
   compared two different words in the voice that reads text, captions.
3. *Fix first*, for the wording of the licence text: it named five
   consonants as played from recordings where eSpeak NG's own tables
   show nine and the *r*, two thirds of all consonants spoken, and said
   "every file" where two files have none. Mended in `LICENSE.md`, on
   the page and in decision 2 above, and held by a test. Nine changes to
   the code passed the tests; each is pinned now, and pinning one of them
   showed a weakness the review had not seen: the stress was drawn
   before *-ve* only if the enclitic is written *-ue*. The course's one
   such word (*quidve*) is written so, and no file changed; the rule now
   holds however it is written. The reviewer confirmed every form of the
   course with a consonant *i*, and that the pack and the page are what
   the code makes, byte for byte but for Piper.
4. *Fix first, and small.* A case of the lengths' test (*satis*) had been
   replaced after step 1 was committed, and its mirror was lost; it is
   back as *nemo*. Ten of the reviewer's 44 changes to the code passed
   the tests (names the voice is given for three vowels, the genitive of
   a word in *-ium*, the end of the last line, the line ends and the
   trimming in the script that makes the files, the tool's version in
   the pack's list, the page's table of voices); each is pinned now. The
   licence sentence named *m*, *n*, *l* as made without a recording and
   left out *w* and *j*; they are named, and the test holds the set. It
   read eSpeak NG's phoneme tables again and counted the recorded
   consonants itself (68.4%), made 44 files of the pack and the 40
   eSpeak files of the page again byte for byte, and found the two
   points on Allen and Greenough's section 12 and on eSpeak NG's own
   glide that are in the list below.
5. *Ship.* The closing round read only what had changed after round 4,
   made 29 changes of its own to the code and found each caught, and
   confirmed that the pack is what the unchanged code makes. One
   direction of the rule the *nemo* case holds is still unpinned (a
   vowel the word's own name has mostly long against letters that have
   it short); it gave a case for it, which is in the list below because
   no code was changed after this round.

**Step 3, the app: four rounds.**

1. *Fix first.* The sentences quoted on the grammar cards had no button,
   and nothing said so: 1,130 of 1,261 have sound. They have one now. It
   found no fault in the player, the taking of turns with R8's sounds,
   the names of the files or the Gradle file. Its smaller points (a
   reading stopped while its file is made ready, the lines' buttons
   named alike for TalkBack, the address of eSpeak NG inside a sentence,
   five gaps in the tests) were mended. One was not followed: it would
   have the button under the sentence after the answer; decision 3 says
   why it stands under the options.
2. *Fix first, in the documents only.* This report offered the owner a
   merge without the sound files that would have left two of the
   pipeline's tests failing, and the build's flag would then have built
   an app with a button on every sentence and no sound behind any. The
   offer is made true: the test of the files is skipped when no sound is
   there, and the flag asks for every file the list names. Two loops of
   the new walk could have hung where they should fail; they are
   bounded. Four small untruths in this report were corrected. No picture
   showed the buttons in large text on a narrow screen; a test makes four
   now and holds every button to be whole and in its column. It agreed
   with the place of the button after an answer, and added one thing for
   the device: under a long feedback the button may need a scroll to
   reach.
3. *Ship*, with points in the documents (a count, what the pictures
   show, what the shrunk build holds, how a bundle stores the sound) and
   four in the code, all taken: the guard of the build's flag now reads
   the list so that Gradle's configuration cache sees a changed list, the
   test task names the list as an input, and the test on a narrow screen
   holds the buttons to the right edge and not only to one column.
4. *Ship.* The closing round tried the guard in every wrong state again,
   with the configuration cache and without, tried the declared input in
   a small project of its own, and ran the narrow-screen test against two
   of its faults. Two small things about the guard are in the list below.

**Things the reviews found that are left as they are**, each small:

- In two texts (`s800441569`, `s990454045`, both beginning *aut,*) a word
  that leans on the next stands alone before a comma, and eSpeak NG
  gives such a clause a stress of its own.
- Names that begin like a prefix (*Traianus*, *Seianus*) would be given
  a single *i* by the rule for compounds. The course has none.
- Of the three exceptions to the rule of the stress in Allen and
  Greenough, section 12, the code has two (the genitive and vocative in
  *-i*, and words that have lost a last vowel, like *illic*) and calls
  them "a" and "b", which is not their order in the grammar. The third,
  compounds of *facio* such as *benefacit*, is not in the code; the
  course has no word with sound that it would change. Mending the
  comment would change the stamp of the sounds and cost a new pack, so
  it waits for the next change to that file.
- Where the lengths are worked out, an enclitic is matched as the course
  writes it (*-ue*); one written *-ve* would not be matched there, as it
  was not in the sounds until this review. The course has none written
  so, and a change there would cost a new export and a new pack.
- eSpeak NG adds a glide of its own after a short *i* before a vowel
  (*gratias*, *etiam*: 1,119 words). That is the voice's own rule for
  Latin, not something it is given.
- The closing round's points on the code, left because no code is
  committed that was changed after its last review: a case for the
  lengths' test with *cito* (a last vowel that the word's own name has
  mostly long and the letters mostly short is believed as the letters
  have it; the code does this and no test holds it); the build's flag
  accepts a list whose `names` is empty, and builds a pack with no
  sound; a list that is not what `speak.py` writes (an empty file, a
  list cut short) is refused in Gradle's words and not in the
  project's; two long lines in `pipeline/speak.py`.
- For the neural voices of the listening page two vowels side by side
  and a diphthong are written alike; only eSpeak NG is told the
  difference.
- Five sentences quoted on grammar cards are sentences of another unit
  than the card's (one on a card of 6.04, four on three cards of 7.02).
  That was so before
  this work, `content/` is not part of it, and it was not looked into.

## After the owner's decision of 2026-12-10

The owner read the final message of this work, asked what the GPL is and
what it means here, and then decided two things the same day: the sound
goes under the GPL while the app keeps its licences (decision 2 at the
top), and everything is merged into `main` without waiting for the
device. The owner also said that they cannot judge how Latin should be
spoken. So the listening that the plan asks for can say whether the
voice is pleasant enough to keep; whether it is right still waits for a
Latinist.

What was changed for the licence is listed under decision 2. No sound
file, no vowel length and no code of the player changed. The listening
page was not made again, because Piper's files would come out different:
the one sentence of its table that changed was replaced in place by what
the script now writes, and the test that holds the page against the
script passes.

How it was checked, on the code as committed:

- The app's suite: 105 tests, none failed, the accessibility list empty;
  with `-Pfeatures=none` the same 105; the player's tests in a build that
  carries the pack, 13, none failed. One of those now reads the licence's
  text through the app's assets and holds it against the file in the
  pack.
- The pipeline's suite: 166 tests with the downloaded sources, none
  failed and none skipped; 24 skipped without them. The new test holds
  that the text beside the pack is the GPL's, version 3, as eSpeak NG's
  source carries it, and that `LICENSE.md` names the licence and the
  file.
- All the builds again: `compileDebugKotlin -Pfeatures=none`,
  `assembleDebug`, `bundleRelease`, `assembleRelease -PdebugSigned`, and
  the last three with `-PreadAloudPack`. The two APKs with the pack hold
  `assets/readaloud/COPYING` beside the 2,957 sounds; the two without
  hold neither. The permissions are as before. The sizes are in "What
  each build weighs".
- Each new check was made to fail once: with the licence's text taken
  away, the pipeline's two tests of the pack fail and so does the app's
  test in a pack-carrying build; with one letter of it changed, the
  pipeline's test fails; with the sentence of `LICENSE.md` changed back
  to the terms of the course, it fails.
- One check was widened and should be named: where the repository keeps
  the pack's list without the sound, the test asked that the folder hold
  the list alone, and now lets the licence's text lie beside it. Any
  other file there still fails it; the reviewer tried.
- Left as it is: the build with `-PreadAloudPack` refuses a pack with a
  sound missing, and does not refuse one whose licence text is missing.
  The tests hold the text in place (the pipeline's always, the app's in
  a pack-carrying run); a line in the build's guard would hold it at the
  build too, and was not added, so as not to change the build after its
  review.

What the review found. The reviewer read this change once more than the
thirteen reviews above, and said *fix first, in the documents only*. It
found the code, the tests, the licence file and the page right: the
licence's text is byte for byte the file in eSpeak NG's source at the
commit the module names, the page differs from the committed one by the
one sentence and that sentence is what the script writes, and nothing
else in the repository depends on what the pack's folder holds. It found
wrong or missing:

- three places that still gave the old terms of the sound or still asked
  the owner what the owner had answered: two in the handoff and one in
  `docs/store/release.md`. Mended;
- that nobody had written down what the GPL asks about the source while
  the repository is private. It is now in decision 2, under "What was
  not checked", in the handoff and in `docs/store/release.md`, and it is
  a thing the owner has still to be told;
- that `main` had gained three commits of documents since this work
  began (roadmap items R10 and R11, decisions 15 and 16 of the plan), so
  that the merge joins two versions of the plan and the handoff by hand.
  The decision on the licence is therefore number 17;
- smaller things, mended: a heading here that said both licence
  questions were decided, a sentence of the plan that was not one, the
  owner's reason given in my words and not in theirs, a stale line about
  R9 in the handoff's list of studies, and the widened check, which is
  named above. Left: the build's guard, named above, and one assertion
  of the app's test, which holds the licence's text in the app against
  the file it was copied from and so can fail only if the build alters
  the file (when the text was taken away the test failed a line
  earlier, where the file is opened). The pipeline's test pins the text
  itself.

The reviewer then read the mended documents and the merged plan and
handoff, and said *ship*. It found the merged tree to differ from the
branch only by `main`'s additions about R10 and R11, the code to be the
code that was tested, and no stale statement left about the terms of the
sound, the merge or the state of R9. Its five small findings of wording
were mended in the commit after the merge, which no review has read:
two places in this report that did not say exactly what the owner had
read and been offered, the list above, one sentence of
`docs/store/release.md`, and a line of the handoff broken by the merge.
That makes fifteen reviews of this work in all: thirteen of the three
steps, and two of what followed the owner's decision.

## What was not checked

**Added on 2026-12-12, after [device test 3](device-3.md).** A build with
the pack has now run on a phone (a Samsung with Android 17), debug and
shrunk release. The phone's own record shows a file of the pack playing
at a tap on "Listen" on a grammar card, in a lesson and in the
dictionary, playing again at a second tap, and being cut when the next
exercise comes, when another tab is chosen and when the app goes to the
background; and nothing playing with the phone on vibrate. So the second
and the third item below no longer hold as written, and the first
holds only in part: **the session that did it cannot hear**, but the
owner heard the app and then the page, and chose (decision 4 at the
top). No Latinist has heard anything. Every other item stands. Not
reached on the
phone: the Read tab (its passages are locked there), a poem's lines,
silent and Do Not Disturb, TalkBack, a call. Decision 6 at the top was
met at once: the owner's phone is kept on vibrate, and there the button
did nothing. The owner decided it the same day, and 1.0-rc15 reads the
Latin whatever the ringer is set to. That was seen on the emulator, in
the shrunk release, with the ringer on vibrate, on silent and on sound,
and **not on the phone**, which could no longer be reached: the section
"After the check" of the report on the device says so. The same section
has what the owner said of the voice: "very robotic".

- **Nobody has heard anything.** Not a voice of the page, not a file of
  the pack, not the app. Every statement here about how the Latin sounds
  is a measure or a rule, not a hearing. The voice was chosen without
  being heard.
- **The app has not run on a phone or an emulator** with this work. The
  player was tested against Robolectric's stand-in for `MediaPlayer`,
  which plays nothing. Whether a file of the pack plays on a real device,
  how long the first tap takes, how it sounds through a phone's speaker,
  what TalkBack does with it, and what happens when a call comes in, are
  unknown.
- **The shrunk release build was built and not run.** R8 removes and
  renames code; the build with `-PdebugSigned -PreadAloudPack` was made
  and its contents looked at, and it was started nowhere.
- **No Latinist has checked the vowel lengths or the pronunciation.** The
  lengths were held against the published scansion and against the
  Macronizer's list, which are other people's work of the same kind, and
  the reviewer read several hundred by eye against Allen and Greenough.
  The rules of the pronunciation are from *Vox Latina* as I know it; I
  did not have the book open.
- **The lengths of about 15,000 words were not read by anyone.** The
  reviewer read every word found by putting forms together, by the
  dictionary, by shape and by spelling, and every word that does not
  decline; the words found exactly in the verse, in the tables or by
  their tags were checked by the measures above and by samples only.
- **No question of licence was read by anyone qualified.** The owner
  decided the second of the two at the top: the sound is offered under
  the GPL since 2026-12-10. The first is as open as it was. Whether the
  GPL in fact covers what eSpeak NG speaks, whether a sound made from
  lengths that rest on LASLA (non-commercial) may be offered under it,
  whether an app under other licences may carry such a pack, what
  exactly the GPL asks of someone who hands a pack-carrying build to
  another person, and whether CC BY-SA and CC BY-NC-SA may be combined
  in the lengths: no lawyer has looked at any of the five.
- **The source of the sound cannot be reached by anyone but the owner.**
  The GPL asks that it go with the sound or be offered; it is this
  repository, and the repository is private. The app's Sources screen
  names eSpeak NG's address and no address of the app's own. Nothing was
  built for this: `docs/store/release.md` and the handoff say that a
  pack-carrying build goes to nobody else before the repository is
  public or the source goes with it.
- **The on-demand module for Google Play is not built**, so nothing is
  known about how the pack would arrive on a phone from the store.
- **`pipeline/fetch_voices.sh` was run in part.** Its building of eSpeak
  NG was run from nothing and gave the version named. Its Python
  environment and its large downloads were not run again through the
  script; two small files were fetched by it and matched the ones used.
- **The page was not opened in a browser by a person.** A test reads it
  and holds its sentences against the course.
- **The neural voices were measured a few times each.** Piper draws its
  rhythm by lot and was not given a fixed seed, so its figures move from
  run to run; the page says so.
- **The button under a long feedback.** After an answer the button is the
  last thing of the exercise, above the panel of the verdict. On a small
  screen with a long explanation it may need a scroll to reach; the
  tests scroll to it.
- **Do Not Disturb.** The player asks the phone whether it is set to
  silent or to vibrate. What Android answers while Do Not Disturb is on
  was not tried. (Since 1.0-rc15 the player no longer asks: decision 6
  at the top. What Do Not Disturb does to media on a phone is still
  untried.)
- **Marks the published scansion prints in an unusual way** (a breve and
  an underscore together) are read as the code expects; I did not find
  every such case by eye.
- **Forms put together were tried only on forms of declined and
  conjugated words that the verse has at least twice.**
- **The row order of the table `word` differs between two exports of the
  same tree.** It did before this work; the app looks words up by name.
  It means two exports are not the same bytes, and "nothing else changed"
  was established by comparing rows, not files.
- As before: the app has not been used by a person on a real phone, and
  no Latinist has reviewed the course.

## What the next session does

In this order, on a machine with a device:

1. Check out `main`, which holds this work since 2026-12-10. Build the
   app that speaks:
   `./gradlew :app:assembleDebug -PreadAloudPack`, install it, and run
   `bash .claude/skills/verify/device.sh smoke`.
2. The same for the shrunk build: `./gradlew :app:assembleRelease
   -PdebugSigned -PreadAloudPack`, then
   `bash .claude/skills/verify/device.sh smoke release`.
3. The owner listens, for R8 and R9 together: `studies/sounds/index.html`,
   then `studies/voices/index.html`, then the app (a lesson, a grammar
   card, a passage in prose, a poem with "Listen line by line", a word in
   the dictionary; with the phone on silent and with Do Not Disturb on;
   with music playing; with TalkBack, where the question is whether its
   own voice cuts the reading off).
4. The owner decides what is at the top of this report. If no voice is
   good enough, the item is dropped, as the plan says: `-Pfeatures` without
   `readAloud`, and the lengths stay for their own sake.
5. The merge does not wait for this any more. The plan was that the
   branch is merged only after these steps; the owner had it merged on
   2026-12-10, before them, as with R8. The steps are owed all the more,
   and until they are done the item is built and not done.

# Licence

This repository holds five kinds of thing, and each has its own terms.

| Part | Where | Licence |
|---|---|---|
| The software, the sounds it plays for an answer, and the companion it draws | `app/` (except `app/src/main/assets/content.db` and `app/packs/`), `pipeline/`, `tools/`, the build files, `studies/sounds/`, `studies/avatar/` | MIT, below; for the sounds see "The sounds". Catula, the wolf cub, is drawn by the app's code and was drawn for this app; the page of candidates in `studies/avatar/` is code of the same kind |
| The course | `content/`, and the course's own writing inside `app/src/main/assets/content.db`: grammar explanations, translations, notes, questions, dictionary entries | [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/) |
| The documents | `README.md`, `docs/` | [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/) |
| The Latin read aloud | `app/packs/readAloud/`, `studies/voices/` | The pack: [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/), by the owner's decision of 2026-12-13; each voice of the listening page under its own terms: see "The reading aloud" |
| Texts and data made by others | `corpus/`, and what comes from them inside `content.db` | Each keeps its own licence: see "The work of others" |

In short: you may copy, fork, study and change all of it, and share your
version, as long as you give credit, do not use the course, the texts or
the sound pack commercially, and share what you build on the course
under the same terms.

## The software: MIT

Copyright (c) 2026 Shmuel Shmuel

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) is the work
of the Gradle authors under the Apache License 2.0.

## The sounds: MIT, with the software

The app plays six short sounds, and each is a file of the app:

| File | When it is played |
|---|---|
| `app/src/main/res/raw/sound_right.wav` | An answer is right |
| `app/src/main/res/raw/sound_wrong.wav` | An answer is wrong |
| `app/src/main/res/raw/sound_lesson.wav` | A lesson, a review, a drill or a reading is finished |
| `app/src/main/res/raw/sound_unit.wav` | The lesson that was finished was the last of its unit |
| `app/src/main/res/raw/sound_goal.wav` | The points of what was finished bring the day to its goal |
| `app/src/main/res/raw/sound_stage.wav` | A stage is passed in the placement test |

They were made for this app by the script `tools/make_sounds.py`, and so
were the eighteen candidates they were chosen from, `right-1.wav` to
`stage-3.wav` in `studies/sounds/`. Each is a sum of sine waves that the
script works out: no recording, no sample and no sound file from anywhere
else is in them, so nobody else's terms apply to them. They are part of the
software and are offered under the MIT licence above. Running the script
makes the same files again, byte for byte.

## The reading aloud

The app can read its Latin aloud. The sound is a pack,
`app/packs/readAloud/`: one file for each sentence and each line of a
passage whose words all have their vowel lengths, in each of two voices, a
man's (`readaloud/kokoro-it/`) and a woman's (`readaloud/kokoro-it-sara/`).
Since 1.0-rc17 every build of the app carries it, by the owner's decision
of 2026-12-13 (`docs/PLAN.md`, decision 23), except a build made without
the feature `readAloud`; until 1.0-rc16 only a build made with
`-PreadAloudPack` did.

The files were made by the script `pipeline/speak.py` with **Kokoro 1.0**,
a speech model of 82 million parameters, in its Italian voices Nicola
(`im_nicola`) and Sara (`if_sara`), run with the program **kokoro-onnx
0.6.1**. The model and its voices are published under the Apache License
2.0 (<https://huggingface.co/hexgrad/Kokoro-82M>) and kokoro-onnx under
the MIT licence (<https://github.com/thewh1teagle/kokoro-onnx>). Neither is
in this repository or in the app; `pipeline/fetch_voices.sh` fetches them.
What the voices are told to say, every sound, length and stress, comes
from the course's vowel lengths (`pipeline/phonemes.py`). Until
2026-12-12 the pack was made with eSpeak NG; nothing that eSpeak NG made
is in it now.

What the makers of the model publish about it, as read on 2026-12-12 and
not looked into further:

- The model's weights and its voices are under the Apache License 2.0.
  (As read here, and by nobody qualified, that licence puts no condition
  on what the model speaks.)
- They say the model was trained only on sound that is free to use or is
  no one's: recordings in the public domain, recordings under licences
  such as Apache and MIT, and speech made by the speech models of large
  providers. They credit two sets of recordings under Creative Commons
  Attribution, one Japanese (Koniwa, CC BY 3.0) and one French (SIWIS,
  CC BY 4.0); neither is Italian.
- They do not name the recordings the two Italian voices were made from.
  They say only how much there was: between ten and a hundred minutes
  for each voice.
- The file of the model that kokoro-onnx runs is a conversion of Kokoro's
  own, published by the author of kokoro-onnx. The two voices in it were
  held once, on 2026-12-12, number for number against the files Kokoro's
  makers publish, and were the same; `docs/reports/roadmap-r9-voices.md`
  says how. No script in this repository does it again.

The pack is offered under
[CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/),
the terms of the course, by the owner's decision of 2026-12-13
(`docs/PLAN.md`, decision 20). The app, which carries the pack, asks of
whoever is given it what the course in it already asks: credit, no
commercial use, and the same terms for what is built on it.

It was not always so. The owner decided on 2026-12-10 that the pack is
offered under the GNU General Public License, version 3 or later,
because the pack was then made by eSpeak NG and held short recordings
that are part of that program (decision 17). Nothing that eSpeak NG made
is in the pack now, and the licence of Kokoro and its voices, as read
here and by nobody qualified, puts no condition on what the model
speaks, so the terms of the pack are the owner's to choose. The text of the GPL, which lay beside the files and
went with them into a build, has left the pack. The pack that eSpeak NG
made, which the versions 1.0-rc14 and 1.0-rc15 carried and the history
of this repository still holds, stays under the GPL as it was offered.
One thing more was made and is not on `main`. Of the two commits of 2026-12-12 in
which Kokoro's pack was first made, the first carries the pack's two
lists and the second the sound files the pack holds now, both beside the text of the
GPL, with this file saying that the pack is offered under the GPL until
the owner has decided again. Those commits were on a branch of their own and are not in the history of
`main`: the work came onto `main` on 2026-12-13 as one commit, with the
pack already under the terms of the course, and the branch was deleted
on GitHub the same day at the owner's word (`docs/PLAN.md`, decision
22). What they mean for the terms the owner chose the day after
has not been read by anyone qualified, and is not claimed here either
way.

What the files are made from is in this repository, under the terms of
its own part: the scripts `pipeline/speak.py` and `pipeline/phonemes.py`
(MIT), the course's vowel lengths, and `pipeline/fetch_voices.sh`, which
fetches the model, its voices and kokoro-onnx in the versions it names.
The part of the app that plays the files
(`app/src/main/java/org/latinteacher/app/extras/ReadAloud.kt` and
`ReadAloudViews.kt`) is software like the rest, under the MIT licence.

**One thing about the pack is not settled**, and it is the course's
question and no longer the sound's alone:

- The files are made from the course's vowel lengths, and those are
  worked out from two sources under CC BY-SA 4.0 (the scansion, and Lewis
  and Short) and one under CC BY-NC-SA 4.0 (LASLA) together: see "The
  work of others". Whether sources under those two licences may be
  joined in one annotation has not been read by anyone qualified, for
  the course or for the sound (`docs/reports/roadmap-r9.md`, decision
  1). The second question that report raised, whether a sound made from
  LASLA's data may go under a licence that forbids any restriction on
  commercial use, went with the GPL: CC BY-NC-SA 4.0 is LASLA's own
  licence. Nothing here is legal advice.

The listening page, `studies/voices/`, holds twenty sentences of the
course in each of seven voices, for the owner to choose from. Its files
in the voices `espeak` and `espeak-text` were made by eSpeak NG 1.52.0
(<https://github.com/espeak-ng/espeak-ng>), a speech synthesiser under
the GNU General Public License, version 3 or later, and are offered under
that licence by the owner's decision of 2026-12-10. The licence's text
lies beside them, `studies/voices/COPYING`. The reason:

- The GPL covers what a program produces only where the output is itself
  a covered work. eSpeak NG makes its vowels and *m*, *n*, *l*, *w* and
  *j* (the *v* of *vir* and the *i* of *iam*) from tables of formants,
  but it plays every stop and fricative (*p*, *b*, *t*, *d*, *k*, *g*,
  *f*, *s*, *h*) and the *r*, wholly or in part, from short recordings
  that are part of its data: about two thirds of the consonants spoken,
  in each of the twenty sentences. Whether that makes the files a covered
  work has not been read by anyone qualified to read it. Offered under
  the GPL, the files may be given out whichever way that reading falls.

The other voices of the page were made with tools that have terms of
their own, and those files keep them:

| Voice | Made with | Terms that bear on the files |
|---|---|---|
| `mms` | Meta's MMS Latin model (`facebook/mms-tts-lat`) | CC BY-NC 4.0: non-commercial use only, with credit to the MMS project |
| `piper-it`, `piper-fi` | Piper 1.9.0 (GPL 3.0) with the voices Paola and Harri (MIT; trained on recordings under CC0, Paola from a base model trained on the Hi-Fi TTS recordings, believed CC BY 4.0) | None known beyond credit |
| `kokoro-it`, `kokoro-it-sara` | Kokoro 1.0 with the voices Nicola and Sara (Apache 2.0), run with kokoro-onnx 0.6.1 (MIT) | None known |

None of these tools or models is in the repository or in the app.

## The course and the documents: CC BY-NC-SA 4.0

Copyright (c) 2026 Shmuel Shmuel

The course and the documents are offered under the Creative Commons
Attribution-NonCommercial-ShareAlike 4.0 International licence. The full text
is at <https://creativecommons.org/licenses/by-nc-sa/4.0/legalcode>.

You may copy and adapt them for any non-commercial purpose, teaching and
research included, if you:

- give credit: "Cicero: Learn Latin, conceived and directed by Shmuel Shmuel;
  the course written by Claude, an AI model made by Anthropic", with a link
  to this repository;
- say what you changed;
- share your version under the same licence.

The course was written by an AI model to a person's direction. Where the law
of a country gives no copyright in such writing, these terms ask no more of
you there than the law does.

## The work of others

Nothing here changes the terms of the sources. Each is credited in the app
under "Sources and licences"; `pipeline/modules.json` lists them with the
exact version used, and every row of the sentence bank records which sources
its text and its analysis came from.

| Source | What is taken from it | Licence | Credit |
|---|---|---|---|
| [Perseus Digital Library, canonical-latinLit](https://github.com/PerseusDL/canonical-latinLit) | Latin texts and English translations: `corpus/perseus-dl/`, and the sentences quoted from them | CC BY-SA 4.0 | Text provided by the Perseus Digital Library, Tufts University. |
| [Perseus Hopper](https://www.perseus.tufts.edu/hopper/) | Latin texts downloaded from the website: `corpus/hopper/` | Free to distribute for non-commercial purposes, with the availability statement of each text kept: see `corpus/hopper/catalog.json` and `corpus/README.md` | Text provided by Perseus Digital Library, with the funding named in each text's statement. Original version available for viewing and download at http://www.perseus.tufts.edu/hopper/. |
| [open-bibles](https://github.com/seven1m/open-bibles) | Clementine Vulgate and Douay-Rheims Bible (1899 American Edition): `corpus/vulgate/` | Public domain | Clementine Vulgate; Douay-Rheims Bible, 1899 American Edition. |
| [Ancient Greek and Latin Dependency Treebank 2.1](https://github.com/PerseusDL/treebank_data) | Analysis of words and sentences | CC BY-SA 3.0 US | Syntactic annotation from the Perseus Latin Dependency Treebank. |
| [PROIEL treebank, Latin](https://github.com/UniversalDependencies/UD_Latin-PROIEL) | Analysis of words and sentences | CC BY-NC-SA 3.0 | Syntactic annotation from the PROIEL treebank, University of Oslo. |
| [LASLA corpus, LiLa-linked release](https://github.com/CIRCSE/LASLA) | Dictionary forms and analysis of words; with the scansion below, the vowel lengths of the course's words | CC BY-NC-SA 4.0 | Lemmatisation and morphological analysis from the LASLA corpus, Université de Liège, linked by the LiLa project. |
| [Whitaker's WORDS](https://github.com/mk270/whitakers-words) | Dictionary and tables of endings, used to check forms | Free for any use (William Whitaker's licence) | Dictionary data from WORDS by William Whitaker. |
| [Allen and Greenough's New Latin Grammar](https://github.com/alpheios-project/grammar-allen-greenough) | The grammar the course follows; its worked examples | CC BY-NC-SA 3.0 US for the digital edition; the 1903 book is in the public domain | Allen and Greenough's New Latin Grammar, digitized by the Perseus Project, edited by Dickinson College Commentaries and the Alpheios Project. |
| [Greek and Roman Verse, hypotactic.com](https://hypotactic.com/) | Scansion of the lines of verse, and the vowel lengths of the course's words | CC BY-SA 4.0 | Scansion of the verse, and with it the vowel lengths of the words, by David Chamberlain, hypotactic.com. |
| [Lewis and Short, A Latin Dictionary (1879), Perseus Digital Library edition](https://github.com/PerseusDL/lexica) | Vowel lengths of dictionary forms, for words the verse does not have | CC BY-SA 4.0 | Vowel lengths of dictionary forms from Lewis and Short's Latin Dictionary, text provided by the Perseus Digital Library, Tufts University (http://www.perseus.tufts.edu/). |

The files in `corpus/` were converted from the publishers' XML to plain text
with citations; they carry the licence of their source. The data of the
treebanks, of LASLA, of Whitaker's WORDS, of Allen and Greenough and of Lewis
and Short is not in this repository: `pipeline/fetch_sources.sh` downloads
it. What the app holds from them is the analysis of the sentences it uses
and the vowel lengths of their words, which are an annotation beside the
text and are worked out from the scansion, LASLA, the course's own tables
and Lewis and Short together (`pipeline/lengths.py`). The word list of the
Latin Macronizer (GPL 3.0) is downloaded too. It is used only to check the
scansion and to be measured against the vowel lengths: nothing from it is
in the app. Kokoro, the model that makes the sound of the reading aloud,
and eSpeak NG, which speaks on the listening page, are tools and not
sources: see "The reading aloud".

Because PROIEL, LASLA and the digital Allen and Greenough allow
non-commercial use only, and the Hopper texts likewise, **the app and its
content database as a whole may not be used commercially**, whatever the
licence of the software alone.

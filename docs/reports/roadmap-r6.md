# Roadmap R6: Latin marked as Latin

Version 1.0-rc9, 2026-12-07.

**Added on 2026-12-13.** What is said below of the explanations was not
so until 1.0-rc20: they were shown through the markup, but none of them
marked the Latin it quotes. Since 1.0-rc20 the 87 that quote Latin do
(decision 27 of the plan).

**Added on 2026-12-14.** Nine names of uses quote Latin too ("With
cum", "after timeo, metuo, vereor"), and were unmarked until 1.0-rc21
(decision 28 of the plan). They are shown on the button of an answer,
in the line that names the answer after a wrong one, and in the list of
what is missed most; the last of the three printed its text as it
stood and now goes through the markup like the others.

## What was done

Every piece of Latin on screen now carries its language, the tag `la`. A
screen reader or a braille display is told "this word is Latin" and may
choose a Latin voice or a Latin braille table, if it has one. The English
around it carries no tag and is treated as before.

- **What is marked.** The words of every sentence in a lesson and in the
  reader; lines of verse and their syllables; the Latin answers that can be
  chosen (a form for a gap, tiles for building a sentence, forms for a
  table, the Latin side of a board of pairs, the words to tap in "find the
  word"); the word a question asks about ("What case is *puellam*?"); the
  forms in the tables; headwords in the dictionary, in the note on a tapped
  word and in the list of what was missed most; the example sentences on
  cards and in the dictionary.
- **Italics are Latin.** The course's own texts (cards, explanations, notes
  on words, questions on passages) set Latin in italics with `*...*`. That
  markup now marks the language as well as the slant. So the Latin inside
  an English sentence of explanation is marked word by word.
- **A change that can be seen.** After an answer the app prints what the
  author wrote, the missing forms, or the feet of a line, in bold. These are
  Latin, so they are now bold italics, which is how they get their mark.
  So is the word a question asks about, which was bold. The missing word
  under a gap and the parts of a word with *-que* are in italics for the
  same reason. Nothing else looks different.
- **A fault found on the way.** Seventeen questions on passages offer
  answers that name a Latin word in the same markup, such as `*eum*`. The
  app printed them with their stars. They are now set in italics like the
  rest, and marked. The review of this change found it; the device test
  had not reached such a question.

It is a property of the text and no feature: there is no switch and no
build flag.

## What the emulator showed

The plan said that what is gained "has to be heard on a device first". It
was tried on the emulator of device test 1 (Android 16, TalkBack 16.0,
Google's speech engine in its version of November 2024). TalkBack's log
gives every piece it speaks with the language it speaks it in.

- **Google's speech engine has no Latin voice.** Its list of languages was
  read through: about seventy, from Albanian to Welsh, and no Latin.
- **TalkBack spoke the Latin exactly as before**, as American English: the
  log says `locale=en_US` for *sum*, *ita*, *collega* as for "Not selected".
- **The mark does leave the app.** Compose turns it into the span Android
  uses for a language (seen in the library's code), and a test reads it
  back from what the screen offers a screen reader.
- **TalkBack throws it away.** To find out whether the missing Latin voice
  was the reason, the same words were marked as French for one run, a
  language the engine has: still `en_US`. Then the whole app was given
  French as its language in Android's settings, by `adb`: every text of the
  app, English and Latin alike, came out as `fr_FR`. So this TalkBack, on
  Android 14 and later, speaks a whole window in the window's language and
  drops what an app says about its parts. Its published source says the
  same: where it knows a language for the window, it removes the marks in
  the text and puts the window's language in their place.

So on the emulator, with today's TalkBack, **this change is not heard at
all**. It was made all the same, for three reasons, none of them tested:

- The same source, in its copy of March 2026, lets the marks stand when the
  window is in the phone's own language. A TalkBack built from it would
  try Latin, find no voice in Google's engine, log that, and speak on in
  the language it was using: no worse than now.
- On Android before 14 TalkBack has no language of the window to prefer,
  and by the same source the marks are followed.
- A speech engine with a Latin voice would then be given the Latin as
  Latin. Braille and other reading tools get the same mark.

To mark the language of a part of a text is also what the accessibility
guidelines ask (WCAG 3.1.2), whatever a given screen reader does with it.

## What is not marked, or marked wrongly

- **About twenty English words in italics.** The cards sometimes set an
  English word in italics as a word under discussion: *I*, *you*, *they*,
  *my*, *your*, *our*, *his, her, their own*, *to*, *for*, *of*, *from*,
  *with*, *by*, *not*, *to whom*, *by which*, *in which*, *from which*.
  These are now marked as Latin with the rest: about twenty places among
  some five thousand. Mending it needs a second markup in the course's
  texts and a rebuild of the course, which needs the source texts; they are
  not on this machine.
- **Latin words in the names of uses.** About nine of the course's names
  for what a word is doing quote Latin in plain text: "What is feared,
  after timeo, metuo, vereor", "After quasi or tamquam", "A purpose: ad,
  or causa or gratia". They are shown as answers and in the Practise list,
  unmarked. Mending them also needs the course rebuilt. The review of this
  change found them.
- **Titles of tables** such as "porta, -ae f. gate" mix both languages in
  one line and are left unmarked. Headwords of the dictionary are marked
  whole, with their "f." and "m.".
- **Syllables of a line to scan** are described to a screen reader in a
  sentence of their own ("ar, marked long"), which is plain text and
  carries no mark.

## Checks

- A new test checks that the markup marks the italics and nothing else,
  and that bold italics are bold, italic and Latin with no star left. It
  fills in each of the twenty-nine sentences of the app that this change
  touched (the answers printed after a check, the questions on a form) and
  reads the mark back. The app has twenty-five more sentences that take a
  Latin word and were in italics already; for all of them together the
  test reads `strings.xml` and fails if a word is filled in in bold alone,
  outside the three sentences that print English. Then it plays a first
  lesson and reads, on every exercise, the language of what can be chosen:
  Latin for Latin words and forms, none for English ones. It misses one gap
  on purpose and finds the missing form marked in the line then printed.
  Last it opens a passage as a reader does and reads the answers that name
  a Latin word. The test was seen to fail when a sentence lost its mark.
- The app tests: 73, all pass. The app compiles without its extras.
- On the emulator, with TalkBack on, the log was read for a board of pairs
  and for the words of a sentence, in the build with the mark: the same
  words in the same voice as before it.

## What was not checked

- **Nothing was heard.** All of this is from TalkBack's log and its source.
- **No real phone**, no Android before 16, no other screen reader, no other
  speech engine, no braille display. Whether any engine with a Latin voice
  reads the course well is not known.
- That a newer TalkBack follows the marks is read from its source, not
  seen. Nor is it known what such a TalkBack sounds like when a sentence of
  explanation is cut into pieces at each Latin word.
- **Nobody who knows Latin has reviewed the course.** This item changed no
  Latin.

# Device test 2: the app on a phone, for a few minutes

Version 1.0-rc11, 2026-12-08.

This is the first time the app has run on a real phone: the owner's, a
Power Armor 19 with Android 12 (API 31, 1080 by 2408 pixels, 360 dp wide).
It is also the first Android other than 16 that the app has started on.
The owner installed the debug build by hand, from the file, and said it
opened on the path. A session then drove it by `adb` over Wi-Fi for about
ten minutes: taps, screenshots and the list of what is on screen.
**Nobody has used it as a learner yet, and nobody heard it.** This report
is short because the check was.

## Getting to the phone

This took longer than the check, and the next session should know why.

- **Over the cable, the install failed.** `adb` saw the phone, and short
  commands and a screenshot went through. Sending the app (22 MB) failed
  three times, about fifteen seconds in and with no reason given, and each
  time the phone then showed as `offline` until the owner switched USB
  debugging off and on. One USB controller of the computer reports an
  error, and on some ports Windows did not see the phone at all.
- **Over Wi-Fi it worked, at the second try.** The phone was paired with a
  code ("Wireless debugging", Android 11 and later). At first it refused
  the port its own screen showed; later the same hour it was listening on
  another port and took the connection. The same 22 MB then went over
  Wi-Fi without trouble, so the cable or the port is the likely cause of
  the failed installs, and the phone's installer is not. This was not
  proved.
- The phone turns its screen off after a minute and locks. With the
  owner's yes the screen timeout was set to 30 minutes for the check and
  put back to what it was.

## What works

- **The smoke test of the `verify` skill passed on the phone**, the debug
  build, in 97 seconds; it had only ever run on the emulator. The package
  asks for no permission but its own; the build installed over the one
  the owner had put there; the app started, with its first picture after
  1.2 seconds; the path and its four tabs, the review, the passages, the
  reference and the dictionary (*puella*, "girl") were shown; unit 1
  opened, a lesson showed an exercise, Back asked "Leave now?" and leaving
  went back to the unit; the crash log was empty and no class or method
  was missing.
- **The path was looked at in a picture.** At 360 dp, narrower than the
  emulator's 411, nothing is cut off and nothing lies under a system bar.
- **A lesson is kept when the app is ended in the background**
  ([the report](lesson-kept.md) had seen this on the emulator only). In
  lesson 1 of unit 1, with one pair matched on the board of pairs and a
  second word picked: Home, then `am kill`; the process was gone, and the
  app was opened again as its icon opens it, in a new process. The list of
  what is on screen was the same as before, and the picture too, but for
  an icon in the status bar.
- **The owner's progress was not touched.** No answer was given and no
  exercise finished; after leaving the lesson the path still said "Today:
  0 of 20 XP".
- The only error lines in the log that name the app come from the
  system's own processes (the screen's buffer queue, and an app-lock
  service of the phone's maker), not from the app.

## What was seen and left

- **A matched meaning can grow by a line.** On the board of pairs the
  tick of a matched pair is set after the text. "buffoon, joker" with its
  tick does not fit the chip's width at 360 dp: the tick goes to a second
  line, the chip grows taller, and the chips under it in that column move
  down. Nothing is cut off and the board still works. It is a matter of
  looks, seen in one picture, and was not mended here.

  **Mended the same day, in 1.0-rc12**: see the next section.

## The mend, in 1.0-rc12

The tick or the cross of an answer is now part of the answer's text: it
stands in a place of its own after the last word. Where it can, the place
is joined to that word, so that when the two have no room on the line,
both go down ("buffoon," and under it "joker" with its tick). The button
measures before it joins them: where joining would cut a word or cost
more than one line, the place is left free and goes down alone. Where a
button's width is set from outside (the board of pairs and the three
lists of answers: forms, the questions on a passage, the kinds of
syllable), the place is in the text from the start, empty, so nothing
moves when the verdict comes. A button that is as wide as its text and
is marked (an answer to a gap, a word of a sentence to find) has no such
place: it still grows wider when it is marked, as before, and row 7 of
the handoff's open list still says so of the gap.

**What it costs.** An answer whose last line has no room for the mark
stands a line taller from the start, where before it grew when it was
marked. For a single word that fills its column, that line is empty
until the mark comes. Counted with the fonts of the tests, over the
1,829 words of the dictionary that a board may show (a lesson draws from
fewer) and their 1,737 meanings, in a column of the board:

| Screen and text | Latin words a line taller | Meanings a line taller | of these, the mark alone on its line |
|---|---|---|---|
| 360 dp, text 1.0 (the phone) | 2 | 212 | 2 and 5 |
| 320 dp, text 1.0 | 25 | 266 | 25 and 22 |
| 360 dp, text 1.3 | 67 | 302 | 67 and 48 |
| 320 dp, text 1.5 | 529 | 486 | 529 and 320 |

On the phone the two Latin words are *extraordinarius* and
*impedimentum*. On the narrowest screen with the largest text nearly a
third of the Latin words have the empty line; there the board is long,
and it is so from the start. A screen reader is told what it was told
before, the answer and "right" or "wrong", and not the mark.

The same count showed something older, which this mend neither made nor
mended: at 320 dp with text at 1.5, 174 Latin words and 184 meanings
are wider than a column of the board and are cut between two letters,
mark or no mark. It is now in row 7 of the handoff's open list.

**How it was checked.**

- The app tests are 82 (77 before), all passing; the accessibility report
  is empty; the build without extras compiles; the pipeline tests pass
  (76, 19 skipped).
- A new test lays out every one of those words and meanings by the
  button's own choice (the function that measures, and the text it then
  makes), at text 1.0 and 1.5 and at the widths where a mark does
  the most harm: where the answer only just fits its line, where its last
  word does, and in the columns of a board at 320 and 360 dp. With its
  mark taken away, what is shown must be the plain answer, letter for
  letter, with at most one line more. A second new test holds the three
  cases named here. With the mark always joined, both fail
  ("postremu", "m").
- Those two measure and draw nothing. A third new test draws the board
  itself at 320 dp with text at 1.5 and reads the lines its buttons
  show: *consilium* whole with the mark under it, and "work," over
  "toil" with the mark. It fails when the button shows the other of its
  two texts ("consiliu", "m").
- A new test plays a board of pairs at 320 dp. The board is drawn by
  chance, so the lesson is started again until its board holds the
  longest meaning it can ("buffoon, joker"), which there fits one line
  without its mark and not with it; the test says which meaning it
  expects, so that a change of the lesson's words cannot empty it. The
  place and size of every button is compared before and after each
  pair, and while the cross of a wrong pair on that meaning is showing.
  It fails against the layout as it was, and it fails when the place is
  not kept on the board, both times already at the cross. (In its first
  form, at 360 dp, it failed against the old layout with the growth the
  phone showed, 132 to 204 pixels.)
- A new test asks every question of every passage once at 360 dp,
  answers wrongly, and compares the size of each answer before and after
  the verdict. It fails against the layout as it was, and when the place
  is not kept in that list (an answer of one line grew to two). The lists
  of forms and of kinds of syllable keep the same place and have no such
  test.
- On the emulator, the debug build of 1.0-rc12, with the screen set to
  360 dp wide (`wm density 480`): on a board with "buffoon, joker" a
  wrong pair was tried and then the right one. The list of what is on
  screen gave every button the same place and size all three times, and
  the picture shows the meaning and its tick on one line. At 320 dp with
  text at 1.5 the same board was pictured: "buffoon," and under it
  "joker" with the tick, no word cut. The density and the text size were
  put back. These looks were made before one last change to the app's
  code, the respelling of one character, which alters nothing the code
  does; after it only the tests and the smoke tests were run again.
- The hardest case was pictured by a test written for the look and then
  removed: at 320 dp with text at 1.5, *consilium* is exactly as wide as
  its column. It stands whole, with its tick on the line under it. The
  third test above now holds this.
- The smoke test passed on the emulator in the debug build and in the
  shrunk release; in the release one pair was matched by hand, and the
  buttons of the board kept their places.

**What the review found.** Three versions of the mend were written.

- The first kept a fixed room for the mark beside the text. The reviewer
  found that the test drew its board by chance and passed in four runs of
  nine with the fault present, and that the fixed room would cut long
  words on the narrowest screen with large text; on the emulator at
  320 dp and 1.5, "buffoon," was cut after "buffoo". Also: the handoff
  claimed the mend for every button, the lists of answers had no test,
  and this report did not say what was not looked at.
- The second made the mark part of the text and tied it to the last word
  with a narrow space that does not break. The reviewer measured every
  word of the boards: the tie cut the last letter off five Latin words at
  320 dp with text at 1.5 ("consiliu", "m"), this report said the mark
  was never alone on a line when it could be, and the test of the board
  passed with the place taken off the board, because at 360 dp the new,
  narrower mark fitted after the meaning.
- The third is the one described above. A tie without a width was tried
  first and still cut *consilium* at that one width, which is why the
  button now measures. The new test of all the words then found one more
  fault, in a meaning as short as "I, me": the last word went down and
  the mark further down still, two lines for a mark. A run of the whole
  suite found that the new test, reading the course as the plain tests
  do, left the tests after it without their database driver; it now
  reads the course as the app does. The reviewer found the code of this
  version sound and one thing missing: no test looked at which of its
  two texts the button shows, and with the two exchanged every test
  passed while the board showed "consiliu", "m". The test that draws the
  board was added for it. Smaller things: the joiner was written as an
  invisible character and is now an escape; the test of the board did
  not say which meaning it relied on; a word tile was said to grow when
  marked, and a tile is never marked. A fourth round found nothing more
  in the code or the tests.

## What was not checked

- **No person has used the app.** A session tapped through it for ten
  minutes. Whether the course is pleasant to learn from, and how the app
  behaves over days, is still unknown, and only the owner can say.
- **Only the debug build.** The shrunk release was not put on the phone.
- **No lesson was played to its end and no answer was checked**, so as
  not to write in the owner's record. On the phone only the path, the
  four tabs, the dictionary and one exercise (pairs) were seen.
- **The phone was not turned, and the dark theme and large text were not
  tried.** Each changes a setting of the owner's phone, and was not asked
  for.
- **TalkBack was not switched on.** Nothing has been heard yet, on any
  device.
- **Android did not end the app by itself.** `am kill` was used, as on
  the emulator.
- The owner's own install and the first start after it were not seen by
  a session; the owner reported them.
- One phone with Android 12. The oldest Android the app supports (8) has
  still not been run.
- **The mend was not seen on the phone**, which still has 1.0-rc11; it
  was seen on the emulator and in the tests' pictures only. The numbers
  in "What it costs" are the tests' fonts; a phone's fonts will move
  them a little. For the mend, the dark theme and a turn of the screen
  were not tried, and of the lists of answers none was looked at on the
  emulator: the tests' pictures show them. In the shrunk release no
  lesson was played to its end and no list of answers was seen. Nothing
  was heard on TalkBack; what a screen reader is told was read from the
  tests. A phone set to a language written from right to left was not
  tried.
- **Nobody who knows Latin has reviewed the course.** This check wrote no
  Latin and changed none.

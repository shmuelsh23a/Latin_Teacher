# Device test 1: the app on an emulator

Version 1.0-rc8, 2026-12-07.

This is the first time the app has run on Android itself and not only in the
tests' imitation of it. **It ran on an emulator, not on a phone.** No phone
was connected to the computer. What follows was seen on an emulated Pixel 8
with Android 16 (API 36, 1080 by 2400 pixels, 411 dp wide), the debug build,
driven by `adb`: taps, text, screenshots and the list of what is on screen.
Nobody held it in a hand, and nobody heard it.

## The machine first

The handoff asks that a new machine be proved before anything else.

- **The pipeline tests** pass: 76 run, 19 of them skipped because the source
  texts are not on this machine.
- **The app tests** ran 69, and one failed on the first run: "a review has 4
  exercises". Run three more times it passed each time. The test had asked
  for five exercises at least in the review after a first lesson, and how
  many there are depends on what that lesson happened to teach: five words
  and three forms make one board of pairs, one sentence, one table and one
  form, which is four. The review builder never promised five. The line now
  asks for what it does promise, between one and ten. This is a bound made
  wider, and it is said here because that is a thing to be wary of: the
  reason is that the old bound tested chance, not the app.
- **`gradlew` would not start** after a fresh clone on Windows: git had
  given it Windows line endings. A `.gitattributes` file now keeps the same
  bytes on every machine.
- The debug APK builds (22.0 MB).

## What works

- **First start.** The first picture is on screen 1.7 to 2.5 seconds after
  the icon is pressed, and the course about 3.5 seconds after it; that
  includes copying the course (11 MB) out of the package, which happens
  once. These are times of a debug build on an emulator, and say little
  about a phone.
- **Size.** The package is 22.0 MB, and the app then holds 10.9 MB of data,
  nearly all of it the copy of the course.
- **Placement test, cards, a first lesson, the path.** The test asked its
  eight questions and moved on a stage when they were right. The cards
  read well. Lesson 1 was finished: 15 XP, a streak of one day. After the
  emulator was restarted the progress and the streak were there.
- **Writing a translation.** With the keyboard open the field and the
  "Compare" button stay in view above it, and the keyboard goes away when
  the course's translation is shown.
- **Long texts.** Cards and passages scroll to their end. Fifteen lines of
  Virgil fit the screen's width; on a narrow screen (320 dp) each line of
  verse runs on to a second row and can still be read.
- **Scansion.** Every syllable can be hit: each is 48 dp wide. Marks and
  the bars between feet are drawn where they belong.
- **The dark theme** can be read on every screen that was opened.
- **Landscape** works. It is cramped: a lesson shows three rows of answers
  between the question and the button.
- **Leaving and coming back.** Pressing Home in the middle of a lesson and
  opening the app again shows the same exercise. The back key in a lesson
  asks "Leave now?" first.
- **TalkBack** was switched on and its speech read from its log. After
  "Check" it says "Correct" or "Not quite" by itself, and then the
  explanation. Buttons and tiles are named. See below for what is wrong.

## What was wrong, and is mended

1. **Turning the screen emptied the exercise in hand.** Pairs already
   matched and tiles already placed were gone, though the lesson stayed at
   the same exercise; a translation half written was held in the same way
   and would have gone too. The same happens whenever
   Android builds the screen again, as it does when the dark theme or the
   text size is changed. What the learner has entered now lives with the
   lesson (in the view model) and not with the screen. The card in hand,
   the "Leave now?" question, and in a passage the English and the
   scansion that a reader has asked for are kept too, in the state Android
   saves for a screen, marked so that it is not taken back after the app
   has been started afresh. The note on a word that was tapped still
   closes. A new test builds the screen again on every kind of exercise of
   a lesson, before and after the check; it was seen to fail with the old
   code. Another does the same with a card and with "Leave now?".
2. **A second copy of the app could lie on top of the first.** Started once
   by a plain "open this app" request, as an installer's "Open" button
   sends, and then from the home screen, Android put a new copy of the
   screen over the old one, and the lesson in hand seemed lost until Back
   was pressed. The second copy now steps aside, and a test says so.
3. **The "Leave now?" box was lilac**, and blue-grey in the dark: the
   colours Material uses when a theme does not name them. The theme now
   names them, in its own warm paper colours, for dialogs, switches and
   dividing lines.
4. **The streak card in large text.** At one and a half times the text size
   and more, "2 freezes in hand" broke into as many as five rows in its
   narrow column. In large text the streak now stands above the day's XP,
   each on the full width.
5. **The tab "Reference" was cut off** on a narrow screen (320 dp) in large
   text. A label that does not fit its tab is now set smaller.
6. **"1 constructions."** The sentence under the review button counts words,
   forms and constructions; each now takes its singular.
7. **A dot at the end of the lesson's bar**, which Material draws and which
   looked like a mark to be reached. It is gone, as on the streak card.
8. **The cup over a short syllable** touched the top edge of its syllable's
   box. It hangs a little lower.
9. **The dictionary's search field corrected Latin.** The keyboard's
   automatic correction is switched off for it.

After these changes the app tests were run again: 72 tests, all pass, and
the accessibility check reports no fault. The app was also compiled without
its extras.

All nine were looked at again on the emulator after the change: in
pictures, in the list of what is on screen, and for the last in the
field's settings as Android reports them.

## What was seen and left

- **Android ends the app in the background and the lesson is gone.** When
  the system needs memory it stops an app that is not on screen. Opened
  again, Cicero shows the path: no crash, and every answer already given
  is in the record for review, but the lesson has to be started again and
  nothing says why. Keeping a lesson across this means storing it, which is
  a piece of work of its own. (Done since, in version 1.0-rc11:
  [the lesson is kept](lesson-kept.md).)
- **TalkBack reads Latin with the English voice.** That is roadmap R6.
- **TalkBack is told nothing when the next exercise appears** after
  "Continue". A person using it has to look for the question. This needs
  someone who uses a screen reader to say what they expect; it was not
  changed blind.
- **Leaving the placement test loses a stage already passed.** The
  "Leave now?" box says the session must be started again, so this is as
  designed, but it costs eight questions.
- **Word tiles accept one order.** "As yet there was no use of the horse"
  was marked wrong for an order of the English words that also made sense.
  The exercise has only the course's translation to compare with.
- **A question can be answered from the translation under it.** Asked for
  the person of *possumus*, the screen shows "We cannot." beneath. This is
  a matter for the course's author, not a fault of the device.
- **After the check, a gap's answers shift a little**: the tick makes the
  right one wider.
- **In a line to scan, words are hard to tell apart**: each syllable is
  padded to 48 dp so that it can be hit, and the spaces between words are
  not much wider than those between syllables.
- On a narrow screen at 1.3 times the text size the streak card is still
  side by side, and "2 freezes in hand" takes two rows there.

## What was not checked

- **The app has still not been used by a person on a real phone.** An
  emulator shows layout and behaviour; it does not show how the app feels
  under a thumb, how fast it is on a cheap phone, or how it looks in
  sunlight. One device shape and one version of Android were tried, the
  newest. The app supports Android 8 and later; nothing older than 16 was
  run.
- **Nothing was heard.** What TalkBack says is known from its log, word
  for word, not from a loudspeaker. Its swipe gestures could not be made
  by script; the screen reader was moved with the keyboard's Tab key, which
  is not how a blind person uses a phone.
- **Nobody who knows Latin has reviewed the course.** This test added no
  Latin and changed none.
- Long cards in large text, the reader in large text, and landscape with
  the keyboard open were not looked at.
- The second copy of the app was produced with `adb`, not with a real
  installer's "Open" button.
- That saved state is not taken back after Android has ended the app was
  seen once on the emulator (a card number, not carried into another
  unit). No test covers it, nor the reader's English and scansion across a
  turn.
- That the keyboard no longer corrects Latin was read from the field's
  settings, not tried with a keyboard: text sent by `adb` does not pass
  through one.
- The release build was not installed. That is part of roadmap R7.

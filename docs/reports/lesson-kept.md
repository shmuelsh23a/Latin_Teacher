# A lesson is kept when Android ends the app

Version 1.0-rc11, 2026-12-07.

## What was wrong

Device test 1 saw it and left it: when Android needs memory it stops an app
that is not on screen, and a learner who came back to Cicero found the path
and not the lesson. There was no crash, and the answers already given were
in the record, but the lesson had to be started again and nothing said why.
The owner asked for the lesson to be kept.

## What was done

When the app leaves the screen, Android asks it what to keep, and hands
that back if it has ended the app in the meantime and the learner returns
to it from the home screen or the recent apps. The app now answers with a
note of the lesson in hand, and reads it when it starts.

- `ui/KeptLesson.kt` is new. It writes the note and reads it back: the
  screens under the lesson, the counts so far (answered, missed, the stage
  of a placement test), the exercises still to be answered, and what the
  learner had entered in the one on screen, with its verdict if "Check" had
  been pressed. Sentences, tables and passages are named by their ids in
  the course; what chance chose when the lesson was built (the answers
  offered, the tiles, their order) is written out, so the exercise comes
  back as it was and not as a new draw.
- `AppViewModel` takes what Android kept (`SavedStateHandle`), gives it the
  note each time Android asks, and takes the lesson up once the course is
  loaded.
- **Nothing is added to the stored progress.** The note is not in the
  app's database, and no stored format changed. A lesson is still recorded
  when it is finished and not before.
- A note that cannot be read is dropped, and the app opens on the path as
  it did before: a note of another version of the app, one that names a
  sentence or a word the course does not have, one whose answer does not
  fit its exercise. A note longer than 100,000 characters is not kept at
  all; the longest note of a session as it starts is 2,485.
- `MainActivity` hands the view model what Android kept and nothing else.
  See "What the review found".

The version is 1.0-rc11 (versionCode 21). No dependency was added: the two
libraries used were already in the app. The package still asks for no
permission but the one of its own that androidx adds.

## What comes back, and what does not

The lesson comes back when **Android** ended the app and the learner opens
it again: the same exercise, what was entered in it, the verdict if there
was one, the progress bar, the mistakes so far, and the screen that "back"
leads to. All five kinds of session are kept: a lesson, a review, a drill
on a table, the questions on a passage and the placement test.

It does not come back, and the app opens on the path as before, when

- the learner closes the app from the recent apps;
- the phone is restarted;
- the app is stopped by force in the system's settings, or crashes;
- the app was updated in between (the note names its version).

The box "Leave now?" is not kept: if it was open, the lesson comes back
without it.

## How it was checked

**Tests.** The app tests are 77 (73 before), all passing, and the
accessibility report is empty. The four new ones:

- Every exercise the course can build is written and read back with
  something entered, and compared: every lesson, a drill on every table,
  every stage of the placement test, the questions on every passage, and
  reviews of every word, form, use and item of verse that can come up:
  5,793 notes, of all eleven kinds of exercise.
- Notes that do not fit are refused, each after the same note unchanged
  was read: a sentence or a word that is not there, a tile twice, a kind
  of exercise there is not, another version, a lesson the unit does not
  have, a question with no word to ask about.
- The view model passes the note on unread if Android asks again before
  the course is loaded, keeps nothing once the lesson is left, keeps
  nothing that is too long, and opens on the path for a note it cannot
  read and for a plain text where the note should be.
- A lesson is played through the screen and the app is ended, as the tests
  can imitate it (the state saved, everything destroyed, a new activity and
  a new view model built from the saved state alone), on the first of each
  kind of exercise and on a wrong answer, before "Check" and after. The
  lesson ends with its one mistake counted once, done once, its XP earned
  once. Then the app is started with nothing kept, and with a good note
  sent from outside in the intent: the path each time.

Three of the four new tests were shown to be able to fail, by three
changes made and taken back. With the note thrown away and typed text not
read back, three failed; that was before the mends of the review. With the
guard in `MainActivity` taken out, the play-through failed: the app opened
in the lesson that was sent from outside. With the view model reading the
note without asking its type, the view model's test failed on a plain
text. The test of refused notes was not put to such a change; each of its
refusals follows a reading of the same note unchanged.

**On the emulator** (a Pixel 8 with Android 16; not a phone). Android's
ending the app was provoked: Home, then `am kill`, which stops a process in
the background as the system does, and the app opened again from its icon's
intent. Each time the process had gone and a new one answered.

- The debug build, run twice: before the mends of the review and again
  after them, on the code as committed. Each time the smoke test of the
  `verify` skill passed; then, in a lesson, with a board of pairs half
  done and a word picked, the app was ended: the list of what is on screen
  was the same after as before, and the picture too, but for an icon in
  the status bar the first time and the fading mark of the tap the second.
  Then with a wrong answer checked and its explanation on screen: the same
  picture, but for an icon in the status bar the second time. The lesson
  was then played to its end by a script and was counted once ("Done ×1").
  The script answers badly (68 misses the second time) and its misses were
  not counted against the app's count here; that was done on the release.
- Stopped by force in the middle of a lesson (`am force-stop`), the debug
  build opens on the path, as it should.
- The shrunk release, signed with the debug key, after the mends: the
  smoke test passed. The same two checks in lesson 2, a half-matched board
  with one wrong pair, and a wrong answer with its verdict: both pictures
  the same pixel for pixel, in a new process. The lesson was played to its
  end: 11 misses shown, of which the one made before the app was ended was
  counted once; 10 XP, the day's count going from 10 to 20; the unit then
  shows lesson 2 "Done ×1".
- Started with an extra named `lesson` sent from outside (`am start --es`),
  the release opens on the path.
- The log shows no crash and no class or method that could not be found.
  This matters for the release: Android's library builds the view model
  through its constructor, found by reflection, and R8 keeps that
  constructor by the library's own rule, not by one of the app's.

`./gradlew :app:compileDebugKotlin -Pfeatures=none` passes: the app without
its extras builds.

## What the review found

The reviewer agent read the change against `REVIEW.md`.

**Round 1** said to mend one thing first. Android's library hands a view
model the extras of the intent that opened the screen whenever nothing was
kept, and any app can send such an intent to Cicero. So a made-up note
could have put a lesson, or the end of a placement test, into the learner's
hand from outside, and one tap would have written it into the stored
progress; a text where the note should be would have stopped the app at
its start. `MainActivity` now gives the view model no such extras, the view
model reads only a note of the right type, and tests send both. The same
round asked for stricter reading of a note (a question with no word, a
wrong form of a word that is not there, a lesson the unit does not have,
the version of the app), for two assertions that could not fail to be made
able to or taken out, for reviews to be among the sessions written and
read, and for three comments the change had made untrue. All were done.

**Round 2** read the mends and this report. It found every finding of
round 1 closed and nothing new in the code, and said to mend the report
first: it did not say that the debug build had been run on the emulator
only before the mends (it has since been run again, as said above), and
it miscounted the tests shown able to fail. It also asked for what is
stated here from how Android is documented to work, and not seen, to be
listed as such; for a test that fails if the view model reads a text as a
note; for the four items of syllables among the reviews; and for one
refusal test to choose its exercise by kind. All were done. The reviewer
had said it need not see the code again if only these lines changed, and
only these did.

## Decisions made here, for the owner to see

- **The note is kept by Android, not in the app's database.** That is why
  nothing about stored progress changed and no migration is needed, and
  also why a lesson is gone when the app is closed from the recent apps.
  Keeping a lesson across that would mean storing it, which is a decision
  about stored progress and was not taken here.
- **It is part of the app, not an extra.** There is no switch for it and no
  name in `allFeatures`: it adds nothing a learner could want to be
  without.
- **A note of another version is not read.** After an update the lesson in
  hand is lost once, and no sentence can be shown under another's number.

## What was not checked

- **No real phone.** Everything above was seen on one emulator with the
  newest Android. Nobody held it in a hand. (The day after, the board of
  pairs was seen to come back on a phone with Android 12:
  [device test 2](device-2.md).)
- **Android did not end the app by itself.** `am kill` was used. What a
  phone short of memory does, and how long a maker's own battery saver
  leaves an app, were not seen.
- **What does not bring a lesson back was mostly not tried.** A forced
  stop was. Closing the app from the recent apps, restarting the phone, a
  crash and an update were not: the report states them from how Android is
  documented to work. Coming back through the recent apps was not tried
  either; the app was opened again as its icon opens it.
- On the emulator only a lesson was ended and taken up, in three kinds of
  exercise (pairs, a gap and word tiles). A review, a drill, the questions on a
  passage, the placement test and the other kinds of exercise were taken up
  in the tests, not on the emulator.
- That Android drops the note when the app is updated, or hands it to the
  new version (which then refuses it), was read and not seen.
- An exercise that was scrolled down may come back at its top. This was
  read from the code by the reviewer and not seen.
- The build without extras was compiled, not installed.
- The bundle for the store is built on GitHub when this is pushed; that
  run had not happened when this was written.
- **Nobody who knows Latin has reviewed the course.** This change wrote no
  Latin and changed none.

# A lesson is kept when Android ends the app

**Added on 2026-12-13, with 1.0-rc19.** The owner asked for the lesson to
be kept also when the app is closed from the recent apps, the phone is
restarted or the app is updated (decisions 24 and 26 of the plan). The
section "Kept on the phone itself: 1.0-rc19" below says what was done and
how it was checked; the sections before it tell of 1.0-rc11 and are left
as they were written, so where they say that a lesson is lost in those
three cases, that was true until 1.0-rc18.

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

## Kept on the phone itself: 1.0-rc19, 2026-12-13

**What was done.** The note that the app hands to Android is now also
written to a file, `lesson.json`, in the app's own folder that Android
does not back up (`ui/LessonFile.kt`). It is written each time the app
leaves the screen, which is when Android asks the app what to keep, and
it is taken away at once when the lesson is finished or left. When the
app starts and Android hands nothing back, the file is read, and the
lesson is taken up as before: the same exercise, what was entered, the
verdict, the count of mistakes, the screens under it. **A note from the
phone is tried once**: read or not, it is taken away before the lesson
is shown, and written again when the app next leaves the screen. (One
case apart: when the app left the screen before the course was loaded,
Android was handed nothing and does not ask again, so the note is left
where it lies.) A note
that could be read and then not shown would otherwise end the app at
every start, and the only way out would be to clear the app's storage,
which deletes the progress. (What Android keeps, Android drops by itself
after such an end.) And when a lesson is finished, the note goes before
the lesson is recorded: an app ended between the two has then lost the
end of a lesson, where the other order would bring the lesson back to be
recorded twice.

The note used to name the version of the app, and another version would
not read it. A note on the phone outlives the version that wrote it, so
it now names **the course**: the app sums up `content.db` while it
copies it at the start (the first 16 bytes of its SHA-256), and a note
is read only in the course it was begun in. An update that leaves the
course as it was keeps the lesson; one that changes the course loses it,
once. The note's form went from 1 to 2, and a note of form 1 is left
unread. Whoever changes what an exercise or an answer is made of, what a
field of the note means, or how the course is read from an unchanged
database (the note counts in a sentence's words, a verse's lines and
syllables, a table's rows and cells) raises the form
(`KeptLesson.FORMAT`). That rule is in words only; no test holds it.

The file is written whole or not at all: the text goes to a file beside
it, which then takes its name in one step. Android's own class for this
was tried first and dropped, because the tests run on Windows too, where
it lost every second write; a test showed that.

**The note holds what the learner had entered**, a typed translation
too, and the app's page on privacy said that such a text "is not saved".
The page in the app and `docs/privacy.md` now say what is kept while a
lesson is half done, and the date of the policy is 13 December 2026.
The owner should read both.

In passing, the lines of the screen that ends a lesson are centred where
they wrap (the headline, the missed answers, what is left to review):
the review of 1.0-rc18 had seen one stand to the left.

**What comes back now.** The lesson comes back after the learner closed
the app from the recent apps, after the phone was restarted, after the
app was stopped by force while it was in the background, and after an
update that left the course as it was. It still does not come back when
the app dies **while it is in front** (a crash, a forced stop, a battery
that runs out) and has not left the screen since it was started; if it
had, the lesson comes back as it stood when it last left the screen, and
the exercises since are done again.

**What is recorded when.** A lesson is counted, and earns its points,
once, when it is finished; that did not change, and it was seen. Each
answer is remembered for review as it is given, as it was before lessons
were kept at all (the older part of this report says so). So exercises
that are done again after the app died in front are answered again: the
sentence is counted as shown again, and on a later day the word is
graded again. That is what leaving a lesson and beginning it again
always did.

**How it was checked.** On the computer: the app's 118 tests pass
(`./gradlew :app:testDebugUnitTest`; there were 116). The two new ones
are in `KeptLessonTest`: one plays a lesson, has the app leave the
screen, starts the app anew with nothing from Android three times over,
and sees the note written in the folder that is not backed up and
nowhere else, read and taken away, written again as the lesson moves on,
and gone when the lesson is finished and when it is left; the other
sees a note read whatever version wrote it, left where it lies when the
app is left before the course is loaded, refused and taken away when it
names another course, the form before, or nothing at all, and sees that
what Android hands back is taken before what is on the phone. The
walkthrough test of a lesson that Android ended now also closes the app
in the middle of the next lesson with nothing handed back, finds the
second exercise with what was entered, plays the rest and sees the
lesson done once and the note gone. The test of a note that does not
fit the course refuses a note of another course and one that names
none; its line "a note of another version of the app is refused" was
taken out, since by decision 26 such a note is read. The pipeline's 173
tests pass (24 skip without the sources), and the app without its
extras compiles.

The new tests were seen to fail. By chance first: with Android's class
for the file, the second write was lost on Windows and the test said so.
Then on purpose, with the code put back after each: with the note left
on the phone after it was read, the first test failed where it looks
for it gone; with the file written before it had been looked at, the
second failed where the waiting note must still lie; with a session's
end not taking the note away, the first failed at "a lesson that was
left leaves no note". Not tested: a write that fails (a full phone), a
file left beside the note by a write that was cut short, and the order
of the two steps at a lesson's end.

On the emulator (a Pixel 8 with Android 16; not a phone), with 1.0-rc19
put over 1.0-rc18 and its stored progress, in the second unit's first
lesson. This first run was made before the review, when a note was not
yet taken away on being read; what the review changed was run again and
is told after the list:

- In the debug build, the first board done and two of four word tiles
  chosen: Home. The file was there (1,734 bytes; it had not been there
  before the app left the screen). `am force-stop`, and the app opened
  again: the same exercise with the two tiles chosen.
- The answer finished and checked, Home, and **the emulator restarted**
  (`adb reboot`): the exercise came back with its verdict.
- Home, and **the shrunk release installed over the debug build**: the
  lesson came back in it, so a note written by one build is read by the
  other.
- Five exercises on, the app was stopped by force **while it was in
  front**: the lesson came back as it stood at the last Home, at the
  second exercise, and the five were done again. (With the final code
  the app opens on the path here, because it had not left the screen
  since it was started: the second run saw that.)
- One answer was then missed. With an answer chosen and not checked:
  Home, and the app **removed from the recent apps** (`am stack remove`;
  its process was gone): the exercise came back with the answer chosen.
- The lesson was finished: "+10 XP", "Missed and repeated until right:
  1", and the day went from 50 to 60 XP. Stopped and opened again, the
  app showed the path, and the unit showed "Lesson 1, Done ×1".
- Another lesson was begun, the app sent Home and brought back, and the
  lesson left through "Leave now?". Stopped and opened again: the path.
- The smoke test passed in the shrunk release and in the debug build
  (`device.sh smoke release`, `device.sh smoke`), and in the debug build
  the folder then held `content.db` alone. The crash log was empty.

After the review's changes, in the final code, with a drill on a table:

- In the debug build, one cell filled, Home: the file was there. The
  app was removed from the recent apps and opened: the drill came back
  with the cell filled, **and the file was gone**. Stopped by force in
  front and opened: the path, as "tried once" has it.
- The drill begun again, two cells filled, Home and back in the same
  run of the app: the file was there. The five rounds were played:
  "Drill complete", "+10 XP", the day from 60 to 70 XP, and the file was
  gone as the end was shown.
- Another drill begun, Home, and `device.sh smoke release` run: it
  installed the shrunk release over the debug build, started it, found
  the drill on the screen and **stopped with exit code 2, leaving it
  alone** (see the review, below). The drill was then left, and the
  smoke test passed in the shrunk release and in the debug build. The
  crash log named the app nowhere.

**What the review found.** In round 1 the reviewer found no fault in the code and
four statements that were no longer true: the two privacy texts ("is
not saved"); "nothing is recorded of a lesson before it is finished",
in this report, the plan and two comments; the smoke test's remark that
its cold start ends a lesson, when with this version the lesson comes
back and the walk would have failed on the owner's phone with a lesson
in hand (the script now stops there, a commit of its own made before
this one); and a pointer to a paragraph not yet written. Its smaller
points led to four changes in the code: a note is tried once; the note
goes before a finished lesson is recorded; the file takes its name in
one step also where a file exists, without a second way that deleted
the old note first; and a file too long to be a note is not read. An
assertion that compared a folder with itself now looks through the
app's whole storage for notes.

Round 2 found a fault in the first of those changes. An app that is
opened with a lesson waiting on the phone, and leaves the screen again
before the course is loaded (opened by mistake, a call, the screen
switched off), hands Android nothing; the load then ended in the
background, took the note away, and held the lesson in memory alone, so
that ending the app there lost it. A test had been written to expect the
note gone. The view model now remembers that it was asked too early and
leaves the note in that case, and the test was turned round: the note
still lies there, and a further start takes the lesson up. With the
guard taken out on purpose the test fails. The walkthrough's line "and
its note is gone" could no longer fail for its reason, since the note
had been taken away on reading; the test now has the app leave the
screen and come back before the lesson is finished. And the note had
been written only by the debug build in the second emulator run: in the
shrunk release a drill with one cell filled was sent Home, removed from
the recent apps and opened, twice over, and then opened and sent Home at
once, removed and opened; the drill came back each time.

Round 3 tried the new order of steps again (asked early and then
finished, left, sent Home or ended; Android's own note handed back as
well; two saves before the load; a turn of the phone during the load; a
load that fails) and could not break it, and said the change can go in.
It left three small points. Two were mended in words: decision 26 now
names the one case apart, and a comment says what the code does. The
third is left: one line, which takes away a note that could not be read
when the app was asked early, is held by no test; without it such a
note would go one start later.

**Not checked for 1.0-rc19.** No phone: the emulator only. (Later on
2026-12-13 the shrunk build went on the owner's phone at the owner's
word, with no lesson in hand, and passed the smoke test. Then, at the owner's
word, lesson 1 of unit 1 was opened there, one pair of a matching
exercise matched, the app sent to the background and removed from the
recent apps, which ended its process; opened again it showed the same
exercise with its words in the same order and the pair still matched.
That is one way of ending the app, once, on one phone; a restart of
the phone and an update were not tried there, and the lesson was left
in hand for the owner.) An app left
before the course is loaded was seen in a test; on the emulator the app
was sent Home at once after opening, and whether that came before the
load ended cannot be told. A file that cannot be read, or is too long to
be a note, stays on the phone until a lesson is next kept or ended; it
does no harm and was not tried. The app was
not seen to end because a note could not be shown: no such note can be
made today, and "tried once" is held by the tests only where a note is
read or refused. An update
that changes the course was seen in the tests (a note of another course
is refused and taken away), not as two builds on a device. A phone
switched off in the ordinary way with the app in front was not tried:
the emulator was restarted with the app in the background. How long the
start takes with the summing up of `content.db` was not measured apart;
the app opened as before to the eye. Only a lesson was closed and taken
up on the emulator; a review, a drill, a reading's questions and the
placement test were taken up in the tests of 1.0-rc11, which still
pass, through the same note. The swipe itself in the recent apps was
not made by a finger: the task was removed by command.

## Decisions made here, for the owner to see

(Of these, the first and the third were changed by decision 26 in
1.0-rc19: the note is also kept in a file of the app's own, and it names
the course and not the version.)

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

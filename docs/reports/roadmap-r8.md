# Roadmap R8: sounds for an answer

Version 1.0-rc13, 2026-12-08.

**Heard and kept by the owner on 2026-12-13, and three sounds added
that day in version 1.0-rc18, which nobody has heard**: the section
"What the owner said, and what changed" below. What follows here is the
report as it was written for 1.0-rc13.

**Built and tested, not finished.** This item was built in a session that
ran in the cloud: it could reach no phone and no emulator, and it cannot
hear. So the app with its sounds has been tested on the JVM and has not
run on a device, and nobody has listened to a sound. The owner's ear and a
device come next; what they must do is at the end.

## What was done

The app now makes a short sound when it gives a verdict and when a lesson
ends.

- **Three sounds.** One for a right answer, a mild one for a wrong answer,
  and one for a finished lesson, review, drill or reading. A wrong answer
  costs what it always cost, a repeat at the end of the lesson, and nothing
  more (decision 2).
- **Nine candidates and a page to listen to.** There are three candidates
  for each sound in `studies/sounds/`, and `studies/sounds/index.html`
  plays each from a button and marks the one the build uses. The page is
  opened from disk and loads nothing from the network. **The owner
  chooses.** Until then the build uses the first of each kind, chosen
  without hearing any of them: see "The sounds" below.
- **A switch in Profile**, "Sounds", on by default. Switched off, nothing
  is played.
- **Quiet when the phone is.** Nothing is played while the phone is set to
  silent or to vibrate.
- **A build flag.** The feature is named `sounds` in the list
  `allFeatures` in `app/build.gradle.kts`. `-Pfeatures=none` builds the app
  without it: nothing is played and Profile has no switch.
- **No permission and no library.** The sounds are played by Android's own
  `SoundPool`. The merged manifest asks for what it asked before: nothing
  but the app's own permission that androidx adds.

## The sounds

They are made by `tools/make_sounds.py`, which is in the repository so
that they can be made again. Each is a sum of sine waves that the script
works out; there is no recording, no sample and no file from anywhere else
in them, so they are the app's own, and `LICENSE.md` names them under the
software's licence (MIT). The script asks the machine only for sums and
products, never for a sine or a power, so that every machine writes the
same bytes; a test holds the files in the repository to the script.

| Candidate | What it is | Length | Size |
|---|---|---|---|
| `right-1` (in the build) | Two notes rising, G5 then C6 | 0.22 s | 6.9 KB |
| `right-2` | One note, A5, like a small bell | 0.25 s | 7.9 KB |
| `right-3` | Three quick notes rising, C5 E5 G5 | 0.26 s | 8.2 KB |
| `wrong-1` (in the build) | Two low notes falling, A4 then F4 | 0.26 s | 8.2 KB |
| `wrong-2` | One low, soft note, E4 | 0.22 s | 6.9 KB |
| `wrong-3` | One note sliding down from A4 to E4 | 0.24 s | 7.5 KB |
| `lesson-1` (in the build) | Four notes climbing, C5 E5 G5 C6, the last held | 0.75 s | 23.5 KB |
| `lesson-2` | Two notes, then a chord of C | 0.80 s | 25.0 KB |
| `lesson-3` | Two notes, C5 then G5, the second held | 0.65 s | 20.4 KB |

The sizes are the page's, in units of 1,024 bytes. The three in the build
are 39,492 bytes together and stay in the base install. They are WAV
files, 16-bit, one channel, 16,000 samples a second: the simplest form
there is, written by Python's own library with no encoder, which is what
lets the files be made again byte for byte. A compressed form would be a
quarter of the size and would need an encoder on the machine that makes
them.

**Why the first of each kind.** I judged them the plainest that still
tell right from wrong without a second look. The right sound rises and the
wrong one falls, so the two differ in shape and not only in pitch; a
single note for each would be plainer still, but two single notes are told
apart only by how high they are, which is hard without the other to
compare. The wrong sound is lower, softer (its loudest moment is 0.35 of
what a file can hold, against 0.5) and starts more slowly than the right
one. The lesson's sound is the right sound's idea drawn out: four notes
up. **None of this was heard.** What was measured is below, under "How it
was checked"; a measurement says a sound is short, soft and free of
clicks, and cannot say that it is pleasant.

To choose another candidate, change `CHOSEN` in the script and run it. It
writes the app's three files and the page again, and the test then holds
the new choice.

## How it is built

The streak freeze was the model (the report on R5), and one thing is done
differently, which the plan asks for and the freeze did not need.

- **The core gained one small thing.** The view model says what has just
  happened in a lesson: `Moment.RIGHT`, `Moment.WRONG` or
  `Moment.LESSON_DONE`. It says it to the extras and does nothing else with
  it. Without extras nobody listens.
- **One place for an answer's verdict.** Every kind of exercise reports
  its answer through `AppViewModel.answered`, and the sound is asked for
  there, not in any exercise's view. A verdict is heard when the screen
  shows one, which is when the answer has a result.
- **One place for the end.** The screen that ends a lesson, a review, a
  drill or a reading is opened by one function, `finished`, and the sound
  is asked for there. It goes with the moment, not with the screen: when
  the phone is turned and the screen is drawn again, nothing is played
  again.
- **The feature is in the package `extras`**: `Sounds.kt` (the three
  sounds, the learner's switch, and the player) and `SoundsSetting.kt`
  (the switch in Profile). The core reaches it only through
  `extras/Extras.kt`. Because the sounds have to be made ready when the
  app starts and let go when it ends, `Extras` now hands the view model
  one object, `Extras.Running`, that lives as long as the view model does;
  the switches in Profile are drawn through it. In a build without extras
  it holds nothing.
- **The switch is stored apart from the progress.** The freeze keeps its
  switch in the settings table of the progress database. The sounds keep
  theirs in a small file of their own (Android's shared preferences, named
  `sounds`), as section 8 of the plan asks of what a feature stores. The
  record of progress is the same with the feature and without it, and the
  file may be deleted: the switch is then on again.
- **Nothing of the playing is done on the thread that draws the screen.**
  Making the player, reading the three files, asking the phone whether it
  is silent and playing are all handed to one thread of the feature's
  own. The screen's thread only hands the work over, so a sound cannot
  delay it. One thing is done on that thread, once, when the app starts:
  the learner's switch is read (see the decisions below).
- **A sound that fails is a sound not heard.** If Android gives no player,
  or a file cannot be read, or playing throws, the failure ends inside the
  feature and is written to the log; the lesson goes on in silence.

## Decisions made here, for the owner to see

- **The board of pairs is heard pair by pair.** It gives its verdict as
  each pair is made, so each right pair makes the right sound and each
  refused pair the wrong one, at the moment the tick or the cross appears.
  Its Continue button makes none, since it judges nothing more. A board of
  five pairs therefore makes five short sounds. If that is too much, the
  other way is one sound when the board is complete; it is a change of a
  few lines.
- **A translation the learner judges is silent.** When the words written
  are the course's own, the app marks them right and the right sound is
  played. Otherwise the learner compares and says "I had it" or "I missed
  it": the app has judged nothing, so nothing is played.
- **The placement test: its answers are heard, its end is not.** Each
  answer gets a verdict on screen and so a sound. The end of the test is
  not a finished lesson, and it may be the news that no stage was opened;
  it has no sound.
- **Every finished activity has the lesson's sound**: a lesson, a review,
  a table drill, and a passage read to the end, with questions or without.
- **The sounds follow the media volume.** They are played as game sounds
  (`USAGE_GAME`), so the phone's volume keys set how loud they are, as
  they do for other apps' sounds, and they come out of headphones when
  headphones are in. Android does not silence media when the phone is set
  to silent, so the app asks the ringer mode before each sound and plays
  nothing unless it is normal. The other way would be to play them as
  system sounds (`USAGE_ASSISTANCE_SONIFICATION`): Android itself would
  then silence them with the ringer, but their volume would follow the
  ring volume, which the volume keys do not change inside an app, and on
  phones that give system sounds a slider of their own many people keep it
  at nothing. It is one line in `PhoneSounds.pool`.
- **The volume keys set the media volume while the app is in front.**
  From Android 9 they do so in any app. On Android 8, the oldest the app
  supports, they set the ring volume while nothing is sounding, and one
  press too many would put the phone on vibrate and silence the sounds
  it was meant to soften. So in a build with the sounds the app tells
  Android which volume its keys are for (`Extras.onScreen`). This holds
  whether the learner's switch is on or off; a build without the feature
  leaves the keys as Android has them. I know the behaviour of Android 8
  from its documentation, not from a device.
- **With a screen reader on.** The verdict is already spoken: the box
  with "Correct" or "Not quite" is a live region. Three things were done
  so that a sound does not make it harder to hear. The app asks for no
  audio focus, so nothing that is speaking is stopped or turned down by
  it. While touch exploration is on, which is how an app can tell that
  TalkBack is, the sounds are played at half strength. And an answer's
  sound is about a quarter of a second long. They are not switched off
  for a screen reader's user: a short sound is the quickest verdict there
  is, and the switch in Profile is there for whoever does not want it.
  Whether the sound and the voice get in each other's way has to be
  listened for on a phone.
- **A build without the feature carries none of it.** In the shrunk
  release built with `-Pfeatures=none` the three files are gone and so is
  the code that plays them: the shrinker takes out what nothing reaches.
  That build is 40,780 bytes smaller than the one with both extras. In a
  debug build, which is not shrunk, the files and the code are there and
  unused.
- **The switch is read when the app starts**, on the thread that draws:
  one yes or no from a file of a few bytes, so that no sound can be played
  before the app knows it was switched off. Everything else of the feature
  is off that thread.
- **A sound asked for before its file is ready is not played.** Android
  reads the three files in the background when the app starts. An answer
  given in that first moment would be silent; no answer can be given that
  soon by hand, and it was not timed on a device.
- **No sound when the switch is turned on.** It would let the learner
  hear what they have switched on; it would also speak over a screen
  reader saying "on". Left out.
- **The licence of the sounds is MIT**, with the software. That is a
  default, like the software's own.

## How it was checked

**The machine.** The session's machine was bare: a JDK, no Android SDK.
The SDK was installed from Google's command-line tools (platform 36,
build-tools 35.0.0). Maven Central then refused the machine's requests
for a time (HTTP 429, too many from its address); the libraries came
after waits. One file it went on refusing, with "try again in fourteen
hours": the Android that Robolectric runs the tests against, a jar of
200 MB. **I fetched that jar by hand** from Google's mirror of Maven
Central, compared its SHA-1 with the one Maven Central itself publishes
for it (they agree), put it in the build folder where Gradle would have
put it, and ran the tests with `-x copyRobolectricSdk`, which leaves out
only the task that fetches it. Nothing of this is in the repository, and
Gradle was never run with `--offline`. So the tests here ran against the
same runtime as everywhere else, got by another road.

**Before anything was changed** the 82 app tests and the 76 pipeline
tests (19 skipped, as on any machine without the sources) passed on the
untouched tree.

**After:** 90 app tests pass (`./gradlew :app:testDebugUnitTest`, four
and a half minutes), and the accessibility report is empty, the new
switch included. The same 90 pass in a build without extras
(`-Pfeatures=none`). 81 pipeline tests pass, 19 skipped.
`:app:compileDebugKotlin -Pfeatures=none`, `:app:assembleDebug`,
`:app:bundleRelease` and `:app:assembleRelease -PdebugSigned` all build.

**The new tests.** Eight in the app and five beside the pipeline.

- *A walk through the app* (`AppWalkthroughTest`, now twenty-three): a
  list stands in the place of the phone's player, and the test reads what
  the app asked to hear. On the board of pairs one side picked is silent,
  a refused pair is heard as wrong and each right pair as right, and
  Continue is silent. Through the rest of the lesson choosing is silent,
  Check is heard as right or as wrong, and Continue is silent until it
  ends the lesson, which is heard. Turning the phone on the last screen
  plays nothing. The switch in Profile is on, is pictured, is switched
  off, and a whole lesson is then silent; the switch is in its own file
  and the progress database has no trace of it; switched on, the lesson is
  heard again. Then the flag is set as in a build without the feature:
  Profile has no switch, and a whole lesson asks nothing of the player.
  The volume keys are for the media volume with the feature, and as a
  plain Android screen has them without it.
- *The older walks listen too.* The one that plays a lesson of every unit
  now checks the verdict's sound of every exercise and the lesson's sound
  at each end, and fails if any of the ten kinds of exercise in a lesson
  went unheard. The walks through the passages' questions, the written
  translation and the placement test check theirs; the walk "without
  extras" checks that the switch is gone. The walk in which Android ends
  the app in the middle of a lesson checks that a lesson taken up again
  makes no sound, that a verdict shown again is not heard again, and
  that the next answer is heard by the new run of the app. The three
  tours of the main screens (at the store's size, in the dark, in large
  text) scroll to the switch and picture it, so it is in the
  accessibility check at each.
- *The player itself* (`SoundsTest`, six tests), against the `SoundPool`
  of the test runtime, which records what it is asked to play and plays
  nothing: each sound plays its own file; nothing is played in silent or
  in vibrate mode, and it is played again in normal mode; with touch
  exploration on, the strength is half; the calling thread does no work
  but hand it over; a player that cannot be made, a closed player and a
  failing player stop nothing; the switch silences every sound, is read
  again from its file, and does not create the progress database.
- *The manifest* (`ManifestTest`): the app as built, with what its
  libraries bring, asks for exactly one permission, its own (the one
  androidx adds, which opens nothing).
- *The files* (`pipeline/tests/test_sounds.py`, which CI runs without an
  Android SDK): every sound file in the repository and the page are what
  the script makes, byte for byte; the app plays the chosen candidate of
  each kind and `res/raw` holds nothing else; every candidate is short
  (an answer's under 0.4 s, a lesson's under 1 s), begins and ends at
  nought, is as loud as the script says and no louder, and the wrong ones
  are softer than the right ones; the app's three files are under 50 KB
  together; the page names every candidate, marks the chosen ones, and
  holds no network address.

**Each new test was seen to fail.** For every one I took its cause away
or put a fault in, ran the test, saw it fail with the message that names
the fault, and put the code back. In the app, twenty-one faults:

| The fault put in | What failed |
|---|---|
| The lesson's sound uses the right answer's file | the player's test |
| The ringer mode is not asked | the silent-mode test: three sounds played in silent mode |
| Full strength beside a screen reader | the half-strength test: 1.0 for 0.5 |
| The work is done on the calling thread | the thread test, and "stops nothing": four pieces of work expected in the worker's hands |
| A failure is not caught | "stops nothing": the exception came out |
| A closed player's refusal is not caught | the same test |
| The switch does not silence | the switch test, and the walk |
| The switch is not written to its file | the switch test, and the walk |
| The switch is also written to the progress database | the walk: "absent" expected |
| `INTERNET` added to the manifest | the manifest test, naming it |
| An answer's verdict is not said | the walk, and four older walks |
| Every answer is said, judged by the app or not | the walk (Continue on the board), and the translation walk |
| Right and wrong swapped | the walk |
| A pair's verdict is not said | the walk |
| The end of a lesson is not said | the walk, and the walk of the kept lesson |
| The end of the placement test plays the lesson's sound | the placement walk |
| The build's flag is not asked | the walk, and the walk "without extras": a switch was found |
| The lesson's sound is tied to the screen, not the moment | the walk: heard again when the phone was turned |
| A lesson taken up again says its verdict again | the walk of the kept lesson |
| The volume keys are not set | the walk: the media volume expected |
| The volume keys are set whatever the build has | the walk, in its part without the feature |

And for the files, seven: a byte changed in a candidate; the app's file
swapped for another candidate; a candidate that ends on a step; an app
file 40 KB longer; an address on the page; a stray file in `res/raw`; a
candidate one second long. Each failed the test that names it.

**The permission check that existed** is in the smoke test
(`.claude/skills/verify/device.sh`): it reads the built package with
`aapt2 dump permissions` and fails on any permission that is not the
app's own. It needs a device to run as a whole, so I ran its command by
hand on the three packages built here, the debug APK, the shrunk release
APK and the release without extras: each asks for
`org.latinteacher.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` and
nothing else. The smoke test's check still covers this feature, since it
reads the whole package; `ManifestTest` now makes the same check in the
suite, where no device is needed.

**The packages.** Debug APK 22.1 MB; shrunk release APK 12.5 MB
(12,523,088 bytes); bundle 5.3 MB (5,319,977 bytes; it was 5.2 at
1.0-rc10). In the debug and the release APK the three files are present
and stored uncompressed, which Android needs in order to play a sound
straight out of the package; in the release their names are shortened
and their bytes are the same. The bundle holds them, and its list of
what Google Play must leave uncompressed has `.wav` by default. The
packages Google Play would make from the bundle were not made.

**The page** was opened from disk in a headless Chromium: nine buttons,
each file loads and has the length the table gives, the three in the
build are marked, no request leaves the machine, no error. A headless
browser hears no more than I do.

**The sounds were measured, not heard.** For each candidate: the pitch of
each note is the one intended; the first and last sample are nought, so
none begins or ends with a click; the loudest moment is 0.5 of full
scale, 0.35 for the wrong ones; no step between two samples is larger
than a sine of that pitch and loudness makes.

**The pictures** of Profile with the new switch were looked at, from the
run with both extras: at the ordinary size
(`app/build/outputs/screens/36-profile-sounds.png`) the switch stands
under the streak freeze with its label and four lines of explanation;
in large text (`a11y-large-profile-sounds.png`) the explanation takes
five lines. Nothing is cut in either. As in the rows above it, the
explanation runs close up to the switch.

## What the review found

The repository's reviewer, which reads `REVIEW.md` and had not seen the
work being done, went over the whole change twice before anything was
committed.

**Round one** found no fault in the Kotlin, the script or the tests, and
four statements in the documents that were not true:

- This report said the switch's explanation takes three lines; the
  picture shows four. (And the picture then on disk was from the run
  without extras.) The paragraph now says what each picture shows and
  from which run.
- It said nothing is done on the thread that draws, and further down
  that the switch is read there. The first now says "nothing of the
  playing" and names the exception.
- It said nothing in the feature is found by its name. One thing was: a
  map keyed by the three sounds asked Java for the list of them by
  reflection. Android's own rule keeps that through shrinking, so it
  would have worked; a plain map is used instead, and the sentence is now
  true.
- The release notes still gave the bundle as 5.2 MB.

It also raised nine smaller things, and each was acted on:

- **The volume keys on Android 8** set the ring volume, not the media
  volume, so the keys would not have changed the sounds there. Mended
  (`Extras.onScreen`) and tested both ways.
- The walk in which Android ends the app did not listen. It does now.
- The script used Python's own `sum`, which adds differently from Python
  3.12 on. The bytes were the same under 3.11, 3.12 and 3.13 all the
  same; the sum is now a plain loop, so that they are the same by
  construction.
- The report's table and the page gave sizes in two kinds of KB.
- One assertion in the player's test could not fail; it was replaced by
  one that can, and seen to.
- A test that makes view models by hand started the real player on a
  real thread and never closed it. It is given a silent one.
- The switch was not pictured in large text. The three tours now scroll
  to it and picture it.
- `.gitattributes` did not name `.wav` as binary.
- The privacy policy's list of settings named two of them; it had
  already left out two switches and would have left out this one, the
  first setting kept outside the progress record. It now names the
  switches.

It noted one thing that was there before: in Profile an explanation runs
close up to its switch. Left as it is.

**Round two** read the fixes and the new code, confirmed each, and found
nothing that matters: three small things (an assertion that could not
fail, a spare screen left open in a test, a name in the script that hid
a module's), all mended and the tests they touch run again. It noted that
large text is pictured at 411 dp and not at 320 dp, which is under "What
was not checked".

Both rounds said what this report says: the change has not run on a
device.

## What the owner said, and what changed: 1.0-rc18, 2026-12-13

The owner has had the app with its sounds on the phone since
2026-12-12. On 2026-12-13 the open questions of this report were put to
the owner as cards, and each was answered (decision 24 of the plan):

- **The three sounds:** "They will do." They are kept as chosen on
  paper, `right-1`, `wrong-1` and `lesson-1`. R8 has been heard.
- **A sound at every pair of the board:** yes, as it is.
- **The placement test:** its answers keep their sounds, as they are.
- **The phone on silent:** "use media sound as indicator and not ringtone
  sound". Asked whether that holds for these sounds as it does for the
  reading aloud, the owner chose "Yes, media volume alone".
- **More:** to "can we add some more?" the owner chose "More moments with
  a sound": new sounds for things that were silent, "for example a unit
  finished, a streak day reached, or a stage passed in the placement
  test".

Two things were built from that, in version 1.0-rc18.

**The media volume alone decides.** The app no longer asks the ringer
before a sound: the line in `PhoneSounds.play` is gone, and with it the
decision of this report that a silent phone is a quiet app. The sounds
are played as before, as game sounds at the media volume, with no audio
focus and at half strength beside a screen reader. The switch in Profile
turns them off, and its text says that they follow the media volume
alone, on silent and on vibrate too. The test that held the old rule,
`thePhoneIsQuietWhenItIsSetToSilentOrToVibrate`, was turned round and
is now `thePhonePlaysWhateverTheRingerIsSetTo`: a check was changed
here, and it was changed because the owner changed what is wanted, not
to make it pass.

**Three more moments have a sound of their own** (decision 25):

| Moment | When | The file | Length |
|---|---|---|---|
| A unit finished | The lesson that ends was the last of its unit still to be done. The screen at its end says "You have finished this unit." under the unit's name | `sound_unit.wav` (`unit-1`: four quick notes climbing into a held chord) | 1.12 s |
| The day's goal reached | The points of the lesson, review, drill or reading that ends bring the day from under the goal set in Profile to it or past it | `sound_goal.wav` (`goal-1`: two short notes and a bell above them) | 0.62 s |
| A stage passed in the placement test | The learner goes on from the answer that was the sixth right one of the stage | `sound_stage.wav` (`stage-1`: two notes, a wide step up, the second ringing) | 0.48 s |

- **The end of a lesson makes one sound and never two.** The unit's
  comes before the goal's, and the goal's before the lesson's own. A
  lesson that both finishes a unit and reaches the goal makes the unit's
  sound alone.
- **A unit is finished once.** Done again, its last lesson has the
  lesson's own sound, and the screen does not say that the unit is
  finished.
- **The goal is reached once a day.** The lessons after it have the
  lesson's sound again.
- **The placement test still ends in silence when it ends on a stage
  not passed.** A test that ends because its last stage was passed ends
  with that stage's sound.
- **"A streak day reached" became "the day's goal reached": the
  session's change to one of the owner's examples, for the owner to
  see.** In this app a day counts for the streak with its first point,
  so a sound for the streak day would be heard at the first lesson of
  every day in place of the lesson's own, and a learner who does one
  lesson a day would never hear the lesson's sound again. The day's
  goal is a moment the screen already shows, as the bar that fills. If
  the streak day was meant, it is a change of a few lines in
  `AppViewModel.finished`.
- **Nine more candidates** are on the page `studies/sounds/index.html`,
  three for each of the three new sounds, and the build plays the first
  of each. That choice was made on paper, as the first was: **nobody
  has heard any of the nine.** By decision 14 the owner listens before
  they are kept. The page now says which sounds were heard and kept and
  which were not.
- The app's six files are 110,664 bytes together (the three were
  39,492), and stay in the base install. The two heard at every answer
  are still the shortest. The pipeline's test of their size held the
  three under 50 KB; its bound was moved to 120 KB for the six, and it
  now also holds each of the two answer sounds under 10 KB.
- The line in Profile was first written at six lines of small print; it
  was cut to five after it was seen on the emulator.
- **The screen that ends a lesson now scrolls above its button.** The
  review reckoned that the new line would leave "Continue" too little
  room on a small screen in large text. A test was written for a screen
  320 dp wide and 568 dp high at text size 1.5, with a unit finished and
  one answer missed, and it failed: "Continue" was 33 dp high. What the
  lesson brought now stands in a part of the screen that scrolls, and
  the button keeps its place and its size under it; the test passes
  (`aFinishedUnitInLargeTextOnANarrowScreen`).

**How it was checked.** On the computer: the app's 116 tests pass
(`./gradlew :app:testDebugUnitTest`; there were 114. Of the two new
ones, `aFinishedUnitAndTheDaysGoalHaveSoundsOfTheirOwn` plays the first
unit through and names the sound of each lesson's end, then a second
day, a unit whose last lesson also reaches the goal, and a build
without the sounds; the other is the test of the narrow screen above.
The walkthrough's helper that plays a session to its end no longer
names the lesson's sound outright: it works the sound out from the
points before and after and from what the screen says, and refuses a
finished unit after anything but a lesson. The tests of a review, a
drill and a reading name theirs outright: the lesson's sound for the
review and the reading, the goal's for the drill that brings the day to
20 points); the placement test's own test now expects the stage's sound at
each sixth right answer and silence at a test failed; the pipeline's 173
tests pass (24 skipped), and hold the eighteen candidates, the page and
the six files to the script; the app compiles without its extras
(`-Pfeatures=none`). The accessibility report is empty.

On the emulator (Android 16), in the debug build of 1.0-rc18, with the
ringer first set to silent (the emulator's own setting, read before and
put back after): the smoke test passed; then the last lesson of unit 1
still to be done was played to its end. The phone's own record of
players (`dumpsys audio`) shows one start for a wrong pair, one for
each of five right pairs, one for each of eleven right answers and one
at the end: eighteen for eighteen moments, all with the ringer silent.
The sound system's record (`dumpsys media.audio_flinger`) gives the
length of each: 3,520 samples for a right answer (0.22 s), 4,160 for
the wrong pair (0.26 s), and 17,920 at the end (1.12 s), which is the
unit's sound and not the lesson's. The screen said "You have finished
this unit.", and the path then offered unit 2. That lesson also brought
the day from 10 points to 25, past the goal of 20, and one sound was
played, the unit's. With the switch in Profile off, a wrong and a right
pair started nothing. With the daily goal set to 30 (and put back to 20
after), a lesson done again brought the day from 25 to 35, and its end
was 9,920 samples long (0.62 s): the goal's sound. In the placement
test the sixth right answer was followed, on "Continue", by a sound of
7,680 samples (0.48 s): the stage's. The test was then left, which
records nothing. The shrunk release of 1.0-rc18 passed the smoke test
on the same emulator, holds six sound files, and played the right and
the wrong sound on a board of pairs. After the end screen was made to
scroll, the shrunk release was built again and put on the emulator: a
review played to its end showed "Review complete" in the middle of the
screen with "Continue" at its foot, as before, and ended with the
lesson's sound (12,000 samples; the day's goal had been reached
already); the smoke test passed again. The crash log was empty
throughout.

## What was not checked

**Added on 2026-12-13, with 1.0-rc18.** The owner has heard the three
sounds of the first build in the app, on a phone, and keeps them: the
second item below no longer holds for those three. It holds in full for
the three sounds added in 1.0-rc18:

- **Nobody has heard the three new sounds, or their nine candidates.**
  A session measured them: short, no louder than the others, no click.
  Whether the unit's sound is too long or too proud at 1.12 seconds,
  whether the goal's and the stage's are told apart from the lesson's,
  and whether six sounds are too many, are for the owner's ear.
- **The three new sounds were not reached in the shrunk release.** On
  the emulator they were seen in the debug build. The shrunk release
  passed the smoke test, holds the six files and played the right and
  the wrong sound; a unit finished, the goal reached and a stage passed
  were not played in it.
- **1.0-rc18 has not run on a phone.** It ran on one emulator. The
  owner's phone has 1.0-rc17, where the sounds are still quiet on
  vibrate, which is how that phone is kept. (Later on 2026-12-13 the
  shrunk 1.0-rc19, which holds all of 1.0-rc18, went on that phone at
  the owner's word and passed the smoke test. Then, at the
  owner's word, one pair of a matching exercise was matched rightly
  and one wrongly with the ringer on vibrate and the media volume at 6
  of 15: the phone started the right sound and then the wrong one,
  each told by its length. The three new sounds were not reached
  there, and what was heard only the owner can say.)
- **The ringer was set to silent on the emulator, not to vibrate and
  not to "Do not disturb"**, and not on a phone. Headphones, a
  Bluetooth speaker, a call and music playing were not tried, as
  before.
- **With TalkBack on, the end of a lesson now has a longer sound** at
  half strength while the screen reader reads the new screen. That was
  not listened to.
- A day's goal reached by a review or a reading was not played, in a
  test or on a device: the tests reach it by a lesson and by a drill,
  and the code is the same for all four. On the emulator the goal was
  reached by a lesson.
- The new line "You have finished this unit." was seen on the emulator
  at the ordinary text size on one screen. In large text on a narrow
  screen, where the end screen now scrolls, it was seen in a test on
  the computer and its picture, and on no emulator and no phone.

**Added on 2026-12-12, after [device test 3](device-3.md).** The app with
its sounds has now run on a phone (a Samsung with Android 17), in the
debug build and in the shrunk release, and the phone's own record shows
the answer's sound starting once with each verdict and once at the end
of a lesson, nothing starting with the switch in Profile off, and
nothing starting with the phone on vibrate. So the first and the fourth
item below no longer hold as written, and of the third, vibrate was
seen. **The session that did it cannot hear, and what the owner heard is
not written down yet**: every other item stands, the second above all.

- **The app with its sounds has not run on a phone or on an emulator.**
  Not the debug build and not the release. Everything above is the JVM.
- **Nobody has heard a sound.** Not the nine candidates, not the three in
  the build. Whether they are pleasant, whether right and wrong are told
  apart at once, whether the wrong one is mild enough, whether the
  lesson's sound is too long or too proud: all of it is for the owner's
  ear. The choice of `right-1`, `wrong-1` and `lesson-1` was made on
  paper.
- **Silent mode was not tried on a device.** The test sets the test
  runtime's ringer mode. What a real phone reports in silent, in vibrate
  and in "Do not disturb", which differs between makers and Android
  versions, was not seen. Nor was it tried with headphones or a Bluetooth
  speaker, or during a call or while music plays.
- **The shrunk release was not run.** It was built, and its permissions
  and its three sound files were read out of the package. The tests do
  not see the shrunk build (the report on R7). Nothing in the feature is
  found by its name, which is what shrinking breaks; but that is
  reasoning, not a run.
- **Whether a sound comes in time.** A test cannot say that the sound
  comes with the verdict rather than a moment after it, nor how five
  sounds in a row on the board of pairs feel.
- **TalkBack was not listened to.** That the sound is played at half
  strength beside it was tested; whether sound and voice get in each
  other's way was not heard. Touch exploration is what the app asks
  about: a screen reader that does not use it would get full strength.
- **The new switch at large text on a narrow screen.** It is pictured in
  large text at 411 dp, not at 320 dp, where the rows above it are not
  pictured either.
- **The oldest Android the app supports** (8.0) was not tried; the player
  used has been in Android since version 5. That its volume keys would
  set the ring volume without the line added for them, and set the media
  volume with it, is from Android's documentation.
- **The build on GitHub had not built this when the report was
  written.** It runs on pushes to `main`, and the work was on a branch;
  the merge starts it. The test of the sound files there will run on
  whatever Python GitHub has; the script uses only sums and products so
  that the bytes cannot differ, and that claim was tested on one machine,
  under Python 3.11, 3.12 and 3.13.
- **The Android runtime for the tests was fetched by hand**, as told
  above. Its checksum is Maven Central's own; a local session will fetch
  it the ordinary way and should see the same 90 tests pass.
- **The app has still not been used by a person on a real phone**, and
  **nobody who knows Latin has reviewed the course.** This item added no
  Latin and changed none.

## What the next session does

The branch was merged into `main` on the day it was built, at the
owner's word and before the device check that was first meant to come
before the merge. Nothing under "What was not checked" is changed by
that. On the owner's computer:

1. Install the debug build on a device and run `bash
   .claude/skills/verify/device.sh smoke`; build the shrunk release
   (`./gradlew :app:assembleRelease -PdebugSigned`) and run `bash
   .claude/skills/verify/device.sh smoke release`.
2. Play a lesson by hand in each and go down the list in the handoff:
   a sound at all; with the verdict; silent, vibrate and "Do not
   disturb"; the volume keys; the switch, kept after the app is closed;
   the phone turned on the last screen; TalkBack.
3. **The owner listens**: to `studies/sounds/index.html`, then to the
   app, and chooses, or asks for others.
4. Then this report's last section is brought up to date and R8 is
   marked done in the plan.

**Since 2026-12-13** steps 1 and 3 are done for the first three sounds,
and the plan says so. What is left is in the section "What the owner
said, and what changed" and at the head of "What was not checked": the
owner listens to the nine new candidates and to the app, 1.0-rc18 is
put on the phone when the owner says so, and of step 2 "Do not
disturb", the volume keys, the switch kept after the app is closed and
TalkBack are still to be tried on a phone.

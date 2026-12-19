# Roadmap R12: a companion, Catula the wolf cub

Version 1.0-rc23, 2026-12-19, on the branch `claude/practical-knuth-8qqnlh`;
on `main` since the same day at the owner's word, with 1.0-rc24 (see
"The owner's answers", at the end).

**Built and tested, not seen on a device.** This item was built in a
session that ran in the cloud. It could reach no phone and no emulator
(the machine cannot run one), so the app with Catula has been tested on
the JVM and looked at in the pictures the tests save, and has run on no
device. **Nobody has seen her move, and nobody has seen the widget on a
home screen.** What a device and the owner must do is at the end.

## What was asked, and what the owner chose

The owner asked for "a cute avatar and animations for in game and android
widget". Four candidates were drawn on `studies/avatar/index.html`, each
in five moods and in a widget: Catula, a wolf cub; Anser, a goose of the
Capitol; Pullus, an eagle chick; Tiro, a small scribe. The owner said:
"Let's go with catula. Just improve the wreath. It's not consistent". The
wreath was drawn again as the icon's is (decision 29): two branches,
leaves of one size in pairs, one turned out from the stem and one in, a
single leaf at each tip, and the dark line about each leaf that the rest
of her has. This is decision 30 of the plan.

## What was done

- **Catula in the app.** She stands in three places.
  - *On the path*, beside the app's name: she waits.
  - *In a lesson*, at the end of the bar: at a right answer, a right pair
    or a stage passed in the placement test she hops once with her arms
    up and three sparkles about her (0.9 seconds). At a wrong answer she
    tilts her head under a thought with a question mark (2 seconds). She
    is never sad or cross, and nothing is taken from the learner
    (decision 2).
  - *At the end* of a lesson, a review, a drill or a reading, above the
    words: three jumps with her arms up while twelve laurel leaves, gold
    and red, fall past her (4.3 seconds), and then she stands and is
    glad. It is the same whatever the end brought.
  - **Not at the end of the placement test.** She sits beside its bar as
    in a lesson, but the screen that says where the learner is placed is
    another screen and has nobody on it; and the hop for the last stage
    passed is not seen, because that answer leaves the lesson's screen.
    The reviewer found this; it was left as it was, for the owner to say
    whether she belongs there. (The owner said so the same day: since
    1.0-rc24 she stands on that screen and is glad. See the end.)
  - Wherever she is she breathes and wags her tail, and where her eyes
    are open she blinks about every four seconds (glad, her eyes are
    shut in a smile, and she does not blink).
- **Her widget for the home screen**, "Cicero: streak and goal". Two
  cells by two it shows her over the streak. From 215 dp of width, which
  is meant to be three cells, it shows her beside the streak and the
  day's points ("Today: 8 of 20 XP") with their bar; and from 150 dp of
  height also one line on what the day still wants ("A lesson today keeps
  the streak", "A lesson today begins a streak", "12 more XP to the day's
  goal", "The day's goal is reached"). She is
  **asleep** until the day's first points, **awake** while the goal is
  being reached, and **glad**, arms up, once it is. A tap opens the app
  as its icon does. It follows the phone's light and dark theme. A screen
  reader says it as one sentence: "12 day streak. Today: 8 of 20 XP."
- **A switch in Profile**, "Catula, the wolf cub", on by default.
  Switched off, she is in none of the app's screens. A widget the learner
  placed stays where it is: it is taken from the home screen as any
  widget is.
- **Where the phone is set to show no animations** (Settings,
  Accessibility, "Remove animations") she stands still: her face still
  changes at an answer, with the sparkles or the question mark beside
  her, and nothing hops, wags or falls. The widget, brought up to date
  on such a phone, shows her with her eyes open and lays nothing over
  them to blink.
- **A screen reader passes her by.** She is a picture of what the screen
  already says in words ("Correct", "Not quite", "Lesson complete"), and
  she cannot be tapped.
- **A build flag.** The feature is named `companion` in the list
  `allFeatures` in `app/build.gradle.kts`. `-Pfeatures=none` builds the
  app without her: nobody is drawn, Profile has no switch, and the widget
  is switched off in the manifest, so that the home screen offers none.
- **No permission and no library.** The merged manifest asks for what it
  asked before. The app gained one picture file, the one the home screen
  shows where widgets are chosen (35,112 bytes); a test holds it
  to the widget as it is drawn.

## How it is built

- **She is drawn by code, not from a picture.**
  `extras/CompanionDrawing.kt` draws her from ovals, a few curves and the
  leaves of her wreath, in a space of 200 by 200, shape for shape as the
  page of candidates draws the one the owner chose. A `Pose` says how she
  stands at one moment (eyes, mouth, how far off the ground, the angle of
  the head, the arms and the tail, and which of four effects are drawn),
  and `Poses` holds her poses and her three movements as functions of
  time. So she is sharp at any size, the app carries no frames of
  animation, and a movement is changed by changing a number.
- **In the app** (`extras/Companion.kt`) Compose moves her: three
  endless movements for the breath, the blink and the tail, and one that
  runs once for an answer or an end. They are read where she is drawn, so
  a breath draws her again and builds no part of the screen again.
- **What happens in a lesson reaches her the way it reaches the sounds**:
  the view model already tells the extras of each moment (`Moment`), and
  `Extras.Running.mark` now hands it to her as well. The core gained
  three lines, one in each place she stands (`Extras.OnPath`,
  `Extras.InLesson`, `Extras.AtTheEnd`), and the top of the path was laid
  out again so that there is room beside the name; without her it is as
  it was. No core screen names her.
- **The widget** (`extras/CompanionWidget.kt`) is made with Android's own
  classes for widgets. Google's newer library for them, Glance, rests on
  WorkManager, which adds permissions to the app, and this app asks for
  none. Android draws a widget for the app and runs none of the app's
  code while it is shown, so she cannot hop there. Her picture is drawn,
  by the same code that draws her in the app, each time the widget is
  brought up to date. **Her blink is the one thing that moves**: her
  open eyes lie as a picture of their own over a picture of her without
  them, twice, in a part of the layout that turns from one to the other
  every 4.2 seconds, and each turn closes and opens them once. Her
  picture there is a tenth higher than wide, so that the line of her eyes
  is its middle and the eyes close about their own line wherever the
  picture is fitted in.
- **When the widget is brought up to date:** when the app leaves the
  screen, by which time whatever was done in it is recorded; soon after
  midnight, of which the widget asks Android to tell it by an alarm that
  wakes nothing and needs no permission (Android may send it up to ten
  minutes late, and a phone asleep at midnight is told when it next
  wakes, so the day before can show for a while); when Android asks,
  which is when the widget is placed, after a restart, and four times a
  day at most; and when it is made wider, narrower, taller or lower.
  With no widget on the home screen nothing is read, drawn or asked for.
  **Nothing tells it that the clock or the time zone was changed**: after
  a journey it can be hours behind until the next of these.
- **Which layout it takes** is read from the two sizes Android gives a
  widget: the narrow and high one of an upright home screen and the wide
  and low one of a home screen on its side. Where the two ask for
  different layouts the widget hands Android both, with one set of
  pictures between them, and the home screen takes the one for the way
  it is held; the app is not asked how it is held itself, since a
  launcher and the app need not agree. What sizes real launchers report
  was not seen.
- **It reads the record of progress and writes nothing to it.** The
  streak is counted by the rule the app itself counts it by, the streak
  freeze included where the build and the learner have it. Her switch is
  kept in a small file of its own (`companion`), like the switch of the
  sounds, so the record is the same with this extra and without it.
- **Whatever goes wrong in the widget ends there**: a widget that cannot
  be drawn stays as it was, and the app is not ended by it.

## Checks

What was run, on the JVM, in this session:

- **The app's tests as they stood before the change**, on a clean copy of
  the branch: 118 of 118 pass. So what follows is measured against a
  branch that was whole.
- **The app's tests with the feature: 134 of 134 pass** (sixteen are
  new), and the accessibility check reports no fault on any pictured
  screen. The tours in large text, in the dark and at the store's size
  now picture her on the path, in a lesson and at its end, and her switch
  in Profile.
- **The same suite on a build made with `-Pfeatures=none`:**
  134 of 134 pass, the tests of the widget and of the walk with her
  among them: they switch the extra on and off themselves, and one asks
  the built manifest whether the widget is switched off there, which it
  is.
- The new tests of her drawing and her widget (`CompanionTest`, fifteen):
  she is drawn in every pose and no two poses are one picture; drawn
  twice she is the same, the falling leaves too; each movement begins and
  ends at rest, and by its end the last leaf has fallen; her eyes and the
  rest of her, laid together as the widget lays them, are her picture to
  a hair, and the eyes close about the line the widget's blink names; the
  widget shows the right picture, numbers, bar and line in each of its
  three states, narrow and wide, light and dark; the wide layout fits
  where it is smallest, at 215 dp by the least height and at 215 by 150
  with its last line, each line of text whole and the bar at its height;
  where the phone shows no animations the widget lays no eyes over her
  to blink; it reads the streak by
  the app's rule with the freeze and without; a widget on a home screen
  follows a lesson done, the turn of the day and a day missed, lays
  itself out wide and narrow, takes sizes Android does not give without
  failing, asks for its alarm once (one that wakes nothing, within ten
  minutes of five seconds past midnight) and takes it back
  when the last widget goes; an upright home screen and one on its side
  each take the layout for their own size, whichever way the app is
  held; a record that cannot be read leaves the
  widget as it was and the alarm is asked for all the same; the widget
  is offered only in a build that has her
  and is closed to other apps; and the picture shown where widgets are
  chosen is the widget.
- The new walk through the app
  (`catulaKeepsCompanyAndTheAppIsWholeWithoutHer`): she waits on the
  path, says nothing to a screen reader and cannot be tapped; in a lesson
  she is seen answering a wrong and a right answer and waiting between
  them, and cheering and then glad at its end; a widget on the home
  screen shows the lesson done once the app has left the screen; her
  switch takes her out of the path, the lesson and the end, and is kept
  when the app's screen is built anew; with the phone set to show no
  animations she answers with her face and is glad at once at the end,
  and with the setting put back she cheers again after the app has left
  the screen and come back; and with the extra switched off there is
  nobody, no switch, a lesson plays to its end, and leaving the app
  brings no widget up to date.
- **Both builds were made** from the tree as committed, 1.0-rc23,
  versionCode 33: the debug APK (76,811,000 bytes) and the shrunk
  release APK signed with the debug key (67,220,412 bytes). Both ask
  Android for what the app asked before (its one permission of its own,
  which guards receivers that are not exported) and both hold the
  widget, switched on by the build's flag and closed to other apps; the
  release build's code still holds the widget's class. The app without
  its extras compiles (`:app:compileDebugKotlin -Pfeatures=none`).
- **The build on GitHub**, started by hand on the branch after the
  commit: it passed, tests and both builds, and its release bundle is
  signed with the upload key. The bundle was not uploaded anywhere.
- **The pipeline tests:** 179 run, none failing, 24 skipped for want of
  the sources. Nothing of the pipeline or the course was touched.
- **An old fault was found on the way, and mended in a commit of its
  own.** One run of the suite without the extras failed in an old test,
  `thePlacementTestOpensTheStagesThatArePassed`, which draws its
  questions by chance. The cause was in the app: a question answered by
  tapping a word ("Which word is the object of *specto*?" on *nuptias
  specto novas*) could be made on a sentence of three words where both
  other words are right, and the word asked about cannot be tapped, so
  no answer was wrong. In 84,000 draws of the placement test sixteen
  such questions came up, forty times. `LessonBuilder.find` no longer
  makes them, and `findQuestionsHaveOneKindOfRightAnswer` now asks of
  every such question in every lesson that a wrong word can be tapped;
  that assertion was seen to fail before the mend and pass after.
  REVIEW.md already says that a test that fails by chance is mended at
  its root.
- The pictures were looked at: her poses, the widget in each state, and
  the screens with her in them, in light and dark and in large text. Two
  faults were seen there and mended: her jump at a lesson's end left the
  room she is drawn in (she now has room above her, and the leaves fall
  through it), and the letters of her sleep did not show on the widget's
  dark ground (they are now light with a dark line about them).
- **The review** (`code-reviewer`, by REVIEW.md) went four rounds.
  - *First round, mend first.* The report said she cheers at the end of
    the placement test, and she does not (the documents were put right;
    the screen is left for the owner). No test held the widget to what
    the app does when it leaves the screen. The wide layout began at a
    width a widget of two cells can have, and no test held it to fit.
    The alarm was asked for as an exact one is. A failure to draw also
    lost the alarm. The widget blinked where the phone shows no
    animations. The blink closed her eyes about a line that was not
    theirs. All were mended, each with a test.
  - *Second round, mend first.* The mend for the widths chose the layout
    by the way the app was held, which need not be the way the home
    screen is held: both layouts are handed over now. An assertion of
    the fit could not fail and was replaced. The cheer at a lesson's end
    could have stayed on if the phone's setting changed under it. The
    counts in the documents were stale.
  - *Third round, ship*, with one test asked for and added: a widget of
    three cells shows its line on the day upright and not on its side,
    seen to fail with the two heights exchanged. *Fourth round:* that
    test was read and the verdict stood, with no finding. The reviewer
    read the code and ran the pipeline tests; it ran no test of the app
    itself, and took those from the results on disk.
  - Left, and said here: that the two layouts' pictures cross to the
    home screen once rests on reading the code, and no test would notice
    if they were drawn twice; she is drawn anew for every frame, and a
    few small objects are made each time.
- **Assertions seen to fail** against the fault each is for: that she
  waits between two answers; that nobody is on the path in a build
  without her; that no two poses are one picture; the manifest's switch
  on the build without extras; the picture where widgets are chosen,
  against the widget asleep; the three-cell layout, against exchanged
  heights; and the find question with no wrong word.

## What was not checked

- **The app with Catula has run on no phone and no emulator.** Every
  statement above about what is seen comes from a test on the JVM or
  from a picture a test saved. The `verify` skill asks for a device
  before a change to the app is called done: this one is **not done**
  until that has happened.
- **Nobody has seen her move.** The tests hold the poses at chosen
  moments and the pictures show those moments. Whether the hop, the
  jumps, the breath and the tail look right in motion, are too fast or
  too slow, or tire the eye in a long lesson, only a person watching can
  say.
- **The widget has been on no home screen.** What stands in for one in
  the tests draws the layout and runs the app's code, and does not behave
  as a launcher does. Not seen, therefore: the widget in the list where
  widgets are chosen; its size and its corners on a real launcher; the
  change from narrow to wide at three cells, which rests on widths that
  launchers report differently; **the blink**, which depends on the
  launcher running the layout's own animation; the alarm at midnight on a
  phone that sleeps; the widget after a restart of the phone and after an
  update of the app; and how long Android takes to draw it.
- **The shrunk release build was not run** with her. R8 keeps a widget's
  class because the manifest names it, and that was not seen on a device.
- **How much the endless movements cost** in battery and in frames was
  not measured. On the path and in a lesson she is drawn anew for every
  frame while the screen is on. She has a layer of her own, but it does
  not clip, so what Android draws again for each frame may still be the
  whole window; only a device can show it.
- **Whether a launcher takes the other layout when the phone is turned**,
  and what sizes launchers report, was not seen.
- **A screen reader was not listened to.** The tests show that she says
  nothing; TalkBack was not run, on the app or on the widget.
- **The store's pictures** (`docs/store/listing.md`) are taken from the
  tests' tour, which now shows her on the path. The pictures in the Play
  Console are the old ones, without her; they were not taken again.
- **The privacy text was not changed.** It says what is kept on the
  phone, and that is unchanged. It does not say that a widget, once
  placed, shows the streak and the day's points on the home screen to
  whoever looks at the phone. Whether it should is the owner's to decide.
  (Decided the same day: since 1.0-rc24 it says so. See the end.)
- **Nobody who knows Latin has reviewed the course.** This item added no
  Latin. Her name is a Latin word, *catula*, a cub or whelp; no Latinist
  was asked about it.
- **The app has still not been used by a person on a real phone**, with
  her or without.

## What the owner and a device must do

1. Install the debug build on a phone and play a lesson with a wrong
   answer in it: watch her wait, hop, think and cheer. Say whether she is
   the Catula of the page, whether the movements are right, and whether
   56, 48 and 120 dp are the right sizes on the path, in a lesson and at
   the end.
2. Place the widget, narrow and wide, in light and in dark: see that it
   shows the day, follows a lesson done when the app is left, blinks, and
   has changed the morning after.
3. Set the phone to "Remove animations" and see that she stands still.
4. Run the smoke test on the debug and on the shrunk release build
   (`bash .claude/skills/verify/device.sh smoke`, and `release`).
5. Decide: whether the privacy text should name the widget; whether the
   store's pictures are taken again with her; whether she belongs on the
   screen that ends the placement test; whether LICENSE.md is right to
   name her drawing and `studies/avatar/` with the software (it was
   written so in this item, and nobody qualified has read it); and
   whether this goes to `main`.

## The owner's answers, and 1.0-rc24

The open points were put to the owner the same day, each as a card with
two or three answers. This is decision 31 of the plan.

- **Does this go to `main`?** "Merge now." The branch was brought to
  `main` as it stood, a plain fast-forward, though it has run on no
  device.
- **Does she belong on the screen that ends the placement test?**
  "Standing, glad." She stands there above the words and is glad,
  without the jumps and the leaves: the test may put a learner at the
  very beginning. Her breath and her tail go on as elsewhere; glad, she
  does not blink. So she now stands in four places, not three. **The
  screen was laid out anew for her:** with her on it, it was too tall
  for a small phone in large text (320 by 568 dp at text size 1.5), and
  "Continue", which came last, was squeezed to 37 dp. The reviewer found
  this by arithmetic and a new test measured it. The screen is now laid
  out as the screen that ends a lesson is: she and the words scroll
  where they are taller than the screen, and "Continue" keeps its place
  and its size under them.
- **Should the privacy text name the widget?** "Add a sentence." The
  app's screen of privacy has a new part, "The widget on the home
  screen": placed, it shows the streak and the day's points there, where
  anyone who looks at the phone can see them; it reads them from the
  record on the phone, gives them to the home screen to show, and sends
  nothing off the phone. The extra hands the screen that
  part, so a build without the widget says nothing of one.
  `docs/privacy.md`, which the store's listing points to, says the same
  and carries the day's date.
- **Are the store's pictures taken again?** "Keep the old ones", until
  she has been seen on a phone.
- **Is her drawing under the software's licence?** "Keep it under MIT."
  LICENSE.md stays as this item wrote it. Nobody qualified has read it.

What was run for 1.0-rc24, on the JVM:

- **The app's tests: 135 of 135 pass** with every feature, and 135 of
  135 on a build made with `-Pfeatures=none`; the accessibility check
  reports no fault either time. One test is new,
  `thePlacementTestEndsInLargeTextOnANarrowScreen`: on a screen of 320
  by 568 dp at text size 1.5, for a learner put at the beginning, for
  one put at the unit with the longest title and for one who passed
  every stage, "Continue" is whole, at least 48 dp high and on the
  screen, and she, the title, the result and the note can each be
  reached above it. After the suites, that test gained its third case
  and a picture taken from the top of the screen; it and the walk with
  her were then run again, with every feature and without the extras,
  and passed.
- The walk through the placement test now holds that she is on its last
  screen and glad in a build that has her, and not there in one that has
  not, and that she does not cheer there. The tours hold that the screen
  of privacy names the widget in a build that has it and not otherwise.
  The walk with her holds the same with her switch off and with the
  extra switched off and on again.
- **Assertions seen to fail:** the five tests above failed with the two
  new lines of the core taken out (the placement test, the three tours
  and the walk with her), and the new test failed against the screen as
  it was laid out before ("Continue is 37.0 dp high").
- **Both builds were made**, 1.0-rc24, versionCode 34: the debug APK
  (76,828,532 bytes) and the shrunk release APK signed with the debug
  key (67,221,564 bytes). Both ask Android for what the app asked
  before.
- The pictures were looked at: her on the screen that ends the placement
  test at the usual size and on the small screen in large text, and the
  screen of privacy with its new part.
- **The review** went three more rounds. The fifth said "mend first":
  with her on it the placement test's last screen no longer fitted a
  small phone in large text. It also asked that the privacy sentence say
  the numbers are given to the home screen to show, that the documents
  not say she blinks while glad, and that a default run hold a build
  without her to a screen of privacy without the widget. All were done.
  The sixth said "ship" and asked for the test's third case and its
  picture from the top; the seventh looked at those.
- The pipeline tests were not run again: nothing of the pipeline or the
  course was touched since they passed for 1.0-rc23.

What was not checked is what was not checked above: **1.0-rc24 has run
on no phone and no emulator either**, and nobody has seen her on the
screen that ends the placement test except in the tests' pictures. The
privacy text was read by nobody qualified. Nothing has been uploaded to
the Play Console, which still holds 1.0-rc22; the privacy page therefore
says "newer versions" of the app offer the widget.

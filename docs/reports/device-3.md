# Device test 3: the sounds and the voice on a second phone

Version 1.0-rc14, 2026-12-12.

This is the first time roadmap items R8 (sounds for an answer) and R9 (the
Latin read aloud) have run on a device, and the first time the app has
started on Android 17. The phone is the owner's, and not the one of device
test 2: a Samsung SM-S948B (API 37, 1080 by 2340 pixels, 384 dp wide), kept
with large text (font scale 1.15), the dark theme and the ringer on
vibrate. A session drove it by `adb` over Wi-Fi for about an hour, with
the owner beside it: taps, the list of what is on screen, two pictures,
and the phone's own record of which app started a player and when
(`dumpsys audio`).

**The session cannot hear.** Every statement below that a sound "started"
or "was cut" is read from that record. It says that a player of the app
began and ended; it does not say that the sound was pleasant, that it was
the right sound, or how the Latin was spoken. The owner was at the phone
while it played. Of what the owner heard, only what the owner said of the
voice is recorded, under "After the check".

## Getting to the phone

- The phone was paired with a code and found by `adb mdns services`,
  which shows the address and the port it listens on. On the phone of
  device test 2 that list was empty and the port had to be looked for;
  here it worked at once.
- **The connection was lost once, between two messages.** After `adb`
  had restarted on the computer, the phone no longer announced itself and
  refused the one port that was open. Some minutes later it announced a
  new port and took the connection without being paired again. What had
  happened on the phone in between was not seen.
- The phone turns its screen off after 30 seconds and locks, which is
  shorter than a build. The first try at the shrunk release stopped there
  ("the screen of the device is off"), and nothing was installed. With the
  owner's yes the timeout was set to 30 minutes and the ringer to "sound"
  for the check, and both were put back afterwards (30 seconds, vibrate),
  and read back.

## What works

- **The smoke test passed in both builds made with `-PreadAloudPack`**:
  the debug build (47.4 MB) in 71 seconds, with its first picture after
  0.3 seconds, and the shrunk release (37.8 MB) in 69 seconds. The package
  asks for no permission but its own, the crash log was empty at the end
  of each run and at the end of the hour, and no class or method was
  missing. The shrunk release was installed over the debug build and is
  what the phone has now. Everything below was done in the shrunk release
  unless it says otherwise.
- **"Listen" speaks, and speaks again.** On a grammar card (*Non sum.*)
  the app's player started at the tap, ran for 1.2 seconds and ended by
  itself; a second tap did the same. The sound
  went out as media and as speech, to the phone's speaker. In the
  dictionary the example of *patera* (*ubi patera nunc est?*) ran for 2.1
  seconds.
- **A reading is cut when its screen goes.** Started and then left by
  "Continue" to the next exercise: the player was in the phone's list
  just before the tap on "Continue" and gone at the next look after it.
  Started and then
  another tab chosen: released 0.3 seconds after it began. Started and
  then Home pressed: released 1.1 seconds into a reading of 2.1 seconds,
  without having ended by itself. (The app stops the reading when Android
  tells it that it is no longer shown, which on this phone is after the
  home screen has slid in; how much of that second passed after the press
  was not measured.)
- **Each verdict has one sound, and the lesson has its own.** In one
  lesson of unit 1, played to the end: one start of the answer player for
  the wrong pair on the board and one for each of the five right pairs;
  one for each verdict after it that was looked for, which is eleven of
  the twelve (one wrong, the others right; the record had rolled on
  before the twelfth was looked for); and one more when "Lesson complete"
  came up, seven seconds after the last verdict. In the last three
  minutes of the lesson, where the whole record was read at once, there
  are eight verdicts and the end, and nine starts.
- **The switch in Profile silences the answers.** With "Sounds" off, a
  wrong pair and a right pair started nothing. The switch was then put
  back on. That it is still off after the app is closed and opened was
  not tried.
- **On vibrate nothing plays.** Before the ringer was changed, a tap on
  "Listen" started no player, in the debug build and in the shrunk one,
  with the media volume at its highest. This is what the app is built to
  do; see the first item of the next section.
- **Where the button waits for the answer, it waits.** In "Fill the gap"
  and "Who is the subject" there was no button before the answer and one
  with the verdict; in "Translate this sentence" it was there from the
  first; in "Build the Latin sentence", where the Latin is what is asked,
  it came with the verdict.
- **The lesson itself was played through on Android 17** in the shrunk
  release: the board of pairs, three gaps, two tables, two translations,
  three questions about the subject, tiles, and the missed exercise coming
  back at the end ("Missed and repeated until right: 1", +5 XP).

## What was seen and left

1. **The owner's phone is kept on vibrate, and there "Listen" is a dead
   button.** It plays nothing and says nothing, although the media volume
   is up: decision 6 at the top of the report on R9, now seen on the
   phone of the one person who has the app. For the sounds of an answer,
   quiet on vibrate is what a learner expects. For a button the learner
   presses in order to hear, it is likely to be taken for a fault. What I
   would do: let the reading follow the media volume alone, as a music or
   a language app does, and keep the answers' sounds as they are. Nothing
   was changed during the check. The owner decided it afterwards: see
   "After the check", below.
2. **The phone already showed lesson 1 done once and 10 XP before the
   lesson above was played**, with no XP for the day and no streak. The
   app had never been installed on this phone before that afternoon, and
   the session had given no answer. The app allows Android's backup, the
   phone restores an app's data when it is installed, and the phone was
   set up from an older one: the likeliest source is the record of the
   owner's other phone, brought over by Android. This was not proved, and
   the owner has not been asked whether a lesson was played there.
3. **Coming back to the dictionary from the home screen opens the
   keyboard again**, over the lower half of the entry, because the search
   field still has the focus. A stray tap of the session's then typed a
   digit into the field; it was taken out.
4. The button has no text of its own for a tool to find, only its
   description ("Listen to the Latin"). `device.sh tapt "Listen"` therefore
   does not find it; `tapt "Listen to the Latin"` does.

## After the check: what the owner heard, and 1.0-rc15

**The owner said of the voice: "the sound was very robotic", and asked
whether anything can be done.** It is the first thing anyone has said of
how the reading sounds. The answer given was that the voice (eSpeak NG)
makes speech by formula and cannot be tuned out of sounding so; that the
page of voices has five others, four of them a person's voice in sound,
each of which gives up some of the vowel lengths or the restored
pronunciation; that a voice not among the six, or a person's recording,
are further ways; and that the plan drops the item if no voice will do.

**The owner listened to the page and chose: "kokoro-it is best", and
asked for it in a man's and a woman's voice** (decision 19 of the plan).
Kokoro's Italian voices are two, Nicola, who is on the page, and Sara.
The owner was told what the choice costs: a pack about twice the size
for two voices; a voice in which a long vowel was longer than a short
one in 4 pairs of 8, which is chance, the woman's voice not yet
measured; and that the sound would then no longer be eSpeak NG's, so no
longer under the GPL. The owner said yes to a session in the cloud that
makes the pack in both voices, with a choice between them in Profile.
**None of that is in 1.0-rc15**, whose pack is still eSpeak NG's. Of the
three sounds for an answer the owner has said nothing yet.

**The owner decided that "Listen" plays whenever the media volume is up,
even with the phone on vibrate** (decision 18 of the plan). Version
1.0-rc15 does that: the reading no longer asks how the ringer is set.
The sounds for an answer are as they were. That the phone set to silent
is treated like vibrate is my reading of the owner's words, and is to
be put to the owner.

**1.0-rc15 was not seen on the phone.** After the check the phone no
longer answered on the network, so it still has 1.0-rc14, where the
button does nothing on vibrate. What was run instead:

- On the computer: the 105 tests of the app, of which the one that held
  the silence now holds the reading with the ringer on silent, on
  vibrate and on sound, and was seen to fail with the old check put
  back; the build without the extras; the debug build and the shrunk
  release with the pack; the 166 tests of the pipeline (24 skipped).
- On the emulator (Android 16), in the shrunk release of 1.0-rc15 with
  the pack: the smoke test passed in 89 seconds. With the ringer set to
  vibrate, to silent and to sound in turn, a tap on "Listen" on a
  grammar card started the app's player each time, and it ran to its
  end (1.1 to 1.3 seconds). On the board of pairs a right pair started
  no answer sound on vibrate, none on silent and one on sound. The
  crash log was empty.

## What was not checked

- **1.0-rc15 on a phone**, as said above: on the owner's phone, kept on
  vibrate, the button has not been seen to play.
- **Nothing was heard by the session**, as said above. Of the owner's
  judgement only the one remark on the voice is recorded here.
  The nine candidate sounds (`studies/sounds/index.html`) and the six
  candidate voices (`studies/voices/index.html`) were not listened to.
  In the plan R8 stays "awaiting the owner's ear", and R9 waits for the
  pack in the voice the owner chose.
- **Whether a sound comes with the verdict or a moment after it**, and
  whether five sounds in a row on the board are bearable, are for an ear.
  The record gives the time a player started, not the time the verdict
  was drawn.
- **A reading and a verdict's sound together.** Once "Listen" was tapped
  and "Check" straight after it: the reading and the answer's sound
  started within a hundredth of a second of each other, and the reading
  was no longer in the list at the next look. How long the two overlapped
  was not measured, and the case of a reading already under way when the
  verdict comes was not tried a second time.
- **The Read tab.** Every passage is locked on this phone, so "Listen" on
  a passage's sentence, "Listen line by line" in a poem, and a long
  reading cut by Home were not reached. "Open all units" would have
  opened them; it is the owner's setting and was left alone.
- **Silent, and "Do not disturb".** Only vibrate was seen. The volume
  keys were not pressed, no headphones or Bluetooth speaker were used,
  and no call came in.
- **TalkBack** was not switched on.
- **Turning the phone** at the end of a lesson, to see that the lesson's
  sound is not played twice, was not tried.
- **A build without the pack** was not put on the phone, so "no button
  anywhere and no gap where one would be" was not seen on a device.
- **The pictures.** Two were looked at (a grammar card with its button,
  and the end of the lesson), both in the dark theme at large text. The
  other screens were read as lists of text, not looked at.
- **The first phone** (Android 12) still has 1.0-rc11.
- **Pictures at 384 dp with font scale 1.15** are not among the tests'
  pictures; nothing was seen cut off in the two that were looked at.
- On the computer, before anything was installed, the 105 tests of the
  app and the 166 of the pipeline (24 skipped) passed on `main`.
- The session played one lesson and part of another, so the owner's
  record on this phone grew by 5 XP, one lesson and one day of streak.
- As before: **the app has not been used by a person on a real phone**
  as a learner would use it, and **nobody who knows Latin has reviewed
  the course**, the vowel lengths or the pronunciation.

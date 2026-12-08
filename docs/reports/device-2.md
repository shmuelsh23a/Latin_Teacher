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
- **Nobody who knows Latin has reviewed the course.** This check wrote no
  Latin and changed none.

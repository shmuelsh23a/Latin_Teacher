---
name: verify
description: Build Cicero, put it on a phone or an emulator and drive it end to end. Use it after any change to the app, the course or the build, before the change is reported as done or committed.
---

# Verify: run the change on a device

The tests play the app on the JVM. They do not see a real screen, a turn of
the phone, Android ending the app, or the shrunk release. This skill runs
the app itself. The cheap checks come first and are in
[CLAUDE.md](../../../CLAUDE.md): the pipeline tests (1 second) and the app
tests (about 5 minutes).

A change that was not run this way is reported as **not verified**, with
the reason.

## 1. Build

```bash
./gradlew :app:assembleDebug
```

About a minute once Gradle is warm. It needs `JAVA_HOME` (a JDK 17 or
later); on Windows run it in Git Bash.

When the change touches `app/build.gradle.kts`, a dependency,
`app/proguard-rules.pro`, or anything the app finds by its name at run
time, build the shrunk release too, about two minutes:

```bash
./gradlew :app:assembleRelease -PdebugSigned
```

On Windows a release build started straight after another can fail in R8
with "`classes.dex`: The process cannot access the file". Run it again.

## 2. A device

```bash
adb devices
```

A phone, if one is connected: that is worth more than an emulator. If
there is none, start the emulator the machine has (`emulator -list-avds`
names it; how it was made is in [docs/HANDOFF.md](../../../docs/HANDOFF.md),
section 3):

```bash
emulator -avd NAME -no-snapshot -no-boot-anim > /path/outside/the/repository/emulator.log 2>&1 &
adb wait-for-device
adb shell 'until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 1; done'
```

Send its output to a file. Piped into `head`, the emulator dies when
`head` has read its fill. If `adb` and `emulator` are not on the PATH,
they are in the SDK's folders `platform-tools` and `emulator`; the script
below finds `adb` by itself (from the PATH, `ANDROID_HOME`, or `sdk.dir`
in `local.properties`).

A phone must be awake and unlocked. The smoke test stops if the screen is
off; if the phone is locked it installs, then fails with "the app is not
in front" and taps nothing. Downloading a system image needs the owner's
yes. When the work is done, close the emulator: `adb emu kill`.

## 3. The smoke test

```bash
bash .claude/skills/verify/device.sh smoke            # the debug build
bash .claude/skills/verify/device.sh smoke release    # the shrunk release
```

About a minute each. It stops, with nothing installed, if the build is
older than the code it is built from. Otherwise it installs the build over
what is on the device, starts it cold, and checks, in this order (if a
lesson half done comes back at that start, as it does since 1.0-rc19, it
stops there with exit code 2 and leaves the lesson alone: finish or leave
the lesson on the device, on the owner's phone by asking the owner, and
run it again):

- the package asks for no permission but the one of its own that androidx
  adds (the app is offline only);
- it installs and starts, and the path is shown with its four tabs;
- Practise, Read and Reference each show their own content;
- the dictionary finds *puella*, "girl": the course is read;
- unit 1 opens, a lesson shows an exercise, Back asks "Leave now?", and
  leaving returns to the unit;
- the app is still running, the crash log is empty, and no class or
  method was missing.

**Working looks like this:** after the line that names the device, every
line begins `ok`, the last line is `SMOKE PASSED on an EMULATOR (...)` or
`on a PHONE (...)`, and the exit code is 0. Exit code 1 is a failed check,
named in a line that begins `FAIL`. Exit code 2 means it could not run (no
device, no build, an old build, a dark screen): the change is then not
verified.

It gives no answer in the lesson it opens, so the progress on the device
is as it was. It sees and taps only what the app itself shows; if the app
is no longer in front, it stops tapping. **It never clears the app's data
and never uninstalls, and neither do you on a phone**: that is the owner's
progress. If the install is refused because the signature differs, stop
and ask the owner. The project's settings refuse `adb uninstall` and
`adb shell pm clear` outright, on an emulator too: a fresh install there
is the owner's to make.

## 4. The change itself

The smoke test shows that the app starts and reads the course. It does
not show that the change works. Go to the screen the change touched and
use it:

```bash
bash .claude/skills/verify/device.sh ui                # what is on screen, each thing with where to tap it
bash .claude/skills/verify/device.sh ui gap            # only the lines that hold "gap"
bash .claude/skills/verify/device.sh tapt -x "Start"   # tap what says exactly that (without -x: what holds it)
bash .claude/skills/verify/device.sh has "Correct"     # exit 0 if the app shows it
bash .claude/skills/verify/device.sh wait_for "Lesson complete" 10
bash .claude/skills/verify/device.sh back
bash .claude/skills/verify/device.sh shot /path/outside/the/repository/screen.png    # a picture, to look at
```

`has`, `wait_for` and `tapt` see only what the app shows; `ui` lists the
whole screen and says which lines are not the app's. That a text is *not*
there is shown by `texts` or a picture, not by `has` failing: a list that
could not be read fails it too.

Look at a picture of the screen, not only at its list: a text that is cut
off or lies under a system bar is in the list all the same.

| The change | What to do on the device |
|---|---|
| A screen or an exercise | Open it and use it as a learner would, with a right and a wrong answer. Turn the device in the middle. Look at it in the dark theme and at text size 1.5 if the layout changed |
| Something a screen must keep | Turn the device with it half done. Press Home, end the app (`adb shell am kill org.latinteacher.app`), open it again: it must not show another screen's state |
| What a screen reader is told | Switch TalkBack on and read what it speaks from its log (HANDOFF, section 3). Say that it was read, not heard |
| The course (`content/`, `pipeline/`) | Rebuild `content.db` and read the printout of the unit (HANDOFF, sections 3 and 5), then open the unit on the device. Not while Gradle is testing |
| The build, a dependency, shrinking | `smoke release`, then play one lesson to its end in the release |
| An extra | Use it with the feature in the build, then build without it (`-Pfeatures=none`) |
| Stored progress (how it is written or read) | On the emulator, never first on a phone that holds real progress: install the build before the change, make some progress, install the new build over it, and see that the progress is all there |
| Documents only | Nothing to run: `Verified: none - documents only` |

A setting changed for a look is read first and put back to what was
read, not to a default: on a phone these are the owner's own settings.

```bash
adb shell settings get system accelerometer_rotation; adb shell settings get system user_rotation   # read
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1   # landscape; wait 3 s

adb shell cmd uimode night            # read: "Night mode: no", "yes" or "auto"
adb shell cmd uimode night yes

adb shell settings get system font_scale   # read
adb shell settings put system font_scale 1.5
```

A narrow screen is for the emulator only, because on a phone it can
rearrange the home screen: `adb shell wm density 540` makes a screen 1080
pixels wide 320 dp wide, and `adb shell wm density reset` undoes it.

## 5. Say what was run

In the report and in the commit's last line (`Verified: ...`): which
build, on what (the smoke test prints **EMULATOR** or **PHONE**, with the
Android version: use its word), what was done by hand, and what was not
checked. An emulator is not a phone.

## What it takes

| Step | Time |
|---|---|
| Debug build, warm | 1 min |
| Shrunk release | 2 min |
| Emulator start | under 1 min |
| Smoke test | 1 min each build |
| App tests (the cheap check, before this) | 5 min |

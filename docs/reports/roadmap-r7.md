# Roadmap R7: code shrinking

Version 1.0-rc10, 2026-12-07.

## What was done

The release build is now shrunk by R8: code the app never calls is taken
out, the names of what is left are shortened, and resources that nothing
refers to are dropped. The debug build, which the tests run, is as it was.

- `app/build.gradle.kts`: `isMinifyEnabled` and `isShrinkResources` are on
  for the release.
- `app/proguard-rules.pro` is new and holds no rule, only the reason: the
  app finds no class by its name at run time. The course is read from
  SQLite with plain queries, its JSON by the app's own small reader, and
  there is no serialisation library.
- **A way to try the release on a device.** Without the upload key the
  release is unsigned and cannot be installed. `-PdebugSigned` signs it
  with Android's debug key, which no store accepts:
  `./gradlew :app:assembleRelease -PdebugSigned`. (`-PdebugSigned=false`
  leaves it unsigned.)

## What it saves

| | Before | After |
|---|---|---|
| Release bundle (`.aab`) | 8,995,931 bytes | 5,240,414 bytes |
| Release APK | 18,453,651 bytes | 12,465,684 bytes |
| Code inside it | 19.8 MB in two files | 2.1 MB in one |
| Table of resources | 570 KB | 243 KB |
| The course (`content.db`) | 11.1 MB | 11.1 MB |

The plan expected a modest gain because the course is most of the size.
The course is most of what is left; the code was most of what could go.
The bundle carries the map from short names back to real ones, so a crash
reported through Google Play can be read.

A build without the streak freeze (`-Pfeatures=none`) now really is without
it, as the report on R5 expected: R8's map shows the freeze's rule and its
switch gone, and only the small `Extras` object kept.

## The shrunk build on the emulator

It was installed over the debug build on the emulator of device test 1
(Android 16), signed with the debug key, and kept the progress that was
there.

- It starts; Android reports 1.6 to 1.7 seconds from the request to the
  first screen. The build of the tree as committed was installed last and
  started; what follows was seen in the build made before the review's
  mends, which changed texts and no structure.
- Opened by hand: the path, Profile with the freeze switch and its count,
  Practise, a passage with the note on a tapped word, a poem with its
  scansion (54 syllables marked), the tables, the dictionary.
- A lesson was played by a script that taps answers, 45 screens of it:
  pairs, gaps, word tiles, a table, building a sentence, and questions on a
  form. Then 14 screens of a review.
- What a screen keeps across a turn of the phone is kept: a card stayed at
  "3 / 4" when the emulator was turned. After Home and Android's ending
  the app in the background, it opened on the path, and another unit's
  cards began at "1 / 4", as they should.
- The log shows no crash and no class or method that could not be found.

## A trap on Windows

Three times a release build started soon after another failed in R8 with
"`classes.dex`: The process cannot access the file because it is being used
by another process", once as much as eight seconds after. Run again it
passed each time. Nothing in the project holds the file; it is the machine.

## What was not checked

- **The tests do not see the shrunk build.** They run the debug build. A
  fault that exists only after shrinking is found by installing the release
  and using it, as was done here, and not otherwise.
- In the shrunk build the exercises on verse (scanning a line, explaining a
  syllable), a written translation, questions on a passage and the
  placement test were not played. The build without extras was built and
  its map read; it was not installed.
- **No real phone.** The emulator is one device and the newest Android.
- The bundle was built here without the upload key. The signed bundle is
  built on GitHub when this is pushed; that run has not happened yet.
- What Google Play makes of the bundle, and the size of the download it
  offers a given phone, were not seen.
- **Nobody who knows Latin has reviewed the course.** This item changed no
  Latin.

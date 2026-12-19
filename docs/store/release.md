# Releasing Cicero on Google Play

What has to happen between this repository and a public listing, in order.
Every step is yours to do: they need your phone, your identity, your keys
and your account. What the repository can prepare is prepared, and each step
says where to find it.

## 1. Try it on a real phone

The app has been run by tests on a computer, on an emulator and, for
minutes and driven by `adb`, on two phones ("What is still open", below);
nobody has used it as a learner. Before anything else,
install the APK from the latest **Build** run on GitHub (the artifact
`latin-teacher-debug-apk`) and use it for a few days. Things worth looking
at, because tests cannot judge them:

- how the lesson screens feel with the keyboard open (the translation exercise);
- scrolling in long cards and passages;
- the scansion view on your screen width;
- TalkBack, if you can: switch it on in Settings, Accessibility, and go
  through one lesson;
- dark mode and a large font size (Settings, Display);
- with TalkBack, whether the verdict ("Correct", "Not quite") is spoken by
  itself after you check an answer. The app marks it to be announced, but
  only a device shows whether it is.

The tests run the screens as Android 15 would; Android 16, which the app
targets, has only been checked by reading the code.

## 2. Decide three things

- **The name shown as developer** and the **contact email**. Google shows
  both publicly on the store page.
- **Whether the repository is public.** The privacy policy link in the
  listing points at `docs/privacy.md` in it. If the repository stays
  private, the policy must be published somewhere else. (It is public:
  GitHub said so on 2026-12-13.)
- **The licence of the course's own writing.** The terms of every part of
  the repository are set out in [LICENSE.md](../../LICENSE.md): the software
  under MIT, the course under CC BY-NC-SA 4.0, each source under its own
  licence. The app says the
  translations and explanations are offered under CC BY-NC-SA 4.0. The
  reason: the PROIEL and LASLA analyses and the digital Allen and Greenough
  are NonCommercial-ShareAlike, and what is built on them must carry the
  same terms. This is not settled, and it is a legal question I cannot
  answer for you. Three other sources (the Perseus texts, the Perseus
  treebank and the scansions of hypotactic.com) are Attribution-ShareAlike
  without the NonCommercial condition, and that licence does not allow
  what is adapted from them to be given a NonCommercial licence. Whether a
  translation of a Latin sentence is an adaptation of the digital edition
  it was read in, and not just of the ancient text, is the open point.
  Each source keeps its own licence in the app either way. If you want a
  different statement, the sentence is the string `sources_course_text` in
  `app/src/main/res/values/strings.xml`. For a free app the practical risk
  is small; before any commercial use, ask someone qualified.
- **A contact that works.** The privacy policy names the repository's
  issues and the contact email on the store page. If the repository stays
  private, only the email works, so it must be one you read. (It is
  public, so both work.)

## 3. Open a Play developer account

At <https://play.google.com/console/signup>. There is a one-time fee of 25
US dollars, and Google verifies your identity, which can take a few days.

Done: the account is a personal one, and Google verified the identity on
2026-12-14.

## 4. Make an upload key and give it to the build

Google signs the app for users; you sign what you upload, with a key that
only you hold. On your own computer:

```bash
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

A current `keytool` asks for one password only and uses it for the key as
well: give that same password for both password secrets below. Keep
`upload.jks` and the password somewhere safe, and never put them in the
repository. Then, in the repository on GitHub, under Settings, Secrets
and variables, Actions, add four secrets:

| Secret | Value |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | the output of the command below |
| `UPLOAD_KEYSTORE_PASSWORD` | the keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | the key password (the same as the keystore password, unless you set another) |

```bash
base64 -w0 upload.jks
```

On a Mac the command is `base64 -i upload.jks`.

Done on 2026-12-14: the four secrets are in the repository, and a Build
run started by hand that evening said "The bundle is signed with the
upload key". That bundle (1.0-rc22, version code 32) lies in the Console
in a closed-test release. The track is open
to all 178 countries and regions the Console offers, as you said. On
2026-12-15 the first tester you named went into an email list called
"Cicero testers", ticked for the track; the address is kept in the Console
and not here. Add the others to the same list: the arrow beside it on the
track's Testers tab opens it. The preview of the release now shows no error
and one warning, that the bundle holds native code without debug symbols,
which does not stop a release. That same day, at your word, the release
was sent to Google for review, with the listing, the rating and the
declarations: fourteen changes in all. Google's page says a review is
typically done within seven days.

From then on every **Build** run for a push to `main`, or started by hand,
also produces a signed `latin-teacher-release-bundle` (an `.aab` file),
which is what Play takes, and checks the signature. Runs for pull requests,
and all runs while the secrets are missing, build the bundle unsigned, to
prove that the release build works. The run's log says which it was.

## 5. Create the app in the Play Console

Create app, then fill in the forms from [listing.md](listing.md): the
texts, the icon, the feature graphic, the eight screenshots, the privacy
policy address, the data safety form, the content rating questionnaire and
the target audience. Enrol in Play App Signing when asked (it is the
default).

The app was created on 2026-12-14: "Cicero: Learn Latin", an app, free,
default language English (United States), package name
`org.latinteacher.app`. The package name is fixed for good from that
moment. The Console's eleven setup tasks were all done that day. First nine:
privacy policy, sign-in details, ads, target audience, data safety,
government apps, financial features, health, and the category with the
contact details (the tags, the contact address you named and the
repository as the website). The advertising ID declaration, which is not
one of the eleven, was answered "No". Then, at your word, the last two:

- **Store listing.** It is saved, with the texts and all ten pictures. The
  icon and the feature graphic are declared as created using AI, so the
  store shows them with a label; the screenshots are not. See the note in
  [listing.md](listing.md).
- **Content rating.** The contact address you named was given, and the
  terms of use of the International Age Rating Coalition were agreed to
  in your name. The questions and the answers given are in
  [listing.md](listing.md); the ratings are the lowest (Everyone, PEGI 3).

Saving a form sends nothing to Google for review: the changes wait in the
Publishing overview until you send them.

The form that creates the app says "You'll get automatic protection":
Google adds an installer check to the app it delivers, so that a copy got
from somewhere else asks its user to fetch the app from Google Play. It
was left on, as Google sets it. It can be switched off for a release,
under "Protected with Play", and is worth deciding before the first
upload: with it on, the app Google delivers is not byte for byte the app
that was tested.

## 6. Closed testing

A personal developer account created after 13 November 2023 must run a
**closed test with at least 12 testers, opted in for 14 days running**,
before it may publish. Upload the `.aab` to the closed testing track, invite
at least twelve people by email, and ask them to install the app and keep it
installed. After 14 days the Console lets you apply for production access.

Google published the release on 2026-12-15, and since 2026-12-19 five
testers are named. The track's Testers tab (Test and release, Closed
testing, the track, Testers) gives two links under "How testers join your
test":

- on the web: `https://play.google.com/apps/testing/org.latinteacher.app`
- on Android: `https://play.google.com/store/apps/details?id=org.latinteacher.app`

Send the first to each tester: they open it signed in with the Google
account you listed, accept the invitation, and install the app from Google
Play. A tester whose address is not in the list cannot join, so add each
address to the list "Cicero testers" before you send them the link; a
change to the list needs no review. The fourteen days count for the testers
who have accepted, so the test needs seven more people yet.

On 2026-12-19 an email with the first link went from your account to each
of the four testers who are not you.

**A new build for the testers** goes the same way as the first. Take the
signed bundle from the Build run for the commit (`gh run download RUN -n
latin-teacher-release-bundle`), open the track, "Create new release", drag
the bundle onto "Drop app bundles here to upload" and wait for the row with
its version, write a note for testers between the `<en-US>` tags, "Next",
read the preview, "Save", and send the change for review from the
Publishing overview. 1.0-rc24 (version code 34) was sent this way on
2026-12-19: its preview showed no error, the same devices as before and
the one warning about debug symbols. Testers who have the app get the new
build as an update from Google Play once Google has approved it.

## 7. Production

Before the build that goes to production, set the version in
`app/build.gradle.kts`: `versionName` is what users see (it is `1.0-rc24`
now; make it `1.0`), and `versionCode` must be higher than in any earlier
upload.

Apply for production access, answer Google's questions about the test, and
when access is granted promote the release to production. Review takes from
a few hours to a few days.

## What the build already satisfies

| Requirement | State |
|---|---|
| Targets Android 16 (API level 36), required of new apps since 31 August 2026 | Yes |
| Android App Bundle | Built by CI (`bundleRelease`) |
| 64-bit | Yes: the only native code is a small library of Jetpack Compose, which comes in 64-bit form |
| Permissions | None requested |
| Icon | Adaptive, with a monochrome layer for themed icons |
| Version | `versionCode` must go up by one with every upload |

## What is still open

- No person has used the app on a real device (step 1). It has run on an
  emulator ([device test 1](../reports/device-1.md)) and, for ten minutes
  and driven by `adb`, on one phone
  ([device test 2](../reports/device-2.md)), which is not the same thing.
- The sounds for an answer, new in 1.0-rc13, ran on a phone on 2026-12-12,
  shrunk and not ([device test 3](../reports/device-3.md)), and the owner
  heard its three sounds there and keeps them (2026-12-13). The three
  sounds added in 1.0-rc18, for a finished unit, the day's goal reached
  and a stage passed in the placement test, played on an emulator and
  were heard by nobody ([roadmap R8](../reports/roadmap-r8.md)). Listen
  to their candidates in `studies/sounds/index.html` and to the app on a
  phone before an upload. All six now sound while the phone is set to
  silent or to vibrate, if the media volume is up.
- The Latin read aloud, new in 1.0-rc14, ran on the same phone that day
  in a build with the pack. The owner found its voice very robotic and
  chose another, Kokoro's Italian voice, in a man's and a woman's
  version. **Version 1.0-rc16 has the pack in both and a choice between
  them in Profile; it ran on an emulator and on the owner's phone on
  2026-12-13 and is on `main` since that day at the owner's word; the
  owner heard both voices on the phone and said "Both voices sound
  good, much better than before"**
  ([the two voices](../reports/roadmap-r9-voices.md);
  [roadmap R9](../reports/roadmap-r9.md)). **Since 1.0-rc17 a bundle
  built as this file says carries the sound, in both voices, and every
  learner gets it with the app**: the owner decided on 2026-12-13 that
  the pack of 53.4 MB is part of the app itself and not a download of
  its own (`docs/PLAN.md`, decision 23). The on-demand feature module
  that was planned for Google Play is not built and not needed, and the
  switch `-PreadAloudPack` is gone. That bundle has been uploaded
  nowhere: what Google Play says of its size, and what a phone then
  downloads, are not known.
  Until 1.0-rc15 the sound was eSpeak NG's and under the GNU General Public
  License, version 3 or later, since the owner's decision of 2026-12-10
  (`LICENSE.md`, "The reading aloud"). **Before a build of 1.0-rc14 or 1.0-rc15 with
  that pack is given to anyone else**: the GPL asks that the source go
  with it or be offered, and the source of the sound is this
  repository, which was private then and is public now (seen on
  2026-12-13), so the source is offered where anyone can read it; or
  give the source with the build (the licence's text is in the build
  already). Since 1.0-rc16 the sound is Kokoro's and under
  the terms of the course, CC BY-NC-SA 4.0, since the owner's decision
  of 2026-12-13: a build with that pack owes no source and carries no
  licence text, and asks what the course asks. One question stands at
  the top of the R9 report that nobody qualified has read, whether the
  sources of the vowel lengths may be joined, and it is the same for
  the course and for the sound.
- Nobody who knows Latin has reviewed the content. The listing and the app
  both say so.
- Code shrinking (R8) is on since 1.0-rc10. Since 1.0-rc17 the bundle is
  59.8 MB, of which the sound is 53.1 MB; without the sound it was 5.4 MB,
  of which the course itself is most. The shrunk build of 1.0-rc17 was
  run on an emulator, where one lesson was played to its end, and for
  a few minutes on the owner's phone (2026-12-13). To try it on a device before an upload:
  `./gradlew :app:assembleRelease -PdebugSigned`.

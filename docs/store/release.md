# Releasing Latin Teacher on Google Play

What has to happen between this repository and a public listing, in order.
The first two steps and the last three can only be done by you: they need
your identity, your phone, your keys and your account.

## 1. Try it on a real phone

The app has only ever been run by tests on a computer. Before anything else,
install the APK from the latest **Build** run on GitHub (the artifact
`latin-teacher-debug-apk`) and use it for a few days. Things worth looking
at, because tests cannot judge them:

- how the lesson screens feel with the keyboard open (the translation exercise);
- scrolling in long cards and passages;
- the scansion view on your screen width;
- TalkBack, if you can: switch it on in Settings, Accessibility, and go
  through one lesson;
- dark mode and a large font size (Settings, Display).

## 2. Decide three things

- **The name shown as developer** and the **contact email**. Google shows
  both publicly on the store page.
- **Whether the repository is public.** The privacy policy link in the
  listing points at `docs/privacy.md` in it. If the repository stays
  private, the policy must be published somewhere else.
- **The licence of the course's own writing.** The app says the
  translations and explanations are offered under CC BY-NC-SA 4.0. The
  sources leave little choice: the PROIEL and LASLA analyses and the digital
  Allen and Greenough are NonCommercial-ShareAlike, and what is built on
  them must carry the same terms. If you disagree, the sentence is the
  string `sources_course_text` in `app/src/main/res/values/strings.xml`.

## 3. Open a Play developer account

At <https://play.google.com/console/signup>. There is a one-time fee of 25
US dollars, and Google verifies your identity, which can take a few days.

## 4. Make an upload key and give it to the build

Google signs the app for users; you sign what you upload, with a key that
only you hold. On your own computer:

```bash
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Keep `upload.jks` and its passwords somewhere safe, and never put them in
the repository. Then, in the repository on GitHub, under Settings, Secrets
and variables, Actions, add four secrets:

| Secret | Value |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | the output of the command below |
| `UPLOAD_KEYSTORE_PASSWORD` | the keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | the key password |

```bash
base64 -w0 upload.jks
```

On a Mac the command is `base64 -i upload.jks`.

From then on every **Build** run on GitHub also produces a signed
`latin-teacher-release-bundle` (an `.aab` file), which is what Play takes.
Without the secrets the run still builds an unsigned bundle, to prove that
the release build works.

## 5. Create the app in the Play Console

Create app, then fill in the forms from [listing.md](listing.md): the
texts, the icon, the feature graphic, the eight screenshots, the privacy
policy address, the data safety form, the content rating questionnaire and
the target audience. Enrol in Play App Signing when asked (it is the
default).

## 6. Closed testing

A personal developer account created after 13 November 2023 must run a
**closed test with at least 12 testers, opted in for 14 days running**,
before it may publish. Upload the `.aab` to the closed testing track, invite
at least twelve people by email, and ask them to install the app and keep it
installed. After 14 days the Console lets you apply for production access.

## 7. Production

Apply for production access, answer Google's questions about the test, and
when access is granted promote the release to production. Review takes from
a few hours to a few days.

## What the build already satisfies

| Requirement | State |
|---|---|
| Targets Android 16 (API level 36), required of new apps since 31 August 2026 | Yes |
| Android App Bundle | Built by CI (`bundleRelease`) |
| 64-bit | Yes: the app has no native code |
| Permissions | None requested |
| Icon | Adaptive, with a monochrome layer for themed icons |
| Version | `versionCode` must go up by one with every upload |

## What is still open

- The app has not run on a real device (step 1).
- Nobody who knows Latin has reviewed the content. The listing and the app
  both say so.
- Code shrinking (R8) is off, so the download is larger than it could be:
  the bundle is 8.8 MB, of which the course itself is most. Switching it on
  needs a device to test the result.

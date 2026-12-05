# Milestone 6: release work

Built 2026-12-05. Version 1.0-rc1.

## Outcome

**The app is ready to be submitted to Google Play, except for the steps that
need you.** The plan named four pieces of release work: an accessibility
pass, an attribution screen, a privacy policy and a Play Store listing. All
four are done. What remains is yours to do, and is listed in
[docs/store/release.md](../store/release.md): try the app on a real phone,
open a developer account, make a signing key, and run the two-week closed
test that Google requires of new personal accounts.

**The accessibility pass found a bug that made dark mode unusable.** With
the phone in dark mode, most headings and body text were black on a
near-black background. It had been there since the first version, because
no test had ever pictured the app in the dark. It is fixed.

**It has still not run on a real phone.** Everything below was checked by
tests that run the real screens on a computer. That is the first step in
the release guide, and the most important one.

## What you need to decide or do

| | What | Why it is yours |
|---|---|---|
| 1 | Install the APK on a phone and use it | Nothing here can stand in for a device |
| 2 | Choose the developer name and contact email shown on the store page | Google publishes both |
| 3 | Make the repository public, or publish the privacy policy elsewhere | The listing must link to a page anyone can open |
| 4 | Confirm the licence stated for the course's own writing (CC BY-NC-SA 4.0) | It is a statement made in your name; the sources' terms leave little choice |
| 5 | Open a Play developer account (25 US dollars, identity check) | Your identity |
| 6 | Make an upload key and add it to the repository's secrets | Only you may hold it |
| 7 | Recruit 12 testers for a 14-day closed test | Google's rule for personal accounts created after 13 November 2023 |

## Accessibility pass

**An automatic check now runs on every screen the tests visit**, 460
pictured screens in all. It fails the build if anything that can be tapped is
smaller than 48 dp (24 dp for a word or syllable inside a line of text),
if a control says nothing to a screen reader, or if a screen has no heading.

What it found, and what else was changed:

| Fault | Where | Fix |
|---|---|---|
| Text invisible in dark mode | Headings and body text on every screen | The theme now sets the default text colour |
| No headings | Every screen | Titles are marked as headings, so a screen reader can jump between them |
| Grey text below the 4.5 : 1 contrast standard | Citations, hints, small print: 16 places | They use a darker colour; a test now checks 16 colour pairs in both themes |
| Controls that said nothing | The search box, the translation box, empty table cells, the "open all units" switch | Each has a spoken name; the switch is read together with its label |
| Right and wrong shown by colour alone | Answer buttons | A tick or a cross stands beside the answer, and a screen reader hears "the right answer" or "wrong" |
| The verdict was not announced | Feedback after an answer | It is announced when it appears |
| Tabs and answers did not say they were selected | Tab bar, reference sections, answer buttons | They report their state |
| "Show the English" was 26 dp high | Reader | 48 dp |
| Tab labels ran to the edge in large text | Tab bar | They grow with the system's text size up to 1.3 times |

**The app was pictured with the system's text at 1.5 times its size, and in
dark mode.** Nothing is cut off; long lines wrap. The pictures are produced on
every test run.

![Large text](img/m6-large-text.png)
![Dark mode](img/m6-dark.png)

What the pass did not cover is in the limits below.

## Attribution screen

Profile now leads to a screen of its own, "Sources and licences". It names
each of the eight sources with the credit its licence asks for, the licence,
and its address, which opens in the browser. Below that it says what was done
to the sources (the licences require that changes be stated), under what
terms the course's own writing is offered, how that writing was made, and
what software the app is built with.

![Sources and licences](img/m6-sources.png)

## Privacy policy

The policy is [docs/privacy.md](../privacy.md), and the app has a Privacy
screen that says the same in brief. The substance: the app collects nothing,
has no permission to use the internet, and keeps a record of progress on the
phone only. I checked each claim against the code: the app requests no
permissions, and a translation the learner writes is compared and discarded,
not stored.

One thing the policy has to mention: Android's own backup may copy the
progress record to the learner's Google account, if they have backup on.

## Play Store listing

[docs/store/listing.md](../store/listing.md) has everything the Play Console
asks for, ready to paste: name, short and full description, category, the
answers for the data safety form, the content rating questionnaire and the
target audience. [docs/store/graphics/](../store/graphics/) has the icon
(512 × 512), the feature graphic (1,024 × 500) and eight phone screenshots
(1,080 × 1,920).

![Feature graphic](../store/graphics/feature-1024x500.png)

The app had no icon of its own until now. The icon is a dactyl, the foot of
Latin epic, as the app draws it: one long mark and two short.

The screenshots are produced by a test that runs the app at the size the
store asks for. They were not taken on a phone.

## Release build

| Requirement | State |
|---|---|
| Targets Android 16 (API level 36). Google has required this of new apps since 31 August 2026; the app targeted 35 | Done |
| App bundle (`.aab`) built on every push | Done; the build on GitHub produced it for this version (artifact `latin-teacher-release-bundle`, unsigned until a key exists) |
| Signed with your upload key when the key is in the repository's secrets | Done; tried here with a throwaway key, which was then deleted |
| Permissions | None |
| Adaptive icon with a themed (monochrome) layer | Done |

## Other changes

- "Vergil" in citations is now "Virgil", as everywhere else in the course.

## Checks

| Check | Result |
|---|---|
| Pipeline tests | 66 pass |
| App tests | 61 pass, among them the tour of the main screens in large text, in dark mode and at store size |
| Accessibility check on 460 pictured screens | No faults |
| Contrast of 16 colour pairs, light and dark | All at least 4.5 : 1 |
| Content build | No problems reported; 52 units, 249 lessons, 2,924 sentences, 9 passages |
| Release bundle | Builds; 8.8 MB |
| Signing | Signed and verified with a throwaway key |
| Build on GitHub | Passed: tests, debug APK and release bundle |

## Limits

- **Not run on a real device.** In particular TalkBack was not used: the
  checks read what the app tells a screen reader, not how it sounds.
- **Latin is not marked as Latin for the screen reader**, so a reader set to
  English will pronounce it as English.
- **The scansion marks are drawn, not text.** A screen reader hears each
  syllable as "long", "short" or "elided", one at a time, which is slow for a
  whole poem.
- **Code shrinking is off.** The release bundle is 8.8 MB, most of it the
  course; the debug APK you install by hand is 21 MB.
- **Signing was tried with a throwaway key only.** The build signed the
  bundle and the signature verified. The step that reads your key from the
  repository's secrets has not run, since no key exists yet.
- **Nobody who knows Latin has reviewed the content.** The app and the store
  description both say so.
- **Google's rules change.** The target level and the closed-test rule were
  checked on 5 December 2026 against Google's help pages; check them again
  when you submit.

## Next

Nothing further is planned. The open items from earlier milestones are
unchanged: passages for Stages 2 to 6, a fourth Stage 6 unit (impersonal
verbs, reported speech), spaced review of constructions and scansion, and a
streak freeze.

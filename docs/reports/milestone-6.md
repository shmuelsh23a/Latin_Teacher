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

**An independent reading of the release work found 10 things wrong, none of
them a crash.** The largest: the button that leaves a lesson had no spoken
name, and the privacy policy's list of what is stored was incomplete. All
are fixed; the points it could not settle are in the limits.

## What you need to decide or do

| | What | Why it is yours |
|---|---|---|
| 1 | Install the APK on a phone and use it | Nothing here can stand in for a device |
| 2 | Choose the developer name and contact email shown on the store page | Google publishes both |
| 3 | Make the repository public, or publish the privacy policy elsewhere | The listing must link to a page anyone can open |
| 4 | Confirm the licence stated for the course's own writing (CC BY-NC-SA 4.0) | It is a statement made in your name, and the sources' terms pull two ways; see the limits |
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
| Controls that said nothing | The search box, the translation box, empty table cells, the "open all units" switch, the cross that leaves a lesson | Each has a spoken name; the switch is read together with its label; an empty cell says its row and column |
| Right and wrong shown by colour alone | Answer buttons | A tick or a cross stands beside the answer, and a screen reader hears "the right answer" or "wrong" |
| The verdict was not announced | Feedback after an answer | It is marked to be announced when it appears, and is read as one piece. Whether TalkBack does announce it needs a device |
| A white flash on opening the app in dark mode | The window before the app draws | The window takes the app's dark background |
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

## Independent reading

A second reader, given the changes and not my account of them, checked the
code for faults and every claim in the policy, the listing and the release
guide against the code. It found no crash, no fault in the build and no
secret in the repository. What it found, and what was done:

| Finding | Done |
|---|---|
| The cross that leaves a lesson had no spoken name, and the automatic check let it pass because the cross is a character | Named "Leave the lesson"; the check now refuses a name made of symbols only |
| Two empty cells in one row of a table sounded the same, and the cell being filled was shown by its border alone | A cell says its row and column, and whether it is the one being filled |
| The policy's list of what is stored left out the count of how often each sentence was shown and missed, the placement result and the settings | Listed, in the policy and in the app |
| The policy did not say that Android may copy the record when a new phone is set up from an old one | Said |
| The policy's only contact was the repository's issues, which nobody can open while the repository is private | The policy also names the contact email of the store page; the guide says it must be one you read |
| The guide said the app has no native code; Jetpack Compose brings a small library (in 64-bit form, so the requirement is met) | Corrected |
| The guide said every build is signed; builds for pull requests are not | Corrected; the key is now used for `main` only, and a signed bundle's signature is checked |
| The listing said each card names the grammar sections it rests on; it is each unit | Corrected |
| The listing and the app said all translations were AI-written; the Bible passages use the Douay-Rheims | Corrected |
| Smaller slips: a count in the README, the key's password and the Mac form of a command in the guide, the version name to set before production, a misplaced comment in the code | Corrected |
| The typed text of the search and translation boxes might not be read, because the boxes carried a description | They carry a visible label instead |
| A screen reader would hear both "check mark" and "the right answer" | The tick is for the eye only |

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
  Whether the verdict is spoken by itself after an answer is the first
  thing to listen for.
- **Android 16 was checked by reading only.** The tests run the screens as
  Android 15 would. The reader found nothing in the code that Android 16's
  changes (edge-to-edge display, the back gesture) would break.
- **The licence of the course's own writing is an open legal question.**
  The app offers it under CC BY-NC-SA 4.0, because three sources are
  NonCommercial-ShareAlike. Three others are ShareAlike without that
  condition, and their licence does not allow adaptations to be made
  NonCommercial. Whether a translation is an adaptation of the digital
  edition, and not only of the ancient text, I cannot settle. For a free
  app the practical risk is small; before any commercial use it needs
  someone qualified. The release guide sets it out.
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

The milestones of the plan are closed. What could follow is listed in the
plan's [roadmap](../PLAN.md#roadmap-after-the-release-candidate): passages
for Stages 2 to 6, a fourth Stage 6 unit (impersonal verbs, reported
speech), spaced review of constructions and scansion, Cicero and Phaedrus
packs, a streak freeze, and two items under study, the Latin read aloud and
a tutor that runs on the phone.

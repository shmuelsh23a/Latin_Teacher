# Cicero (repository "Latin Teacher")

An Android app that teaches Latin from real sentences. Kotlin and Jetpack
Compose in `app/`; the course is written by hand in `content/` and built into
`app/src/main/assets/content.db` by the Python pipeline in `pipeline/`.

**Read first:** [docs/HANDOFF.md](docs/HANDOFF.md) (current state, method,
traps), then [docs/PLAN.md](docs/PLAN.md) sections 8 (roadmap) and 10 (the
owner's decisions, which are binding). This file only holds what a session
needs before it has read those.

## Commands

The machine needs a JDK 17+ (`JAVA_HOME`) and the Android SDK (`ANDROID_HOME`
or `sdk.dir` in the git-ignored `local.properties`). On Windows use Git Bash
for `./gradlew`, or `.\gradlew.bat` in PowerShell.

| What | Command | Takes |
|---|---|---|
| App tests (Robolectric, 105) | `./gradlew :app:testDebugUnitTest` | ~6 min |
| Debug APK | `./gradlew :app:assembleDebug` | ~1 min |
| App without its extras | `./gradlew :app:compileDebugKotlin -Pfeatures=none` | ~1 min |
| Release bundle | `./gradlew :app:bundleRelease` | ~2 min |
| Pipeline tests (165; 24 skip without the sources) | `py -m unittest discover -s pipeline/tests` | 3 s |
| Release APK that installs (debug key) | `./gradlew :app:assembleRelease -PdebugSigned` | ~2 min |
| Install on a device | `adb install -r app/build/outputs/apk/debug/app-debug.apk` | |
| Smoke test on a device (`release` for the shrunk build) | `bash .claude/skills/verify/device.sh smoke` | 1 min |

- Test failures: `app/build/test-results/testDebugUnitTest/*.xml`. Pictures
  of every screen: `app/build/outputs/screens/`. Accessibility faults:
  `app/build/outputs/accessibility.txt`.
- Python is `py` on Windows (`python3` elsewhere), with `PYTHONUTF8=1`: the
  content is full of non-ASCII text.
- Do not run `pipeline/export_app.py` while Gradle is testing: both use
  `content.db`.

## Rules that are easy to break

- **Nothing from the machine goes into the repository**: no user name, home
  path, email address or key. The only personal datum allowed is the credit
  name in the README and the app.
- **Authentic Latin only.** Never write or "fix" a Latin sentence; every one
  is quoted from a source with its citation.
- **Offline only.** No network permission, no analytics, no account. A
  dependency that adds a permission to the merged manifest is a defect.
- **All interface text is in `app/src/main/res/values/strings.xml`**, never
  in Kotlin.
- **Every extra is a module** (PLAN section 8): a name in `allFeatures` in
  `app/build.gradle.kts`, reached only through `extras/Extras.kt`, tested
  with the flag both ways.
- **Stored progress is keyed by unit number.** Do not insert or reorder
  units without a migration.
- Push to `main`; no pull request unless asked. Never rewrite history.
- Say plainly what was not checked. Every report in `docs/reports/` has a
  section "What was not checked". The app has not been used by a person on a
  real phone, and no Latinist has reviewed the course: reports go on saying
  so until that changes.

## Working here

- Reports and documents are written in plain, full sentences, in the voice
  of the existing ones.
- Commit messages end with `Verified: <what was run>` or
  `Verified: none - <why>`.
- A change to the app is run on a device before it is called done: the
  `verify` skill (`.claude/skills/verify/SKILL.md`) says how.
- Before committing code, run the `code-reviewer` agent on the diff. It
  reads [REVIEW.md](REVIEW.md); a fault that got past the checks twice, or
  once at a cost, becomes an item there.
- A change to `.claude/`, CI or the reviewer's instructions is its own
  commit, made before the code it would judge.
- The handoff lives at `docs/HANDOFF.md`, not at the root.

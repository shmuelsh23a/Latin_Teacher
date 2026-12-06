# Roadmap R5: the streak freeze

Version 1.0-rc7, 2026-12-06.

## What was done

A missed day no longer has to end the streak.

- **The rule.** Every seven days in a row earn a freeze. At most two are
  held. A day without a lesson spends one, if there is one: the streak
  lives on, and that day is not counted in it. With none in hand a missed
  day ends the streak, as before. Today is never held against the learner
  before the day is over. A spent freeze is earned again by the next seven
  days of practice.
- **Nothing new is stored.** The freezes earned and spent are worked out,
  each time the streak is shown, from the days on which something was
  earned, which the app has always kept. So the progress record is the same
  with the rule and without it. On any history in which the streak in hand
  used no freeze, the number is the one it always was; a test checks this
  on 2,000 histories drawn by chance.
- **The streak card** on the Learn and Practise tabs says "1 freeze in
  hand" or "2 freezes in hand" under the count, and says nothing when there
  is none.
- **A switch in Profile**, "Streak freeze", on by default. Under it the app
  says how many freezes are in hand and on which day the last one was used.
  Switched off, the streak is days in a row again; switched on again,
  nothing has been lost, because nothing was stored.
- **A build flag.** The feature has a name, `streakFreeze`, in the list
  `allFeatures` in `app/build.gradle.kts`. `-Pfeatures=none` builds the app
  without it: the streak is days in a row, the switch is not drawn, and no
  screen mentions a freeze.

The numbers seven and two are my choice; the plan said only "one is earned
every so many days". They are two constants in
`extras/StreakFreeze.kt`.

## How it is built

This is the first feature built as section 8 of the plan asks ("every extra
is a module"), so the way it attaches is meant to serve the next one too.

- The core gained one small thing: a streak is counted by a rule
  (`StreakRule` in `progress/Streak.kt`), and the rule of the core is days
  in a row. The streak card shows whatever state the rule returns.
- The feature is the package `extras`: the rule (`StreakFreeze.kt`) and its
  switch (`StreakFreezeSetting.kt`).
- `extras/Extras.kt` is the one place where the core asks what this build
  has: which rule counts the streak, and which switches to draw in Profile.
  No core screen names the freeze.
- The flag is a `BuildConfig` field. Code shrinking is off (roadmap R7), so
  a build without the feature still carries its few lines of code, unused;
  with R7 they would be removed.

## Checks

- Unit tests of the rule: a freeze is earned on the seventh day; it passes
  over one missed day; two missed days take two; a third ends the streak;
  never more than two; today not yet practised; earning again after
  spending.
- A walk through the app with a stored history: a week of practice shows "1
  freeze in hand"; after a missed day the streak reads 8, not 1, and Profile
  says the freeze was used and when; the switch off gives 1, on again 8.
  The same test then runs the app as a build without the feature: streak 1,
  no switch, no mention of freezes, and a further week in a row earns
  nothing.
- The whole app suite was run twice: built with the feature (69 tests) and
  built with `-Pfeatures=none` (69 tests). All pass both ways, and the
  accessibility check reports no fault on the new screens.
- The build on GitHub now also compiles the app without its extras. It does
  not run the whole suite a second time there; that was done here.

## What was not checked

- **The app has still not run on a real phone.** The streak card and the
  new switch were seen only in the test's pictures. With large text "2
  freezes in hand" may run on to a second row of the card; this was not
  pictured.
- **Nobody who knows Latin has reviewed the course.** This item added no
  Latin.
- What happens when the phone's clock or time zone changes was not looked
  at: the freeze reads the same stored days as the streak always did, so it
  can be no worse, but it was not tested.
- Whether seven and two are good numbers is a question for use, not for a
  test.

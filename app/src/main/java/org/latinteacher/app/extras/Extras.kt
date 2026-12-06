package org.latinteacher.app.extras

import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import org.latinteacher.app.BuildConfig
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.Streak
import org.latinteacher.app.progress.StreakRule
import java.time.LocalDate

/**
 * The extras this build has. Each is named in the list `allFeatures` in app/build.gradle.kts and can be
 * left out there (PLAN.md, section 8: every extra is a module). The core asks here what is attached
 * and works the same when nothing is; no core screen names an extra.
 */
object Extras {
    /** Whether this build has the streak freeze. The tests set it to run the app both ways. */
    @VisibleForTesting
    var streakFreeze: Boolean = BuildConfig.STREAK_FREEZE

    /** The rule the streak is counted by: days in a row, unless the freeze is in the build and switched on. */
    fun streakRule(switchedOn: Boolean): StreakRule = if (streakFreeze && switchedOn) StreakFreeze::state else Streak.plain

    /** The switches of the extras, for the settings on the profile screen. Without extras it draws nothing. */
    @Composable
    fun Settings(progress: ProgressSnapshot, today: LocalDate, setStreakFreeze: (Boolean) -> Unit) {
        if (streakFreeze) StreakFreezeSetting(progress, today, setStreakFreeze)
    }
}

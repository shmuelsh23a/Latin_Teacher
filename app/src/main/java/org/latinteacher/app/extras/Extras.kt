package org.latinteacher.app.extras

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import org.latinteacher.app.BuildConfig
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.Streak
import org.latinteacher.app.progress.StreakRule
import org.latinteacher.app.ui.Moment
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

    /** Whether this build has the sounds for an answer. The tests set it to run the app both ways. */
    @VisibleForTesting
    var sounds: Boolean = BuildConfig.SOUNDS

    /** The rule the streak is counted by: days in a row, unless the freeze is in the build and switched on. */
    fun streakRule(switchedOn: Boolean): StreakRule = if (streakFreeze && switchedOn) StreakFreeze::state else Streak.plain

    /**
     * What the extras ask of the screen the app is shown on. With the sounds in the build, the phone's volume
     * keys set the media volume while the app is in front, which is the volume the sounds are played at. Android
     * does this by itself from version 9; before that the keys set the ring volume while nothing is sounding.
     */
    fun onScreen(activity: Activity) {
        if (sounds) activity.volumeControlStream = AudioManager.STREAM_MUSIC
    }

    /**
     * What the extras keep while the app runs. The view model makes one, tells it what happens in a lesson
     * and closes it at the end. In a build without extras it holds nothing and does nothing.
     */
    class Running(context: Context) {
        private val app = context.applicationContext
        private var made: Sounds? = null

        /**
         * The sounds, if the build has them. They are made when first wanted, and the build is asked each
         * time: a test switches the extra on and off while the app runs.
         */
        private fun sounds(): Sounds? = if (!Extras.sounds) null else made ?: Sounds(app).also { made = it }

        /** At the start of the app: whatever takes time to make ready is begun now. */
        fun start() {
            sounds()
        }

        /** Something has happened in a lesson that an extra may mark: with the sounds, it is heard. */
        fun mark(moment: Moment) {
            sounds()?.play(moment)
        }

        /** The switches of the extras, for the settings on the profile screen. Without extras it draws nothing. */
        @Composable
        fun Settings(progress: ProgressSnapshot, today: LocalDate, setStreakFreeze: (Boolean) -> Unit) {
            if (streakFreeze) StreakFreezeSetting(progress, today, setStreakFreeze)
            sounds()?.let { SoundsSetting(it.on, it::switch) }
        }

        fun close() {
            made?.close()
            made = null
        }
    }
}

package org.latinteacher.app.extras

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import android.view.accessibility.AccessibilityManager
import androidx.annotation.RawRes
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.latinteacher.app.R
import org.latinteacher.app.ui.Moment
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** The app's six sounds. Each is a file made by tools/make_sounds.py (LICENSE.md, "The sounds"). */
internal enum class Sound(@param:RawRes val file: Int, /** How long the file lasts, in thousandths of a second. */ val millis: Int) {
    RIGHT(R.raw.sound_right, 220),
    WRONG(R.raw.sound_wrong, 260),
    LESSON(R.raw.sound_lesson, 750),
    UNIT(R.raw.sound_unit, 1120),
    GOAL(R.raw.sound_goal, 620),
    STAGE(R.raw.sound_stage, 480),
}

/** What plays a sound: the phone ([PhoneSounds]), or in a test a list of what was asked for. */
internal interface SoundPlayer {
    fun play(sound: Sound)
    fun close()
}

/**
 * The sounds for an answer: one when an answer is right, a mild one when it is wrong, one when a lesson is
 * finished. The wrong one takes nothing from the learner; it only says what the screen says. Two more mark
 * what a lesson's end may bring with it, and take the place of its sound: a unit finished, the day's goal
 * reached. A sixth is for a stage passed in the placement test (docs/PLAN.md, decision 25).
 *
 * The learner's switch is kept in a small file of its own and not in the record of progress, so that the
 * record is the same with this extra and without it, and the file may be ignored or deleted.
 */
internal class Sounds(context: Context) {
    private val kept = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val player = makePlayer(context)

    /** The learner's switch: on, until it is switched off. */
    var on by mutableStateOf(kept.getBoolean(ON, true))
        private set

    fun switch(on: Boolean) {
        this.on = on
        kept.edit().putBoolean(ON, on).apply()
    }

    /** Plays the sound of this moment, unless switched off. Returns how long it lasts: 0 if nothing was asked for. */
    fun play(moment: Moment): Int {
        if (!on) return 0
        val sound = when (moment) {
            Moment.RIGHT -> Sound.RIGHT
            Moment.WRONG -> Sound.WRONG
            Moment.LESSON_DONE -> Sound.LESSON
            Moment.UNIT_DONE -> Sound.UNIT
            Moment.GOAL_REACHED -> Sound.GOAL
            Moment.STAGE_PASSED -> Sound.STAGE
        }
        player.play(sound)
        return sound.millis
    }

    fun close() = player.close()

    companion object {
        /** The file the switch is kept in, and its name there. */
        const val FILE = "sounds"
        const val ON = "on"

        /** What plays the sounds. The tests put a list in the phone's place. */
        @VisibleForTesting
        var makePlayer: (Context) -> SoundPlayer = { PhoneSounds(it) }
    }
}

/**
 * Plays the sounds with Android's own player of short sounds, which needs no library and no permission.
 *
 * - Everything is done on a thread of its own, one thing after another: making the player ready, asking
 *   whether a screen reader is on, and playing. The thread that draws the screen only hands the work over,
 *   so a sound can never hold the screen up.
 * - A sound that cannot be made ready or played is a sound not heard, and nothing more: every failure
 *   ends here.
 * - The sounds are played as media, at the volume the phone's volume keys set, and whatever the ringer is
 *   set to: the media volume alone decides, as it does for the reading aloud (docs/PLAN.md, decision 24;
 *   until 1.0-rc17 they were not played while the phone was set to silent or to vibrate). The learner's
 *   switch in Profile turns them off.
 * - No audio focus is asked for, so nothing else that is sounding is stopped or turned down: music goes on,
 *   and a screen reader goes on speaking. While a screen reader is on, the sounds are played at half
 *   strength, so that they stand behind its voice.
 */
internal class PhoneSounds(
    context: Context,
    private val worker: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, "sounds").apply { isDaemon = true } },
    private val makePool: () -> SoundPool = { pool() },
) : SoundPlayer {
    private val app = context.applicationContext

    // everything below is touched on the worker only
    private var pool: SoundPool? = null
    private val loaded = HashMap<Sound, Int>()
    private val reader by lazy { app.getSystemService(AccessibilityManager::class.java) }

    init {
        later {
            val made = makePool()
            pool = made
            for (sound in Sound.entries) {
                val id = made.load(app, sound.file, 1)
                if (id != 0) loaded[sound] = id
            }
        }
    }

    override fun play(sound: Sound) = later {
        val id = loaded[sound] ?: return@later
        val strength = if (reader.isTouchExplorationEnabled) BESIDE_A_SCREEN_READER else 1f
        // a file still being read is not played: the player answers 0 and stays silent
        pool?.play(id, strength, strength, 1, 0, 1f)
    }

    override fun close() {
        later {
            pool?.release()
            pool = null
            loaded.clear()
        }
        worker.shutdown()
    }

    private fun later(work: () -> Unit) {
        try {
            worker.execute {
                try {
                    work()
                } catch (e: Exception) {
                    Log.w(TAG, "a sound could not be played", e)
                }
            }
        } catch (e: RejectedExecutionException) {
            // closed already: there is nothing left to play it
        }
    }

    companion object {
        private const val TAG = "Sounds"

        /** How strongly a sound is played while a screen reader is on, as a part of its full strength. */
        const val BESIDE_A_SCREEN_READER = 0.5f

        /** Two sounds at once at most, so that a second answer need not wait for the tail of the first. */
        fun pool(): SoundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    }
}

package org.latinteacher.app

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.SoundPool
import android.view.accessibility.AccessibilityManager
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.extras.PhoneSounds
import org.latinteacher.app.extras.Sound
import org.latinteacher.app.extras.SoundPlayer
import org.latinteacher.app.extras.Sounds
import org.latinteacher.app.ui.Moment
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit

/**
 * The sounds for an answer, below the screen: what the phone's player is asked for, when it stays quiet, and
 * where the learner's switch is kept. That the app asks for them at the right moments is in the walkthrough.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SoundsTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val audio get() = app.getSystemService(AudioManager::class.java)

    /** The worker of the phone's player, for a test: it keeps the work it is handed until [run] is called. */
    private class Held : AbstractExecutorService() {
        val waiting = ArrayList<Runnable>()
        private var closed = false
        override fun execute(work: Runnable) {
            if (closed) throw java.util.concurrent.RejectedExecutionException()
            waiting += work
        }
        fun run() {
            while (waiting.isNotEmpty()) waiting.removeAt(0).run()
        }
        override fun shutdown() { closed = true }
        override fun shutdownNow(): List<Runnable> = waiting.toList().also { closed = true }
        override fun isShutdown() = closed
        override fun isTerminated() = closed && waiting.isEmpty()
        override fun awaitTermination(timeout: Long, unit: TimeUnit) = isTerminated
    }

    private val worker = Held()
    private var pool: SoundPool? = null

    /** The phone's player with a worker that the test runs by hand, and the player of short sounds it made. */
    private fun phone() = PhoneSounds(app, worker) { PhoneSounds.pool().also { pool = it } }.also { worker.run() }

    /** What was played, as the files' names and how strongly each was played. */
    private fun played(): List<Pair<Sound, Float>> {
        val shadow = shadowOf(pool!!)
        return Sound.entries.flatMap { sound -> shadow.getResourcePlaybacks(sound.file).map { sound to it.leftVolume } }
    }

    @After
    fun normal() {
        Sounds.makePlayer = { PhoneSounds(it) }
    }

    @Test
    fun thePhonePlaysTheSoundThatIsAskedFor() {
        val phone = phone()
        assertEquals(emptyList<Any>(), played())
        for (sound in Sound.entries) {
            phone.play(sound)
            worker.run()
            assertEquals(listOf(sound to 1f), played())
            shadowOf(pool!!).clearPlayed()
        }
        // three different files, so that no two moments sound alike
        assertEquals(3, Sound.entries.map { it.file }.toSet().size)
    }

    @Test
    fun thePhoneIsQuietWhenItIsSetToSilentOrToVibrate() {
        val phone = phone()
        for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
            audio.ringerMode = mode
            for (sound in Sound.entries) phone.play(sound)
            worker.run()
            assertEquals("ringer mode $mode", emptyList<Any>(), played())
        }
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        phone.play(Sound.WRONG)
        worker.run()
        assertEquals(listOf(Sound.WRONG to 1f), played())
    }

    @Test
    fun besideAScreenReaderASoundIsPlayedAtHalfStrength() {
        val phone = phone()
        shadowOf(app.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
        phone.play(Sound.RIGHT)
        worker.run()
        assertEquals(listOf(Sound.RIGHT to 0.5f), played())
    }

    /** Nothing of a sound is done on the thread that asks for it: it is all handed to the worker. */
    @Test
    fun theThreadThatDrawsTheScreenOnlyHandsTheWorkOver() {
        var made = 0
        val phone = PhoneSounds(app, worker) { made++; PhoneSounds.pool().also { pool = it } }
        assertEquals("the player is not made on the thread that asked", 0, made)
        assertEquals(1, worker.waiting.size)
        worker.run()
        assertEquals(1, made)
        phone.play(Sound.LESSON)
        assertEquals("nothing is played on the thread that asked", emptyList<Any>(), played())
        assertEquals(1, worker.waiting.size)
        worker.run()
        assertEquals(listOf(Sound.LESSON to 1f), played())
    }

    @Test
    fun aSoundThatCannotBeMadeReadyStopsNothing() {
        // the phone gives no player at all
        val none = PhoneSounds(app, worker) { throw RuntimeException("no audio on this phone") }
        worker.run()
        for (sound in Sound.entries) none.play(sound)
        worker.run()
        none.close()
        worker.run()
        // closed, a player is asked again: nothing is played, and nothing fails
        val second = Held()
        val closed = PhoneSounds(app, second) { PhoneSounds.pool().also { pool = it } }
        second.run()
        closed.close()
        second.run()
        closed.play(Sound.RIGHT)
        second.run()
        assertEquals(emptyList<Any>(), played())
        // and the app's own part goes on working over a player that fails
        val third = Held()
        Sounds.makePlayer = { PhoneSounds(it, third) { throw RuntimeException("no audio on this phone") } }
        val sounds = Sounds(app)
        Moment.entries.forEach(sounds::play)
        assertEquals("making ready, and three sounds to play", 4, third.waiting.size)
        // each is tried and fails: that this returns, and throws nothing, is the check
        third.run()
    }

    /** What is asked of the player, for a test of the part above it. */
    private class Asked : SoundPlayer {
        val sounds = ArrayList<Sound>()
        var closed = false
        override fun play(sound: Sound) { sounds += sound }
        override fun close() { closed = true }
    }

    @Test
    fun theSwitchIsKeptInAFileOfItsOwnAndSilencesEverySound() {
        val asked = Asked()
        Sounds.makePlayer = { asked }
        val sounds = Sounds(app)
        assertTrue("on, until it is switched off", sounds.on)
        Moment.entries.forEach(sounds::play)
        assertEquals(listOf(Sound.RIGHT, Sound.WRONG, Sound.LESSON), asked.sounds)

        sounds.switch(false)
        asked.sounds.clear()
        Moment.entries.forEach(sounds::play)
        assertEquals(emptyList<Sound>(), asked.sounds)
        // the switch outlives the app: it is read again from its file
        assertFalse(Sounds(app).on)
        assertFalse(app.getSharedPreferences(Sounds.FILE, Context.MODE_PRIVATE).getBoolean(Sounds.ON, true))
        // and the record of progress was not opened for it, let alone written
        assertFalse(app.getDatabasePath("progress.db").exists())

        Sounds(app).switch(true)
        val again = Sounds(app)
        assertTrue(again.on)
        again.play(Moment.RIGHT)
        assertEquals(listOf(Sound.RIGHT), asked.sounds)
        again.close()
        assertTrue(asked.closed)
    }
}

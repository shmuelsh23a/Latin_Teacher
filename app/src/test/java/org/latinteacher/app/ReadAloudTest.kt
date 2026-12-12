package org.latinteacher.app

import android.app.Application
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Looper
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.extras.AssetsPack
import org.latinteacher.app.extras.Pack
import org.latinteacher.app.extras.PhoneVoice
import org.latinteacher.app.extras.ReadAloud
import org.latinteacher.app.extras.Sound
import org.latinteacher.app.extras.Voice
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.ShadowMediaPlayer.State
import org.robolectric.shadows.util.DataSource
import java.io.File
import java.io.FileNotFoundException

/**
 * The Latin read aloud (roadmap R9), below the screen: what the phone's player is asked for, when it stays
 * quiet, and what a file that is missing or broken does. That the button stands where it should and asks
 * for the right text is in the walkthrough.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadAloudTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val audio get() = app.getSystemService(AudioManager::class.java)

    private val worker = Held()
    private val players = ArrayList<MediaPlayer>()
    private val slept = ArrayList<Long>()
    private var found: Set<String>? = null

    /**
     * A pack of two texts for a test. Each lies at a place of its own in its file, as a text does in the app's
     * package, so that what the player was given says which text was asked for ([given]).
     */
    private inner class Two : Pack {
        val files = listOf("s1", "s2").associateWith { name ->
            File(app.cacheDir, "$name.ogg").apply { writeBytes(ByteArray(64) { 1 }) }
        }
        override fun names() = files.keys
        override fun open(name: String): AssetFileDescriptor {
            val file = files[name] ?: throw FileNotFoundException(name)
            val start = startOf(name)
            return AssetFileDescriptor(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), start, file.length() - start)
        }
    }

    /** Where the sound of a text begins in its file, in the pack [Two]. */
    private fun startOf(name: String) = name.removePrefix("s").toLong() * 8

    /** The text a player was given to play, by the place of its sound. */
    private fun given(player: MediaPlayer): String? =
        listOf("s1", "s2").singleOrNull { shadowOf(player).dataSource == DataSource.toDataSource(java.io.FileDescriptor(), startOf(it), 64 - startOf(it)) }

    /** The phone's voice with a worker that the test runs by hand; the list of the pack has then been handed over. */
    private fun phone(pack: Pack = Two(), makePlayer: () -> MediaPlayer = { MediaPlayer() }): PhoneVoice {
        val voice = PhoneVoice(app, pack, worker, { makePlayer().also { players += it } }, { slept += it }) { found = it }
        run()
        return voice
    }

    /** Does the work that waits, and what it hands back to the screen's thread. */
    private fun run() {
        worker.run()
        shadowOf(Looper.getMainLooper()).idle()
        worker.run()
    }

    private fun state(player: MediaPlayer): State = shadowOf(player).state

    @Before
    fun anyFileCanBePlayed() {
        DataSource.setFileDescriptorTransform { _, offset -> "file at $offset" }
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(3000, 0) }
    }

    @After
    fun normal() {
        ReadAloud.makeVoice = { context, found -> PhoneVoice(context, found = found) }
        ReadAloud.clock = { android.os.SystemClock.uptimeMillis() }
        ShadowMediaPlayer.resetStaticState()
        DataSource.reset()
    }

    @Test
    fun thePhoneIsToldWhichTextsItHasAndReadsTheOneAskedFor() {
        val voice = phone()
        assertEquals(setOf("s1", "s2"), found)
        assertEquals("nothing is played before it is asked for", 0, players.size)
        voice.speak("s2", 0)
        run()
        assertEquals(1, players.size)
        assertEquals(State.STARTED, state(players[0]))
        assertEquals("the file of the text asked for, and no other", "s2", given(players[0]))
        // played as speech in the media stream, with the phone's other sound turned down for as long as it lasts
        val request = shadowOf(audio).lastAudioFocusRequest
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK, request.durationHint)
        for (told in listOf(shadowOf(players[0]).audioAttributes, request.audioFocusRequest.audioAttributes)) {
            assertEquals(AudioAttributes.USAGE_MEDIA, told.usage)
            assertEquals(AudioAttributes.CONTENT_TYPE_SPEECH, told.contentType)
        }
        assertNull("the phone's sound is still held", shadowOf(audio).lastAbandonedAudioFocusRequest)
        // at its end the player is given back, and so is the phone's sound
        shadowOf(players[0]).invokeCompletionListener()
        run()
        assertEquals(State.END, state(players[0]))
        assertNotNull(shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun aTextAskedForAgainIsReadAgainAndOneTextIsReadAtATime() {
        val voice = phone()
        voice.speak("s1", 0)
        run()
        voice.speak("s1", 0)
        run()
        assertEquals(listOf(State.END, State.STARTED), players.map(::state))
        voice.speak("s2", 0)
        run()
        assertEquals(listOf(State.END, State.END, State.STARTED), players.map(::state))
        assertEquals(listOf("s1", "s1", "s2"), players.map(::given))
        voice.stop()
        run()
        assertEquals(listOf(State.END, State.END, State.END), players.map(::state))
    }

    @Test
    fun aTextAskedForIsReadWhenThePhoneIsSetToSilentOrToVibrate() {
        // the reading follows the media volume alone (docs/PLAN.md, decision 18): unlike the sound of an
        // answer it is asked for, and on a phone kept on vibrate the button did nothing
        val voice = phone()
        val modes = listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE, AudioManager.RINGER_MODE_NORMAL)
        for ((asked, mode) in modes.withIndex()) {
            audio.ringerMode = mode
            voice.speak("s1", 0)
            run()
            assertEquals("ringer mode $mode", asked + 1, players.size)
            assertEquals("ringer mode $mode", State.STARTED, state(players.last()))
        }
    }

    @Test
    fun aTextIsNotReadWhileThePhoneRefusesItsSound() {
        val voice = phone()
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        voice.speak("s1", 0)
        run()
        assertEquals("as during a call", listOf(State.END), players.map(::state))
        // and what takes the phone's sound later stops the reading
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        voice.speak("s1", 0)
        run()
        assertEquals(State.STARTED, state(players[1]))
        shadowOf(audio).lastAudioFocusRequest.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        run()
        assertEquals(State.END, state(players[1]))
    }

    /** Nothing of the reading is done on the thread that asks for it: it is all handed to the worker. */
    @Test
    fun theThreadThatDrawsTheScreenOnlyHandsTheWorkOver() {
        var asked = 0
        val pack = object : Pack by Two() {
            override fun names(): Set<String> { asked++; return setOf("s1") }
        }
        val voice = PhoneVoice(app, pack, worker, { MediaPlayer().also { players += it } }, { slept += it }) { found = it }
        assertEquals("the pack is not looked at on the thread that asked", 0, asked)
        assertEquals(1, worker.waiting.size)
        run()
        assertEquals(setOf("s1"), found)
        voice.speak("s1", 0)
        assertEquals("nothing is played on the thread that asked", 0, players.size)
        assertEquals(1, worker.waiting.size)
        voice.stop()
        assertEquals(2, worker.waiting.size)
        run()
    }

    @Test
    fun aFileThatIsMissingOrCannotBePlayedStopsNothing() {
        val pack = Two()
        val voice = phone(pack)
        // the list names a text whose file is not there
        voice.speak("s3", 0)
        run()
        assertEquals(listOf(State.END), players.map(::state))
        // a file the player cannot read
        ShadowMediaPlayer.setMediaInfoProvider { throw IllegalArgumentException("not a sound") }
        voice.speak("s1", 0)
        run()
        assertEquals(listOf(State.END, State.END), players.map(::state))
        // the phone gives no player at all
        val none = phone(pack) { throw RuntimeException("no audio on this phone") }
        none.speak("s1", 0)
        run()
        // and after each of these the next text is read
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(3000, 0) }
        voice.speak("s2", 0)
        run()
        assertEquals(State.STARTED, state(players.last()))
        // a player that fails while it plays is given back
        shadowOf(players.last()).invokeErrorListener(MediaPlayer.MEDIA_ERROR_UNKNOWN, 0)
        run()
        assertEquals(State.END, state(players.last()))
        // closed, it is asked again: nothing is played, and nothing fails
        val before = players.size
        voice.close()
        run()
        voice.speak("s1", 0)
        voice.stop()
        run()
        assertEquals(before, players.size)
    }

    @Test
    fun aPackThatCannotBeReadIsNoPack() {
        val broken = object : Pack {
            override fun names(): Set<String> = throw org.json.JSONException("not a list")
            override fun open(name: String): AssetFileDescriptor = throw FileNotFoundException(name)
        }
        phone(broken)
        assertNull("no text has a button", found)
    }

    /**
     * The pack inside the app. The app as it is built for the tests carries none: there is nothing to read,
     * and nothing fails. Built with -PreadAloudPack it carries the sound of the course, and then the list is
     * the one pipeline/speak.py wrote and a file is found by the name of its text.
     */
    @Test
    fun thePackInsideTheAppIsFoundWhereTheBuildPutsIt() {
        val pack = AssetsPack(app)
        if (System.getProperty("readAloudPack") != "true") {
            assertEquals(emptySet<String>(), pack.names())
            return
        }
        val index = org.json.JSONObject(File("packs/readAloud/readaloud/index.json").readText())
        val names = index.getJSONArray("names").let { list -> (0 until list.length()).map { list.getString(it) } }
        assertEquals(index.getInt("files"), names.size)
        assertEquals(names.toSet(), pack.names())
        for (name in listOf(names.first(), names.last())) {
            pack.open(name).use { file ->
                assertEquals(name, File("packs/readAloud/readaloud/$name.ogg").length(), file.length)
                val head = ByteArray(4)
                file.createInputStream().use { it.read(head) }
                assertEquals("an Ogg file", "OggS", String(head))
            }
        }
        // the sound is offered under the GPL, and its text goes with it: the Sources screen says it is here
        val licence = app.assets.open("${ReadAloud.FOLDER}/COPYING").use { it.readBytes().toString(Charsets.UTF_8) }
        assertEquals(File("packs/readAloud/readaloud/COPYING").readText(), licence)
        assertTrue(licence.trimStart().startsWith("GNU GENERAL PUBLIC LICENSE"))
    }

    /** Making a file ready takes a moment. A reading that is stopped in that moment does not begin. */
    @Test
    fun aReadingStoppedWhileItsFileIsMadeReadyDoesNotBegin() {
        var voice: PhoneVoice? = null
        var stopNow = false
        voice = phone { if (stopNow) voice!!.stop(); MediaPlayer() }
        stopNow = true
        voice.speak("s1", 0)
        run()
        assertEquals(listOf(State.END), players.map(::state))
        assertNull("the phone's other sound was not turned down for it", shadowOf(audio).lastAudioFocusRequest)
        // and the next one asked for is read
        stopNow = false
        voice.speak("s2", 0)
        run()
        assertEquals(listOf(State.END, State.STARTED), players.map(::state))
    }

    @Test
    fun aReadingWaitsForTheSoundOfAnAnswerToEnd() {
        ReadAloud.clock = { 10_000 }
        val voice = phone()
        voice.speak("s1", 10_200)
        run()
        assertEquals(listOf(200L), slept)
        assertEquals(listOf(State.STARTED), players.map(::state))
        // never long, whatever it is told
        voice.speak("s1", 99_000)
        run()
        assertEquals(listOf(200L, PhoneVoice.LONGEST_WAIT), slept)
        // a time that is past is no wait
        voice.speak("s1", 9_000)
        run()
        assertEquals(2, slept.size)
        // stopped while it waited, it does not begin
        val waiting = PhoneVoice(app, Two(), worker, { MediaPlayer().also { players += it } },
            sleep = { slept += it; stopLater?.invoke() }) { }
        run()
        val made = players.size
        stopLater = { waiting.stop() }
        waiting.speak("s2", 10_100)
        run()
        assertEquals(made, players.size)
    }

    private var stopLater: (() -> Unit)? = null

    /** What is asked of the voice, for a test of the part above it. */
    private class Asked : Voice {
        val said = ArrayList<Pair<String, Long>>()
        var stops = 0
        var closed = false
        override fun speak(name: String, notBefore: Long) { said += name to notBefore }
        override fun stop() { stops++ }
        override fun close() { closed = true }
    }

    @Test
    fun theReadingStopsWhenItsTextIsLeftAndIsNotBegunOverTheSoundOfAnAnswer() {
        val asked = Asked()
        var tell: ((Set<String>) -> Unit)? = null
        ReadAloud.makeVoice = { _, found -> tell = found; asked }
        ReadAloud.clock = { 5_000 }
        val aloud = ReadAloud(app)
        assertEquals("until the pack has been looked at, no text has a button", emptySet<String>(), aloud.onPhone)
        tell!!(setOf("s7"))
        assertEquals(setOf("s7"), aloud.onPhone)

        aloud.speak("s7")
        assertEquals(listOf("s7" to 0L), asked.said)
        // another text is left: the one being read goes on
        aloud.left("s8")
        assertEquals(0, asked.stops)
        aloud.left("s7")
        assertEquals(1, asked.stops)
        // left already, it is not stopped twice
        aloud.left("s7")
        assertEquals(1, asked.stops)

        // the sound of an answer begins now: what is asked for is read when it has ended
        aloud.after(Sound.WRONG.millis)
        aloud.speak("s7")
        assertEquals("s7" to 5_000L + Sound.WRONG.millis, asked.said.last())
        aloud.quiet()
        assertEquals(2, asked.stops)
        aloud.close()
        assertTrue(asked.closed)
    }

    @Test
    fun aTextHasOneNameAndALineIsToldFromThoseOfAnotherPassage() {
        assertEquals("s12", ReadAloud.sentence(12))
        assertEquals("r34", ReadAloud.passageSentence(34))
        assertEquals("p-aeneid-1-proem-0", ReadAloud.passageLine("aeneid-1-proem", 0))
        assertTrue(ReadAloud.isLineOf("p-aeneid-1-proem-10", "aeneid-1-proem"))
        assertFalse(ReadAloud.isLineOf("p-aeneid-1-proem-10", "aeneid-1"))
        assertFalse(ReadAloud.isLineOf("p-aeneid-1-", "aeneid-1"))
        assertFalse(ReadAloud.isLineOf("s12", "aeneid-1"))
    }

    /** The sound of an answer is said to last as long as its file does, so that nothing is read over its end. */
    @Test
    fun theSoundsOfAnAnswerLastAsLongAsTheyAreSaidTo() {
        for (sound in Sound.entries) {
            val bytes = app.resources.openRawResource(sound.file).use { it.readBytes() }
            fun number(at: Int, size: Int) = (0 until size).sumOf { (bytes[at + it].toInt() and 0xff) shl (8 * it) }
            assertEquals("a plain WAV file", "RIFF", String(bytes, 0, 4))
            assertEquals("data", String(bytes, 36, 4))
            val millis = number(40, 4) * 1000L / number(28, 4)       // the bytes of sound over the bytes a second
            assertEquals(sound.name, millis, sound.millis.toLong())
        }
        assertSame(Sound.RIGHT, Sound.entries.first())
    }
}

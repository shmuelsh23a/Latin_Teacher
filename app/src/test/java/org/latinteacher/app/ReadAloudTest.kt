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
import org.latinteacher.app.extras.Reader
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
    private var found: Map<Reader, Set<String>>? = null

    /**
     * A pack of two texts in each of the two voices, for a test. Each lies at a place of its own in its file,
     * as a text does in the app's package, so that what the player was given says which text was asked for
     * and in which voice ([given]).
     */
    private inner class Two : Pack {
        val files = Reader.entries.flatMap { reader -> listOf("s1", "s2").map { reader to it } }.associateWith { (reader, name) ->
            File(app.cacheDir, "${reader.folder}-$name.ogg").apply { writeBytes(ByteArray(64) { 1 }) }
        }
        override fun names() = Reader.entries.associateWith { setOf("s1", "s2") }
        override fun open(reader: Reader, name: String): AssetFileDescriptor {
            val file = files[reader to name] ?: throw FileNotFoundException(name)
            val start = startOf(reader, name)
            return AssetFileDescriptor(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), start, file.length() - start)
        }
    }

    /** Where the sound of a text in a voice begins in its file, in the pack [Two]. */
    private fun startOf(reader: Reader, name: String) = (reader.ordinal * 2 + name.removePrefix("s").toLong()) * 8

    /** The text a player was given to play and the voice it is in, by the place of its sound. */
    private fun given(player: MediaPlayer): Pair<Reader, String>? =
        Reader.entries.flatMap { reader -> listOf("s1", "s2").map { reader to it } }.singleOrNull { (reader, name) ->
            val start = startOf(reader, name)
            shadowOf(player).dataSource == DataSource.toDataSource(java.io.FileDescriptor(), start, 64 - start)
        }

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
        assertEquals(mapOf(Reader.NICOLA to setOf("s1", "s2"), Reader.SARA to setOf("s1", "s2")), found)
        assertEquals("nothing is played before it is asked for", 0, players.size)
        voice.speak(Reader.NICOLA, "s2", 0)
        run()
        assertEquals(1, players.size)
        assertEquals(State.STARTED, state(players[0]))
        assertEquals("the file of the text asked for in the voice asked for, and no other", Reader.NICOLA to "s2", given(players[0]))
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
        // the same text in the other voice is another file
        voice.speak(Reader.SARA, "s2", 0)
        run()
        assertEquals(State.STARTED, state(players[1]))
        assertEquals(Reader.SARA to "s2", given(players[1]))
    }

    @Test
    fun aTextAskedForAgainIsReadAgainAndOneTextIsReadAtATime() {
        val voice = phone()
        voice.speak(Reader.NICOLA, "s1", 0)
        run()
        voice.speak(Reader.NICOLA, "s1", 0)
        run()
        assertEquals(listOf(State.END, State.STARTED), players.map(::state))
        voice.speak(Reader.NICOLA, "s2", 0)
        run()
        assertEquals(listOf(State.END, State.END, State.STARTED), players.map(::state))
        assertEquals(listOf("s1", "s1", "s2").map { Reader.NICOLA to it }, players.map(::given))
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
            voice.speak(Reader.NICOLA, "s1", 0)
            run()
            assertEquals("ringer mode $mode", asked + 1, players.size)
            assertEquals("ringer mode $mode", State.STARTED, state(players.last()))
        }
    }

    @Test
    fun aTextIsNotReadWhileThePhoneRefusesItsSound() {
        val voice = phone()
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        voice.speak(Reader.NICOLA, "s1", 0)
        run()
        assertEquals("as during a call", listOf(State.END), players.map(::state))
        // and what takes the phone's sound later stops the reading
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        voice.speak(Reader.NICOLA, "s1", 0)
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
            override fun names(): Map<Reader, Set<String>> { asked++; return mapOf(Reader.NICOLA to setOf("s1")) }
        }
        val voice = PhoneVoice(app, pack, worker, { MediaPlayer().also { players += it } }, { slept += it }) { found = it }
        assertEquals("the pack is not looked at on the thread that asked", 0, asked)
        assertEquals(1, worker.waiting.size)
        run()
        assertEquals(mapOf(Reader.NICOLA to setOf("s1")), found)
        voice.speak(Reader.NICOLA, "s1", 0)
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
        voice.speak(Reader.NICOLA, "s3", 0)
        run()
        assertEquals(listOf(State.END), players.map(::state))
        // a file the player cannot read
        ShadowMediaPlayer.setMediaInfoProvider { throw IllegalArgumentException("not a sound") }
        voice.speak(Reader.NICOLA, "s1", 0)
        run()
        assertEquals(listOf(State.END, State.END), players.map(::state))
        // the phone gives no player at all
        val none = phone(pack) { throw RuntimeException("no audio on this phone") }
        none.speak(Reader.NICOLA, "s1", 0)
        run()
        // and after each of these the next text is read
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(3000, 0) }
        voice.speak(Reader.NICOLA, "s2", 0)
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
        voice.speak(Reader.NICOLA, "s1", 0)
        voice.stop()
        run()
        assertEquals(before, players.size)
    }

    @Test
    fun aPackThatCannotBeReadIsNoPack() {
        val broken = object : Pack {
            override fun names(): Map<Reader, Set<String>> = throw org.json.JSONException("not a list")
            override fun open(reader: Reader, name: String): AssetFileDescriptor = throw FileNotFoundException(name)
        }
        phone(broken)
        assertNull("no text has a button", found)
    }

    /**
     * The pack inside the app. A build with the feature readAloud carries the sound of the course (the build
     * tells the tests so): the list is the one pipeline/speak.py wrote and a file is found by the name of its
     * text. A build without the feature carries none: there is nothing to read, and nothing fails.
     */
    @Test
    fun thePackInsideTheAppIsFoundWhereTheBuildPutsIt() {
        val pack = AssetsPack(app)
        if (System.getProperty("readAloudPack") != "true") {
            assertEquals(emptyMap<Reader, Set<String>>(), pack.names())
            return
        }
        val found = pack.names()
        assertEquals("the pack holds each voice the app offers", Reader.entries.toSet(), found.keys)
        val opened = HashMap<String, ArrayList<ByteArray>>()
        for (reader in Reader.entries) {
            val folder = "packs/readAloud/readaloud/${reader.folder}"
            val index = org.json.JSONObject(File("$folder/index.json").readText())
            val names = index.getJSONArray("names").let { list -> (0 until list.length()).map { list.getString(it) } }
            assertEquals(index.getInt("files"), names.size)
            assertEquals(reader.folder, names.toSet(), found[reader])
            for (name in listOf(names.first(), names.last())) {
                // what the app opens for this voice is this voice's file, to the last byte
                val bytes = pack.open(reader, name).use { file ->
                    assertEquals("${reader.folder}/$name", File("$folder/$name.ogg").length(), file.length)
                    file.createInputStream().use { it.readBytes() }
                }
                assertTrue("${reader.folder}/$name", File("$folder/$name.ogg").readBytes().contentEquals(bytes))
                assertEquals("an Ogg file", "OggS", String(bytes, 0, 4))
                opened.getOrPut(name) { ArrayList() } += bytes
            }
        }
        // and the voices do not share a file: the same text is another sound in each
        for ((name, files) in opened) {
            assertEquals(name, Reader.entries.size, files.size)
            assertFalse(name, files[0].contentEquals(files[1]))
        }
        // the sound is offered under the terms of the course (docs/PLAN.md, decision 20): the pack in the app is
        // its voices and nothing else, and carries no text of another work's licence. (A phone lists the folders
        // of the pack; Robolectric lists every file in them by its path: the first part of each is held.)
        assertEquals(Reader.entries.map { it.folder }.toSet(), app.assets.list(ReadAloud.FOLDER)!!.map { it.substringBefore('/') }.toSet())
    }

    /**
     * The pack as it lies in the repository, whatever this build carries: its voices are the ones the app
     * offers, each in the folder the app looks in and each with the same texts, so that a learner who changes
     * the voice loses no button. pipeline/speak.py names the folders (`COURSE_VOICES`), the app names them
     * again ([Reader]), and here the two are held together.
     */
    @Test
    fun theVoicesOfThePackAreTheOnesTheAppOffers() {
        val folders = File("packs/readAloud/readaloud").listFiles { file -> File(file, ReadAloud.INDEX).isFile }!!.map { it.name }
        assertEquals(Reader.entries.map { it.folder }.sorted(), folders.sorted())
        assertEquals("the first is the one that reads until another is chosen", "kokoro-it", Reader.entries.first().folder)
        val lists = AssetsPack.listed { path -> File("packs/readAloud/$path").readText() }
        assertEquals(Reader.entries.toSet(), lists.keys)
        assertTrue(lists.getValue(Reader.NICOLA).size > 2000)
        assertEquals(lists[Reader.NICOLA], lists[Reader.SARA])
        // the sentence a voice reads where it is chosen is in the pack in each voice
        assertEquals(ReadAloud.sentence(689452112), ReadAloud.SAMPLE)
        for (reader in Reader.entries) assertTrue(reader.folder, ReadAloud.SAMPLE in lists.getValue(reader))
        for (reader in Reader.entries) {
            val index = org.json.JSONObject(File("packs/readAloud/readaloud/${reader.folder}/index.json").readText())
            assertEquals("the list says whose it is", reader.folder, index.getString("voice"))
        }
    }

    /** A pack may hold one voice of the two, and a list that cannot be read is a voice that is not there. */
    @Test
    fun aVoiceWhoseListIsMissingOrBrokenIsNotInThePack() {
        val list = """{"names": ["s1", "s2"]}"""
        fun path(reader: Reader) = "${ReadAloud.FOLDER}/${reader.folder}/${ReadAloud.INDEX}"
        val asked = ArrayList<String>()
        val both = AssetsPack.listed { asked += it; list }
        assertEquals(Reader.entries.map(::path), asked)
        assertEquals(Reader.entries.associateWith { setOf("s1", "s2") }, both)
        val one = AssetsPack.listed { if (it == path(Reader.SARA)) list else throw FileNotFoundException(it) }
        assertEquals(mapOf(Reader.SARA to setOf("s1", "s2")), one)
        val broken = AssetsPack.listed { if (it == path(Reader.NICOLA)) list else "not a list" }
        assertEquals(mapOf(Reader.NICOLA to setOf("s1", "s2")), broken)
        val unnamed = AssetsPack.listed { if (it == path(Reader.NICOLA)) list else "{}" }
        assertEquals(mapOf(Reader.NICOLA to setOf("s1", "s2")), unnamed)
        assertEquals(emptyMap<Reader, Set<String>>(), AssetsPack.listed { throw FileNotFoundException(it) })
    }

    /** Making a file ready takes a moment. A reading that is stopped in that moment does not begin. */
    @Test
    fun aReadingStoppedWhileItsFileIsMadeReadyDoesNotBegin() {
        var voice: PhoneVoice? = null
        var stopNow = false
        voice = phone { if (stopNow) voice!!.stop(); MediaPlayer() }
        stopNow = true
        voice.speak(Reader.NICOLA, "s1", 0)
        run()
        assertEquals(listOf(State.END), players.map(::state))
        assertNull("the phone's other sound was not turned down for it", shadowOf(audio).lastAudioFocusRequest)
        // and the next one asked for is read
        stopNow = false
        voice.speak(Reader.NICOLA, "s2", 0)
        run()
        assertEquals(listOf(State.END, State.STARTED), players.map(::state))
    }

    @Test
    fun aReadingWaitsForTheSoundOfAnAnswerToEnd() {
        ReadAloud.clock = { 10_000 }
        val voice = phone()
        voice.speak(Reader.NICOLA, "s1", 10_200)
        run()
        assertEquals(listOf(200L), slept)
        assertEquals(listOf(State.STARTED), players.map(::state))
        // never long, whatever it is told
        voice.speak(Reader.NICOLA, "s1", 99_000)
        run()
        assertEquals(listOf(200L, PhoneVoice.LONGEST_WAIT), slept)
        // a time that is past is no wait
        voice.speak(Reader.NICOLA, "s1", 9_000)
        run()
        assertEquals(2, slept.size)
        // stopped while it waited, it does not begin
        val waiting = PhoneVoice(app, Two(), worker, { MediaPlayer().also { players += it } },
            sleep = { slept += it; stopLater?.invoke() }) { }
        run()
        val made = players.size
        stopLater = { waiting.stop() }
        waiting.speak(Reader.NICOLA, "s2", 10_100)
        run()
        assertEquals(made, players.size)
    }

    private var stopLater: (() -> Unit)? = null

    /** What is asked of the voice, for a test of the part above it. */
    private class Asked : Voice {
        val said = ArrayList<Pair<String, Long>>()
        val readers = ArrayList<Reader>()
        var stops = 0
        var closed = false
        override fun speak(reader: Reader, name: String, notBefore: Long) { said += name to notBefore; readers += reader }
        override fun stop() { stops++ }
        override fun close() { closed = true }
    }

    @Test
    fun theReadingStopsWhenItsTextIsLeftAndIsNotBegunOverTheSoundOfAnAnswer() {
        val asked = Asked()
        var tell: ((Map<Reader, Set<String>>) -> Unit)? = null
        ReadAloud.makeVoice = { _, found -> tell = found; asked }
        ReadAloud.clock = { 5_000 }
        val aloud = ReadAloud(app)
        assertEquals("until the pack has been looked at, no text has a button", emptySet<String>(), aloud.onPhone)
        tell!!(mapOf(Reader.NICOLA to setOf("s7")))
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

    /** The reading aloud over a voice that only notes what it is asked, told that the phone has these voices. */
    private fun aloudWith(asked: Asked, held: Map<Reader, Set<String>>): ReadAloud {
        ReadAloud.makeVoice = { _, found -> found(held); asked }
        return ReadAloud(app)
    }

    private fun keptVoice(): String? = app.getSharedPreferences(ReadAloud.FILE, 0).getString(ReadAloud.VOICE, null)

    /** The learner's choice between the voices (docs/PLAN.md, decision 19): the first until another is chosen, and kept. */
    @Test
    fun theVoiceTheLearnerChoseReadsAndTheChoiceIsKept() {
        val both = mapOf(Reader.NICOLA to setOf("s7", "s8"), Reader.SARA to setOf("s7", "s8"))
        val asked = Asked()
        val aloud = aloudWith(asked, both)
        assertEquals(Reader.NICOLA, aloud.chosen)
        assertEquals(Reader.NICOLA, aloud.reader)
        assertEquals(listOf(Reader.NICOLA, Reader.SARA), aloud.readers)
        assertNull("nothing is kept until the learner chooses", keptVoice())
        aloud.speak("s7")
        assertEquals(listOf(Reader.NICOLA), asked.readers)

        // the voice is changed while a text is read: the reading stops, and is not begun again in the other voice
        aloud.choose(Reader.SARA)
        assertEquals(1, asked.stops)
        assertEquals(1, asked.said.size)
        assertEquals(Reader.SARA, aloud.reader)
        assertEquals("kokoro-it-sara", keptVoice())
        // what was being read is forgotten with it: leaving that text now stops nothing
        aloud.left("s7")
        assertEquals(1, asked.stops)
        // and the next text asked for is read in the voice chosen
        aloud.speak("s8")
        assertEquals(listOf(Reader.NICOLA, Reader.SARA), asked.readers)
        // the voice already chosen, chosen again, stops nothing
        aloud.choose(Reader.SARA)
        assertEquals(1, asked.stops)

        // the app is opened again: the choice is the one that was kept
        val again = Asked()
        val later = aloudWith(again, both)
        assertEquals(Reader.SARA, later.chosen)
        later.speak("s7")
        assertEquals(listOf(Reader.SARA), again.readers)
        later.choose(Reader.NICOLA)
        assertEquals("kokoro-it", keptVoice())
        // it is kept in a file of its own, and nothing of it in the record of progress
        assertEquals(setOf(ReadAloud.VOICE), app.getSharedPreferences(ReadAloud.FILE, 0).all.keys)
    }

    /**
     * A voice can be heard where it is chosen (docs/PLAN.md, decision 21): the sample is read in the voice
     * asked for, chosen or not, and the choice stays as it is.
     */
    @Test
    fun aVoiceIsHeardBeforeItIsChosenAndTheChoiceStays() {
        val both = Reader.entries.associateWith { setOf(ReadAloud.SAMPLE, "s8") }
        val asked = Asked()
        val aloud = aloudWith(asked, both)
        for (reader in Reader.entries) assertTrue(reader.folder, aloud.hasSample(reader))
        aloud.sample(Reader.SARA)
        assertEquals("the sample, in the voice asked for and not in the one chosen", listOf(Reader.SARA), asked.readers)
        assertEquals(listOf(ReadAloud.SAMPLE), asked.said.map { it.first })
        assertEquals(Reader.NICOLA, aloud.chosen)
        assertEquals(Reader.NICOLA, aloud.reader)
        assertNull("hearing a voice keeps nothing", keptVoice())
        assertEquals(0, asked.stops)
        // a text asked for is still read in the voice chosen
        aloud.speak("s8")
        assertEquals(listOf(Reader.SARA, Reader.NICOLA), asked.readers)

        // the sample stops when the profile is left, like any text that is left
        aloud.sample(Reader.NICOLA)
        aloud.left(ReadAloud.SAMPLE)
        assertEquals(1, asked.stops)
        // and when the voice is changed while it is read
        aloud.sample(Reader.SARA)
        aloud.choose(Reader.SARA)
        assertEquals(2, asked.stops)
        // it is not begun over the sound of an answer
        ReadAloud.clock = { 5_000 }
        aloud.after(300)
        aloud.sample(Reader.NICOLA)
        assertEquals(ReadAloud.SAMPLE to 5_300L, asked.said.last())
        assertEquals(Reader.NICOLA, asked.readers.last())

        // a voice that does not have the sample offers none and reads nothing; the other still does
        val one = Asked()
        val lacking = aloudWith(one, mapOf(Reader.NICOLA to setOf(ReadAloud.SAMPLE, "s8"), Reader.SARA to setOf("s8")))
        assertTrue(lacking.hasSample(Reader.NICOLA))
        assertFalse(lacking.hasSample(Reader.SARA))
        lacking.sample(Reader.SARA)
        assertEquals(emptyList<Reader>(), one.readers)
        lacking.sample(Reader.NICOLA)
        assertEquals(listOf(Reader.NICOLA), one.readers)
        // and without a pack nothing has it
        val none = Asked()
        val without = aloudWith(none, emptyMap())
        for (reader in Reader.entries) {
            assertFalse(without.hasSample(reader))
            without.sample(reader)
        }
        assertEquals(0, none.said.size)
    }

    @Test
    fun whatIsKeptAndIsNoVoiceOfTheAppCountsAsNoChoice() {
        app.getSharedPreferences(ReadAloud.FILE, 0).edit().putString(ReadAloud.VOICE, "espeak").commit()
        val aloud = aloudWith(Asked(), mapOf(Reader.NICOLA to setOf("s7"), Reader.SARA to setOf("s7")))
        assertEquals(Reader.NICOLA, aloud.chosen)
        assertEquals(Reader.NICOLA, aloud.reader)
    }

    /** A pack may hold one of the two voices: then that one reads, whatever was chosen, and the choice is left as it is. */
    @Test
    fun aPackWithOneVoiceIsReadInThatVoiceWhateverWasChosen() {
        val asked = Asked()
        val aloud = aloudWith(asked, mapOf(Reader.SARA to setOf("s7")))
        assertEquals("the learner chose nothing", Reader.NICOLA, aloud.chosen)
        assertEquals(Reader.SARA, aloud.reader)
        assertEquals("there is nothing to choose between", listOf(Reader.SARA), aloud.readers)
        assertEquals(setOf("s7"), aloud.onPhone)
        aloud.speak("s7")
        assertEquals(listOf(Reader.SARA), asked.readers)
        assertNull("and nothing was kept in the learner's place", keptVoice())

        // the other way about: Sara was chosen, and the pack on this phone holds Nicola alone
        app.getSharedPreferences(ReadAloud.FILE, 0).edit().putString(ReadAloud.VOICE, Reader.SARA.folder).commit()
        val other = Asked()
        val nicola = aloudWith(other, mapOf(Reader.NICOLA to setOf("s7")))
        assertEquals(Reader.SARA, nicola.chosen)
        assertEquals(Reader.NICOLA, nicola.reader)
        nicola.speak("s7")
        assertEquals(listOf(Reader.NICOLA), other.readers)
        assertEquals("the choice waits for a pack that has it", Reader.SARA.folder, keptVoice())

        // a voice whose list names nothing is no voice: its texts would have no sound
        val empty = aloudWith(Asked(), mapOf(Reader.NICOLA to emptySet(), Reader.SARA to setOf("s7")))
        assertEquals(listOf(Reader.SARA), empty.readers)
        assertEquals(Reader.SARA, empty.reader)
    }

    @Test
    fun withoutAPackNothingIsReadAndNothingIsOffered() {
        val asked = Asked()
        val aloud = aloudWith(asked, emptyMap())
        assertNull(aloud.reader)
        assertEquals(emptyList<Reader>(), aloud.readers)
        assertEquals(emptySet<String>(), aloud.onPhone)
        aloud.speak("s7")
        assertEquals("nothing is asked of the phone", 0, asked.said.size)
        // a choice made all the same is kept, and fails nothing
        aloud.choose(Reader.SARA)
        assertEquals(Reader.SARA, aloud.chosen)
        assertNull(aloud.reader)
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

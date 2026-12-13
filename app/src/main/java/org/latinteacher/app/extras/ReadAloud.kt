package org.latinteacher.app.extras

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONException
import org.json.JSONObject
import org.latinteacher.app.R
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicInteger

/** The name the reading aloud writes into the phone's log under. */
private const val TAG = "ReadAloud"

/**
 * The voices the course is read in (docs/PLAN.md, decision 19). Each is a folder of the pack, named as
 * pipeline/speak.py names the voice (`COURSE_VOICES`); the two must agree. The first reads until the learner
 * chooses another.
 */
internal enum class Reader(val folder: String, @param:StringRes val label: Int, @param:StringRes val sample: Int) {
    NICOLA("kokoro-it", R.string.read_aloud_voice_nicola, R.string.cd_read_aloud_sample_nicola),
    SARA("kokoro-it-sara", R.string.read_aloud_voice_sara, R.string.cd_read_aloud_sample_sara),
}

/** What reads a text aloud: the phone ([PhoneVoice]), or in a test a list of what was asked for. */
internal interface Voice {
    /**
     * Reads the text of this name in this voice from its beginning, and not before the phone's clock shows
     * [notBefore].
     */
    fun speak(reader: Reader, name: String, notBefore: Long)

    /** Stops what is being read, and whatever was asked for and has not begun. */
    fun stop()
    fun close()
}

/** The sound of the course as it is on the phone: which texts have a file in which voice, and the file of each. */
internal interface Pack {
    /** The names of the texts that have a file, for each voice the pack holds; nothing where the phone has no pack. */
    fun names(): Map<Reader, Set<String>>
    fun open(reader: Reader, name: String): AssetFileDescriptor
}

/**
 * The Latin read aloud (roadmap R9): a sentence of a lesson, a sentence of a passage or a line of verse is
 * spoken when the learner asks for it, and spoken again when asked again. The sound is not made on the
 * phone. It is a pack of files made beforehand by pipeline/speak.py, one for each text in each voice, and a
 * text has a button only if its file is there ([onPhone]): a build without the pack shows no button anywhere.
 *
 * There is no switch, because nothing is heard that the learner did not ask for. One thing is kept: which
 * voice the learner chose ([chosen]), in a small file of its own and not in the record of progress, like the
 * switch of the sounds.
 */
internal class ReadAloud(context: Context) {
    private val kept = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /**
     * What the phone has: for each voice of the pack, the texts that have a file. Empty until the pack has
     * been looked at, and without a pack.
     */
    private var held by mutableStateOf<Map<Reader, Set<String>>>(emptyMap())

    /** The voice the learner chose: the first, until another is chosen. What is kept and is no voice counts as nothing. */
    var chosen by mutableStateOf(Reader.entries.firstOrNull { it.folder == kept.getString(VOICE, null) } ?: Reader.entries.first())
        private set

    /** The voices the phone has, in the app's order. The learner has a choice where there is more than one. */
    val readers: List<Reader> get() = Reader.entries.filter { it in held }

    /**
     * The voice that reads: the one the learner chose, where the phone has it; else the first it has, so that
     * a pack with one voice reads in that one whatever was chosen. None without a pack.
     */
    val reader: Reader? get() = chosen.takeIf { it in held } ?: readers.firstOrNull()

    /** The texts whose sound is on the phone, in the voice that reads. Empty without a pack. */
    val onPhone: Set<String> get() = reader?.let { held[it] } ?: emptySet()

    // a voice of the pack without a text is no voice
    private val voice = makeVoice(context) { found -> held = found.filterValues { it.isNotEmpty() } }

    /** The text last asked for, until it is left or silenced. */
    private var last: String? = null

    /** When the sound of the last answer will have ended, by the phone's clock since it was started. */
    private var free = 0L

    fun speak(name: String) {
        val reader = reader ?: return
        last = name
        voice.speak(reader, name, free)
    }

    /** Whether this voice can be heard where it is chosen: the phone has the sample ([SAMPLE]) in it. */
    fun hasSample(reader: Reader) = held[reader]?.contains(SAMPLE) == true

    /**
     * Reads the sample in this voice, whether it is the chosen one or not, so that a voice can be heard before
     * it is chosen (docs/PLAN.md, decision 21). The choice stays as it is. Asked again, it is read again from
     * the beginning; a voice that does not have the sample reads nothing.
     */
    fun sample(reader: Reader) {
        if (!hasSample(reader)) return
        last = SAMPLE
        voice.speak(reader, SAMPLE, free)
    }

    /**
     * The learner chooses a voice, and the choice is kept. What is being read in the other voice stops: a
     * text does not go on in a voice that is no longer the chosen one, and is not begun again unasked.
     */
    fun choose(reader: Reader) {
        if (reader == chosen) return
        quiet()
        chosen = reader
        kept.edit().putString(VOICE, reader.folder).apply()
    }

    /** The learner has gone on from this text: if it is the one being read, the reading stops. */
    fun left(name: String) {
        if (last == name) quiet()
    }

    fun quiet() {
        last = null
        voice.stop()
    }

    /** A sound of the app begins now and lasts this long: nothing is read over it. */
    fun after(millis: Int) {
        free = clock() + millis
    }

    fun close() = voice.close()

    companion object {
        /**
         * The folder of the pack among the app's assets; each voice has a folder of its own in it
         * ([Reader.folder]), with the list of what it holds and one file for each text.
         */
        const val FOLDER = "readaloud"
        const val INDEX = "index.json"
        const val ENDING = ".ogg"

        /**
         * The text a voice reads where the learner chooses between the voices: a sentence of the lessons,
         * *brevis a natura vita nobis data est* (Cicero, Philippicae 14.32), which is also one of the twenty
         * of the listening page (studies/voices). Named as [sentence] names it.
         */
        const val SAMPLE = "s689452112"

        /** The file the learner's choice of voice is kept in, and its name there. */
        const val FILE = "readAloud"
        const val VOICE = "voice"

        // The names are given by pipeline/speak.py (`texts_of`); the two must agree.
        /** A sentence of the lessons, by its number in the course. */
        fun sentence(id: Int) = "s$id"

        /** A sentence of a passage in prose, by its number in the course. */
        fun passageSentence(id: Int) = "r$id"

        /** A line of a passage in verse, counted from 0 as the reader prints the lines. */
        fun passageLine(passage: String, line: Int) = "p-$passage-$line"

        /** Whether a name is that of a line of this passage. */
        fun isLineOf(name: String, passage: String): Boolean {
            val head = "p-$passage-"
            return name.length > head.length && name.startsWith(head) && name.substring(head.length).all { it in '0'..'9' }
        }

        /** What reads aloud, and is told which texts it can read. The tests put a list in the phone's place. */
        @VisibleForTesting
        var makeVoice: (Context, (Map<Reader, Set<String>>) -> Unit) -> Voice = { context, found -> PhoneVoice(context, found = found) }

        /** The phone's clock since it was started. The tests set it. */
        @VisibleForTesting
        var clock: () -> Long = { SystemClock.uptimeMillis() }
    }
}

/** The pack inside the app: the folder [ReadAloud.FOLDER] of its assets, where a build that has the reading aloud puts it. */
internal class AssetsPack(context: Context) : Pack {
    private val assets = context.applicationContext.assets

    override fun names(): Map<Reader, Set<String>> = listed { path -> assets.open(path).use { it.readBytes().toString(Charsets.UTF_8) } }

    override fun open(reader: Reader, name: String): AssetFileDescriptor =
        assets.openFd("${ReadAloud.FOLDER}/${reader.folder}/$name${ReadAloud.ENDING}")

    companion object {
        /**
         * The lists of a pack, each read through [read] by its path among the app's files. A voice whose list
         * is not there is a voice the pack does not hold: a build without the pack holds none. A list that is
         * there and cannot be read leaves its voice out as well, and the other voice reads.
         */
        fun listed(read: (String) -> String): Map<Reader, Set<String>> {
            val found = LinkedHashMap<Reader, Set<String>>()
            for (reader in Reader.entries) {
                try {
                    val names = JSONObject(read("${ReadAloud.FOLDER}/${reader.folder}/${ReadAloud.INDEX}")).getJSONArray("names")
                    found[reader] = (0 until names.length()).mapTo(HashSet()) { names.getString(it) }
                } catch (e: java.io.IOException) {
                    // this voice is not in the pack, or there is no pack in this build
                } catch (e: JSONException) {
                    Log.w(TAG, "the list of ${reader.folder} cannot be read", e)
                }
            }
            return found
        }
    }
}

/**
 * Reads a text with Android's own player of media files, which needs no library and no permission.
 *
 * - Everything is done on a thread of its own, one thing after another: looking at the pack, opening the
 *   file, playing and stopping. The thread that draws the screen only hands the work over, so the reading
 *   can never hold the screen up.
 * - A file that is missing or cannot be played is a text not heard, and nothing more: every failure ends
 *   here.
 * - One text at a time: a text asked for stops the one being read, and the same text asked for again is
 *   read again from its beginning.
 * - The reading is played as media, at the volume the phone's volume keys set, and at that volume alone:
 *   the phone set to silent or to vibrate does not silence it, nor, since 1.0-rc18, the sounds of an answer
 *   ([PhoneSounds]). A text is read only when the learner asks for it, and on the first phone that had
 *   the reading, which is kept on vibrate, the button did nothing (docs/PLAN.md, decision 18).
 * - While a text is read the phone is asked to turn other sound down (music, a podcast), and is told when
 *   the reading has ended. If the phone refuses, as it does during a call, the text is not read; if
 *   something else takes the phone's sound while a text is read, the reading stops.
 */
internal class PhoneVoice(
    context: Context,
    private val pack: Pack = AssetsPack(context),
    private val worker: ExecutorService = Executors.newSingleThreadExecutor { Thread(it, "read-aloud").apply { isDaemon = true } },
    private val makePlayer: () -> MediaPlayer = { MediaPlayer() },
    private val sleep: (Long) -> Unit = { Thread.sleep(it) },
    found: (Map<Reader, Set<String>>) -> Unit,
) : Voice {
    private val app = context.applicationContext

    /** Counts what was asked for: a reading that waited for its turn begins only if nothing was asked since. */
    private val asked = AtomicInteger()

    // everything below is touched on the worker only
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private val audio by lazy { app.getSystemService(AudioManager::class.java) }

    init {
        later {
            val names = pack.names()
            // the screen reads the list, so it is handed over on the screen's own thread
            Handler(Looper.getMainLooper()).post { found(names) }
        }
    }

    override fun speak(reader: Reader, name: String, notBefore: Long) {
        val mine = asked.incrementAndGet()
        later {
            halt()
            // a sound for an answer may still be sounding: the reading waits for its end, but never long
            val wait = (notBefore - ReadAloud.clock()).coerceAtMost(LONGEST_WAIT)
            if (wait > 0) sleep(wait)
            if (asked.get() != mine) return@later       // stopped, or another text asked for, while it waited
            val made = makePlayer()
            player = made
            pack.open(reader, name).use { file -> made.setDataSource(file.fileDescriptor, file.startOffset, file.length) }
            made.setAudioAttributes(ATTRIBUTES)
            // the player says these on the screen's thread; the work is done here
            made.setOnCompletionListener { later { if (player === made) halt() } }
            made.setOnErrorListener { _, _, _ -> later { if (player === made) halt() }; true }
            made.prepare()
            // making the file ready takes a moment: stopped in it, or another text asked for, this one does not begin
            if (asked.get() != mine) {
                halt()
                return@later
            }
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(ATTRIBUTES)
                // something else takes the phone's sound (a call, another player): the reading gives way
                .setOnAudioFocusChangeListener { change -> if (change < 0) later { if (player === made) halt() } }
                .build()
            if (audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                halt()
                return@later
            }
            focus = request
            made.start()
        }
    }

    override fun stop() {
        asked.incrementAndGet()
        later { halt() }
    }

    override fun close() {
        asked.incrementAndGet()
        later { halt() }
        worker.shutdown()
    }

    /** Ends what is being read, if anything is, and gives the phone's other sound its strength back. */
    private fun halt() {
        val playing = player
        player = null
        try {
            playing?.release()
        } finally {
            focus?.let { audio.abandonAudioFocusRequest(it) }
            focus = null
        }
    }

    private fun later(work: () -> Unit) {
        try {
            worker.execute {
                try {
                    work()
                } catch (e: Exception) {
                    Log.w(TAG, "a text could not be read aloud", e)
                    try {
                        halt()
                    } catch (e: Exception) {
                        Log.w(TAG, "the player could not be closed", e)
                    }
                }
            }
        } catch (e: RejectedExecutionException) {
            // closed already: there is nothing left to read it
        }
    }

    companion object {
        /** The longest a reading waits for the sound of an answer to end, in thousandths of a second. */
        const val LONGEST_WAIT = 1500L

        val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}

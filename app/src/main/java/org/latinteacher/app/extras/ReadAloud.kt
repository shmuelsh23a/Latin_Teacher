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
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicInteger

/** What reads a text aloud: the phone ([PhoneVoice]), or in a test a list of what was asked for. */
internal interface Voice {
    /** Reads the text of this name from its beginning, and not before the phone's clock shows [notBefore]. */
    fun speak(name: String, notBefore: Long)

    /** Stops what is being read, and whatever was asked for and has not begun. */
    fun stop()
    fun close()
}

/** The sound of the course as it is on the phone: which texts have a file, and the file of each. */
internal interface Pack {
    /** The names of the texts that have a file; none where the phone has no pack. */
    fun names(): Set<String>
    fun open(name: String): AssetFileDescriptor
}

/**
 * The Latin read aloud (roadmap R9): a sentence of a lesson, a sentence of a passage or a line of verse is
 * spoken when the learner asks for it, and spoken again when asked again. The sound is not made on the
 * phone. It is a pack of files made beforehand by pipeline/speak.py, one for each text, and a text has a
 * button only if its file is there ([onPhone]): a build without the pack shows no button anywhere.
 *
 * Nothing is kept: there is no switch, because nothing is heard that the learner did not ask for.
 */
internal class ReadAloud(context: Context) {
    /** The texts whose sound is on the phone. Empty until the pack has been looked at, and without a pack. */
    var onPhone by mutableStateOf<Set<String>>(emptySet())
        private set

    private val voice = makeVoice(context) { onPhone = it }

    /** The text last asked for, until it is left or silenced. */
    private var last: String? = null

    /** When the sound of the last answer will have ended, by the phone's clock since it was started. */
    private var free = 0L

    fun speak(name: String) {
        last = name
        voice.speak(name, free)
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
        /** The folder of the pack among the app's assets, the list of what it holds, and the ending of a file. */
        const val FOLDER = "readaloud"
        const val INDEX = "index.json"
        const val ENDING = ".ogg"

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
        var makeVoice: (Context, (Set<String>) -> Unit) -> Voice = { context, found -> PhoneVoice(context, found = found) }

        /** The phone's clock since it was started. The tests set it. */
        @VisibleForTesting
        var clock: () -> Long = { SystemClock.uptimeMillis() }
    }
}

/** The pack inside the app: the folder [ReadAloud.FOLDER] of its assets, where a build that carries the pack puts it. */
internal class AssetsPack(context: Context) : Pack {
    private val assets = context.applicationContext.assets

    override fun names(): Set<String> {
        val text = try {
            assets.open("${ReadAloud.FOLDER}/${ReadAloud.INDEX}").use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: java.io.IOException) {
            return emptySet()                   // no pack in this build
        }
        val names = JSONObject(text).getJSONArray("names")
        return (0 until names.length()).mapTo(HashSet()) { names.getString(it) }
    }

    override fun open(name: String): AssetFileDescriptor = assets.openFd("${ReadAloud.FOLDER}/$name${ReadAloud.ENDING}")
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
 *   the phone set to silent or to vibrate does not silence it, as it silences the sounds of an answer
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
    found: (Set<String>) -> Unit,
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

    override fun speak(name: String, notBefore: Long) {
        val mine = asked.incrementAndGet()
        later {
            halt()
            // a sound for an answer may still be sounding: the reading waits for its end, but never long
            val wait = (notBefore - ReadAloud.clock()).coerceAtMost(LONGEST_WAIT)
            if (wait > 0) sleep(wait)
            if (asked.get() != mine) return@later       // stopped, or another text asked for, while it waited
            val made = makePlayer()
            player = made
            pack.open(name).use { file -> made.setDataSource(file.fileDescriptor, file.startOffset, file.length) }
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
        private const val TAG = "ReadAloud"

        /** The longest a reading waits for the sound of an answer to end, in thousandths of a second. */
        const val LONGEST_WAIT = 1500L

        val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}

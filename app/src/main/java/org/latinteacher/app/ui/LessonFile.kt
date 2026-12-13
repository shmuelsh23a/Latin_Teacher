package org.latinteacher.app.ui

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * The note of the lesson in hand ([KeptLesson]), kept on the phone itself.
 *
 * Android keeps a note for an app only while the app has its place among the recent apps. A lesson was
 * therefore lost when the learner closed the app there, when the phone was restarted and when the app was
 * updated. The owner asked for it to be kept (docs/PLAN.md, decision 26), so the same note is also written
 * to a small file, each time the app leaves the screen, and taken away when the lesson is finished or left.
 *
 * This is not the record of progress: the file is not in the app's database and not in Android's backup (a
 * lesson half done on one phone is not carried to another). It does hold what the learner had entered in the
 * exercise in hand, a typed translation too, and the app's page on privacy says so.
 * It is written whole or not at all, so that an app ended in the middle of writing leaves the note before:
 * the text goes to a file beside it, which then takes its name in one step.
 */
internal class LessonFile(context: Context) {
    private val file = File(context.noBackupFilesDir, NAME)
    private val next = File(context.noBackupFilesDir, "$NAME.new")

    /**
     * The note as it was last written; null when there is none, or when it cannot be read. Only the app
     * writes the file, and never more than [KeptLesson.LONGEST] characters: anything longer is no note.
     */
    fun read(): String? = try {
        if (file.exists() && file.length() <= 4L * KeptLesson.LONGEST) file.readText(Charsets.UTF_8) else null
    } catch (e: IOException) {
        null
    }

    /**
     * Writes [note]; null takes the file away. On a phone that cannot write (it is full) the file stays as it
     * was, and nothing else fails: the note that Android keeps is the newer one, and is the one taken.
     */
    fun write(note: String?) {
        try {
            if (note == null) {
                next.delete()
                file.delete()
                return
            }
            FileOutputStream(next).use { out ->
                out.write(note.toByteArray(Charsets.UTF_8))
                out.fd.sync()       // on the disk before it takes the name, so that a restart finds it whole
            }
            Files.move(next.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            next.delete()
        } catch (e: SecurityException) {
            next.delete()
        }
    }

    companion object {
        const val NAME = "lesson.json"
    }
}

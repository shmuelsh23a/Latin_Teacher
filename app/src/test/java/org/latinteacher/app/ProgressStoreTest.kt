package org.latinteacher.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.progress.ProgressStore
import org.latinteacher.app.srs.ReviewItem
import org.latinteacher.app.srs.Scheduler
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProgressStoreTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** A learner who installed the first version must keep everything when the app is updated. */
    @Test
    fun progressFromTheFirstVersionSurvivesTheUpgrade() {
        val file = context.getDatabasePath("progress.db")
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            // exactly what version 1 of the app created
            db.execSQL("create table lesson_done (unit integer, lesson integer, times integer, primary key (unit, lesson))")
            db.execSQL("create table cards_read (unit integer primary key)")
            db.execSQL("create table day (date text primary key, xp integer)")
            db.execSQL("create table sentence_stat (sentence integer primary key, seen integer, wrong integer)")
            db.execSQL("create table setting (key text primary key, value text)")
            db.execSQL("insert into lesson_done values (0, 0, 2), (0, 1, 1)")
            db.execSQL("insert into cards_read values (0)")
            db.execSQL("insert into day values ('2026-12-01', 25)")
            db.execSQL("insert into setting values ('daily_goal', '30')")
            db.version = 1
        }

        val store = ProgressStore(context)
        try {
            assertEquals(mapOf((0 to 0) to 2, (0 to 1) to 1), store.lessonsDone())
            assertEquals(setOf(0), store.cardsRead())
            assertEquals(mapOf(LocalDate.parse("2026-12-01") to 25), store.days())
            assertEquals("30", store.setting("daily_goal", "20"))
            assertTrue(store.items().isEmpty())
            assertTrue(store.passagesRead().isEmpty())

            // and the new tables work
            val today = LocalDate.parse("2026-12-04")
            val item = Scheduler().answer(null, "f:d1.acc.pl", right = true, today = today.toEpochDay())
            store.saveItems(listOf(item))
            store.saveItems(listOf(item.copy(lapses = 1, lastRight = false)))
            assertEquals(mapOf(item.key to item.copy(lapses = 1, lastRight = false)), store.items())
            store.finishPassage("john-1", 15, today)
            store.finishPassage("john-1", 5, today)
            assertEquals(mapOf("john-1" to 2), store.passagesRead())
            assertEquals(20, store.days().getValue(today))
            assertEquals(ProgressStore.VERSION, store.readableDatabase.version)
        } finally {
            store.close()
        }
    }

    @Test
    fun aNewInstallStartsEmpty() {
        val store = ProgressStore(context)
        try {
            assertTrue(store.items().isEmpty() && store.lessonsDone().isEmpty() && store.sentencesSeen().isEmpty())
            store.recordSentence(7, correct = true)
            store.recordSentence(7, correct = false)
            assertEquals(mapOf(7 to 2), store.sentencesSeen())
            val item = ReviewItem("w:aqua", 3.7, 5.2, 100, 104, 1, 0, true)
            store.saveItems(listOf(item))
            assertEquals(item, store.items().getValue("w:aqua"))
        } finally {
            store.close()
        }
    }
}

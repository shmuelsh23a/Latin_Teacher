package org.latinteacher.app.progress

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.latinteacher.app.srs.ReviewItem
import java.time.LocalDate

/** What the learner has done. A small local database, included in Android's backup. */
class ProgressStore(context: Context) : SQLiteOpenHelper(context, "progress.db", null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("create table lesson_done (unit integer, lesson integer, times integer, primary key (unit, lesson))")
        db.execSQL("create table cards_read (unit integer primary key)")
        db.execSQL("create table day (date text primary key, xp integer)")
        db.execSQL("create table sentence_stat (sentence integer primary key, seen integer, wrong integer)")
        db.execSQL("create table setting (key text primary key, value text)")
        createVersion2(db)
    }

    /** Nothing a learner has done is ever dropped: each version only adds tables. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createVersion2(db)
    }

    private fun createVersion2(db: SQLiteDatabase) {
        db.execSQL("create table item (key text primary key, stability real, difficulty real, last integer, " +
            "due integer, reps integer, lapses integer, last_right integer)")
        db.execSQL("create table passage_read (passage text primary key, times integer)")
    }

    /** (unit, lesson) -> times completed. */
    fun lessonsDone(): Map<Pair<Int, Int>, Int> {
        val out = HashMap<Pair<Int, Int>, Int>()
        readableDatabase.rawQuery("select unit, lesson, times from lesson_done", null).use { c ->
            while (c.moveToNext()) out[c.getInt(0) to c.getInt(1)] = c.getInt(2)
        }
        return out
    }

    fun cardsRead(): Set<Int> {
        val out = HashSet<Int>()
        readableDatabase.rawQuery("select unit from cards_read", null).use { c ->
            while (c.moveToNext()) out.add(c.getInt(0))
        }
        return out
    }

    fun markCardsRead(unit: Int) {
        writableDatabase.execSQL("insert or ignore into cards_read values (?)", arrayOf(unit))
    }

    /** date -> XP earned that day. */
    fun days(): Map<LocalDate, Int> {
        val out = HashMap<LocalDate, Int>()
        readableDatabase.rawQuery("select date, xp from day", null).use { c ->
            while (c.moveToNext()) out[LocalDate.parse(c.getString(0))] = c.getInt(1)
        }
        return out
    }

    fun finishLesson(unit: Int, lesson: Int, xp: Int, today: LocalDate) = transaction { db ->
        db.execSQL("insert or ignore into lesson_done values (?, ?, 0)", arrayOf(unit, lesson))
        db.execSQL("update lesson_done set times = times + 1 where unit = ? and lesson = ?", arrayOf(unit, lesson))
        addXp(db, xp, today)
    }

    /** XP for something that is not a lesson of the path: a review, a table drill. */
    fun addXp(xp: Int, today: LocalDate) = transaction { db -> addXp(db, xp, today) }

    fun finishPassage(passage: String, xp: Int, today: LocalDate) = transaction { db ->
        db.execSQL("insert or ignore into passage_read values (?, 0)", arrayOf(passage))
        db.execSQL("update passage_read set times = times + 1 where passage = ?", arrayOf(passage))
        addXp(db, xp, today)
    }

    /** passage id -> times read to the end. */
    fun passagesRead(): Map<String, Int> {
        val out = HashMap<String, Int>()
        readableDatabase.rawQuery("select passage, times from passage_read", null).use { c ->
            while (c.moveToNext()) out[c.getString(0)] = c.getInt(1)
        }
        return out
    }

    private fun addXp(db: SQLiteDatabase, xp: Int, today: LocalDate) {
        db.execSQL("insert or ignore into day values (?, 0)", arrayOf(today.toString()))
        db.execSQL("update day set xp = xp + ? where date = ?", arrayOf(xp, today.toString()))
    }

    private fun transaction(block: (SQLiteDatabase) -> Unit) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            block(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Everything the review remembers, by key. */
    fun items(): Map<String, ReviewItem> {
        val out = HashMap<String, ReviewItem>()
        readableDatabase.rawQuery(
            "select key, stability, difficulty, last, due, reps, lapses, last_right from item", null
        ).use { c ->
            while (c.moveToNext()) {
                out[c.getString(0)] = ReviewItem(c.getString(0), c.getDouble(1), c.getDouble(2), c.getLong(3),
                    c.getLong(4), c.getInt(5), c.getInt(6), c.getInt(7) != 0)
            }
        }
        return out
    }

    fun saveItems(items: Collection<ReviewItem>) = transaction { db ->
        for (i in items) {
            db.execSQL("insert or replace into item values (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf(i.key, i.stability, i.difficulty, i.last, i.due, i.reps, i.lapses, if (i.lastRight) 1 else 0))
        }
    }

    /** sentence id -> times it was used in an exercise. */
    fun sentencesSeen(): Map<Int, Int> {
        val out = HashMap<Int, Int>()
        readableDatabase.rawQuery("select sentence, seen from sentence_stat", null).use { c ->
            while (c.moveToNext()) out[c.getInt(0)] = c.getInt(1)
        }
        return out
    }

    fun recordSentence(sentence: Int, correct: Boolean) {
        val db = writableDatabase
        db.execSQL("insert or ignore into sentence_stat values (?, 0, 0)", arrayOf(sentence))
        db.execSQL("update sentence_stat set seen = seen + 1, wrong = wrong + ? where sentence = ?",
            arrayOf(if (correct) 0 else 1, sentence))
    }

    fun setting(key: String, default: String): String =
        readableDatabase.rawQuery("select value from setting where key = ?", arrayOf(key)).use { c ->
            if (c.moveToNext()) c.getString(0) else default
        }

    fun setSetting(key: String, value: String) {
        val v = ContentValues()
        v.put("key", key)
        v.put("value", value)
        writableDatabase.insertWithOnConflict("setting", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }

    companion object {
        const val VERSION = 2
    }
}

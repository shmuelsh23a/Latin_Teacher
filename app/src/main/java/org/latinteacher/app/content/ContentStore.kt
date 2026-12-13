package org.latinteacher.app.content

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.latinteacher.app.model.Content
import java.io.File
import java.security.DigestOutputStream
import java.security.MessageDigest

/** Copies the content database out of the app package (SQLite cannot open it in place) and reads it. */
object ContentStore {
    private const val ASSET = "content.db"

    fun load(context: Context): Content {
        val file = File(context.noBackupFilesDir, ASSET)
        // Copied again on every start: it is small, and this way an app update always brings its own content.
        // What is copied is summed up on the way, so that the course can say which course it is.
        val sum = MessageDigest.getInstance("SHA-256")
        context.assets.open(ASSET).use { input ->
            DigestOutputStream(file.outputStream(), sum).use { input.copyTo(it) }
        }
        val stamp = sum.digest().take(16).joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        try {
            return ContentLoader.load(stamp) { sql -> db.rawQuery(sql, null).use(::rows) }
        } finally {
            db.close()
        }
    }

    private fun rows(c: Cursor): List<Map<String, Any?>> {
        val out = ArrayList<Map<String, Any?>>(c.count)
        while (c.moveToNext()) {
            val row = HashMap<String, Any?>()
            for (i in 0 until c.columnCount) {
                row[c.getColumnName(i)] = when (c.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> null
                    Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                    else -> c.getString(i)
                }
            }
            out.add(row)
        }
        return out
    }
}

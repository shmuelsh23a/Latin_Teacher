package org.latinteacher.app

import org.latinteacher.app.content.ContentLoader
import org.latinteacher.app.model.Content
import java.io.File
import java.sql.DriverManager

/** The real content database, read with JDBC so the tests run without a phone. */
object TestContent {
    val content: Content by lazy {
        val file = File("src/main/assets/content.db")
        check(file.exists()) { "run the tests from the app module: ${file.absolutePath} not found" }
        DriverManager.getConnection("jdbc:sqlite:${file.path}").use { connection ->
            ContentLoader.load { sql ->
                connection.createStatement().use { st ->
                    st.executeQuery(sql).use { rs ->
                        val meta = rs.metaData
                        val out = ArrayList<Map<String, Any?>>()
                        while (rs.next()) {
                            val row = HashMap<String, Any?>()
                            for (i in 1..meta.columnCount) row[meta.getColumnName(i)] = rs.getObject(i)
                            out.add(row)
                        }
                        out
                    }
                }
            }
        }
    }
}

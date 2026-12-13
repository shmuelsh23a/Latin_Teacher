package org.latinteacher.app.content

import org.latinteacher.app.model.Block
import org.latinteacher.app.model.Card
import org.latinteacher.app.model.Cell
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.CourseUnit
import org.latinteacher.app.model.Credit
import org.latinteacher.app.model.Explanation
import org.latinteacher.app.model.GapOption
import org.latinteacher.app.model.Paradigm
import org.latinteacher.app.model.ParadigmRow
import org.latinteacher.app.model.ReadLine
import org.latinteacher.app.model.Passage
import org.latinteacher.app.model.PassageQuestion
import org.latinteacher.app.model.ReadingSentence
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Syllable
import org.latinteacher.app.model.Token
import org.latinteacher.app.model.VerseLine
import org.latinteacher.app.model.Word

/** A database that can run a query: Android's SQLite in the app, JDBC in the tests. */
fun interface Rows {
    fun query(sql: String): List<Map<String, Any?>>
}

/** Reads the whole content database into memory. It is small: a few hundred sentences. */
object ContentLoader {

    fun load(stamp: String = "", db: Rows): Content {
        val units = db.query("select * from unit order by n").map {
            CourseUnit(it.int("n"), it.str("id"), it.int("stage"), it.str("title"), it.str("summary"),
                it.str("refs"), it.int("lessons"))
        }
        val cards = db.query("select * from card order by unit, n").map {
            Card(it.int("unit"), it.int("n"), it.str("title"), blocks(it.str("body")))
        }.groupBy { it.unit }
        val paradigms = db.query("select * from paradigm order by unit, n").map { r ->
            val cols = (Json.parse(r.str("cols")) as List<*>).map { it as String }
            val rows = (Json.parse(r.str("rows")) as List<*>).map { row ->
                row as Map<*, *>
                ParadigmRow(row["label"] as String, (row["cells"] as List<*>).map { c ->
                    c as Map<*, *>
                    Cell(c["form"] as String, c["meaning"] as String, c["item"] as String?)
                })
            }
            Paradigm(r.str("id"), r.int("unit"), r.str("title"), r.str("caption"), cols, rows)
        }.associateBy { it.id }
        val words = db.query("select * from word").map {
            Word(it.str("lemma"), it.str("headword"), it.str("gloss"), it.int("unit"), it.int("proper") != 0)
        }.associateBy { it.lemma }
        val tokens = db.query("select * from token order by sentence, n").groupBy({ it.int("sentence") }) { t ->
            val options = t["options"]?.let { json ->
                (Json.parse(json as String) as List<*>).map { o ->
                    o as List<*>
                    GapOption(o[0] as String, o[1] as String, (o[2] as Number).toInt())
                }
            } ?: emptyList()
            Token(t.int("n"), t.int("start"), t.int("end"), t.str("form"), t.str("lemma"), t.str("pos"),
                t.opt("gcase"), t.opt("number"), t.opt("gender"), t.opt("person"), t.opt("mood"), t.opt("vform"),
                t.opt("form_key"), t.opt("enclitic"), t.opt("role") ?: "", options,
                t.opt("tense"), t.opt("voice"), t.opt("degree"), t.opt("item"),
                link = t.opt("link"), linkTo = (t["link_to"] as Number?)?.toInt(), use = t.opt("use"))
        }
        val sentences = db.query("select * from sentence order by id").map { s ->
            Sentence(s.int("id"), s.int("unit"), s.int("lesson"), s.str("text"), s.str("translation"),
                (Json.parse(s.str("alternatives")) as List<*>).map { it as String },
                (Json.parse(s.str("tiles")) as List<*>).map { it as String },
                s.str("citation"), tokens[s.int("id")] ?: emptyList(), verse(s.opt("verse")))
        }
        val explanations = db.query("select * from explain").map {
            Explanation(it.str("key"), it.int("unit"), it.str("text"), it.opt("label"))
        }.associateBy { it.key }
        val credits = db.query("select * from credit order by n").map {
            Credit(it.str("title"), it.str("licence"), it.str("credit"), it.str("url"))
        }
        val readingTokens = db.query("select * from reading_token order by reading, n").groupBy({ it.int("reading") }) { t ->
            Token(t.int("n"), t.int("start"), t.int("end"), t.str("form"), t.str("lemma"), t.str("pos"),
                t.opt("gcase"), t.opt("number"), t.opt("gender"), t.opt("person"), t.opt("mood"), t.opt("vform"),
                null, t.opt("enclitic"), "", emptyList(), t.opt("tense"), t.opt("voice"), t.opt("degree"), null,
                t.int("line_start") != 0, t.opt("note"))
        }
        val readings = db.query("select * from reading order by passage, n").groupBy({ it.str("passage") }) { r ->
            ReadingSentence(r.int("id"), r.str("text"), r.str("translation"), readingTokens[r.int("id")] ?: emptyList())
        }
        val questions = db.query("select * from question order by passage, n").groupBy({ it.str("passage") }) { q ->
            PassageQuestion(q.int("n"), q.str("text"), (Json.parse(q.str("options")) as List<*>).map { it as String },
                q.str("why"), (Json.parse(q.str("sentences")) as List<*>).map { (it as Number).toInt() })
        }
        val passages = db.query("select * from passage order by n").map {
            Passage(it.str("id"), it.int("n"), it.int("unit"), it.str("title"), it.str("citation"), it.str("intro"),
                it.int("verse") != 0, it.str("translator"), readings[it.str("id")] ?: emptyList(),
                questions[it.str("id")] ?: emptyList(), it.str("pack"), lines(it.opt("lines")))
        }
        return Content(units, cards, paradigms, words, sentences, explanations, credits, passages, stamp)
    }

    private fun blocks(json: String): List<Block> = (Json.parse(json) as List<*>).map { b ->
        b as Map<*, *>
        when (b["t"]) {
            "p" -> Block.Para(b["text"] as String)
            "li" -> Block.Item(b["text"] as String)
            "table" -> Block.Table(b["id"] as String)
            "ex" -> Block.Example(b["la"] as String, b["en"] as String, b["cite"] as String, b["note"] as String,
                (b["sentence"] as? Number)?.toInt())
            else -> error("unknown card block: ${b["t"]}")
        }
    }

    /** The lines of a sentence of verse, as the content database stores them; none for prose. */
    private fun verse(json: String?): List<VerseLine> {
        if (json == null) return emptyList()
        return (Json.parse(json) as List<*>).map { verseLine(it as Map<*, *>) }
    }

    private fun verseLine(line: Map<*, *>) =
        VerseLine(line["metre"] as String, (line["start"] as Number).toInt(), (line["end"] as Number).toInt(),
            (line["feet"] as List<*>).map { (it as Number).toInt() },
            (line["syllables"] as List<*>).map { s ->
                s as List<*>
                Syllable((s[0] as Number).toInt(), (s[1] as Number).toInt(), (s[2] as String)[0])
            })

    /** The lines of a verse passage; one without "metre" has no scansion that passes the checks. */
    private fun lines(json: String?): List<ReadLine> {
        if (json == null) return emptyList()
        return (Json.parse(json) as List<*>).map { line ->
            line as Map<*, *>
            ReadLine(line["text"] as String, if (line["metre"] != null) verseLine(line) else null)
        }
    }

    private fun Map<String, Any?>.str(k: String): String = this[k] as String
    private fun Map<String, Any?>.opt(k: String): String? = this[k] as String?
    private fun Map<String, Any?>.int(k: String): Int = (this[k] as Number).toInt()
}

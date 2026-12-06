package org.latinteacher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.model.VerseLine
import org.latinteacher.app.model.Block

class ContentTest {
    private val content = TestContent.content

    @Test
    fun theStagesAreComplete() {
        assertEquals(53, content.units.size)
        assertEquals(11, content.units.count { it.stage == 1 })
        assertEquals(13, content.units.count { it.stage == 2 })
        assertEquals(10, content.units.count { it.stage == 3 })
        assertEquals(7, content.units.count { it.stage == 4 })
        assertEquals(4, content.units.count { it.stage == 5 })
        assertEquals(4, content.units.count { it.stage == 6 })
        assertEquals(4, content.units.count { it.stage == 7 })
        for (unit in content.units) {
            assertTrue("${unit.id} has cards", (content.cards[unit.n]?.size ?: 0) >= 3)
            assertTrue("${unit.id} has lessons", unit.lessons >= 3)
            for (lesson in 0 until unit.lessons) {
                assertTrue("${unit.id} lesson $lesson has sentences", content.lessonSentences(unit.n, lesson).size >= 4)
            }
        }
    }

    /** Stage 7 is verse: every sentence is one line or two, and each line has its feet and its syllables. */
    @Test
    fun everyLineOfVerseIsScanned() {
        val verse = content.sentences.filter { content.units[it.unit].stage == 7 }
        assertTrue(verse.size >= 150)
        assertTrue(content.sentences.none { content.units[it.unit].stage < 7 && it.verse.isNotEmpty() })
        var pentameters = 0
        for (s in verse) {
            assertTrue(s.text, s.verse.size in 1..2)
            for (line in s.verse) {
                checkLine(s.text, line)
                if (line.metre == "pentameter") pentameters++
            }
        }
        assertTrue(pentameters >= 40)
    }

    /** One scanned line: its feet fit its metre, and its syllables spell the words of [text] it covers. */
    private fun checkLine(text: String, line: VerseLine) {
        val heard = line.syllables.filter { !it.elided }
        assertEquals(text, heard.size, line.feet.sum())
        assertEquals(text, 'X', line.syllables.last().code)
        assertEquals(text, 1, line.syllables.count { it.last })
        if (line.metre == "pentameter") {
            assertEquals(text, 6, line.feet.size)
            assertEquals(text, listOf(1, 3, 3, 1), line.feet.drop(2))
        } else {
            assertEquals(text, "hexameter", line.metre)
            assertEquals(text, 6, line.feet.size)
            assertEquals(text, listOf(3, 2), line.feet.drop(4))
        }
        // every foot begins with a long syllable, and short syllables come two together
        var at = 0
        for (size in line.feet) {
            val foot = heard.subList(at, at + size)
            at += size
            assertTrue(text, foot[0].long || foot[0].last)
            if (size == 3) assertTrue(text, !foot[1].long && !foot[2].long)
            if (size == 2) assertTrue(text, foot[1].long || foot[1].last)
        }
        // the syllables follow one another inside the line, and together they spell it
        var end = line.start
        for (syllable in line.syllables) {
            assertTrue(text, syllable.start >= end && syllable.end > syllable.start && syllable.end <= line.end)
            assertTrue(text, syllable.code in "DPBGLNSMEX")
            end = syllable.end
        }
        val pieces = line.pieces(text)
        val spelled = StringBuilder()
        for ((label, word) in pieces) {
            if (word && spelled.isNotEmpty() && !spelled.endsWith("—") && !label.startsWith("—")) spelled.append(' ')
            spelled.append(label)
        }
        assertEquals(text.substring(line.start, line.end).replace(" ", ""), spelled.toString().replace(" ", ""))
        assertEquals(text, line.feet.size - 1, line.bars.size)
        assertEquals(text, line.feet.size - 1, line.feetText(text).count { it == '|' })
    }

    @Test
    fun passagesStandInPacksAndVerseOnesCanBeScanned() {
        assertTrue(content.passages.all { it.pack.isNotBlank() })
        val packs = content.passages.map { it.pack }.distinct()
        assertTrue(packs.toString(), packs.containsAll(listOf("The Vulgate", "Caesar", "Catullus", "Virgil", "Ovid", "Cicero", "Phaedrus")))
        // the first speech against Catiline in five pieces, in the order of the speech
        assertEquals(listOf("cicero-cat-1-1", "cicero-cat-1-2", "cicero-cat-1-5", "cicero-cat-1-6", "cicero-cat-1-10"),
            content.passages.map { it.id }.filter { it.startsWith("cicero-cat-1-") })
        // Phaedrus wrote senarii, which the course does not teach: his fables keep their lines but are not scanned
        val fables = content.passages.filter { it.pack == "Phaedrus" }
        assertEquals(5, fables.size)
        assertTrue(fables.all { it.verse && it.lines.isEmpty() })
        assertEquals(15, fables.first { it.id == "phaedrus-1-1" }.sentences.flatMap { it.tokens }.count { it.lineStart })
        // passages stand in the order of the course, so a pack (which the Read tab shows once,
        // where its first passage stands) lists its own in that order too
        assertEquals(content.passages.map { it.unit }.sorted(), content.passages.map { it.unit })
        assertEquals(content.passages.map { it.n }.sorted(), content.passages.map { it.n })
        assertTrue(content.passages.filter { !it.verse }.all { it.lines.isEmpty() })
        val scanned = content.passages.filter { it.lines.isNotEmpty() }
        assertTrue(scanned.map { it.id }.containsAll(listOf("catullus-85", "aeneid-1-proem", "aeneid-1-juno", "amores-1-1a", "amores-1-1b")))
        for (p in scanned) {
            // one entry for each line of the poem, in order, and together they are its text
            val starts = p.sentences.flatMap { it.tokens }.count { it.lineStart }
            assertEquals(p.id, starts, p.lines.size)
            val whole = p.sentences.joinToString(" ") { it.text }.replace(Regex("\\s+"), "")
            assertEquals(p.id, whole, p.lines.joinToString("") { it.text }.replace(Regex("\\s+"), ""))
            val unscanned = p.lines.count { it.verse == null }
            assertTrue("${p.id}: $unscanned lines unscanned", unscanned <= 1)
            for (line in p.lines) {
                val verse = line.verse ?: continue
                assertEquals(line.text, 0, verse.start)
                assertEquals(line.text, line.text.length, verse.end)
                checkLine(line.text, verse)
                // where the reader breaks the line: at the start of a word, and in a pentameter between its halves
                val split = verse.halfway(line.text)
                assertTrue(line.text, split in 1 until verse.syllables.size && verse.pieces(line.text)[split].second)
                if (verse.metre == "pentameter") {
                    assertEquals(line.text, verse.feet[0] + verse.feet[1] + 1, verse.syllables.take(split).count { !it.elided })
                }
            }
        }
        // the first line of the Aeneid: five dactyls would be wrong, and so would a short first syllable
        val arma = content.passages.first { it.id == "aeneid-1-proem" }.lines[0]
        assertEquals("Arma virumque cano, Troiae qui primus ab oris", arma.text)
        assertEquals(listOf(3, 3, 2, 2, 3, 2), arma.verse!!.feet)
        assertEquals("Troiae", arma.text.substring(arma.verse!!.syllables[arma.verse!!.halfway(arma.text)].start).take(6))
    }

    @Test
    fun everyWordHasAGlossaryEntry() {
        for (s in content.sentences) {
            for (t in s.tokens) {
                assertNotNull("${t.lemma} in ${s.text}", content.words[t.lemma])
                t.enclitic?.let { assertNotNull(it, content.words[it.removePrefix("-")]) }
            }
        }
    }

    @Test
    fun wordsLieWhereTheTextSaysTheyDo() {
        for (s in content.sentences) {
            for (t in s.tokens) assertEquals(s.text, t.form, s.text.substring(t.start, t.end))
            assertTrue(s.text, s.translation.isNotBlank() && s.citation.isNotBlank() && s.tiles.isNotEmpty())
        }
    }

    @Test
    fun everyDrilledFormHasAnExplanation() {
        for (s in content.sentences) {
            for (t in s.tokens) {
                val key = t.formKey ?: continue
                val explain = Forms.explainKey(key)
                assertNotNull("$explain for ${t.form}", content.explanations[explain])
            }
        }
    }

    @Test
    fun cardsPointAtRealTablesAndTeachOnlyKnownGrammar() {
        for ((unit, cards) in content.cards) {
            for (card in cards) {
                for (block in card.blocks) {
                    if (block is Block.Table) {
                        val table = content.paradigms[block.id]
                        assertNotNull(block.id, table)
                        assertTrue("${block.id} is shown in unit $unit before it is taught", table!!.unit <= unit)
                    }
                }
            }
        }
    }

    @Test
    fun tablesAreRectangular() {
        for (p in content.paradigms.values) {
            for (row in p.rows) assertEquals(p.id, p.cols.size, row.cells.size)
        }
    }
}

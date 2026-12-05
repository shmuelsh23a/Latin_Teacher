package org.latinteacher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.model.Block

class ContentTest {
    private val content = TestContent.content

    @Test
    fun theStagesAreComplete() {
        assertEquals(52, content.units.size)
        assertEquals(11, content.units.count { it.stage == 1 })
        assertEquals(13, content.units.count { it.stage == 2 })
        assertEquals(10, content.units.count { it.stage == 3 })
        assertEquals(7, content.units.count { it.stage == 4 })
        assertEquals(4, content.units.count { it.stage == 5 })
        assertEquals(3, content.units.count { it.stage == 6 })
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
                val heard = line.syllables.filter { !it.elided }
                assertEquals(s.text, heard.size, line.feet.sum())
                assertEquals(s.text, 'X', line.syllables.last().code)
                assertEquals(s.text, 1, line.syllables.count { it.last })
                if (line.metre == "pentameter") {
                    pentameters++
                    assertEquals(s.text, 6, line.feet.size)
                    assertEquals(s.text, listOf(1, 3, 3, 1), line.feet.drop(2))
                } else {
                    assertEquals(s.text, "hexameter", line.metre)
                    assertEquals(s.text, 6, line.feet.size)
                    assertEquals(s.text, listOf(3, 2), line.feet.drop(4))
                }
                // every foot begins with a long syllable, and short syllables come two together
                var at = 0
                for (size in line.feet) {
                    val foot = heard.subList(at, at + size)
                    at += size
                    assertTrue(s.text, foot[0].long || foot[0].last)
                    if (size == 3) assertTrue(s.text, !foot[1].long && !foot[2].long)
                    if (size == 2) assertTrue(s.text, foot[1].long || foot[1].last)
                }
                // the syllables follow one another inside the line, and together they spell it
                var end = line.start
                for (syllable in line.syllables) {
                    assertTrue(s.text, syllable.start >= end && syllable.end > syllable.start && syllable.end <= line.end)
                    assertTrue(s.text, syllable.code in "DPBGLNSMEX")
                    end = syllable.end
                }
                val pieces = line.pieces(s.text)
                val spelled = StringBuilder()
                for ((label, word) in pieces) {
                    if (word && spelled.isNotEmpty() && !spelled.endsWith("—") && !label.startsWith("—")) spelled.append(' ')
                    spelled.append(label)
                }
                assertEquals(s.text.substring(line.start, line.end).replace(" ", ""), spelled.toString().replace(" ", ""))
                assertEquals(s.text, line.feet.size - 1, line.bars.size)
                assertEquals(s.text, line.feet.size - 1, line.feetText(s.text).count { it == '|' })
            }
        }
        assertTrue(pentameters >= 40)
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

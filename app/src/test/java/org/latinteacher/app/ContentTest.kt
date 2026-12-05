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
        assertEquals(48, content.units.size)
        assertEquals(11, content.units.count { it.stage == 1 })
        assertEquals(13, content.units.count { it.stage == 2 })
        assertEquals(10, content.units.count { it.stage == 3 })
        assertEquals(7, content.units.count { it.stage == 4 })
        assertEquals(4, content.units.count { it.stage == 5 })
        assertEquals(3, content.units.count { it.stage == 6 })
        for (unit in content.units) {
            assertTrue("${unit.id} has cards", (content.cards[unit.n]?.size ?: 0) >= 3)
            assertTrue("${unit.id} has lessons", unit.lessons >= 3)
            for (lesson in 0 until unit.lessons) {
                assertTrue("${unit.id} lesson $lesson has sentences", content.lessonSentences(unit.n, lesson).size >= 4)
            }
        }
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

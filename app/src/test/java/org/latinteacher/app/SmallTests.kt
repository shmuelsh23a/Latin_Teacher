package org.latinteacher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.content.Json
import org.latinteacher.app.exercise.Checker
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.model.CourseUnit
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.Streak
import java.time.LocalDate

class SmallTests {
    @Test
    fun jsonReadsWhatTheExportWrites() {
        val v = Json.parse("""[{"t": "p", "text": "a \"b\" ā ā"}, ["x", 2, null, true], {}]""") as List<*>
        assertEquals("a \"b\" ā ā", (v[0] as Map<*, *>)["text"])
        assertEquals(listOf("x", 2.0, null, true), v[1])
        assertEquals(emptyMap<String, Any?>(), v[2])
    }

    @Test
    fun translationsCompareWithoutPunctuationOrCase() {
        val s = Sentence(1, 0, 0, "Non habeo virum.", "I do not have a husband.", listOf("I have no husband."),
            listOf("I", "do", "not", "have", "a", "husband"), "Vulgate, John 4.17", emptyList())
        val ex = TilesExercise(s, s.tiles + listOf("no", "wine"))
        assertTrue(Checker.tiles(ex, listOf("I", "do", "not", "have", "a", "husband")))
        assertTrue(Checker.tiles(ex, listOf("I", "have", "no", "husband")))
        assertFalse(Checker.tiles(ex, listOf("I", "have", "a", "husband")))
        assertEquals("catullus's purse", Checker.normalise("Catullus's  purse."))
        // a written translation: only the course's own words are marked by machine
        assertTrue(Checker.translation(s, "  i HAVE no husband "))
        assertFalse(Checker.translation(s, "I haven't got a husband"))
        assertFalse(Checker.translation(s, " . "))
    }

    @Test
    fun aPlacementTestOpensTheUnitsItPassed() {
        val units = (0..5).map { CourseUnit(it, "u$it", 1 + it / 2, "t", "s", "r", lessons = 2) }
        val p = ProgressSnapshot(placed = 4)
        assertEquals(3, p.reached)
        for (u in units) {
            assertEquals(u.n < 4, p.placedOut(u))
            assertEquals(u.n <= 4, p.unlocked(u, units))
            assertFalse(p.complete(u))                                  // passed over, not done
        }
        assertEquals(-1, ProgressSnapshot().reached)
        assertEquals(5, p.copy(lessonsDone = mapOf((5 to 0) to 1)).reached)
    }

    @Test
    fun formKeysMapToExplanations() {
        assertEquals("case.acc", Forms.explainKey("acc.pl"))
        assertEquals("person.3sg", Forms.explainKey("3sg"))
        assertEquals("mood.imp", Forms.explainKey("imp.pl"))
        assertEquals("vform.inf", Forms.explainKey("inf"))
    }

    @Test
    fun streakCountsDaysInARow() {
        val today = LocalDate.of(2026, 12, 4)
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(4))
        assertEquals(2, Streak.length(days, today))                 // still alive before today's lesson
        assertEquals(3, Streak.length(days + today, today))
        assertEquals(0, Streak.length(setOf(today.minusDays(2)), today))
        assertEquals(15, Streak.lessonXp(firstTime = true, mistakes = 0))
        assertEquals(5, Streak.lessonXp(firstTime = false, mistakes = 2))
    }

    @Test
    fun unitsOpenInOrder() {
        val units = (0..2).map { CourseUnit(it, "1.0${it + 1}", 1, "t", "s", "r", lessons = 2) }
        var p = ProgressSnapshot()
        assertTrue(p.unlocked(units[0], units))
        assertFalse(p.unlocked(units[1], units))
        p = p.copy(lessonsDone = mapOf((0 to 0) to 1))
        assertEquals(1, p.nextLesson(units[0]))
        assertFalse(p.unlocked(units[1], units))
        p = p.copy(lessonsDone = mapOf((0 to 0) to 1, (0 to 1) to 2))
        assertTrue(p.unlocked(units[1], units))
        assertFalse(p.unlocked(units[2], units))
        assertTrue(p.copy(unlockAll = true).unlocked(units[2], units))
    }
}

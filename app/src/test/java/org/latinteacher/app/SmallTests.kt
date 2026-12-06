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
import org.latinteacher.app.extras.StreakFreeze
import org.latinteacher.app.progress.Streak
import org.latinteacher.app.progress.StreakState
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
    fun aFreezeIsEarnedInAWeekAndPassesOverAMissedDay() {
        val today = LocalDate.of(2026, 12, 20)
        fun days(vararg ago: Int) = ago.map { today.minusDays(it.toLong()) }.toSet()
        fun run(from: Int, to: Int) = (to..from).map { today.minusDays(it.toLong()) }.toSet()     // from days ago to days ago

        // six days in a row: no freeze yet; the seventh earns one
        assertEquals(StreakState(6), StreakFreeze.state(run(6, 1), today))
        assertEquals(StreakState(7, freezes = 1), StreakFreeze.state(run(7, 1), today))
        // a missed day spends it: the streak lives, and the day is not counted in it
        val missed = run(9, 3) + days(1)
        assertEquals(StreakState(8, 0, days(2)), StreakFreeze.state(missed, today))
        assertEquals(1, Streak.length(missed, today))
        // with none in hand a missed day ends the streak, and what a freeze passed over before is forgotten
        assertEquals(StreakState(1), StreakFreeze.state(run(9, 3) + days(0), today))
        assertEquals(StreakState(1), StreakFreeze.state(run(12, 6) + days(4, 1), today))
        // never more than two in hand, however long the streak
        assertEquals(StreakState(40, freezes = StreakFreeze.MOST), StreakFreeze.state(run(40, 1), today))
        // two missed days running take both; a third ends it
        assertEquals(StreakState(14, 0, days(2, 1)), StreakFreeze.state(run(16, 3), today))
        assertEquals(StreakState(0), StreakFreeze.state(run(17, 4), today))
        // today is not held against the learner before the day is over, and counts once something is earned
        assertEquals(StreakState(7, 1), StreakFreeze.state(run(7, 1), today))
        assertEquals(StreakState(8, 1), StreakFreeze.state(run(7, 0), today))
        assertEquals(StreakState(0), StreakFreeze.state(emptySet(), today))
        // a spent freeze is earned again by the next seven days of practice
        assertEquals(StreakState(15, 1, days(8)), StreakFreeze.state(run(16, 9) + run(7, 1), today))
    }

    @Test
    fun withoutAFreezeUsedTheStreakIsTheNumberItAlwaysWas() {
        // the stored days are the same with the rule and without it: on any history in which the streak
        // in hand used no freeze, both count the same; where one was used, the freeze's count is the longer
        val today = LocalDate.of(2026, 12, 20)
        val random = java.util.Random(7)
        var used = 0
        repeat(2000) {
            val days = (0..random.nextInt(60)).filter { random.nextInt(10) < 8 }.map { today.minusDays(it.toLong()) }.toSet()
            val plain = Streak.length(days, today)
            val state = StreakFreeze.state(days, today)
            if (state.frozen.isEmpty()) assertEquals(days.toString(), plain, state.length)
            else { used++; assertTrue(days.toString(), state.length > plain) }
            assertTrue(state.freezes in 0..StreakFreeze.MOST)
            assertTrue(state.frozen.none { it in days } && state.frozen.all { it.isBefore(today) })
            // switched off, or left out of the build, the rule is the plain one
            assertEquals(StreakState(plain), Streak.plain(days, today))
        }
        assertTrue("some of the histories used a freeze: $used", used > 200)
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

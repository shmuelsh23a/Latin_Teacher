package org.latinteacher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.srs.Fsrs
import org.latinteacher.app.srs.Memory
import org.latinteacher.app.srs.Scheduler

class SrsTest {
    /**
     * The reference implementation's own test (py-fsrs 2.5, test_review_card): with these
     * weights, six "good" answers, two "forgot" and five more "good", each given on the due
     * day, are scheduled 0, 5, 16, 43, 106, 236, 0, 0, 12, 25, 47, 85 and 147 days ahead.
     * The zeros are its same-day learning steps, which this app does not have.
     */
    @Test
    fun intervalsMatchTheReferenceImplementation() {
        val f = Fsrs(
            doubleArrayOf(1.14, 1.01, 5.44, 14.67, 5.3024, 1.5662, 1.2503, 0.0028, 1.5489,
                0.1763, 0.9953, 2.7473, 0.0179, 0.3105, 0.3976, 0.0, 2.0902),
            maximumInterval = 36500,
        )
        val got = ArrayList<Int>()
        var m: Memory = f.first(Fsrs.GOOD)
        var wait = f.interval(m.stability)
        got += wait
        repeat(4) {
            m = f.next(m, wait, Fsrs.GOOD)
            wait = f.interval(m.stability)
            got += wait
        }
        m = f.next(m, wait, Fsrs.AGAIN)
        wait = f.interval(m.stability)
        got += wait
        repeat(4) {
            m = f.next(m, wait, Fsrs.GOOD)
            wait = f.interval(m.stability)
            got += wait
        }
        assertEquals(listOf(5, 16, 43, 106, 236, 12, 25, 47, 85, 147), got)
    }

    @Test
    fun recallIsNinetyPercentAfterOneStability() {
        val f = Fsrs()
        assertEquals(0.9, f.retrievability(10, 10.0), 1e-9)
        assertEquals(1.0, f.retrievability(0, 10.0), 1e-9)
        assertTrue(f.retrievability(30, 10.0) < 0.8)
    }

    @Test
    fun aRightAnswerWaitsLongerEachTimeAndAWrongOneStartsOver() {
        val s = Scheduler()
        var item = s.answer(null, "f:d1.acc.pl", true, 100)
        assertEquals(104, item.due)                    // first right answer: four days
        val waits = ArrayList<Long>()
        repeat(4) {
            item = s.answer(item, item.key, true, item.due)
            waits += item.due - item.last
        }
        assertEquals(waits.sorted(), waits)
        assertTrue(waits.last() > 30)
        val forgot = s.answer(item, item.key, false, item.due)
        assertTrue(forgot.due - forgot.last < waits.last() / 5)
        assertEquals(1, forgot.lapses)
    }

    @Test
    fun aFirstWrongAnswerComesBackTheNextDay() {
        val item = Scheduler().answer(null, "w:porta", false, 50)
        assertEquals(51, item.due)
    }

    @Test
    fun severalAnswersOnOneDayCountOnce() {
        val s = Scheduler()
        val first = s.answer(null, "w:porta", true, 10)
        assertSame(first, s.answer(first, "w:porta", true, 10))
        val forgot = s.answer(first, "w:porta", false, 10)
        assertEquals(1, forgot.lapses)
        assertSame(forgot, s.answer(forgot, "w:porta", false, 10))
        assertSame(forgot, s.answer(forgot, "w:porta", true, 10))
    }
}

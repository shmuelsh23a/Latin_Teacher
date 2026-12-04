package org.latinteacher.app.progress

import java.time.LocalDate

/** Streak arithmetic, kept apart from storage so it can be tested. */
object Streak {
    /**
     * The number of days in a row, ending today or yesterday, on which something was earned.
     * A streak is still alive today before the first lesson of the day.
     */
    fun length(daysWithXp: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in daysWithXp) today else today.minusDays(1)
        var n = 0
        while (day in daysWithXp) {
            n++
            day = day.minusDays(1)
        }
        return n
    }

    /** XP for finishing a lesson: less for repeating one, a bonus for no mistakes. */
    fun lessonXp(firstTime: Boolean, mistakes: Int): Int = (if (firstTime) 10 else 5) + (if (mistakes == 0) 5 else 0)

    /** A review counts like a new lesson: it is what keeps the Latin. A table drill counts like a repeat. */
    fun reviewXp(mistakes: Int): Int = lessonXp(firstTime = true, mistakes)
    fun drillXp(mistakes: Int): Int = lessonXp(firstTime = false, mistakes)

    /** Reading a passage to the end. */
    fun readingXp(firstTime: Boolean): Int = if (firstTime) 15 else 5
}
